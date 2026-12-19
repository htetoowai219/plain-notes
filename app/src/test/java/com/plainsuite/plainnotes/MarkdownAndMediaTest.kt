package com.plainsuite.plainnotes

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.plainsuite.plainnotes.data.media.NoteImageManager
import com.plainsuite.plainnotes.data.repository.NoteRepository
import com.plainsuite.plainnotes.ui.editor.MarkdownFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownAndMediaTest {

    @Test
    fun insertAndRemoveImageReferenceRoundTrip() {
        val initial = TextFieldValue("Hello world", TextRange(5))
        val inserted = MarkdownFormatter.insertImage(initial, "note_images/img_1.jpg")
        assertTrue(inserted.text.contains("![Image](note_images/img_1.jpg)"))
        assertEquals(
            listOf("note_images/img_1.jpg"),
            NoteImageManager.extractImagePaths(inserted.text)
        )

        val removed = MarkdownFormatter.removeImageReference(inserted, "note_images/img_1.jpg")
        assertFalse(removed.text.contains("note_images/img_1.jpg"))
        assertTrue(NoteImageManager.extractImagePaths(removed.text).isEmpty())
    }

    @Test
    fun parseImageLineHandlesMarkdownImagesOnly() {
        assertEquals(
            "Diagram" to "note_images/diagram.png",
            MarkdownFormatter.parseImageLine("![Diagram](note_images/diagram.png)")
        )
        assertNull(MarkdownFormatter.parseImageLine("Just text ![img](note_images/a.png)"))
    }

    @Test
    fun previewSnippetReplacesImagePathsCleanly() {
        val snippet = MarkdownFormatter.stripImagesForPreviewSnippet(
            "# Heading\n\n![Image](note_images/abc.jpg)\nBody text"
        )
        assertEquals("Heading [Image] Body text", snippet)
    }

    @Test
    fun supportedImageExtensionsFilterUnsafeOrNonImages() {
        assertTrue(NoteImageManager.isSupportedImageName("photo.JPG"))
        assertTrue(NoteImageManager.isSupportedImageName("shot.png"))
        assertTrue(NoteImageManager.isSupportedImageName("pic.webp"))
        assertFalse(NoteImageManager.isSupportedImageName("notes.md"))
        assertFalse(NoteImageManager.isSupportedImageName("script.sh"))
    }

    @Test
    fun welcomeNoteContainsNoEmojis() {
        val combined = NoteRepository.WELCOME_NOTE_TITLE + "\n" + NoteRepository.WELCOME_NOTE_CONTENT
        val hasSurrogateOrPictograph = combined.codePoints().anyMatch { cp ->
            Character.getType(cp) == Character.OTHER_SYMBOL.toInt()
        }
        assertFalse(hasSurrogateOrPictograph)
    }
}
