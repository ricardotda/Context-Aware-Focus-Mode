package tech.kissolutions.ricardo.focusmode.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

data class SessionDto(
    val id: String,
    val startedAtMillis: Long,
    val endedAtMillis: Long?,
    val events: List<DistractionEventDto>,
)

data class DistractionEventDto(
    val id: String,
    val sessionId: String,
    val reason: String,
    val value: Float,
    val threshold: Float,
    val timestampMillis: Long,
)

interface FocusApi {
    @POST("sessions")
    suspend fun postSession(@Body session: SessionDto): Response<Unit>

    @GET("sessions")
    suspend fun getSessions(): List<SessionDto>

    @GET("session/{id}")
    suspend fun getSession(@Path("id") id: String): SessionDto
}
