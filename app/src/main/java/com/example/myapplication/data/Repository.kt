package com.example.myapplication.data

import android.content.Context
import com.example.myapplication.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

@Serializable
private data class EmailAuthRequest(
    val email: String,
    val password: String,
    val name: String = ""
)

@Serializable
private data class GoogleAuthVerifyRequest(val idToken: String)

@Serializable
private data class BackendAuthResponse(
    val token: String = "",
    val email: String = "",
    val name: String = "",
    val avatarUrl: String? = null,
    val message: String = ""
)

@Serializable
private data class BackendSyncPayload(
    val todos: List<TodoItem> = emptyList(),
    val notes: List<NoteItem> = emptyList()
)

object Repository {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    @Volatile
    private var appFilesDir: File? = null

    @Volatile
    private var initialized = false

    // Strict privacy: never show pre-populated or another user's notes before login.
    private val _todos = MutableStateFlow<List<TodoItem>>(emptyList())
    val todos: StateFlow<List<TodoItem>> = _todos.asStateFlow()

    private val _notes = MutableStateFlow<List<NoteItem>>(emptyList())
    val notes: StateFlow<List<NoteItem>> = _notes.asStateFlow()

    private val _isDarkTheme = MutableStateFlow<Boolean?>(null)
    val isDarkTheme: StateFlow<Boolean?> = _isDarkTheme.asStateFlow()

    private val _session = MutableStateFlow<AuthSession?>(null)
    val session: StateFlow<AuthSession?> = _session.asStateFlow()

    private val _syncMessage = MutableStateFlow<String?>(null)
    val syncMessage: StateFlow<String?> = _syncMessage.asStateFlow()

