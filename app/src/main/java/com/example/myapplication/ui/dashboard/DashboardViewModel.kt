package com.example.myapplication.ui.dashboard

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.auth.GoogleAuthManager
import com.example.myapplication.data.AuthSession
import com.example.myapplication.data.NoteItem
import com.example.myapplication.data.Repository
import com.example.myapplication.data.TodoItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class BottomNavSection { HOME, PROFILE }
enum class HomeFilter { ALL, NOTES, TODOS }

data class DashboardUiState(
    val bottomSection: BottomNavSection = BottomNavSection.HOME,
    val homeFilter: HomeFilter = HomeFilter.ALL,
    val searchQuery: String = "",
    val selectedTag: String? = null,
    val notes: List<NoteItem> = emptyList(),
    val todos: List<TodoItem> = emptyList(),
    val allTags: List<String> = emptyList(),
    val totalNotesCount: Int = 0,
    val completedTodosCount: Int = 0,
    val openTodosCount: Int = 0,
    val isDarkTheme: Boolean? = null,
    val session: AuthSession? = null,
    val isAuthLoading: Boolean = false,
    val isSyncing: Boolean = false,
    val statusMessage: String? = null
)

class DashboardViewModel : ViewModel() {
    private val _bottomSection = MutableStateFlow(BottomNavSection.HOME)
    private val _homeFilter = MutableStateFlow(HomeFilter.ALL)
    private val _searchQuery = MutableStateFlow("")
    private val _selectedTag = MutableStateFlow<String?>(null)
    private val _isAuthLoading = MutableStateFlow(false)
    private val _isSyncing = MutableStateFlow(false)
    private val _statusMessage = MutableStateFlow<String?>(null)

    private val filterFlow = combine(
        _bottomSection,
        _homeFilter,
        _searchQuery,
        _selectedTag
    ) { section, filter, query, tag ->
        FilterParams(section, filter, query, tag)
    }

    private val authFlow = combine(
        Repository.session,
        _isAuthLoading,
        _isSyncing,
        _statusMessage
    ) { session, authLoading, syncing, message ->
        AuthStateParams(session, authLoading, syncing, message)
    }

    val uiState: StateFlow<DashboardUiState> = combine(
        filterFlow,
        Repository.notes,
        Repository.todos,
        Repository.isDarkTheme,
        authFlow
    ) { filters, notes, todos, isDark, auth ->
        val query = filters.query
        val tag = filters.tag

        val filteredNotes = notes.filter { note ->
            (query.isBlank() || note.title.contains(query, ignoreCase = true) || note.content.contains(query, ignoreCase = true)) &&
                (tag == null || note.tags.contains(tag))
        }
        val filteredTodos = todos.filter { todo ->
            (query.isBlank() || todo.title.contains(query, ignoreCase = true) || todo.description.contains(query, ignoreCase = true)) &&
                (tag == null || todo.tags.contains(tag))
        }
        val availableTags = when (filters.filter) {
            HomeFilter.ALL -> (notes.flatMap { it.tags } + todos.flatMap { it.tags }).distinct()
            HomeFilter.NOTES -> notes.flatMap { it.tags }.distinct()
            HomeFilter.TODOS -> todos.flatMap { it.tags }.distinct()
        }

        DashboardUiState(
            bottomSection = filters.section,
            homeFilter = filters.filter,
            searchQuery = query,
            selectedTag = tag,
            notes = filteredNotes,
            todos = filteredTodos,
            allTags = availableTags,
            totalNotesCount = notes.size,
            completedTodosCount = todos.count { it.isCompleted },
            openTodosCount = todos.count { !it.isCompleted },
            isDarkTheme = isDark,
            session = auth.session,
            isAuthLoading = auth.isAuthLoading,
            isSyncing = auth.isSyncing,
            statusMessage = auth.message
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DashboardUiState(
            notes = Repository.notes.value,
            todos = Repository.todos.value,
            allTags = (Repository.notes.value.flatMap { it.tags } + Repository.todos.value.flatMap { it.tags }).distinct(),
            totalNotesCount = Repository.notes.value.size,
            completedTodosCount = Repository.todos.value.count { it.isCompleted },
            openTodosCount = Repository.todos.value.count { !it.isCompleted },
            isDarkTheme = Repository.isDarkTheme.value,
            session = Repository.session.value
        )
    )

    fun setBottomSection(section: BottomNavSection) {
        _bottomSection.value = section
    }

    fun setHomeFilter(filter: HomeFilter) {
        _homeFilter.value = filter
        _selectedTag.value = null
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSelectedTag(tag: String?) {
        _selectedTag.value = tag
    }

    fun toggleDarkTheme(currentlyDark: Boolean) {
        Repository.setDarkTheme(!currentlyDark)
    }

    fun toggleTodoCompletion(todoId: String) {
        val todo = Repository.getTodo(todoId)
        if (todo != null) {
            Repository.updateTodo(todo.copy(isCompleted = !todo.isCompleted))
        }
    }

    fun deleteTodo(todoId: String) {
        Repository.deleteTodo(todoId)
    }

    fun deleteNote(noteId: String) {
        Repository.deleteNote(noteId)
    }

    fun signInWithGoogle(context: Context) {
        if (_isAuthLoading.value) return
        viewModelScope.launch {
            _isAuthLoading.value = true
            _statusMessage.value = null

            val googleResult = GoogleAuthManager.signIn(context)
            googleResult.fold(
                onSuccess = { payload ->
                    val backendResult = Repository.authenticateWithGoogle(
                        idToken = payload.idToken,
                        fallbackEmail = payload.email,
                        fallbackName = payload.displayName,
                        fallbackAvatar = payload.avatarUrl
                    )
                    backendResult.fold(
                        onSuccess = { session ->
                            _statusMessage.value = "Connected as ${session.email}"
                        },
                        onFailure = { error ->
                            _statusMessage.value = error.message
                        }
                    )
                },
                onFailure = { error ->
                    _statusMessage.value = error.message
                }
            )
            _isAuthLoading.value = false
        }
    }

    fun syncNow() {
        if (_isSyncing.value) return
        viewModelScope.launch {
            _isSyncing.value = true
            val result = Repository.syncWithCloud()
            _statusMessage.value = result.fold(
                onSuccess = { it },
                onFailure = { it.message ?: "Sync failed" }
            )
            _isSyncing.value = false
        }
    }

    fun signOut(context: Context) {
        viewModelScope.launch {
            GoogleAuthManager.clearCredentials(context)
            Repository.signOut()
            _statusMessage.value = "Signed out. Local workspace remains on device."
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    private data class FilterParams(
        val section: BottomNavSection,
        val filter: HomeFilter,
        val query: String,
        val tag: String?
    )

    private data class AuthStateParams(
        val session: AuthSession?,
        val isAuthLoading: Boolean,
        val isSyncing: Boolean,
        val message: String?
    )
}
