package tech.kissolutions.ricardo.focusmode.data.remote

import tech.kissolutions.ricardo.focusmode.domain.DistractionEvent
import tech.kissolutions.ricardo.focusmode.domain.FocusSession

fun FocusSession.toDto() = SessionDto(
    id = id,
    startedAtMillis = startedAtMillis,
    endedAtMillis = endedAtMillis,
    events = events.map { it.toDto() },
)

private fun DistractionEvent.toDto() = DistractionEventDto(
    id = id,
    sessionId = sessionId,
    reason = reason.name,
    value = value,
    threshold = threshold,
    timestampMillis = timestampMillis,
)
