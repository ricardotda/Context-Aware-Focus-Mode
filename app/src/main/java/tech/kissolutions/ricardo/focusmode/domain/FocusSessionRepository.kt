package tech.kissolutions.ricardo.focusmode.domain

import kotlinx.coroutines.flow.Flow

interface FocusSessionRepository {
    fun observeSessions(): Flow<List<FocusSession>>
    suspend fun saveSession(session: FocusSession)
    suspend fun getSession(id: String): FocusSession?
    suspend fun syncSession(session: FocusSession): Result<Unit>
}
