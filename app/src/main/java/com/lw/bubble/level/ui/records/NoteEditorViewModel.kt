package com.lw.bubble.level.ui.records

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.lw.bubble.level.AppContainer
import com.lw.bubble.level.data.records.NoteEntity
import com.lw.bubble.level.data.records.RecordsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class NoteEditorViewModel(
    private val repo: RecordsRepository,
    private val noteId: Long,
) : ViewModel() {

    private val _note = MutableStateFlow(NoteEntity())
    val note: StateFlow<NoteEntity> = _note.asStateFlow()

    init {
        if (noteId > 0L) {
            viewModelScope.launch {
                repo.getNote(noteId)?.let { _note.value = it }
            }
        }
    }

    fun onTitleChange(value: String) { _note.value = _note.value.copy(title = value) }
    fun onBodyChange(value: String) { _note.value = _note.value.copy(body = value) }

    /** Saves if there's any content; no-ops on an empty note so we don't persist blanks. */
    fun save() = viewModelScope.launch {
        val n = _note.value
        if (n.title.isBlank() && n.body.isBlank()) return@launch
        repo.saveNote(n.copy(updatedAt = System.currentTimeMillis()))
    }

    fun delete() = viewModelScope.launch {
        if (_note.value.id > 0L) repo.deleteNote(_note.value)
    }

    class Factory(
        private val container: AppContainer,
        private val noteId: Long,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            NoteEditorViewModel(container.records, noteId) as T
    }
}
