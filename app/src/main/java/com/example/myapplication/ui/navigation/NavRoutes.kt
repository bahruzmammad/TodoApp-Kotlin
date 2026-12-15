package com.example.myapplication.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
data object DashboardRoute : NavKey

@Serializable
data class NoteDetailRoute(val noteId: String? = null) : NavKey

@Serializable
data class TodoDetailRoute(val todoId: String? = null) : NavKey
