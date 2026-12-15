package com.example.myapplication.ui.todos

import androidx.lifecycle.ViewModel
import com.example.myapplication.data.Repository
import com.example.myapplication.data.TodoItem
import com.example.myapplication.data.TodoPriority
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class TodoDetailUiState(
    val todoId: String? = null,
    val title: String = "",
    val description: String = "",
    val priority: TodoPriority = TodoPriority.MEDIUM,
    val dueDate: String = "Today",
    val tagsInput: String = "",
    val isCompleted: Boolean = false
)

class TodoDetailViewModel(todoId: String?) : ViewModel() {
    private val _uiState = MutableStateFlow(TodoDetailUiState())
    val uiState: StateFlow<TodoDetailUiState> = _uiState.asStateFlow()

    init {
        if (todoId != null) {
            val todo = Repository.getTodo(todoId)
            if (todo != null) {
                _uiState.update {
                    it.copy(
                        todoId = todo.id,
                        title = todo.title,
                        description = todo.description,
                        priority = todo.priority,
                        dueDate = todo.dueDate,
                        tagsInput = todo.tags.joinToString(", "),
                        isCompleted = todo.isCompleted
                    )
                }
            }
        }
    }

    fun onTitleChange(title: String) {
        _uiState.update { it.copy(title = title) }
    }

    fun onDescriptionChange(description: String) {
        _uiState.update { it.copy(description = description) }
    }

    fun onPriorityChange(priority: TodoPriority) {
        _uiState.update { it.copy(priority = priority) }
    }

    fun onDueDateChange(dueDate: String) {
        _uiState.update { it.copy(dueDate = dueDate) }
    }

    fun onTagsInputChange(tags: String) {
        _uiState.update { it.copy(tagsInput = tags) }
    }

    fun onIsCompletedChange(completed: Boolean) {
        _uiState.update { it.copy(isCompleted = completed) }
    }

    fun saveTodo(onComplete: () -> Unit) {
        val state = _uiState.value
        if (state.title.isBlank()) return

        val tagsList = state.tagsInput.split(",").map { it.trim() }.filter { it.isNotBlank() }

        if (state.todoId == null) {
            Repository.addTodo(
                TodoItem(
                    title = state.title.trim(),
                    description = state.description.trim(),
                    priority = state.priority,
                    dueDate = state.dueDate.ifBlank { "Today" },
                    tags = tagsList,
                    isCompleted = state.isCompleted
                )
            )
        } else {
            val existing = Repository.getTodo(state.todoId)
            if (existing != null) {
                Repository.updateTodo(
                    existing.copy(
                        title = state.title.trim(),
                        description = state.description.trim(),
                        priority = state.priority,
                        dueDate = state.dueDate.ifBlank { "Today" },
                        tags = tagsList,
                        isCompleted = state.isCompleted
                    )
                )
            }
        }
        onComplete()
    }
}
