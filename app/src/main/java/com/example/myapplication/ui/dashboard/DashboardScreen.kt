package com.example.myapplication.ui.dashboard

import android.text.format.DateUtils
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.myapplication.BuildConfig
import com.example.myapplication.data.NoteItem
import com.example.myapplication.data.TodoItem
import com.example.myapplication.data.TodoPriority
import com.example.myapplication.ui.theme.AccentAmber
import com.example.myapplication.ui.theme.AccentCoral
import com.example.myapplication.ui.theme.AccentMint
import com.example.myapplication.ui.theme.MyApplicationTheme
import com.example.myapplication.ui.theme.NoteCoverPalettes

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onNavigateToNoteDetail: (String?) -> Unit,
    onNavigateToTodoDetail: (String?) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val systemDark = isSystemInDarkTheme()
    val isDark = uiState.isDarkTheme ?: systemDark
    val context = LocalContext.current

    DashboardContent(
        uiState = uiState,
        isDark = isDark,
        onSelectBottomSection = viewModel::setBottomSection,
        onToggleTheme = { viewModel.toggleDarkTheme(isDark) },
        onSelectFilter = viewModel::setHomeFilter,
        onSearchQueryChange = viewModel::setSearchQuery,
        onSelectTag = viewModel::setSelectedTag,
        onNoteClick = onNavigateToNoteDetail,
        onDeleteNote = viewModel::deleteNote,
        onTodoClick = onNavigateToTodoDetail,
        onToggleTodo = viewModel::toggleTodoCompletion,
        onDeleteTodo = viewModel::deleteTodo,
        onNewNote = { onNavigateToNoteDetail(null) },
        onNewTodo = { onNavigateToTodoDetail(null) },
        onGoogleSignIn = { viewModel.signInWithGoogle(context) },
        onSyncNow = viewModel::syncNow,
        onSignOut = { viewModel.signOut(context) },
        onClearStatus = viewModel::clearStatusMessage
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DashboardContent(
    uiState: DashboardUiState,
    isDark: Boolean,
    onSelectBottomSection: (BottomNavSection) -> Unit,
    onToggleTheme: () -> Unit,
    onSelectFilter: (HomeFilter) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectTag: (String?) -> Unit,
    onNoteClick: (String) -> Unit,
    onDeleteNote: (String) -> Unit,
    onTodoClick: (String) -> Unit,
    onToggleTodo: (String) -> Unit,
    onDeleteTodo: (String) -> Unit,
    onNewNote: () -> Unit,
    onNewTodo: () -> Unit,
    onGoogleSignIn: () -> Unit,
    onSyncNow: () -> Unit,
    onSignOut: () -> Unit,
    onClearStatus: () -> Unit
) {
    var showCreateSheet by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Column {
                        Text(
                            text = if (uiState.bottomSection == BottomNavSection.HOME) "InkNote" else "Profile",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        val subtitle = if (uiState.bottomSection == BottomNavSection.HOME) {
                            "${uiState.totalNotesCount} notes · ${uiState.openTodosCount} open tasks"
                        } else {
                            if (uiState.session != null) "Cloud Sync Connected" else "Local Workspace"
                        }
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    if (uiState.session != null) {
                        IconButton(onClick = onSyncNow, enabled = !uiState.isSyncing) {
                            Icon(
                                imageVector = Icons.Rounded.CloudSync,
                                contentDescription = "Sync workspace",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    IconButton(onClick = onToggleTheme) {
                        Icon(
                            imageVector = if (isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = "Toggle theme",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
        },
        bottomBar = {
            CenteredActionBottomBar(
                selectedSection = uiState.bottomSection,
                onSelectSection = onSelectBottomSection,
                onCenterAddClick = { showCreateSheet = true }
            )
        }
    ) { innerPadding ->
        AnimatedContent(
            targetState = uiState.bottomSection,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "bottom_section_transition",
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) { section ->
            when (section) {
                BottomNavSection.HOME -> {
                    HomeWorkspaceView(
                        uiState = uiState,
                        isDark = isDark,
                        onSelectFilter = onSelectFilter,
                        onSearchQueryChange = onSearchQueryChange,
                        onSelectTag = onSelectTag,
                        onNoteClick = onNoteClick,
                        onDeleteNote = onDeleteNote,
                        onTodoClick = onTodoClick,
                        onToggleTodo = onToggleTodo,
                        onDeleteTodo = onDeleteTodo
                    )
                }

                BottomNavSection.PROFILE -> {
                    ProfileWorkspaceView(
                        uiState = uiState,
                        isDark = isDark,
                        onToggleTheme = onToggleTheme,
                        onGoogleSignIn = onGoogleSignIn,
                        onSyncNow = onSyncNow,
                        onSignOut = onSignOut,
                        onClearStatus = onClearStatus
                    )
                }
            }
        }
    }

    if (showCreateSheet) {
        ModalBottomSheet(
            onDismissRequest = { showCreateSheet = false },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Create New",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                CreateOptionTile(
                    icon = Icons.Rounded.EditNote,
                    title = "Markdown Note",
                    subtitle = "Distraction-free paper editor with color covers",
                    accentColor = MaterialTheme.colorScheme.primary,
                    onClick = {
                        showCreateSheet = false
                        onNewNote()
                    }
                )
                CreateOptionTile(
                    icon = Icons.Rounded.AddTask,
                    title = "Task / Todo",
                    subtitle = "Quick checklist item with priority and due date",
                    accentColor = AccentMint,
                    onClick = {
                        showCreateSheet = false
                        onNewTodo()
                    }
                )
            }
        }
    }
}

@Composable
private fun CenteredActionBottomBar(
    selectedSection: BottomNavSection,
    onSelectSection: (BottomNavSection) -> Unit,
    onCenterAddClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val fabScale by animateFloatAsState(
        targetValue = if (isPressed) 0.9f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "center_add_scale"
    )

    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        shadowElevation = 8.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(72.dp)
                .padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomBarNavTab(
                label = "Home",
                icon = Icons.Rounded.Home,
                selected = selectedSection == BottomNavSection.HOME,
                onClick = { onSelectSection(BottomNavSection.HOME) },
                modifier = Modifier.weight(1f)
            )

            // Centered (+) Action Button
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    onClick = onCenterAddClick,
                    interactionSource = interactionSource,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .size(54.dp)
                        .scale(fabScale)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Create note or task",
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }

            BottomBarNavTab(
                label = "Profile",
                icon = Icons.Rounded.Person,
                selected = selectedSection == BottomNavSection.PROFILE,
                onClick = { onSelectSection(BottomNavSection.PROFILE) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun BottomBarNavTab(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "nav_tab_tint"
    )

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint)
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = tint
        )
    }
}

@Composable
private fun HomeWorkspaceView(
    uiState: DashboardUiState,
    isDark: Boolean,
    onSelectFilter: (HomeFilter) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectTag: (String?) -> Unit,
    onNoteClick: (String) -> Unit,
    onDeleteNote: (String) -> Unit,
    onTodoClick: (String) -> Unit,
    onToggleTodo: (String) -> Unit,
    onDeleteTodo: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HomeFilterTabs(
            selected = uiState.homeFilter,
            onSelect = onSelectFilter
        )

        OutlinedTextField(
            value = uiState.searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = {
                Text(
                    text = when (uiState.homeFilter) {
                        HomeFilter.ALL -> "Search notes & tasks..."
                        HomeFilter.NOTES -> "Search notes..."
                        HomeFilter.TODOS -> "Search tasks..."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            leadingIcon = {
                Icon(
                    Icons.Rounded.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            trailingIcon = {
                if (uiState.searchQuery.isNotBlank()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 488.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
            )
        )

        if (uiState.allTags.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = uiState.selectedTag == null,
                        onClick = { onSelectTag(null) },
                        label = { Text("All") },
                        shape = RoundedCornerShape(12.dp)
                    )
                }
                items(uiState.allTags) { tag ->
                    FilterChip(
                        selected = uiState.selectedTag == tag,
                        onClick = { onSelectTag(if (uiState.selectedTag == tag) null else tag) },
                        label = { Text(tag) },
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }
        }

        AnimatedContent(
            targetState = uiState.homeFilter,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "home_filter_content",
            modifier = Modifier.weight(1f)
        ) { filter ->
            when (filter) {
                HomeFilter.ALL -> {
                    if (uiState.notes.isEmpty() && uiState.todos.isEmpty()) {
                        EmptyWorkspaceState(
                            icon = Icons.Rounded.AutoStories,
                            title = "Workspace is empty",
                            subtitle = "Tap + below to add a note or task"
                        )
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(bottom = 24.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            if (uiState.notes.isNotEmpty()) {
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    SectionHeader("Markdown Notes", "${uiState.notes.size}")
                                }
                                items(uiState.notes, key = { "note_${it.id}" }) { note ->
                                    NotebookCard(
                                        note = note,
                                        isDark = isDark,
                                        onClick = { onNoteClick(note.id) },
                                        onDelete = { onDeleteNote(note.id) },
                                        modifier = Modifier.animateItem()
                                    )
                                }
                            }
                            if (uiState.todos.isNotEmpty()) {
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    SectionHeader("Tasks", "${uiState.todos.count { !it.isCompleted }} open")
                                }
                                items(
                                    items = uiState.todos,
                                    key = { "todo_${it.id}" },
                                    span = { GridItemSpan(maxLineSpan) }
                                ) { todo ->
                                    SimpleTodoCard(
                                        todo = todo,
                                        onToggle = { onToggleTodo(todo.id) },
                                        onClick = { onTodoClick(todo.id) },
                                        onDelete = { onDeleteTodo(todo.id) },
                                        modifier = Modifier.animateItem()
                                    )
                                }
                            }
                        }
                    }
                }

                HomeFilter.NOTES -> {
                    if (uiState.notes.isEmpty()) {
                        EmptyWorkspaceState(
                            icon = Icons.Rounded.Description,
                            title = "No notes yet",
                            subtitle = "Tap + below to create a Markdown note"
                        )
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(bottom = 24.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(uiState.notes, key = { it.id }) { note ->
                                NotebookCard(
                                    note = note,
                                    isDark = isDark,
                                    onClick = { onNoteClick(note.id) },
                                    onDelete = { onDeleteNote(note.id) },
                                    modifier = Modifier.animateItem()
                                )
                            }
                        }
                    }
                }

                HomeFilter.TODOS -> {
                    if (uiState.todos.isEmpty()) {
                        EmptyWorkspaceState(
                            icon = Icons.Rounded.Checklist,
                            title = "All caught up",
                            subtitle = "Tap + below to add a task"
                        )
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 24.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(uiState.todos, key = { it.id }) { todo ->
                                SimpleTodoCard(
                                    todo = todo,
                                    onToggle = { onToggleTodo(todo.id) },
                                    onClick = { onTodoClick(todo.id) },
                                    onDelete = { onDeleteTodo(todo.id) },
                                    modifier = Modifier.animateItem()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, badge: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = badge,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun HomeFilterTabs(
    selected: HomeFilter,
    onSelect: (HomeFilter) -> Unit
) {
    val items = listOf(
        HomeFilter.ALL to "All",
        HomeFilter.NOTES to "Notes",
        HomeFilter.TODOS to "Todos"
    )
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items.forEach { (filter, label) ->
                val isSelected = selected == filter
                Surface(
                    shape = RoundedCornerShape(11.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.surface else Color.Transparent,
                    shadowElevation = if (isSelected) 1.dp else 0.dp,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(11.dp))
                        .clickable { onSelect(filter) }
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileWorkspaceView(
    uiState: DashboardUiState,
    isDark: Boolean,
    onToggleTheme: () -> Unit,
    onGoogleSignIn: () -> Unit,
    onSyncNow: () -> Unit,
    onSignOut: () -> Unit,
    onClearStatus: () -> Unit
) {
    val uriHandler = LocalUriHandler.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Account / Local Workspace Card (zero fake account!)
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                val session = uiState.session
                if (session == null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Local-First Workspace",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Your notes and tasks stay private on this device. Optionally connect Google to sync.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Button(
                        onClick = onGoogleSignIn,
                        enabled = !uiState.isAuthLoading,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        if (uiState.isAuthLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(Icons.Rounded.AccountCircle, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Continue with Google", fontWeight = FontWeight.SemiBold)
                        }
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (!session.avatarUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = session.avatarUrl,
                                contentDescription = "Google profile picture",
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = session.displayName.take(1).uppercase(),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = session.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = session.email,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onSyncNow,
                            enabled = !uiState.isSyncing,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (uiState.isSyncing) "Syncing..." else "Sync Now")
                        }
                        OutlinedButton(
                            onClick = onSignOut,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Sign Out")
                        }
                    }
                }

                if (!uiState.statusMessage.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = uiState.statusMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = onClearStatus, modifier = Modifier.size(24.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = "Dismiss", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }

        // Workspace Stats
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ProfileStatCard(
                label = "Notes",
                value = "${uiState.totalNotesCount}",
                icon = Icons.Rounded.Description,
                modifier = Modifier.weight(1f)
            )
            ProfileStatCard(
                label = "Done Tasks",
                value = "${uiState.completedTodosCount}",
                icon = Icons.Rounded.CheckCircle,
                modifier = Modifier.weight(1f)
            )
        }

        // Preferences & Legal Card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Dark Appearance", style = MaterialTheme.typography.bodyLarge)
                    }
                    Switch(checked = isDark, onCheckedChange = { onToggleTheme() })
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 8.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            runCatching { uriHandler.openUri(BuildConfig.PRIVACY_POLICY_URL) }
                        }
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.PrivacyTip, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text("Privacy Policy", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = "Local-first storage & Google Sign-In details",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileStatCard(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun CreateOptionTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    accentColor: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accentColor)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun NotebookCard(
    note: NoteItem,
    isDark: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = NoteCoverPalettes[note.colorIndex.mod(NoteCoverPalettes.size)]
    val coverColor = if (isDark) palette.darkBackground else palette.lightBackground
    val accentColor = if (isDark) palette.darkAccent else palette.lightAccent
    val cleanTitle = note.title.substringBefore("\n").removePrefix("# ").ifBlank { "Untitled" }
    val previewBody = note.content
        .lineSequence()
        .dropWhile { it.startsWith("# ") && it.removePrefix("# ").trim() == cleanTitle.trim() }
        .joinToString(" ")
        .replace(Regex("[#*_`\\[\\]]"), "")
        .trim()

    Card(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 168.dp),
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(coverColor)
                    .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete $cleanTitle",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = cleanTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (previewBody.isNotBlank()) {
                    Text(
                        text = previewBody,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val primaryTag = note.tags.firstOrNull()
                    if (primaryTag != null) {
                        Surface(
                            color = coverColor,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = primaryTag,
                                style = MaterialTheme.typography.labelSmall,
                                color = accentColor,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }
                    Text(
                        text = DateUtils.getRelativeTimeSpanString(
                            note.updatedAt,
                            System.currentTimeMillis(),
                            DateUtils.MINUTE_IN_MILLIS,
                            DateUtils.FORMAT_ABBREV_RELATIVE
                        ).toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SimpleTodoCard(
    todo: TodoItem,
    onToggle: () -> Unit,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val priorityColor = when (todo.priority) {
        TodoPriority.URGENT -> AccentCoral
        TodoPriority.HIGH -> AccentAmber
        TodoPriority.MEDIUM -> MaterialTheme.colorScheme.primary
        TodoPriority.LOW -> AccentMint
    }
    val cardColor by animateColorAsState(
        targetValue = if (todo.isCompleted) {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        label = "todo_card_bg"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = cardColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = todo.isCompleted,
                onCheckedChange = { onToggle() }
            )
            Spacer(modifier = Modifier.width(6.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = todo.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = if (todo.isCompleted) TextDecoration.LineThrough else null,
                    color = if (todo.isCompleted) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
                if (todo.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = todo.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(priorityColor)
                    )
                    Text(
                        text = todo.dueDate,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete ${todo.title}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun EmptyWorkspaceState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(56.dp),
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Preview(name = "Home Light", showSystemUi = true)
@Composable
fun DashboardHomeLightPreview() {
    MyApplicationTheme(darkTheme = false) {
        DashboardContent(
            uiState = DashboardUiState(
                bottomSection = BottomNavSection.HOME,
                homeFilter = HomeFilter.ALL,
                notes = listOf(
                    NoteItem(id = "1", title = "Welcome to InkNote", content = "Write clean notes with **Markdown**.", tags = listOf("Guide"), colorIndex = 0),
                    NoteItem(id = "2", title = "Sprint Planning", content = "Finalize sprint goals and review tokens.", tags = listOf("Work"), colorIndex = 1)
                ),
                todos = listOf(
                    TodoItem(id = "t1", title = "Outline project milestones", priority = TodoPriority.HIGH, dueDate = "Today"),
                    TodoItem(id = "t2", title = "Review draft markdown notes", isCompleted = true, priority = TodoPriority.MEDIUM, dueDate = "Today")
                ),
                allTags = listOf("Guide", "Work"),
                totalNotesCount = 2,
                openTodosCount = 1
            ),
            isDark = false,
            onSelectBottomSection = {},
            onToggleTheme = {},
            onSelectFilter = {},
            onSearchQueryChange = {},
            onSelectTag = {},
            onNoteClick = {},
            onDeleteNote = {},
            onTodoClick = {},
            onToggleTodo = {},
            onDeleteTodo = {},
            onNewNote = {},
            onNewTodo = {},
            onGoogleSignIn = {},
            onSyncNow = {},
            onSignOut = {},
            onClearStatus = {}
        )
    }
}

@Preview(name = "Home Dark", showSystemUi = true)
@Composable
fun DashboardHomeDarkPreview() {
    MyApplicationTheme(darkTheme = true) {
        DashboardContent(
            uiState = DashboardUiState(
                bottomSection = BottomNavSection.HOME,
                homeFilter = HomeFilter.ALL,
                notes = listOf(
                    NoteItem(id = "1", title = "Welcome to InkNote", content = "Write clean notes with **Markdown**.", tags = listOf("Guide"), colorIndex = 0),
                    NoteItem(id = "2", title = "Sprint Planning", content = "Finalize sprint goals and review tokens.", tags = listOf("Work"), colorIndex = 3)
                ),
                todos = listOf(
                    TodoItem(id = "t1", title = "Outline project milestones", priority = TodoPriority.HIGH, dueDate = "Today")
                ),
                allTags = listOf("Guide", "Work"),
                totalNotesCount = 2,
                openTodosCount = 1
            ),
            isDark = true,
            onSelectBottomSection = {},
            onToggleTheme = {},
            onSelectFilter = {},
            onSearchQueryChange = {},
            onSelectTag = {},
            onNoteClick = {},
            onDeleteNote = {},
            onTodoClick = {},
            onToggleTodo = {},
            onDeleteTodo = {},
            onNewNote = {},
            onNewTodo = {},
            onGoogleSignIn = {},
            onSyncNow = {},
            onSignOut = {},
            onClearStatus = {}
        )
    }
}

@Preview(name = "Profile Screen Light", showSystemUi = true)
@Composable
fun DashboardProfilePreview() {
    MyApplicationTheme(darkTheme = false) {
        DashboardContent(
            uiState = DashboardUiState(
                bottomSection = BottomNavSection.PROFILE,
                totalNotesCount = 3,
                completedTodosCount = 1
            ),
            isDark = false,
            onSelectBottomSection = {},
            onToggleTheme = {},
            onSelectFilter = {},
            onSearchQueryChange = {},
            onSelectTag = {},
            onNoteClick = {},
            onDeleteNote = {},
            onTodoClick = {},
            onToggleTodo = {},
            onDeleteTodo = {},
            onNewNote = {},
            onNewTodo = {},
            onGoogleSignIn = {},
            onSyncNow = {},
            onSignOut = {},
            onClearStatus = {}
        )
    }
}
