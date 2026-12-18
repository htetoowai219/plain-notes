package com.plainsuite.plainnotes.ui.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.plainsuite.plainnotes.data.local.entity.FolderEntity
import com.plainsuite.plainnotes.data.local.entity.NoteEntity
import com.plainsuite.plainnotes.data.repository.NoteRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class NotesUiState(
    val notes: List<NoteEntity> = emptyList(),
    val folders: List<FolderEntity> = emptyList(),
    val selectedFolderId: Long? = null,
    val searchQuery: String = "",
    val isSearchExpanded: Boolean = false
)

class NotesViewModel(
    private val noteRepository: NoteRepository
) : ViewModel() {

    private val selectedFolderId = MutableStateFlow<Long?>(null)
    private val searchQuery = MutableStateFlow("")
    private val isSearchExpanded = MutableStateFlow(false)

    val uiState: StateFlow<NotesUiState> = combine(
        noteRepository.observeActiveNotes(),
        noteRepository.observeFolders(),
        selectedFolderId,
        searchQuery,
        isSearchExpanded
    ) { notes, folders, folderId, query, searchOpen ->
        val filtered = notes.filter { note ->
            val matchesFolder = folderId == null || note.folderId == folderId
            val trimmedQuery = query.trim()
            val matchesQuery = trimmedQuery.isEmpty() ||
                note.title.contains(trimmedQuery, ignoreCase = true) ||
                note.content.contains(trimmedQuery, ignoreCase = true)
            matchesFolder && matchesQuery
        }
        NotesUiState(
            notes = filtered,
            folders = folders,
            selectedFolderId = folderId,
            searchQuery = query,
            isSearchExpanded = searchOpen
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = NotesUiState()
    )

    fun selectFolder(folderId: Long?) {
        selectedFolderId.value = folderId
    }

    fun toggleSearch() {
        val next = !isSearchExpanded.value
        isSearchExpanded.value = next
        if (!next) {
            searchQuery.value = ""
        }
    }

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun createFolder(name: String) {
        viewModelScope.launch {
            val newId = noteRepository.createFolder(name)
            if (newId != null) {
                selectedFolderId.value = newId
            }
        }
    }

    fun deleteFolder(folder: FolderEntity) {
        viewModelScope.launch {
            if (selectedFolderId.value == folder.id) {
                selectedFolderId.value = null
            }
            noteRepository.deleteFolder(folder)
        }
    }

    fun createNote(onCreated: (Long) -> Unit) {
        viewModelScope.launch {
            val id = noteRepository.createNote(folderId = selectedFolderId.value)
            onCreated(id)
        }
    }

    fun archiveNote(noteId: Long) {
        viewModelScope.launch {
            noteRepository.archiveNote(noteId)
        }
    }

    fun deleteNote(noteId: Long) {
        viewModelScope.launch {
            noteRepository.deleteNote(noteId)
        }
    }

    class Factory(
        private val noteRepository: NoteRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return NotesViewModel(noteRepository) as T
        }
    }
}
