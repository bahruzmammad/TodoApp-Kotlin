package com.example.myapplication.ui.todos

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.TodoPriority
import com.example.myapplication.ui.theme.MyApplicationTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodoDetailScreen(
    todoId: String?,
    onNavigateBack: () -> Unit
) {
    val viewModel = remember(todoId) { TodoDetailViewModel(todoId) }
    val uiState by viewModel.uiState.collectAsState()

    TodoDetailContent(
        uiState = uiState,
        isNew = todoId == null,
        onNavigateBack = onNavigateBack,
        onSave = { viewModel.saveTodo(onNavigateBack) },
        onTitleChange = viewModel::onTitleChange,
        onDescriptionChange = viewModel::onDescriptionChange,
        onDueDateChange = viewModel::onDueDateChange,
        onPriorityChange = viewModel::onPriorityChange,
        onTagsChange = viewModel::onTagsInputChange,
        onCompletedChange = viewModel::onIsCompletedChange
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TodoDetailContent(
    uiState: TodoDetailUiState,
    isNew: Boolean,
    onNavigateBack: () -> Unit,
    onSave: () -> Unit,
    onTitleChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onDueDateChange: (String) -> Unit,
    onPriorityChange: (TodoPriority) -> Unit,
    onTagsChange: (String) -> Unit,
    onCompletedChange: (Boolean) -> Unit
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Text(
                        text = if (isNew) "New Task" else "Edit Task",
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(
                        onClick = onSave,
                        enabled = uiState.title.isNotBlank()
                    ) {
                        Text("Save", fontWeight = FontWeight.SemiBold)
                    }
                }
            )
        }
    ) { innerPadding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedTextField(
                    value = uiState.title,
                    onValueChange = onTitleChange,
                    label = { Text("Task title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )

                OutlinedTextField(
                    value = uiState.description,
                    onValueChange = onDescriptionChange,
                    label = { Text("Notes (optional)") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )

                Text(
                    text = "Due",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Today", "Tomorrow", "This Week").forEach { option ->
                        FilterChip(
                            selected = uiState.dueDate == option,
                            onClick = { onDueDateChange(option) },
                            label = { Text(option) },
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }

                Text(
                    text = "Priority",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TodoPriority.entries.forEach { priority ->
                        FilterChip(
                            selected = uiState.priority == priority,
                            onClick = { onPriorityChange(priority) },
                            label = {
                                Text(
                                    priority.name.lowercase().replaceFirstChar { it.uppercase() },
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                OutlinedTextField(
                    value = uiState.tagsInput,
                    onValueChange = onTagsChange,
                    label = { Text("Tags (comma separated)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )

                if (!isNew) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Completed", style = MaterialTheme.typography.bodyLarge)
                        Checkbox(
                            checked = uiState.isCompleted,
                            onCheckedChange = onCompletedChange
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "Task Editor Light", showSystemUi = true)
@Composable
fun TodoDetailScreenPreview() {
    MyApplicationTheme(darkTheme = false) {
        TodoDetailContent(
            uiState = TodoDetailUiState(
                title = "Outline project milestones",
                description = "Break weekly goals into simple steps.",
                priority = TodoPriority.HIGH,
                dueDate = "Today",
                tagsInput = "Work"
            ),
            isNew = false,
            onNavigateBack = {},
            onSave = {},
            onTitleChange = {},
            onDescriptionChange = {},
            onDueDateChange = {},
            onPriorityChange = {},
            onTagsChange = {},
            onCompletedChange = {}
        )
    }
}
