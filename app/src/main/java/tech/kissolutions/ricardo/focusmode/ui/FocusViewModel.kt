package tech.kissolutions.ricardo.focusmode.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import tech.kissolutions.ricardo.focusmode.domain.DistractionEvent
import tech.kissolutions.ricardo.focusmode.domain.FocusSession
import tech.kissolutions.ricardo.focusmode.domain.FocusSessionRepository
import tech.kissolutions.ricardo.focusmode.domain.NotificationDispatcher
import tech.kissolutions.ricardo.focusmode.domain.NotificationThrottle
import tech.kissolutions.ricardo.focusmode.domain.SensorMonitor
import tech.kissolutions.ricardo.focusmode.domain.SensorMonitorStatus
import tech.kissolutions.ricardo.focusmode.domain.SensorSignal
import tech.kissolutions.ricardo.focusmode.domain.ThresholdDistractionDetector
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

data class FocusUiState(
    val activeSession: FocusSession? = null,
    val durationMillis: Long = 0L,
    val distractionCount: Int = 0,
    val recentEvents: List<DistractionEvent> = emptyList(),
    val syncMessage: String? = null,
    val isMicrophoneCalibrating: Boolean = false,
) {
    val isActive: Boolean = activeSession?.isActive == true
}

class FocusViewModel(
    private val repository: FocusSessionRepository,
    private val microphoneMonitor: SensorMonitor,
    private val movementMonitor: SensorMonitor,
    private val notificationDispatcher: NotificationDispatcher,
    private val detector: ThresholdDistractionDetector = ThresholdDistractionDetector(),
    private val notificationThrottle: NotificationThrottle = NotificationThrottle(),
) : ViewModel() {
    private val mutableState = MutableStateFlow(FocusUiState())
    val state: StateFlow<FocusUiState> = mutableState.asStateFlow()
    private var timerJob: Job? = null

    fun startSession() {
        if (mutableState.value.isActive) return

        val session = FocusSession(startedAtMillis = System.currentTimeMillis())
        mutableState.value = FocusUiState(activeSession = session)
        startSensors()
        startTimer()
        viewModelScope.launch { repository.saveSession(session) }
    }

    fun stopSession() {
        val current = mutableState.value.activeSession ?: return
        val stopped = current.copy(endedAtMillis = System.currentTimeMillis())
        microphoneMonitor.stop()
        movementMonitor.stop()
        timerJob?.cancel()
        mutableState.value = mutableState.value.copy(
            activeSession = stopped,
            durationMillis = stopped.durationMillis(System.currentTimeMillis()),
            syncMessage = "Syncing session...",
            isMicrophoneCalibrating = false,
        )
        viewModelScope.launch {
            repository.saveSession(stopped)
            val result = repository.syncSession(stopped)
            mutableState.value = mutableState.value.copy(
                syncMessage = result.fold(
                    onSuccess = { "Session saved and synced" },
                    onFailure = { "Session saved locally; sync failed" },
                ),
            )
        }
    }

    fun onMicrophonePermissionGranted() {
        if (!mutableState.value.isActive) return
        microphoneMonitor.stop()
        startMicrophoneMonitor()
    }

    private fun startSensors() {
        val onSignal: (SensorSignal) -> Unit = ::handleSignal
        startMicrophoneMonitor(onSignal)
        movementMonitor.start(onSignal)
    }

    private fun startMicrophoneMonitor(
        onSignal: (SensorSignal) -> Unit = ::handleSignal,
    ) {
        microphoneMonitor.start(
            onSignal = onSignal,
            onStatus = { status ->
                mutableState.value = mutableState.value.copy(
                    isMicrophoneCalibrating = status == SensorMonitorStatus.Calibrating,
                )
            },
        )
    }

    private fun handleSignal(signal: SensorSignal) {
        val current = mutableState.value.activeSession ?: return
        val event = detector.detect(signal, current.id) ?: return
        val updated = current.copy(events = current.events + event)
        mutableState.value = mutableState.value.copy(
            activeSession = updated,
            distractionCount = updated.events.size,
            recentEvents = updated.events.asReversed(),
        )

        viewModelScope.launch { repository.saveSession(updated) }
        if (notificationThrottle.shouldNotify(signal.timestampMillis)) {
            notificationDispatcher.notifyDistraction(event)
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                val current = mutableState.value.activeSession ?: break
                mutableState.value = mutableState.value.copy(
                    durationMillis = current.durationMillis(System.currentTimeMillis()),
                )
                delay(1_000L.milliseconds)
            }
        }
    }

    override fun onCleared() {
        microphoneMonitor.stop()
        movementMonitor.stop()
        super.onCleared()
    }
}

class FocusViewModelFactory(
    private val repository: FocusSessionRepository,
    private val microphoneMonitor: SensorMonitor,
    private val movementMonitor: SensorMonitor,
    private val notificationDispatcher: NotificationDispatcher,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return FocusViewModel(
            repository = repository,
            microphoneMonitor = microphoneMonitor,
            movementMonitor = movementMonitor,
            notificationDispatcher = notificationDispatcher,
        ) as T
    }
}
