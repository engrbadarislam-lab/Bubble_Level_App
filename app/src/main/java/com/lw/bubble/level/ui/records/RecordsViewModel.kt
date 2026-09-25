package com.lw.bubble.level.ui.records

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.lw.bubble.level.AppContainer
import com.lw.bubble.level.data.records.NoteEntity
import com.lw.bubble.level.data.records.RecordsRepository
import com.lw.bubble.level.data.records.TaskEntity
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class RecordsViewModel(
    private val repo: RecordsRepository,
) : ViewModel() {

    val notes: StateFlow<List<NoteEntity>> =
        repo.notes.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tasks: StateFlow<List<TaskEntity>> =
        repo.tasks.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addTask(content: String) = viewModelScope.launch {
        val trimmed = content.trim()
        if (trimmed.isNotEmpty()) repo.addTask(trimmed)
    }

    fun toggleTask(task: TaskEntity) = viewModelScope.launch {
        repo.updateTask(task.copy(done = !task.done))
    }

    fun deleteTask(task: TaskEntity) = viewModelScope.launch {
        repo.deleteTask(task)
    }

    fun deleteNote(note: NoteEntity) = viewModelScope.launch {
        repo.deleteNote(note)
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            RecordsViewModel(container.records) as T
    }
}
