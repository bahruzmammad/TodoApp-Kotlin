package com.example.myapplication.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.example.myapplication.ui.dashboard.DashboardScreen
import com.example.myapplication.ui.dashboard.DashboardViewModel
import com.example.myapplication.ui.notes.NoteDetailScreen
import com.example.myapplication.ui.todos.TodoDetailScreen

@Composable
fun AppNavigation() {
    val backStack = rememberNavBackStack(DashboardRoute)
    val dashboardViewModel = remember { DashboardViewModel() }

    val entryProvider = entryProvider {
        entry<DashboardRoute> {
            DashboardScreen(
                viewModel = dashboardViewModel,
                onNavigateToNoteDetail = { noteId -> backStack.add(NoteDetailRoute(noteId)) },
                onNavigateToTodoDetail = { todoId -> backStack.add(TodoDetailRoute(todoId)) }
            )
        }
        entry<NoteDetailRoute> { key ->
            NoteDetailScreen(
                noteId = key.noteId,
                onNavigateBack = {
                    if (backStack.size > 1) backStack.removeAt(backStack.size - 1)
                }
            )
        }
        entry<TodoDetailRoute> { key ->
            TodoDetailScreen(
                todoId = key.todoId,
                onNavigateBack = {
                    if (backStack.size > 1) backStack.removeAt(backStack.size - 1)
                }
            )
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        NavDisplay(
            backStack = backStack,
            onBack = {
                if (backStack.size > 1) {
                    backStack.removeAt(backStack.size - 1)
                }
            },
            entryProvider = entryProvider
        )
    }
}
