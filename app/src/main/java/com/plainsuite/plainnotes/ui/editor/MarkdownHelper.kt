package com.plainsuite.plainnotes.ui.editor

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

class MarkdownSourceVisualTransformation(
    private val primaryColor: Color,
    private val mutedColor: Color
) : VisualTransformation {

    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val annotated = buildAnnotatedString {
            append(raw)
            var index = 0
            val lines = raw.split('\n')
            for (line in lines) {
                val headingMatch = HEADING_REGEX.find(line)
                if (headingMatch != null) {
                    val hashes = headingMatch.groupValues[1]
                    addStyle(
                        SpanStyle(color = primaryColor, fontWeight = FontWeight.Medium),
                        index,
                        index + hashes.length
                    )
                    addStyle(
                        SpanStyle(fontWeight = FontWeight.Medium),
                        index,
                        index + line.length
                    )
                }

                val taskMatch = TASK_REGEX.find(line)
                if (taskMatch != null) {
                    val prefix = taskMatch.groupValues[1]
                    addStyle(
                        SpanStyle(color = primaryColor, fontWeight = FontWeight.Medium),
                        index,
                        index + prefix.length
                    )
                }

                for (m in IMAGE_REGEX.findAll(line)) {
                    addStyle(
                        SpanStyle(color = primaryColor),
                        index + m.range.first,
                        index + m.range.last + 1
                    )
                }

                for (m in CODE_REGEX.findAll(line)) {
                    addStyle(
                        SpanStyle(color = mutedColor),
                        index + m.range.first,
                        index + m.range.last + 1
                    )
                }

                index += line.length + 1
            }
        }
        return TransformedText(annotated, OffsetMapping.Identity)
    }

    private companion object {
        val HEADING_REGEX = Regex("^(#{1,6})(\\s.*)")
        val TASK_REGEX = Regex("^(\\s*- \\[[ xX]\\])")
        val CODE_REGEX = Regex("`[^`]+`")
        val IMAGE_REGEX = Regex("""!\[[^\]]*\]\([^)]+\)""")
    }
}

object MarkdownFormatter {

    private val IMAGE_LINE_REGEX = Regex("""^!\[(.*?)\]\((.+?)\)$""")
    private val ANY_IMAGE_REGEX = Regex("""!\[([^\]]*)\]\([^)]+\)""")

    fun parseImageLine(trimmedLine: String): Pair<String, String>? {
        val match = IMAGE_LINE_REGEX.matchEntire(trimmedLine.trim()) ?: return null
        return match.groupValues[1] to match.groupValues[2].trim()
    }

    fun stripImagesForPreviewSnippet(content: String): String {
        val replaced = ANY_IMAGE_REGEX.replace(content) { match ->
            val alt = match.groupValues[1].trim()
            if (alt.isNotEmpty() && !alt.equals("Image", ignoreCase = true)) "[$alt]" else "[Image]"
        }
        return replaced
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString(" ")
            .replace(Regex("^#+\\s*"), "")
    }

    fun insertImage(value: TextFieldValue, relativePath: String, alt: String = "Image"): TextFieldValue {
        val text = value.text
        val start = value.selection.min.coerceIn(0, text.length)
        val end = value.selection.max.coerceIn(0, text.length)
        val needsLeadingNewline = start > 0 && text[start - 1] != '\n'
        val needsTrailingNewline = end < text.length && text[end] != '\n'
        val markdown = buildString {
            if (needsLeadingNewline) append('\n')
            append("![$alt]($relativePath)")
            if (needsTrailingNewline) append('\n') else if (end == text.length) append('\n')
        }
        val updated = text.replaceRange(start, end, markdown)
        val nextCursor = (start + markdown.length).coerceIn(0, updated.length)
        return value.copy(text = updated, selection = TextRange(nextCursor))
    }

    fun removeImageReference(value: TextFieldValue, relativePath: String): TextFieldValue {
        val escaped = Regex.escape(relativePath)
        val linePattern = Regex("""(?m)^[ \t]*!\[[^\]]*\]\($escaped\)[ \t]*\r?\n?""")
        val updated = linePattern.replace(value.text, "").trimEnd('\n')
        val nextCursor = value.selection.start.coerceIn(0, updated.length)
        return value.copy(text = updated, selection = TextRange(nextCursor))
    }

