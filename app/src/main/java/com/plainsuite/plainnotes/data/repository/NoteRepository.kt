package com.plainsuite.plainnotes.data.repository

import com.plainsuite.plainnotes.data.local.dao.FolderDao
import com.plainsuite.plainnotes.data.local.dao.NoteDao
import com.plainsuite.plainnotes.data.local.entity.FolderEntity
import com.plainsuite.plainnotes.data.local.entity.NoteEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class NoteRepository(
    private val noteDao: NoteDao,
    private val folderDao: FolderDao
) {
    fun observeActiveNotes(): Flow<List<NoteEntity>> = noteDao.observeActiveNotes()

    fun observeArchivedNotes(): Flow<List<NoteEntity>> = noteDao.observeArchivedNotes()

    fun observeNote(id: Long): Flow<NoteEntity?> = noteDao.observeById(id)

    fun observeFolders(): Flow<List<FolderEntity>> = folderDao.observeAll()

    suspend fun createNote(folderId: Long? = null): Long {
        return noteDao.insert(
            NoteEntity(
                title = "",
                content = "",
                folderId = folderId,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun getNote(id: Long): NoteEntity? = noteDao.getById(id)

    suspend fun saveNote(note: NoteEntity) {
        noteDao.update(note.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun togglePin(noteId: Long) {
        val note = noteDao.getById(noteId) ?: return
        noteDao.update(note.copy(isPinned = !note.isPinned))
    }

    suspend fun moveToFolder(noteId: Long, folderId: Long?) {
        val note = noteDao.getById(noteId) ?: return
        noteDao.update(note.copy(folderId = folderId, updatedAt = System.currentTimeMillis()))
    }

    suspend fun archiveNote(noteId: Long) {
        val note = noteDao.getById(noteId) ?: return
        noteDao.update(note.copy(isArchived = true))
    }

    suspend fun restoreNote(noteId: Long) {
        val note = noteDao.getById(noteId) ?: return
        noteDao.update(note.copy(isArchived = false))
    }

    suspend fun deleteNote(noteId: Long) {
        noteDao.deleteById(noteId)
    }

    suspend fun createFolder(name: String): Long? {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return null
        val id = folderDao.insert(FolderEntity(name = trimmed))
        return if (id == -1L) null else id
    }

    suspend fun deleteFolder(folder: FolderEntity) {
        folderDao.delete(folder)
    }

    suspend fun exportNotesToZip(outputStream: OutputStream): Int = withContext(Dispatchers.IO) {
        val folders = folderDao.getAllSnapshot().associateBy { it.id }
        val notes = noteDao.getActiveNotesSnapshot()
        val usedPaths = mutableSetOf<String>()

        ZipOutputStream(outputStream).use { zip ->
            for (note in notes) {
                val folderSegment = sanitizeFileName(
                    note.folderId?.let { folders[it]?.name } ?: "Uncategorized"
                )
                val baseTitle = sanitizeFileName(note.title.ifBlank { "Untitled-${note.id}" })
                var entryPath = "$folderSegment/$baseTitle.md"
                var suffix = 2
                while (!usedPaths.add(entryPath)) {
                    entryPath = "$folderSegment/$baseTitle-$suffix.md"
                    suffix++
                }
                zip.putNextEntry(ZipEntry(entryPath))
                val body = buildString {
                    if (note.title.isNotBlank()) {
                        append("# ").append(note.title.trim()).append("\n\n")
                    }
                    append(note.content)
                }
                zip.write(body.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
        }
        notes.size
    }

    private fun sanitizeFileName(raw: String): String {
        val cleaned = raw.trim().replace(Regex("[\\\\/:*?\"<>|]"), "_")
        return cleaned.ifBlank { "Untitled" }
    }
}
