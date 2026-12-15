package com.example.myapplication.ui.notes

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.Repository
import com.example.myapplication.ui.theme.MyApplicationTheme
import com.example.myapplication.ui.theme.NoteCoverPalettes

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteDetailScreen(
    noteId: String?,
    onNavigateBack: () -> Unit
) {
    val viewModel = remember(noteId) { NoteDetailViewModel(noteId) }
    val uiState by viewModel.uiState.collectAsState()
    val isDarkPref by Repository.isDarkTheme.collectAsState()
    val isDark = isDarkPref ?: isSystemInDarkTheme()

    NoteDetailContent(
        uiState = uiState,
        isDark = isDark,
        onNavigateBack = onNavigateBack,
        onTogglePreview = viewModel::togglePreviewMode,
        onSave = { viewModel.saveNote(onNavigateBack) },
        onTitleChange = viewModel::onTitleChange,
        onContentChange = viewModel::onContentChange,
        onTagsChange = viewModel::onTagsInputChange,
        onColorSelect = viewModel::onColorIndexChange,
        onInsertFormatting = viewModel::insertFormatting
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NoteDetailContent(
    uiState: NoteDetailUiState,
    isDark: Boolean,
    onNavigateBack: () -> Unit,
    onTogglePreview: () -> Unit,
    onSave: () -> Unit,
    onTitleChange: (String) -> Unit,
    onContentChange: (String) -> Unit,
    onTagsChange: (String) -> Unit,
    onColorSelect: (Int) -> Unit,
    onInsertFormatting: (String, String) -> Unit
) {
    val palette = NoteCoverPalettes[uiState.colorIndex.mod(NoteCoverPalettes.size)]
    val tintBackground = if (isDark) palette.darkBackground else palette.lightBackground
    val accentColor = if (isDark) palette.darkAccent else palette.lightAccent

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                title = {
                    // Notebook cover color selector
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NoteCoverPalettes.forEachIndexed { index, option ->
                            val selected = index == uiState.colorIndex.mod(NoteCoverPalettes.size)
                            val dotColor = if (isDark) option.darkAccent else option.lightAccent
                            val dotSize by animateDpAsState(
                                targetValue = if (selected) 24.dp else 18.dp,
                                label = "cover_dot_size"
                            )
                            Box(
                                modifier = Modifier
                                    .size(dotSize)
                                    .clip(CircleShape)
                                    .background(dotColor)
                                    .then(
                                        if (selected) {
                                            Modifier.border(2.dp, MaterialTheme.colorScheme.onBackground, CircleShape)
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .clickable { onColorSelect(index) }
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onTogglePreview) {
                        Icon(
                            imageVector = if (uiState.isPreviewMode) Icons.Rounded.Edit else Icons.Rounded.Visibility,
                            contentDescription = if (uiState.isPreviewMode) "Edit note" else "Preview markdown"
                        )
                    }
                    TextButton(onClick = onSave) {
                        Text(
                            text = "Save",
                            fontWeight = FontWeight.SemiBold,
                            color = accentColor
                        )
                    }
                }
            )
        },
        bottomBar = {
            if (!uiState.isPreviewMode) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .imePadding()
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { onInsertFormatting("**", "**") }) {
                            Icon(Icons.Rounded.FormatBold, contentDescription = "Bold")
                        }
                        IconButton(onClick = { onInsertFormatting("*", "*") }) {
                            Icon(Icons.Rounded.FormatItalic, contentDescription = "Italic")
                        }
                        IconButton(onClick = { onInsertFormatting("# ", "") }) {
                            Icon(Icons.Rounded.Title, contentDescription = "Heading")
                        }
                        IconButton(onClick = { onInsertFormatting("- ", "") }) {
                            Icon(Icons.Rounded.FormatListBulleted, contentDescription = "Bullet list")
                        }
                        IconButton(onClick = { onInsertFormatting("- [ ] ", "") }) {
                            Icon(Icons.Rounded.CheckBox, contentDescription = "Checklist")
                        }
                        IconButton(onClick = { onInsertFormatting("`", "`") }) {
                            Icon(Icons.Rounded.Code, contentDescription = "Inline code")
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        // Paper-like document card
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
                modifier = Modifier.fillMaxSize()
            ) {
                // Soft notebook header accent strip
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .background(tintBackground)
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Title input
                    BasicTextField(
                        value = uiState.title,
                        onValueChange = onTitleChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(accentColor),
                        modifier = Modifier.fillMaxWidth(),
                        decorationBox = { inner ->
                            if (uiState.title.isEmpty()) {
                                Text(
                                    text = "Note title",
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                )
                            }
                            inner()
                        }
                    )

                    // Compact tags input
                    BasicTextField(
                        value = uiState.tagsInput,
                        onValueChange = onTagsChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.labelLarge.copy(
                            color = accentColor
                        ),
                        cursorBrush = SolidColor(accentColor),
                        modifier = Modifier.fillMaxWidth(),
                        decorationBox = { inner ->
                            if (uiState.tagsInput.isEmpty()) {
                                Text(
                                    text = "Add tags (e.g. Work, Ideas)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                )
                            }
                            inner()
                        }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    AnimatedContent(
                        targetState = uiState.isPreviewMode,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "note_edit_preview",
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) { isPreview ->
                        if (!isPreview) {
                            BasicTextField(
                                value = uiState.content,
                                onValueChange = onContentChange,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(accentColor),
                                modifier = Modifier.fillMaxSize(),
                                decorationBox = { inner ->
                                    if (uiState.content.isEmpty()) {
                                        Text(
                                            text = "Start writing...",
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                        )
                                    }
                                    inner()
                                }
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                            ) {
                                if (uiState.content.isBlank()) {
                                    Text(
                                        text = "Nothing to preview yet.",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    MarkdownText(markdown = uiState.content)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "Note Editor Light", showSystemUi = true)
@Composable
fun NoteDetailScreenPreview() {
    MyApplicationTheme(darkTheme = false) {
        NoteDetailContent(
            uiState = NoteDetailUiState(
                title = "Design System Notes",
                content = "# Paper Feel\n\nClean typography and generous whitespace.\n- [ ] Add dark mode polish",
                tagsInput = "Design, UI",
                colorIndex = 0
            ),
            isDark = false,
            onNavigateBack = {},
            onTogglePreview = {},
            onSave = {},
            onTitleChange = {},
            onContentChange = {},
            onTagsChange = {},
            onColorSelect = {},
            onInsertFormatting = { _, _ -> }
        )
    }
}
