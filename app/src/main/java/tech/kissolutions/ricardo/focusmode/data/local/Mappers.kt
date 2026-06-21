package tech.kissolutions.ricardo.focusmode.data.local

import tech.kissolutions.ricardo.focusmode.domain.DistractionEvent
import tech.kissolutions.ricardo.focusmode.domain.FocusSession

fun FocusSession.toEntity() = FocusSessionEntity(
    id = id,
    startedAtMillis = startedAtMillis,
    endedAtMillis = endedAtMillis,
)

fun DistractionEvent.toEntity() = DistractionEventEntity(
    id = id,
    sessionId = sessionId,
    reason = reason,
    value = value,
    threshold = threshold,
    timestampMillis = timestampMillis,
)

fun SessionWithEvents.toDomain() = FocusSession(
    id = session.id,
    startedAtMillis = session.startedAtMillis,
    endedAtMillis = session.endedAtMillis,
    events = events.map { it.toDomain() }.sortedBy { it.timestampMillis },
)

fun DistractionEventEntity.toDomain() = DistractionEvent(
    id = id,
    sessionId = sessionId,
    reason = reason,
    value = value,
    threshold = threshold,
    timestampMillis = timestampMillis,
)