    fun toggleHeading(value: TextFieldValue): TextFieldValue {
        val text = value.text
        val cursor = value.selection.start.coerceIn(0, text.length)
        val lineStart = text.lastIndexOf('\n', startIndex = (cursor - 1).coerceAtLeast(0))
            .let { if (it == -1) 0 else it + 1 }
        val lineEnd = text.indexOf('\n', startIndex = cursor).let { if (it == -1) text.length else it }
        val line = text.substring(lineStart, lineEnd)

        val newLine = when {
            line.startsWith("### ") -> line.removePrefix("### ")
            line.startsWith("## ") -> "### " + line.removePrefix("## ")
            line.startsWith("# ") -> "## " + line.removePrefix("# ")
            else -> "## $line"
        }
        val delta = newLine.length - line.length
        val updated = text.replaceRange(lineStart, lineEnd, newLine)
        val nextCursor = (cursor + delta).coerceIn(lineStart, updated.length)
        return value.copy(text = updated, selection = TextRange(nextCursor))
    }

    fun wrapSelection(value: TextFieldValue, marker: String): TextFieldValue {
        val text = value.text
        val start = value.selection.min.coerceIn(0, text.length)
        val end = value.selection.max.coerceIn(0, text.length)
        val selected = text.substring(start, end)
        val inserted = "$marker$selected$marker"
        val updated = text.replaceRange(start, end, inserted)
        val nextSelection = if (start == end) {
            TextRange(start + marker.length)
        } else {
            TextRange(start + marker.length, end + marker.length)
        }
        return value.copy(text = updated, selection = nextSelection)
    }

    fun toggleChecklist(value: TextFieldValue): TextFieldValue {
        val text = value.text
        val cursor = value.selection.start.coerceIn(0, text.length)
        val lineStart = text.lastIndexOf('\n', startIndex = (cursor - 1).coerceAtLeast(0))
            .let { if (it == -1) 0 else it + 1 }
        val lineEnd = text.indexOf('\n', startIndex = cursor).let { if (it == -1) text.length else it }
        val line = text.substring(lineStart, lineEnd)

        val newLine = when {
            line.startsWith("- [ ] ") -> line.removePrefix("- [ ] ")
            line.startsWith("- [x] ") -> line.removePrefix("- [x] ")
            line.startsWith("- [X] ") -> line.removePrefix("- [X] ")
            else -> "- [ ] $line"
        }
        val delta = newLine.length - line.length
        val updated = text.replaceRange(lineStart, lineEnd, newLine)
        val nextCursor = (cursor + delta).coerceIn(lineStart, updated.length)
        return value.copy(text = updated, selection = TextRange(nextCursor))
    }

    fun buildInlineSpan(
        raw: String,
        primaryColor: Color,
        mutedColor: Color,
        monoFamily: FontFamily
    ): AnnotatedString = buildAnnotatedString {
        var i = 0
        while (i < raw.length) {
            when {
                raw.startsWith("**", i) -> {
                    val end = raw.indexOf("**", i + 2)
                    if (end != -1) {
                        pushStyle(SpanStyle(fontWeight = FontWeight.Medium))
                        append(raw.substring(i + 2, end))
                        pop()
                        i = end + 2
                    } else {
                        append(raw[i])
                        i++
                    }
                }
                raw[i] == '*' -> {
                    val end = raw.indexOf('*', i + 1)
                    if (end != -1) {
                        pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                        append(raw.substring(i + 1, end))
                        pop()
                        i = end + 1
                    } else {
                        append(raw[i])
                        i++
                    }
                }
                raw[i] == '`' -> {
                    val end = raw.indexOf('`', i + 1)
                    if (end != -1) {
                        pushStyle(
                            SpanStyle(
                                fontFamily = monoFamily,
                                color = primaryColor,
                                background = mutedColor.copy(alpha = 0.12f)
                            )
                        )
                        append(raw.substring(i + 1, end))
                        pop()
                        i = end + 1
                    } else {
                        append(raw[i])
                        i++
                    }
                }
                else -> {
                    append(raw[i])
                    i++
                }
            }
        }
    }
}
