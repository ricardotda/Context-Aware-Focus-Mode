package tech.kissolutions.ricardo.focusmode.mockapi

import com.google.gson.Gson
import com.google.gson.JsonSyntaxException
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch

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

fun main() {
    val server = MockWebServer()
    val sessions = ConcurrentHashMap<String, SessionDto>()
    server.dispatcher = FocusApiDispatcher(sessions, Gson())
    server.start(PORT)

    println("Focus Mode mock API listening on http://localhost:$PORT")
    println("Android Emulator base URL: http://10.0.2.2:$PORT/")
    println("Press Ctrl+C to stop.")

    Runtime.getRuntime().addShutdownHook(Thread { server.shutdown() })
    CountDownLatch(1).await()
}

private class FocusApiDispatcher(
    private val sessions: ConcurrentHashMap<String, SessionDto>,
    private val gson: Gson,
) : Dispatcher() {
    override fun dispatch(request: RecordedRequest): MockResponse {
        val path = request.path?.substringBefore("?") ?: return notFound()

        return when {
            request.method == "POST" && path == "/sessions" -> saveSession(request)
            request.method == "GET" && path == "/sessions" -> jsonResponse(gson.toJson(sessions.values.sortedBy { it.startedAtMillis }))
            request.method == "GET" && path.startsWith("/session/") -> getSession(path.removePrefix("/session/"))
            else -> notFound()
        }
    }

    private fun saveSession(request: RecordedRequest): MockResponse {
        val session = try {
            gson.fromJson(request.body.readUtf8(), SessionDto::class.java)
        } catch (_: JsonSyntaxException) {
            return jsonResponse("{\"error\":\"Invalid session payload\"}", 400)
        }

        if (session == null || session.id.isBlank()) {
            return jsonResponse("{\"error\":\"Session id is required\"}", 400)
        }

        sessions[session.id] = session
        return jsonResponse("{\"id\":\"${session.id}\"}", 201)
    }

    private fun getSession(id: String): MockResponse {
        val session = sessions[id] ?: return jsonResponse("{\"error\":\"Session not found\"}", 404)
        return jsonResponse(gson.toJson(session))
    }

    private fun jsonResponse(body: String, statusCode: Int = 200): MockResponse {
        return MockResponse()
            .setResponseCode(statusCode)
            .setHeader("Content-Type", "application/json")
            .setBody(body)
    }

    private fun notFound(): MockResponse = jsonResponse("{\"error\":\"Not found\"}", 404)
}

private const val PORT = 8080
