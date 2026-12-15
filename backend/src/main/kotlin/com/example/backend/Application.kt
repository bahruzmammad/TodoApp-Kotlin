package com.example.backend

import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.plugins.cors.routing.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.net.URI
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Duration
import java.util.Base64
import java.util.concurrent.ConcurrentHashMap
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

@Serializable
data class HealthResponse(
    val status: String,
    val service: String,
    val version: String,
    val googleAuthConfigured: Boolean
)

@Serializable
data class GoogleAuthRequest(val idToken: String)

@Serializable
data class AuthRequest(
    val email: String,
    val password: String,
    val name: String = ""
)

@Serializable
data class AuthResponse(
    val token: String,
    val email: String,
    val name: String = "",
    val avatarUrl: String? = null,
    val message: String
)

@Serializable
private data class GoogleTokenInfo(
    val aud: String = "",
    val email: String = "",
    @SerialName("email_verified") val emailVerified: String = "false",
    val name: String = "",
    val picture: String? = null,
    val exp: String = "0"
)

@Serializable
data class TodoDto(
    val id: String,
    val title: String,
    val description: String = "",
    val isCompleted: Boolean = false,
    val priority: String = "MEDIUM",
    val dueDate: String = "Today",
    val dueTime: String = "",
    val reminderEnabled: Boolean = false,
    val tags: List<String> = emptyList(),
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
data class NoteDto(
    val id: String,
    val title: String,
    val content: String,
    val tags: List<String> = emptyList(),
    val updatedAt: Long = System.currentTimeMillis(),
    val colorIndex: Int = 0
)

@Serializable
data class SyncPayload(
    val todos: List<TodoDto> = emptyList(),
    val notes: List<NoteDto> = emptyList()
)

private class UserAccount(
    val salt: ByteArray,
    val passwordHash: ByteArray,
    val displayName: String
)

private val secureRandom = SecureRandom()
private val emailRegex = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
private val jsonParser = Json { ignoreUnknownKeys = true }
private val googleHttpClient: HttpClient = HttpClient.newBuilder()
    .connectTimeout(Duration.ofSeconds(10))
    .build()

private val registeredUsers = ConcurrentHashMap<String, UserAccount>()
private val activeTokens = ConcurrentHashMap<String, String>() // token -> email
private val userTodos = ConcurrentHashMap<String, MutableList<TodoDto>>()
private val userNotes = ConcurrentHashMap<String, MutableList<NoteDto>>()

private fun hashPassword(password: String, salt: ByteArray): ByteArray {
    val spec = PBEKeySpec(password.toCharArray(), salt, 120_000, 256)
    return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
}

private fun generateToken(): String {
    val bytes = ByteArray(32)
    secureRandom.nextBytes(bytes)
    return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
}

private fun ApplicationCall.authenticatedEmail(): String? {
    val header = request.headers[HttpHeaders.Authorization] ?: return null
    if (!header.startsWith("Bearer ", ignoreCase = false)) return null
    val token = header.removePrefix("Bearer ").trim()
    if (token.isEmpty()) return null
    return activeTokens[token]
}

private fun verifyGoogleIdToken(idToken: String, expectedClientId: String): GoogleTokenInfo? {
    if (idToken.isBlank() || expectedClientId.isBlank()) return null
    val encodedToken = URLEncoder.encode(idToken, StandardCharsets.UTF_8)
    val request = HttpRequest.newBuilder()
        .uri(URI.create("https://oauth2.googleapis.com/tokeninfo?id_token=$encodedToken"))
        .timeout(Duration.ofSeconds(10))
        .GET()
        .build()

    val response = googleHttpClient.send(request, HttpResponse.BodyHandlers.ofString())
    if (response.statusCode() !in 200..299) return null

    val info = runCatching { jsonParser.decodeFromString<GoogleTokenInfo>(response.body()) }.getOrNull() ?: return null
    val nowSeconds = System.currentTimeMillis() / 1000L
    val expSeconds = info.exp.toLongOrNull() ?: 0L

    if (info.aud != expectedClientId) return null
    if (!info.emailVerified.equals("true", ignoreCase = true)) return null
    if (info.email.isBlank() || expSeconds <= nowSeconds) return null

    return info
}

fun main() {
    val port = System.getenv("PORT")?.toIntOrNull() ?: 8080
    val host = System.getenv("HOST") ?: "127.0.0.1"
    embeddedServer(Netty, port = port, host = host) {
        configureRouting()
    }.start(wait = true)
}

fun Application.configureRouting() {
    val googleClientId = System.getenv("GOOGLE_WEB_CLIENT_ID")?.trim().orEmpty()
    val allowedOrigins = System.getenv("ALLOWED_ORIGINS")
        ?.split(",")
        ?.map { it.trim() }
        ?.filter { it.isNotEmpty() }
        .orEmpty()

    install(ContentNegotiation) {
        json(jsonParser)
    }

    install(CORS) {
        allowMethod(HttpMethod.Get)
        allowMethod(HttpMethod.Post)
        allowMethod(HttpMethod.Delete)
        allowMethod(HttpMethod.Options)
        allowHeader(HttpHeaders.ContentType)
        allowHeader(HttpHeaders.Authorization)
        if (allowedOrigins.isEmpty()) {
            allowHost("localhost:8000")
            allowHost("127.0.0.1:8000")
        } else {
            allowedOrigins.forEach { origin ->
                val clean = origin.removePrefix("https://").removePrefix("http://").trimEnd('/')
                val scheme = if (origin.startsWith("http://")) "http" else "https"
                if (clean.isNotEmpty()) {
                    allowHost(clean, schemes = listOf(scheme))
                }
            }
        }
    }

    routing {
        get("/api/health") {
            call.respond(
                HealthResponse(
                    status = "ok",
                    service = "inknote-backend",
                    version = "1.0.0",
                    googleAuthConfigured = googleClientId.isNotEmpty()
                )
            )
        }

        post("/api/auth/google") {
            if (googleClientId.isEmpty()) {
                call.respond(
                    HttpStatusCode.ServiceUnavailable,
                    AuthResponse(token = "", email = "", message = "Google OAuth is not configured on this server")
                )
                return@post
            }
            try {
                val req = call.receive<GoogleAuthRequest>()
                val tokenInfo = verifyGoogleIdToken(req.idToken, googleClientId)
                if (tokenInfo == null) {
                    call.respond(
                        HttpStatusCode.Unauthorized,
                        AuthResponse(token = "", email = "", message = "Invalid or expired Google ID token")
                    )
                    return@post
                }
                val email = tokenInfo.email.lowercase()
                val token = generateToken()
                activeTokens[token] = email
                call.respond(
                    AuthResponse(
                        token = token,
                        email = email,
                        name = tokenInfo.name.ifBlank { email.substringBefore("@") },
                        avatarUrl = tokenInfo.picture,
                        message = "Google sign-in verified"
                    )
                )
            } catch (_: Exception) {
                call.respond(HttpStatusCode.BadRequest, AuthResponse(token = "", email = "", message = "Invalid request"))
            }
        }

        post("/api/auth/signup") {
            try {
                val req = call.receive<AuthRequest>()
                val email = req.email.trim().lowercase()
                if (!emailRegex.matches(email)) {
                    call.respond(HttpStatusCode.BadRequest, AuthResponse(token = "", email = "", message = "Invalid email address"))
                    return@post
                }
                if (req.password.length < 8) {
                    call.respond(HttpStatusCode.BadRequest, AuthResponse(token = "", email = "", message = "Password must be at least 8 characters"))
                    return@post
                }
                val cleanName = req.name.trim().ifBlank { email.substringBefore("@") }

                val salt = ByteArray(16).also { secureRandom.nextBytes(it) }
                val hash = hashPassword(req.password, salt)
                val existing = registeredUsers.putIfAbsent(email, UserAccount(salt, hash, cleanName))
                if (existing != null) {
                    call.respond(HttpStatusCode.Conflict, AuthResponse(token = "", email = "", message = "Account already exists"))
                    return@post
                }

                val token = generateToken()
                activeTokens[token] = email
                call.respond(
                    HttpStatusCode.Created,
                    AuthResponse(token = token, email = email, name = cleanName, message = "Account created")
                )
            } catch (_: Exception) {
                call.respond(HttpStatusCode.BadRequest, AuthResponse(token = "", email = "", message = "Invalid request"))
            }
        }

        post("/api/auth/login") {
            try {
                val req = call.receive<AuthRequest>()
                val email = req.email.trim().lowercase()
                val account = registeredUsers[email]
                if (account == null) {
                    call.respond(HttpStatusCode.Unauthorized, AuthResponse(token = "", email = "", message = "Invalid email or password"))
                    return@post
                }
                val candidateHash = hashPassword(req.password, account.salt)
                if (!MessageDigest.isEqual(candidateHash, account.passwordHash)) {
                    call.respond(HttpStatusCode.Unauthorized, AuthResponse(token = "", email = "", message = "Invalid email or password"))
                    return@post
                }

                val token = generateToken()
                activeTokens[token] = email
                call.respond(
                    AuthResponse(token = token, email = email, name = account.displayName, message = "Login successful")
                )
            } catch (_: Exception) {
                call.respond(HttpStatusCode.BadRequest, AuthResponse(token = "", email = "", message = "Invalid request"))
            }
        }

        post("/api/auth/logout") {
            val header = call.request.headers[HttpHeaders.Authorization]
            val token = header?.removePrefix("Bearer ")?.trim()
            if (!token.isNullOrEmpty()) {
                activeTokens.remove(token)
            }
            call.respond(mapOf("status" to "logged_out"))
        }

        delete("/api/account") {
            val email = call.authenticatedEmail()
            if (email == null) {
                call.respond(HttpStatusCode.Unauthorized, mapOf("status" to "error", "message" to "Unauthorized"))
                return@delete
            }
            registeredUsers.remove(email)
            userTodos.remove(email)
            userNotes.remove(email)
            activeTokens.entries.removeIf { it.value == email }
            call.respond(mapOf("status" to "account_deleted"))
        }

        get("/api/sync") {
            val email = call.authenticatedEmail()
            if (email == null) {
                call.respond(HttpStatusCode.Unauthorized, mapOf("status" to "error", "message" to "Unauthorized"))
                return@get
            }
            val todos = userTodos[email] ?: mutableListOf()
            val notes = userNotes[email] ?: mutableListOf()
            call.respond(SyncPayload(todos = todos, notes = notes))
        }

        post("/api/sync") {
            val email = call.authenticatedEmail()
            if (email == null) {
                call.respond(HttpStatusCode.Unauthorized, mapOf("status" to "error", "message" to "Unauthorized"))
                return@post
            }
            try {
                val payload = call.receive<SyncPayload>()
                userTodos[email] = payload.todos.toMutableList()
                userNotes[email] = payload.notes.toMutableList()
                call.respond(
                    mapOf(
                        "status" to "success",
                        "syncedTodos" to payload.todos.size,
                        "syncedNotes" to payload.notes.size
                    )
                )
            } catch (_: Exception) {
                call.respond(HttpStatusCode.BadRequest, mapOf("status" to "error", "message" to "Invalid sync payload"))
            }
        }
    }
}