    fun init(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val dir = context.applicationContext.filesDir
            appFilesDir = dir
            val prefsFile = File(dir, "app_preferences.json")
            if (prefsFile.exists()) {
                runCatching {
                    val prefs = json.decodeFromString<AppPreferences>(prefsFile.readText())
                    _isDarkTheme.value = prefs.isDarkTheme
                    val savedSession = prefs.session
                    _session.value = savedSession
                    if (savedSession != null) {
                        loadUserWorkspace(savedSession.email)
                    } else {
                        _notes.value = emptyList()
                        _todos.value = emptyList()
                    }
                }
            }
            initialized = true
        }
    }

    fun setDarkTheme(isDark: Boolean?) {
        _isDarkTheme.value = isDark
        persistPreferencesAsync()
    }

    fun addTodo(todo: TodoItem) {
        if (_session.value == null) return
        _todos.update { listOf(todo) + it }
        onUserWorkspaceChanged()
    }

    fun updateTodo(todo: TodoItem) {
        if (_session.value == null) return
        _todos.update { list -> list.map { if (it.id == todo.id) todo else it } }
        onUserWorkspaceChanged()
    }

    fun deleteTodo(id: String) {
        if (_session.value == null) return
        _todos.update { list -> list.filter { it.id != id } }
        onUserWorkspaceChanged()
    }

    fun addNote(note: NoteItem) {
        if (_session.value == null) return
        _notes.update { listOf(note) + it }
        onUserWorkspaceChanged()
    }

    fun updateNote(note: NoteItem) {
        if (_session.value == null) return
        _notes.update { list ->
            list.map { if (it.id == note.id) note.copy(updatedAt = System.currentTimeMillis()) else it }
        }
        onUserWorkspaceChanged()
    }

    fun deleteNote(id: String) {
        if (_session.value == null) return
        _notes.update { list -> list.filter { it.id != id } }
        onUserWorkspaceChanged()
    }

    fun getTodo(id: String): TodoItem? = if (_session.value == null) null else _todos.value.find { it.id == id }
    fun getNote(id: String): NoteItem? = if (_session.value == null) null else _notes.value.find { it.id == id }

    suspend fun signUpWithEmail(name: String, email: String, password: String): Result<AuthSession> =
        authenticateEmailEndpoint(
            endpoint = "/api/auth/signup",
            requestBody = EmailAuthRequest(email = email.trim(), password = password, name = name.trim())
        )

    suspend fun loginWithEmail(email: String, password: String): Result<AuthSession> =
        authenticateEmailEndpoint(
            endpoint = "/api/auth/login",
            requestBody = EmailAuthRequest(email = email.trim(), password = password)
        )

    private suspend fun authenticateEmailEndpoint(
        endpoint: String,
        requestBody: EmailAuthRequest
    ): Result<AuthSession> = withContext(Dispatchers.IO) {
        val baseUrl = BuildConfig.API_BASE_URL.trim().trimEnd('/')
        if (baseUrl.isEmpty()) {
            return@withContext Result.failure(
                IllegalStateException("Backend URL not configured. Set API_BASE_URL in local.properties.")
            )
        }

        runCatching {
            val request = Request.Builder()
                .url("$baseUrl$endpoint")
                .post(json.encodeToString(requestBody).toRequestBody(jsonMediaType))
                .build()

            httpClient.newCall(request).execute().use { response ->
                val raw = response.body.string()
                val parsed = runCatching { json.decodeFromString<BackendAuthResponse>(raw) }.getOrNull()
                if (!response.isSuccessful || parsed == null || parsed.token.isBlank()) {
                    throw IllegalStateException(
                        parsed?.message?.ifBlank { null } ?: "Authentication failed (${response.code})"
                    )
                }
                val newSession = AuthSession(
                    email = parsed.email,
                    displayName = parsed.name.ifBlank { parsed.email.substringBefore("@") },
                    avatarUrl = parsed.avatarUrl,
                    token = parsed.token
                )
                activateSessionAndPull(newSession)
                newSession
            }
        }
    }

    suspend fun authenticateWithGoogle(
        idToken: String,
        fallbackEmail: String,
        fallbackName: String,
        fallbackAvatar: String?
    ): Result<AuthSession> = withContext(Dispatchers.IO) {
        val baseUrl = BuildConfig.API_BASE_URL.trim().trimEnd('/')
        if (baseUrl.isEmpty()) {
            return@withContext Result.failure(
                IllegalStateException("Backend URL not configured. Set API_BASE_URL in local.properties.")
            )
        }

        runCatching {
            val bodyJson = json.encodeToString(GoogleAuthVerifyRequest(idToken))
            val request = Request.Builder()
                .url("$baseUrl/api/auth/google")
                .post(bodyJson.toRequestBody(jsonMediaType))
                .build()

            httpClient.newCall(request).execute().use { response ->
                val raw = response.body.string()
                val parsed = runCatching { json.decodeFromString<BackendAuthResponse>(raw) }.getOrNull()
                if (!response.isSuccessful || parsed == null || parsed.token.isBlank()) {
                    throw IllegalStateException(
                        parsed?.message?.ifBlank { null } ?: "Google authentication failed (${response.code})"
                    )
                }
                val newSession = AuthSession(
                    email = parsed.email.ifBlank { fallbackEmail },
                    displayName = parsed.name.ifBlank { fallbackName },
                    avatarUrl = parsed.avatarUrl ?: fallbackAvatar,
                    token = parsed.token
                )
                activateSessionAndPull(newSession)
                newSession
            }
        }
    }

    private fun activateSessionAndPull(newSession: AuthSession) {
        _session.value = newSession
        // Load this user's own local cache first (never another user's data)
        loadUserWorkspace(newSession.email)
        persistPreferencesSync()
        // Auto-sync from backend for this authenticated user
        pullFromCloudInternal(newSession)
    }

    private fun pullFromCloudInternal(activeSession: AuthSession) {
        val baseUrl = BuildConfig.API_BASE_URL.trim().trimEnd('/')
        if (baseUrl.isEmpty()) return

        runCatching {
            val request = Request.Builder()
                .url("$baseUrl/api/sync")
                .header("Authorization", "Bearer ${activeSession.token}")
                .get()
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val payload = json.decodeFromString<BackendSyncPayload>(response.body.string())
                    if (payload.notes.isNotEmpty() || payload.todos.isNotEmpty()) {
                        _notes.value = payload.notes
                        _todos.value = payload.todos
                        persistWorkspaceSync(activeSession.email)
                    } else if (_notes.value.isNotEmpty() || _todos.value.isNotEmpty()) {
                        pushToCloudInternal(activeSession)
                    }
                    _syncMessage.value = "Synced"
                }
            }
        }
    }

    private fun pushToCloudInternal(activeSession: AuthSession): Result<String> {
        val baseUrl = BuildConfig.API_BASE_URL.trim().trimEnd('/')
        if (baseUrl.isEmpty()) {
            return Result.failure(IllegalStateException("API_BASE_URL is not configured."))
        }

        return runCatching {
            val payload = BackendSyncPayload(todos = _todos.value, notes = _notes.value)
            val request = Request.Builder()
                .url("$baseUrl/api/sync")
                .header("Authorization", "Bearer ${activeSession.token}")
                .post(json.encodeToString(payload).toRequestBody(jsonMediaType))
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    if (response.code == 401) {
                        clearSessionStateOnly()
                    }
                    throw IllegalStateException("Sync failed (${response.code})")
                }
                val msg = "Synced"
                _syncMessage.value = msg
                msg
            }
        }
    }

    suspend fun syncWithCloud(): Result<String> = withContext(Dispatchers.IO) {
        val activeSession = _session.value
            ?: return@withContext Result.failure(IllegalStateException("Please sign in first."))
        _syncMessage.value = "Syncing..."
        pushToCloudInternal(activeSession).onFailure {
            _syncMessage.value = it.message ?: "Sync failed"
        }
    }

    suspend fun signOut(): Unit = withContext(Dispatchers.IO) {
        val activeSession = _session.value
        val baseUrl = BuildConfig.API_BASE_URL.trim().trimEnd('/')
        if (activeSession != null && baseUrl.isNotEmpty()) {
            runCatching {
                val request = Request.Builder()
                    .url("$baseUrl/api/auth/logout")
                    .header("Authorization", "Bearer ${activeSession.token}")
                    .post("{}".toRequestBody(jsonMediaType))
                    .build()
                httpClient.newCall(request).execute().close()
            }
        }
        clearSessionStateOnly()
    }

    suspend fun deleteAccount(): Result<Unit> = withContext(Dispatchers.IO) {
        val activeSession = _session.value
            ?: return@withContext Result.failure(IllegalStateException("Not signed in."))
        val baseUrl = BuildConfig.API_BASE_URL.trim().trimEnd('/')
        if (baseUrl.isNotEmpty()) {
            val res = runCatching {
                val request = Request.Builder()
                    .url("$baseUrl/api/account")
                    .header("Authorization", "Bearer ${activeSession.token}")
                    .delete()
                    .build()
                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful && response.code != 401) {
                        throw IllegalStateException("Failed to delete account (${response.code})")
                    }
                }
            }
            if (res.isFailure) return@withContext res
        }
        userWorkspaceFile(activeSession.email)?.delete()
        clearSessionStateOnly()
        Result.success(Unit)
    }

    private fun clearSessionStateOnly() {
        _session.value = null
        _notes.value = emptyList()
        _todos.value = emptyList()
        _syncMessage.value = null
        persistPreferencesSync()
    }

    private fun onUserWorkspaceChanged() {
        val active = _session.value ?: return
        val snapshotNotes = _notes.value
        val snapshotTodos = _todos.value
        scope.launch {
            persistWorkspaceFile(active.email, snapshotNotes, snapshotTodos)
            _syncMessage.value = "Syncing..."
            pushToCloudInternal(active).onFailure {
                _syncMessage.value = "Saved locally"
            }
        }
    }

    private fun loadUserWorkspace(email: String) {
        val file = userWorkspaceFile(email)
        if (file != null && file.exists()) {
            runCatching {
                val decoded = json.decodeFromString<UserWorkspaceData>(file.readText())
                _notes.value = decoded.notes
                _todos.value = decoded.todos
                return
            }
        }
        _notes.value = emptyList()
        _todos.value = emptyList()
    }

    private fun userWorkspaceFile(email: String): File? {
        val dir = appFilesDir ?: return null
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(email.trim().lowercase().toByteArray())
            .joinToString("") { "%02x".format(it) }
            .take(24)
        return File(dir, "workspace_$digest.json")
    }

    private fun persistWorkspaceSync(email: String) {
        persistWorkspaceFile(email, _notes.value, _todos.value)
    }

    private fun persistWorkspaceFile(email: String, notes: List<NoteItem>, todos: List<TodoItem>) {
        val target = userWorkspaceFile(email) ?: return
        writeAtomic(target, json.encodeToString(UserWorkspaceData(notes = notes, todos = todos)))
    }

    private fun persistPreferencesAsync() {
        val snapshot = AppPreferences(isDarkTheme = _isDarkTheme.value, session = _session.value)
        val dir = appFilesDir ?: return
        scope.launch {
            writeAtomic(File(dir, "app_preferences.json"), json.encodeToString(snapshot))
        }
    }

    private fun persistPreferencesSync() {
        val dir = appFilesDir ?: return
        val snapshot = AppPreferences(isDarkTheme = _isDarkTheme.value, session = _session.value)
        writeAtomic(File(dir, "app_preferences.json"), json.encodeToString(snapshot))
    }

    private fun writeAtomic(target: File, content: String) {
        runCatching {
            val tempFile = File(target.parentFile, "${target.name}.tmp")
            tempFile.writeText(content)
            if (!tempFile.renameTo(target)) {
                target.writeText(tempFile.readText())
                tempFile.delete()
            }
        }
    }
}
