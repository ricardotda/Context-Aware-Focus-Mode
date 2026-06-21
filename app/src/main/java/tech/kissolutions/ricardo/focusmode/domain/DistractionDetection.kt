package tech.kissolutions.ricardo.focusmode.domain

class ThresholdDistractionDetector(
    // Fallback for a noise source that does not provide a calibrated threshold.
    private val noiseThreshold: Float = 0.04f,
    private val movementThreshold: Float = 3.2f,
) {
    fun detect(signal: SensorSignal, activeSessionId: String): DistractionEvent? {
        val defaultThreshold = when (signal.reason) {
            DistractionReason.Noise -> noiseThreshold
            DistractionReason.Movement -> movementThreshold
        }
        val threshold = signal.thresholdOverride ?: defaultThreshold

        return if (signal.value >= threshold) {
            DistractionEvent(
                sessionId = activeSessionId,
                reason = signal.reason,
                value = signal.value,
                threshold = threshold,
                timestampMillis = signal.timestampMillis,
            )
        } else {
            null
        }
    }
}

interface SensorMonitor {
    fun start(
        onSignal: (SensorSignal) -> Unit,
        onStatus: (SensorMonitorStatus) -> Unit = {},
    )
    fun stop()
}

enum class SensorMonitorStatus {
    Calibrating,
    Monitoring,
}

class AdaptiveNoiseThreshold(
    // Preserve small-noise detection on quieter physical microphones while still
    // scaling the threshold above the calibrated ambient floor.
    private val minimumThreshold: Float = 0.012f,
    private val ambientMultiplier: Float = 3.5f,
) {
    fun fromAmbientRms(ambientRms: Float): Float {
        return maxOf(minimumThreshold, ambientRms.coerceAtLeast(0f) * ambientMultiplier)
    }
}

interface NotificationDispatcher {
    fun notifyDistraction(event: DistractionEvent)
}

class NotificationThrottle(
    private val minimumIntervalMillis: Long = 30_000L,
) {
    private var lastNotificationAtMillis: Long? = null

    fun shouldNotify(nowMillis: Long): Boolean {
        val lastNotificationAt = lastNotificationAtMillis
        if (lastNotificationAt == null) {
            lastNotificationAtMillis = nowMillis
            return true
        }

        val elapsed = nowMillis - lastNotificationAt
        if (elapsed < minimumIntervalMillis) return false
        lastNotificationAtMillis = nowMillis
        return true
    }
}
