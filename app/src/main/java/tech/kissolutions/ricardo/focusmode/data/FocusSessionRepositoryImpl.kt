package tech.kissolutions.ricardo.focusmode.data

import tech.kissolutions.ricardo.focusmode.data.local.FocusSessionDao
import tech.kissolutions.ricardo.focusmode.data.local.toDomain
import tech.kissolutions.ricardo.focusmode.data.local.toEntity

import tech.kissolutions.ricardo.focusmode.domain.FocusSessionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import tech.kissolutions.ricardo.focusmode.data.remote.FocusApi
import tech.kissolutions.ricardo.focusmode.data.remote.toDto
import tech.kissolutions.ricardo.focusmode.domain.FocusSession

class FocusSessionRepositoryImpl(
    private val dao: FocusSessionDao,
    private val api: FocusApi,
) : FocusSessionRepository {
    override fun observeSessions(): Flow<List<FocusSession>> {
        return dao.observeSessions().map { sessions -> sessions.map { it.toDomain() } }
    }

    override suspend fun saveSession(session: FocusSession) {
        dao.upsertSession(session.toEntity())
        dao.deleteEvents(session.id)
        dao.insertEvents(session.events.map { it.toEntity() })
    }

    override suspend fun getSession(id: String): FocusSession? {
        return dao.getSession(id)?.toDomain()
    }

    override suspend fun syncSession(session: FocusSession): Result<Unit> {
        return runCatching {
            val response = api.postSession(session.toDto())
            if (!response.isSuccessful) {
                error("Failed to sync session: HTTP ${response.code()}")
            }
        }
    }
}
