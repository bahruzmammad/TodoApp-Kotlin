package com.example.myapplication.ui.notes

import androidx.lifecycle.ViewModel
import com.example.myapplication.data.NoteItem
import com.example.myapplication.data.Repository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class NoteDetailUiState(
    val noteId: String? = null,
    val title: String = "",
    val content: String = "",
    val tagsInput: String = "",
    val colorIndex: Int = 0,
    val isPreviewMode: Boolean = false
)

class NoteDetailViewModel(noteId: String?) : ViewModel() {
    private val _uiState = MutableStateFlow(NoteDetailUiState())
    val uiState: StateFlow<NoteDetailUiState> = _uiState.asStateFlow()

    init {
        if (noteId != null) {
            val note = Repository.getNote(noteId)
            if (note != null) {
                _uiState.update {
                    it.copy(
                        noteId = note.id,
                        title = note.title,
                        content = note.content,
                        tagsInput = note.tags.joinToString(", "),
                        colorIndex = note.colorIndex
                    )
                }
            }
        }
    }

    fun onTitleChange(title: String) {
        _uiState.update { it.copy(title = title) }
    }

    fun onContentChange(content: String) {
        _uiState.update { it.copy(content = content) }
    }

    fun onTagsInputChange(tags: String) {
        _uiState.update { it.copy(tagsInput = tags) }
    }

    fun onColorIndexChange(index: Int) {
        _uiState.update { it.copy(colorIndex = index) }
    }

    fun togglePreviewMode() {
        _uiState.update { it.copy(isPreviewMode = !it.isPreviewMode) }
    }

    fun insertFormatting(prefix: String, suffix: String = "") {
        val currentContent = _uiState.value.content
        val formatted = if (currentContent.endsWith("\n") || currentContent.isEmpty()) {
            currentContent + prefix + "text" + suffix
        } else {
            currentContent + "\n" + prefix + "text" + suffix
        }
        _uiState.update { it.copy(content = formatted) }
    }

    fun saveNote(onComplete: () -> Unit) {
        val state = _uiState.value
        val tagsList = state.tagsInput.split(",").map { it.trim() }.filter { it.isNotBlank() }
        val finalTitle = state.title.ifBlank {
            state.content.substringBefore("\n").removePrefix("# ").ifBlank { "Untitled Note" }
        }

        if (state.noteId == null) {
            Repository.addNote(
                NoteItem(
                    title = finalTitle,
                    content = state.content,
                    tags = tagsList,
                    colorIndex = state.colorIndex
                )
            )
        } else {
            val existing = Repository.getNote(state.noteId)
            if (existing != null) {
                Repository.updateNote(
                    existing.copy(
                        title = finalTitle,
                        content = state.content,
                        tags = tagsList,
                        colorIndex = state.colorIndex
                    )
                )
            }
        }
        onComplete()
    }
}
