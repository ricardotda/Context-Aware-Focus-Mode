package tech.kissolutions.ricardo.focusmode.domain

import java.util.UUID

enum class DistractionReason {
    Noise,
    Movement,
}

data class DistractionEvent(
    val id: String = UUID.randomUUID().toString(),
    val sessionId: String,
    val reason: DistractionReason,
    val value: Float,
    val threshold: Float,
    val timestampMillis: Long,
)

data class FocusSession(
    val id: String = UUID.randomUUID().toString(),
    val startedAtMillis: Long,
    val endedAtMillis: Long? = null,
    val events: List<DistractionEvent> = emptyList(),
) {
    val isActive: Boolean = endedAtMillis == null

    fun durationMillis(nowMillis: Long): Long {
        val end = endedAtMillis ?: nowMillis
        return (end - startedAtMillis).coerceAtLeast(0L)
    }
}

data class SensorSignal(
    val reason: DistractionReason,
    val value: Float,
    val timestampMillis: Long,
    val thresholdOverride: Float? = null,
)
