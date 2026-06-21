package tech.kissolutions.ricardo.focusmode.device

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.SystemClock
import android.util.Log
import tech.kissolutions.ricardo.focusmode.domain.AdaptiveNoiseThreshold
import tech.kissolutions.ricardo.focusmode.domain.DistractionReason
import tech.kissolutions.ricardo.focusmode.domain.SensorMonitor
import tech.kissolutions.ricardo.focusmode.domain.SensorMonitorStatus
import tech.kissolutions.ricardo.focusmode.domain.SensorSignal
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.sqrt
import kotlin.time.Duration.Companion.milliseconds

class MicrophoneNoiseMonitor(
    private val context: Context,
) : SensorMonitor {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var job: Job? = null
    private var recorder: AudioRecord? = null
    private val thresholdCalibrator = AdaptiveNoiseThreshold()

    override fun start(
        onSignal: (SensorSignal) -> Unit,
        onStatus: (SensorMonitorStatus) -> Unit,
    ) {
        if (job?.isActive == true) return
        if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            Log.w(TAG, "Microphone permission is not granted")
            return
        }

        val sampleRate = 8_000
        val minimumBufferSize = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        if (minimumBufferSize <= 0) {
            Log.e(TAG, "Microphone does not support the requested audio format: $minimumBufferSize")
            return
        }
        val bufferSize = minimumBufferSize.coerceAtLeast(1024)

        val audioRecord = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            bufferSize,
        )
        if (audioRecord.state != AudioRecord.STATE_INITIALIZED) {
            Log.e(TAG, "AudioRecord failed to initialize")
            audioRecord.release()
            return
        }
        recorder = audioRecord

        job = scope.launch {
            try {
                val buffer = ShortArray(bufferSize / Short.SIZE_BYTES)
                audioRecord.startRecording()
                if (audioRecord.recordingState != AudioRecord.RECORDSTATE_RECORDING) {
                    Log.e(TAG, "AudioRecord did not enter the recording state")
                    return@launch
                }
                onStatus(SensorMonitorStatus.Calibrating)
                val ambientRms = calibrateAmbientNoise(audioRecord, buffer)
                if (!isActive) return@launch

                val detectionThreshold = thresholdCalibrator.fromAmbientRms(ambientRms)
                Log.d(TAG, "Microphone calibrated: ambient=$ambientRms, threshold=$detectionThreshold")
                onStatus(SensorMonitorStatus.Monitoring)
                while (isActive) {
                    val read = audioRecord.read(
                        buffer,
                        0,
                        buffer.size,
                        AudioRecord.READ_BLOCKING,
                    )
                    if (read > 0) {
                        val rms = calculateNormalizedRms(buffer, read)
                        onSignal(
                            SensorSignal(
                                reason = DistractionReason.Noise,
                                value = rms,
                                timestampMillis = System.currentTimeMillis(),
                                thresholdOverride = detectionThreshold,
                            ),
                        )
                    } else if (read < 0) {
                        Log.e(TAG, "AudioRecord read failed: $read")
                    }
                    delay(750.milliseconds)
                }
            } catch (securityException: SecurityException) {
                Log.e(TAG, "Microphone permission was not granted", securityException)
            }
        }
    }

    override fun stop() {
        job?.cancel()
        job = null
        recorder?.runCatching {
            stop()
            release()
        }
        recorder = null
    }

    private fun calculateNormalizedRms(buffer: ShortArray, count: Int): Float {
        var sum = 0.0
        for (index in 0 until count) {
            val sample = buffer[index] / Short.MAX_VALUE.toDouble()
            sum += sample * sample
        }
        return sqrt(sum / count).toFloat().coerceIn(0f, 1f)
    }

    private suspend fun calibrateAmbientNoise(audioRecord: AudioRecord, buffer: ShortArray): Float {
        val deadline = SystemClock.elapsedRealtime() + CALIBRATION_DURATION_MILLIS
        var sumOfSquares = 0.0
        var sampleCount = 0L

        while (currentCoroutineContext().isActive && SystemClock.elapsedRealtime() < deadline) {
            val read = audioRecord.read(
                buffer,
                0,
                buffer.size,
                AudioRecord.READ_BLOCKING,
            )
            if (read <= 0) {
                if (read < 0) Log.e(TAG, "AudioRecord calibration read failed: $read")
                continue
            }
            for (index in 0 until read) {
                val sample = buffer[index] / Short.MAX_VALUE.toDouble()
                sumOfSquares += sample * sample
            }
            sampleCount += read
        }

        return if (sampleCount == 0L) 0f else sqrt(sumOfSquares / sampleCount).toFloat()
    }

    private companion object {
        const val TAG = "MicrophoneNoiseMonitor"
        const val CALIBRATION_DURATION_MILLIS = 2_000L
    }
}
