package com.plainsuite.plainnotes.ui.editor

import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.plainsuite.plainnotes.data.local.entity.FolderEntity
import com.plainsuite.plainnotes.data.local.entity.NoteEntity
import com.plainsuite.plainnotes.data.repository.NoteRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class NoteEditorUiState(
    val isLoaded: Boolean = false,
    val noteId: Long = 0L,
    val title: String = "",
    val content: TextFieldValue = TextFieldValue(""),
    val folderId: Long? = null,
    val folderName: String? = null,
    val folders: List<FolderEntity> = emptyList(),
    val isPinned: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
    val isPreviewMode: Boolean = false,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false
)

class NoteEditorViewModel(
    private val noteId: Long,
    private val noteRepository: NoteRepository
) : ViewModel() {

    private val titleFlow = MutableStateFlow("")
    private val contentFlow = MutableStateFlow(TextFieldValue(""))
    private val folderIdFlow = MutableStateFlow<Long?>(null)
    private val isPinnedFlow = MutableStateFlow(false)
    private val updatedAtFlow = MutableStateFlow(System.currentTimeMillis())
    private val isLoadedFlow = MutableStateFlow(false)
    private val isPreviewFlow = MutableStateFlow(false)
    private val undoStackSize = MutableStateFlow(0)
    private val redoStackSize = MutableStateFlow(0)

    private val undoHistory = ArrayDeque<String>()
    private val redoHistory = ArrayDeque<String>()
    private var loadedEntity: NoteEntity? = null
    private var saveJob: Job? = null

    val uiState: StateFlow<NoteEditorUiState> = combine(
        combine(titleFlow, contentFlow, folderIdFlow, isPinnedFlow, updatedAtFlow) { title, content, folderId, pinned, updatedAt ->
            EditorDraft(title, content, folderId, pinned, updatedAt)
        },
        noteRepository.observeFolders(),
        isLoadedFlow,
        isPreviewFlow,
        combine(undoStackSize, redoStackSize) { u, r -> u to r }
    ) { draft, folders, loaded, preview, historySizes ->
        val folderName = draft.folderId?.let { id -> folders.firstOrNull { it.id == id }?.name }
        NoteEditorUiState(
            isLoaded = loaded,
            noteId = noteId,
            title = draft.title,
            content = draft.content,
            folderId = draft.folderId,
            folderName = folderName,
            folders = folders,
            isPinned = draft.isPinned,
            updatedAt = draft.updatedAt,
            isPreviewMode = preview,
            canUndo = historySizes.first > 0,
            canRedo = historySizes.second > 0
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = NoteEditorUiState(noteId = noteId)
    )

    init {
        viewModelScope.launch {
            val note = noteRepository.getNote(noteId)
            if (note != null) {
                loadedEntity = note
                titleFlow.value = note.title
                contentFlow.value = TextFieldValue(note.content)
                folderIdFlow.value = note.folderId
                isPinnedFlow.value = note.isPinned
                updatedAtFlow.value = note.updatedAt
            }
            isLoadedFlow.value = true
        }
    }

    fun updateTitle(newTitle: String) {
        titleFlow.value = newTitle
        scheduleSave()
    }

    fun updateContent(newValue: TextFieldValue, recordHistory: Boolean = true) {
        val prevText = contentFlow.value.text
        if (recordHistory && newValue.text != prevText) {
            if (undoHistory.size >= 50) {
                undoHistory.removeFirst()
            }
            undoHistory.addLast(prevText)
            redoHistory.clear()
            syncHistorySizes()
        }
        contentFlow.value = newValue
        if (newValue.text != prevText) {
            scheduleSave()
        }
    }

    fun applyFormatting(transform: (TextFieldValue) -> TextFieldValue) {
        val next = transform(contentFlow.value)
        updateContent(next, recordHistory = true)
    }

    fun toggleChecklistLine(lineIndex: Int) {
        val lines = contentFlow.value.text.split('\n').toMutableList()
        if (lineIndex !in lines.indices) return
        val line = lines[lineIndex]
        lines[lineIndex] = when {
            line.contains("- [ ] ") -> line.replaceFirst("- [ ] ", "- [x] ")
            line.contains("- [x] ") -> line.replaceFirst("- [x] ", "- [ ] ")
            line.contains("- [X] ") -> line.replaceFirst("- [X] ", "- [ ] ")
            else -> line
        }
        updateContent(TextFieldValue(lines.joinToString("\n")), recordHistory = true)
    }

    fun undo() {
        if (undoHistory.isEmpty()) return
        val previous = undoHistory.removeLast()
        redoHistory.addLast(contentFlow.value.text)
        syncHistorySizes()
        contentFlow.value = TextFieldValue(previous)
        scheduleSave()
    }

    fun redo() {
        if (redoHistory.isEmpty()) return
        val next = redoHistory.removeLast()
        undoHistory.addLast(contentFlow.value.text)
        syncHistorySizes()
        contentFlow.value = TextFieldValue(next)
        scheduleSave()
    }

    fun togglePreviewMode() {
        isPreviewFlow.value = !isPreviewFlow.value
    }

    fun togglePin() {
        isPinnedFlow.value = !isPinnedFlow.value
        flushSave()
    }

    fun moveToFolder(folderId: Long?) {
        folderIdFlow.value = folderId
        flushSave()
    }

    fun archiveNote(onDone: () -> Unit) {
        viewModelScope.launch {
            saveJob?.cancel()
            persistCurrentState()
            noteRepository.archiveNote(noteId)
            onDone()
        }
    }

    fun deleteNote(onDone: () -> Unit) {
        viewModelScope.launch {
            saveJob?.cancel()
            noteRepository.deleteNote(noteId)
            onDone()
        }
    }

    fun flushSaveAndDeleteIfBlank(onDone: () -> Unit) {
        viewModelScope.launch {
            saveJob?.cancel()
            if (titleFlow.value.isBlank() && contentFlow.value.text.isBlank()) {
                noteRepository.deleteNote(noteId)
            } else {
                persistCurrentState()
            }
            onDone()
        }
    }

    private fun scheduleSave() {
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(250L)
            persistCurrentState()
        }
    }

    private fun flushSave() {
        viewModelScope.launch {
            saveJob?.cancel()
            persistCurrentState()
        }
    }

    private suspend fun persistCurrentState() {
        val base = loadedEntity ?: return
        val now = System.currentTimeMillis()
        val updated = base.copy(
            title = titleFlow.value,
            content = contentFlow.value.text,
            folderId = folderIdFlow.value,
            isPinned = isPinnedFlow.value,
            updatedAt = now
        )
        loadedEntity = updated
        updatedAtFlow.value = now
        noteRepository.saveNote(updated)
    }

    private fun syncHistorySizes() {
        undoStackSize.value = undoHistory.size
        redoStackSize.value = redoHistory.size
    }

    private data class EditorDraft(
        val title: String,
        val content: TextFieldValue,
        val folderId: Long?,
        val isPinned: Boolean,
        val updatedAt: Long
    )

    class Factory(
        private val noteId: Long,
        private val noteRepository: NoteRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return NoteEditorViewModel(noteId, noteRepository) as T
        }
    }
}
