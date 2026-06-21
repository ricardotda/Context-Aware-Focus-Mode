package tech.kissolutions.ricardo.focusmode.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import tech.kissolutions.ricardo.focusmode.domain.DistractionEvent
import tech.kissolutions.ricardo.focusmode.domain.DistractionReason
import java.util.concurrent.TimeUnit

@Composable
fun FocusScreen(
    viewModel: FocusViewModel,
    microphonePermissionGranted: Boolean,
    showMicrophonePermissionNotice: Boolean,
    onStartSession: () -> Unit,
    onRequestMicrophonePermission: () -> Unit,
) {
    val state by viewModel.state.collectAsState()
    val logState = rememberLazyListState()

    LaunchedEffect(state.recentEvents.firstOrNull()?.id) {
        if (state.recentEvents.isNotEmpty()) {
            logState.animateScrollToItem(0)
        }
    }

    Scaffold { padding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = "Focus Mode",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                )

                SessionSummary(
                    state = state,
                    microphonePermissionGranted = microphonePermissionGranted,
                    showMicrophonePermissionNotice = showMicrophonePermissionNotice,
                )

                Button(
                    onClick = if (state.isActive) viewModel::stopSession else onStartSession,
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics {
                            contentDescription = if (state.isActive) {
                                "Stop focus session"
                            } else {
                                "Start focus session"
                            }
                        },
                ) {
                    Text(if (state.isActive) "Stop focus session" else "Start focus session")
                }

                if (showMicrophonePermissionNotice) {
                    PermissionNotice(onRequestMicrophonePermission)
                }

                state.syncMessage?.let {
                    Text(text = it, style = MaterialTheme.typography.bodyMedium)
                }

                Text(
                    text = "Recent distractions",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .semantics { contentDescription = "Distraction event log" },
                    state = logState,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (state.recentEvents.isEmpty()) {
                        item {
                            Text(
                                text = "No distractions logged in this session.",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    } else {
                        items(state.recentEvents, key = { it.id }) { event ->
                            EventRow(
                                event = event,
                                sessionStartedAtMillis = state.activeSession?.startedAtMillis ?: event.timestampMillis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionSummary(
    state: FocusUiState,
    microphonePermissionGranted: Boolean,
    showMicrophonePermissionNotice: Boolean,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (state.isActive) "Session active" else "Session idle",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = when {
                    state.isActive && microphonePermissionGranted && state.isMicrophoneCalibrating ->
                        "Calibrating microphone. Keep the room quiet for a moment."
                    state.isActive && microphonePermissionGranted -> "Monitoring microphone and movement"
                    state.isActive && showMicrophonePermissionNotice ->
                        "Monitoring movement. Microphone permission required."
                    state.isActive -> "Starting focus monitoring"
                    microphonePermissionGranted -> "Ready to monitor microphone and movement"
                    showMicrophonePermissionNotice -> "Ready to monitor movement"
                    else -> "Ready to start a focus session"
                },
                style = MaterialTheme.typography.bodyMedium,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                Stat(
                    label = "Duration",
                    value = state.durationMillis.formatDuration(),
                    modifier = Modifier.weight(1f),
                )
                Stat(
                    label = "Events",
                    value = state.distractionCount.toString(),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(text = label, style = MaterialTheme.typography.labelLarge)
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun PermissionNotice(onRequestMicrophonePermission: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Microphone access is off",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "Noise distractions will not be detected until microphone access is allowed.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Button(
                onClick = onRequestMicrophonePermission,
                modifier = Modifier.semantics { contentDescription = "Allow microphone access" },
            ) {
                Text("Allow microphone")
            }
        }
    }
}

@Composable
private fun EventRow(event: DistractionEvent, sessionStartedAtMillis: Long) {
    val elapsed = (event.timestampMillis - sessionStartedAtMillis).coerceAtLeast(0L).formatDuration()
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = "${event.reason.label()} at $elapsed",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "Value ${event.value.toTwoDecimals()} crossed threshold ${event.threshold.toTwoDecimals()}",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

private fun DistractionReason.label(): String = when (this) {
    DistractionReason.Noise -> "Noise"
    DistractionReason.Movement -> "Movement"
}

private fun Long.formatDuration(): String {
    val minutes = TimeUnit.MILLISECONDS.toMinutes(this)
    val seconds = TimeUnit.MILLISECONDS.toSeconds(this) % 60
    return "%02d:%02d".format(minutes, seconds)
}

private fun Float.toTwoDecimals(): String = "%.2f".format(this)
