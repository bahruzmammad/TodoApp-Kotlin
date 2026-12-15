package com.example.myapplication.data

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class TodoItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val description: String = "",
    val isCompleted: Boolean = false,
    val priority: TodoPriority = TodoPriority.MEDIUM,
    val dueDate: String = "Today",
    val dueTime: String = "",
    val reminderEnabled: Boolean = false,
    val tags: List<String> = emptyList(),
    val createdAt: Long = System.currentTimeMillis()
)

enum class TodoPriority {
    LOW, MEDIUM, HIGH, URGENT
}

@Serializable
data class NoteItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val content: String,
    val tags: List<String> = emptyList(),
    val updatedAt: Long = System.currentTimeMillis(),
    val colorIndex: Int = 0
)

@Serializable
data class AuthSession(
    val email: String,
    val displayName: String,
    val avatarUrl: String? = null,
    val token: String
)

@Serializable
data class AppPreferences(
    val isDarkTheme: Boolean? = null,
    val session: AuthSession? = null
)

@Serializable
data class UserWorkspaceData(
    val notes: List<NoteItem> = emptyList(),
    val todos: List<TodoItem> = emptyList()
)
