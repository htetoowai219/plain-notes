package com.plainsuite.plainnotes.data.repository

import androidx.room.withTransaction
import com.plainsuite.plainnotes.data.local.PlainNotesDatabase
import com.plainsuite.plainnotes.data.local.dao.FolderDao
import com.plainsuite.plainnotes.data.local.dao.NoteDao
import com.plainsuite.plainnotes.data.local.entity.FolderEntity
import com.plainsuite.plainnotes.data.local.entity.NoteEntity
import com.plainsuite.plainnotes.data.media.NoteImageManager
import com.plainsuite.plainnotes.data.preferences.PreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

enum class ImportConflictStrategy {
    KEEP_BOTH,
    SKIP_EXISTING,
    UPDATE_EXISTING
}

data class ImportedNotePreview(
    val title: String,
    val content: String,
    val folderName: String?
)

class ImportedImageAsset(
    val fileName: String,
    val bytes: ByteArray
)

data class ImportPreview(
    val notes: List<ImportedNotePreview>,
    val folderCount: Int,
    val images: List<ImportedImageAsset> = emptyList()
)

data class ImportResult(
    val importedCount: Int,
    val updatedCount: Int,
    val skippedCount: Int
)

class NoteRepository(
    private val database: PlainNotesDatabase,
    private val noteDao: NoteDao,
    private val folderDao: FolderDao,
    private val imageManager: NoteImageManager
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

    suspend fun seedWelcomeNoteIfNeeded(preferencesRepository: PreferencesRepository) {
        if (preferencesRepository.isWelcomeNoteSeeded()) return
        val existingNotes = noteDao.getAllNotesSnapshot()
        val hasWelcome = existingNotes.any {
            it.title.equals(WELCOME_NOTE_TITLE, ignoreCase = true)
        }
        if (!hasWelcome) {
            noteDao.insert(
                NoteEntity(
                    title = WELCOME_NOTE_TITLE,
                    content = WELCOME_NOTE_CONTENT,
                    isPinned = false,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
        preferencesRepository.markWelcomeNoteSeeded()
    }

    suspend fun deleteNote(noteId: Long) {
        val target = noteDao.getById(noteId)
        noteDao.deleteById(noteId)
        if (target != null) {
            cleanupUnusedImages(NoteImageManager.extractImagePaths(target.content))
        }
    }

    suspend fun cleanupUnusedImages(candidatePaths: List<String>) {
        if (candidatePaths.isEmpty()) return
        withContext(Dispatchers.IO) {
            val allNotes = noteDao.getAllNotesSnapshot()
            val stillReferenced = allNotes
                .flatMap { NoteImageManager.extractImagePaths(it.content) }
                .toSet()
            for (path in candidatePaths) {
                if (path !in stillReferenced) {
                    imageManager.deleteIfExists(path)
                }
            }
        }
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
        val referencedImages = linkedSetOf<String>()

        ZipOutputStream(outputStream).use { zip ->
            for (note in notes) {
                referencedImages.addAll(NoteImageManager.extractImagePaths(note.content))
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

            for (imagePath in referencedImages) {
                val file = imageManager.resolveImageFile(imagePath) ?: continue
                val zipImagePath = "${NoteImageManager.IMAGE_DIR_NAME}/${file.name}"
                if (usedPaths.add(zipImagePath)) {
                    zip.putNextEntry(ZipEntry(zipImagePath))
                    file.inputStream().use { input -> input.copyTo(zip) }
                    zip.closeEntry()
                }
            }
        }
        notes.size
    }

    suspend fun parseImportStream(fileName: String?, inputStream: InputStream): ImportPreview =
        withContext(Dispatchers.IO) {
            val buffered = BufferedInputStream(inputStream)
            buffered.mark(4)
            val b0 = buffered.read()
            val b1 = buffered.read()
            buffered.reset()

            val isZip = (b0 == 0x50 && b1 == 0x4B) ||
                (fileName?.endsWith(".zip", ignoreCase = true) == true)

            if (isZip) {
                parseZipArchive(buffered)
            } else {
                val raw = readBytesLimited(buffered).toString(Charsets.UTF_8)
                val fallbackTitle = stripExtension(fileName ?: "Imported Note")
                ImportPreview(
                    notes = listOf(parseMarkdownText(raw, fallbackTitle, folderName = null)),
                    folderCount = 0
                )
            }
        }

    suspend fun importNotes(
        notes: List<ImportedNotePreview>,
        strategy: ImportConflictStrategy,
        images: List<ImportedImageAsset> = emptyList()
    ): ImportResult = withContext(Dispatchers.IO) {
        if (notes.isEmpty()) return@withContext ImportResult(0, 0, 0)

        for (asset in images) {
            imageManager.saveRawImageBytes(asset.fileName, asset.bytes)
        }

        var importedCount = 0
        var updatedCount = 0
        var skippedCount = 0

        database.withTransaction {
            val folderByKey = folderDao.getAllSnapshot()
                .associateBy { it.name.trim().lowercase() }
                .toMutableMap()

            val activeNotesByKey = noteDao.getActiveNotesSnapshot()
                .associateBy { (it.folderId to it.title.trim().lowercase()) }
                .toMutableMap()

            val baseTime = System.currentTimeMillis()
            notes.forEachIndexed { index, item ->
                val folderId = item.folderName?.let { rawFolder ->
                    val cleanName = rawFolder.trim()
                    if (cleanName.isEmpty()) {
                        null
                    } else {
                        val key = cleanName.lowercase()
                        val existingFolder = folderByKey[key]
                        if (existingFolder != null) {
                            existingFolder.id
                        } else {
                            val insertedId = folderDao.insert(FolderEntity(name = cleanName))
                            val resolvedFolder = if (insertedId != -1L) {
                                FolderEntity(id = insertedId, name = cleanName)
                            } else {
                                folderDao.getAllSnapshot().firstOrNull {
                                    it.name.trim().lowercase() == key
                                }
                            }
                            if (resolvedFolder != null) {
                                folderByKey[key] = resolvedFolder
                            }
                            resolvedFolder?.id
                        }
                    }
                }

                val matchKey = folderId to item.title.trim().lowercase()
                val existingNote = activeNotesByKey[matchKey]
                val timestamp = baseTime + index

                if (existingNote != null) {
                    when (strategy) {
                        ImportConflictStrategy.SKIP_EXISTING -> {
                            skippedCount++
                        }
                        ImportConflictStrategy.UPDATE_EXISTING -> {
                            val updated = existingNote.copy(
                                title = item.title,
                                content = item.content,
                                updatedAt = timestamp
                            )
                            noteDao.update(updated)
                            activeNotesByKey[matchKey] = updated
                            updatedCount++
                        }
                        ImportConflictStrategy.KEEP_BOTH -> {
                            val insertedId = noteDao.insert(
                                NoteEntity(
                                    title = item.title,
                                    content = item.content,
                                    folderId = folderId,
                                    updatedAt = timestamp
                                )
                            )
                            if (insertedId > 0L) importedCount++
                        }
                    }
                } else {
                    val insertedId = noteDao.insert(
                        NoteEntity(
                            title = item.title,
                            content = item.content,
                            folderId = folderId,
                            updatedAt = timestamp
                        )
                    )
                    if (insertedId > 0L) {
                        activeNotesByKey[matchKey] = NoteEntity(
                            id = insertedId,
                            title = item.title,
                            content = item.content,
                            folderId = folderId,
                            updatedAt = timestamp
                        )
                        importedCount++
                    }
                }
            }
        }

        ImportResult(
            importedCount = importedCount,
            updatedCount = updatedCount,
            skippedCount = skippedCount
        )
    }

    private fun parseZipArchive(inputStream: InputStream): ImportPreview {
        val notes = mutableListOf<ImportedNotePreview>()
        val images = mutableListOf<ImportedImageAsset>()
        ZipInputStream(inputStream).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val normalized = entry.name.replace('\\', '/').trimStart('/')
                    val segments = normalized.split('/').filter { it.isNotEmpty() }
                    val hasUnsafeSegment = segments.any { it == ".." || it.startsWith(".") }
                    val isMacOsMeta = normalized.startsWith("__MACOSX/")
                    val fileSegment = segments.lastOrNull() ?: ""
                    val isMarkdown = fileSegment.endsWith(".md", ignoreCase = true) ||
                        fileSegment.endsWith(".markdown", ignoreCase = true)
                    val isBundledImage = segments.size == 2 &&
                        segments.first() == NoteImageManager.IMAGE_DIR_NAME &&
                        NoteImageManager.isSupportedImageName(fileSegment)

                    when {
                        !hasUnsafeSegment && !isMacOsMeta && isMarkdown && segments.isNotEmpty() -> {
                            val folderName = if (segments.size >= 2) {
                                val top = segments.first().trim()
                                if (top.equals("Uncategorized", ignoreCase = true)) null else top
                            } else {
                                null
                            }
                            val raw = readBytesLimited(zip).toString(Charsets.UTF_8)
                            val fallbackTitle = stripExtension(fileSegment)
                            notes.add(parseMarkdownText(raw, fallbackTitle, folderName))
                        }
                        !hasUnsafeSegment && !isMacOsMeta && isBundledImage -> {
                            val imageBytes = readBytesLimited(zip, maxBytes = 15 * 1024 * 1024)
                            if (imageBytes.isNotEmpty()) {
                                images.add(ImportedImageAsset(fileName = fileSegment, bytes = imageBytes))
                            }
                        }
                    }
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        val folderNames = notes.mapNotNull { it.folderName?.lowercase() }.toSet()
        return ImportPreview(
            notes = notes,
            folderCount = folderNames.size,
            images = images
        )
    }

    private fun parseMarkdownText(
        rawText: String,
        fallbackTitle: String,
        folderName: String?
    ): ImportedNotePreview {
        val normalized = rawText.replace("\r\n", "\n")
        val firstNewline = normalized.indexOf('\n')
        if (normalized.startsWith("# ")) {
            val headerTitle = if (firstNewline == -1) {
                normalized.removePrefix("# ").trim()
            } else {
                normalized.substring(2, firstNewline).trim()
            }
            val body = if (firstNewline == -1) {
                ""
            } else {
                normalized.substring(firstNewline + 1).removePrefix("\n")
            }
            if (headerTitle.isNotEmpty()) {
                return ImportedNotePreview(
                    title = headerTitle,
                    content = body,
                    folderName = folderName
                )
            }
        }
        return ImportedNotePreview(
            title = fallbackTitle.ifBlank { "Untitled" },
            content = normalized,
            folderName = folderName
        )
    }

    private fun readBytesLimited(input: InputStream, maxBytes: Int = 5 * 1024 * 1024): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read <= 0) break
            total += read
            if (total > maxBytes) break
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    private fun stripExtension(fileName: String): String {
        val clean = fileName.substringAfterLast('/').substringAfterLast('\\')
        val dotIndex = clean.lastIndexOf('.')
        return if (dotIndex > 0) clean.substring(0, dotIndex) else clean
    }

    private fun sanitizeFileName(raw: String): String {
        val cleaned = raw.trim().replace(Regex("[\\\\/:*?\"<>|]"), "_")
        return cleaned.ifBlank { "Untitled" }
    }

    companion object {
        const val WELCOME_NOTE_TITLE = "Welcome to Plain Notes"

        val WELCOME_NOTE_CONTENT = """
            A quiet, offline-first space for tasks, Markdown notes, and reminders.

            ## What you can do here
            - [x] Write in Markdown with subtle Matcha syntax highlighting
            - [ ] Tap Preview to render headings, checklists, code, and images
            - [ ] Insert photos from the toolbar above the keyboard
            - [ ] Export any note to PDF or Image from the top-right menu
            - [ ] Organize notes with folders and pin favorites to the top

            ## Formatting essentials
            Use the toolbar for **bold**, *italic*, `inline code`, `#` headings, and `- [ ]` checklists.

            Back up or move your library anytime in Settings via .zip or .md import and export.
        """.trimIndent()
    }
}
