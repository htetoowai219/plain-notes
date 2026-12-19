package com.plainsuite.plainnotes.data.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.text.style.MetricAffectingSpan
import android.text.style.StyleSpan
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.res.ResourcesCompat
import com.plainsuite.plainnotes.R
import com.plainsuite.plainnotes.data.media.NoteImageManager
import com.plainsuite.plainnotes.ui.editor.MarkdownFormatter
import com.plainsuite.plainnotes.ui.theme.DarkPlainColors
import com.plainsuite.plainnotes.ui.theme.LightPlainColors
import com.plainsuite.plainnotes.util.DateTimeFormatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.OutputStream

class NoteDocumentExporter(
    private val context: Context,
    private val imageManager: NoteImageManager
) {
    private val interTypeface: Typeface by lazy {
        ResourcesCompat.getFont(context, R.font.inter_regular) ?: Typeface.SANS_SERIF
    }

    private val monoTypeface: Typeface by lazy {
        ResourcesCompat.getFont(context, R.font.jetbrains_mono_regular) ?: Typeface.MONOSPACE
    }

    private data class ExportPalette(
        val background: Int,
        val surface: Int,
        val border: Int,
        val text: Int,
        val muted: Int,
        val primary: Int,
        val onPrimary: Int
    )

    private sealed interface RenderBlock {
        data class Heading(val level: Int, val text: String) : RenderBlock
        data class Paragraph(val text: String) : RenderBlock
        data class Checklist(val checked: Boolean, val text: String) : RenderBlock
        data class Bullet(val text: String) : RenderBlock
        data class CodeLine(val text: String) : RenderBlock
        data class ImageBlock(val alt: String, val path: String, val bitmap: Bitmap?) : RenderBlock
        data object Spacer : RenderBlock
    }

    suspend fun exportToPdf(
        title: String,
        content: String,
        folderName: String?,
        updatedAt: Long,
        outputStream: OutputStream
    ) = withContext(Dispatchers.IO) {
        // Use clean Milk & Matcha paper palette for PDF documents
        val palette = ExportPalette(
            background = android.graphics.Color.parseColor("#FDFCFA"),
            surface = LightPlainColors.background.toArgb(),
            border = LightPlainColors.border.toArgb(),
            text = LightPlainColors.onBackground.toArgb(),
            muted = LightPlainColors.mutedText.toArgb(),
            primary = LightPlainColors.primary.toArgb(),
            onPrimary = LightPlainColors.onPrimary.toArgb()
        )

        val pageWidth = 595
        val pageHeight = 842
        val margin = 44f
        val footerHeight = 28f
        val contentWidth = pageWidth - margin * 2f
        val maxY = pageHeight - margin - footerHeight

        val blocks = parseBlocks(content, maxImageWidth = 1400)
        val document = PdfDocument()

        try {
            var pageNumber = 1
            var page = document.startPage(
                PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
            )
            var canvas = page.canvas
            fillBackground(canvas, pageWidth, pageHeight, palette.background)
            var y = margin

            fun finishCurrentPage() {
                drawFooter(
                    canvas = canvas,
                    pageWidth = pageWidth.toFloat(),
                    pageHeight = pageHeight.toFloat(),
                    margin = margin,
                    text = "Plain Notes · $pageNumber",
                    palette = palette,
                    scale = 1f
                )
                document.finishPage(page)
            }

            fun startNextPage() {
                finishCurrentPage()
                pageNumber++
                page = document.startPage(
                    PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                )
                canvas = page.canvas
                fillBackground(canvas, pageWidth, pageHeight, palette.background)
                y = margin
            }

            y = drawDocumentHeader(
                canvas = canvas,
                title = title.ifBlank { "Untitled" },
                meta = "${folderName ?: "All"} · ${DateTimeFormatters.formatEditedTimestamp(updatedAt)}",
                margin = margin,
                startY = y,
                contentWidth = contentWidth,
                palette = palette,
                scale = 1f
            )

            for (block in blocks) {
                val neededHeight = measureBlockHeight(
                    block = block,
                    contentWidth = contentWidth,
                    palette = palette,
                    scale = 1f
                )
                if (y + neededHeight > maxY && y > margin + 20f) {
                    startNextPage()
                }
                y = drawBlock(
                    canvas = canvas,
                    block = block,
                    margin = margin,
                    startY = y,
                    contentWidth = contentWidth,
                    maxAvailableHeight = maxY - y,
                    palette = palette,
                    scale = 1f
                )
            }

            finishCurrentPage()
            document.writeTo(outputStream)
        } finally {
            blocks.forEach { if (it is RenderBlock.ImageBlock) it.bitmap?.recycle() }
            document.close()
        }
    }

    suspend fun exportAsImage(
        title: String,
        content: String,
        folderName: String?,
        updatedAt: Long,
        isDarkTheme: Boolean,
        outputStream: OutputStream
    ) = withContext(Dispatchers.IO) {
        val scheme = if (isDarkTheme) DarkPlainColors else LightPlainColors
        val palette = ExportPalette(
            background = scheme.background.toArgb(),
            surface = scheme.surface.toArgb(),
            border = scheme.border.toArgb(),
            text = scheme.onBackground.toArgb(),
            muted = scheme.mutedText.toArgb(),
            primary = scheme.primary.toArgb(),
            onPrimary = scheme.onPrimary.toArgb()
        )

        val scale = 2f
        val width = 1080
        val margin = 72f
        val contentWidth = width - margin * 2f
        val footerHeight = 72f

        val blocks = parseBlocks(content, maxImageWidth = 1080)
        try {
            val headerHeight = measureDocumentHeaderHeight(
                title = title.ifBlank { "Untitled" },
                meta = "${folderName ?: "All"} · ${DateTimeFormatters.formatEditedTimestamp(updatedAt)}",
                contentWidth = contentWidth,
                palette = palette,
                scale = scale
            )
            var bodyHeight = 0f
            for (block in blocks) {
                bodyHeight += measureBlockHeight(
                    block = block,
                    contentWidth = contentWidth,
                    palette = palette,
                    scale = scale
                )
            }

            val totalHeight = (margin + headerHeight + bodyHeight + footerHeight + margin)
                .toInt()
                .coerceIn(720, 12000)

            val bitmap = Bitmap.createBitmap(width, totalHeight, Bitmap.Config.ARGB_8888)
            try {
                val canvas = Canvas(bitmap)
                fillBackground(canvas, width, totalHeight, palette.background)

                var y = drawDocumentHeader(
                    canvas = canvas,
                    title = title.ifBlank { "Untitled" },
                    meta = "${folderName ?: "All"} · ${DateTimeFormatters.formatEditedTimestamp(updatedAt)}",
                    margin = margin,
                    startY = margin,
                    contentWidth = contentWidth,
                    palette = palette,
                    scale = scale
                )

                for (block in blocks) {
                    val remaining = (totalHeight - margin - footerHeight - y).coerceAtLeast(0f)
                    if (remaining <= 0f) break
                    y = drawBlock(
                        canvas = canvas,
                        block = block,
                        margin = margin,
                        startY = y,
                        contentWidth = contentWidth,
                        maxAvailableHeight = remaining,
                        palette = palette,
                        scale = scale
                    )
                }

                drawFooter(
                    canvas = canvas,
                    pageWidth = width.toFloat(),
                    pageHeight = totalHeight.toFloat(),
                    margin = margin,
                    text = "Plain Notes",
                    palette = palette,
                    scale = scale
                )

                bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)
            } finally {
                bitmap.recycle()
            }
        } finally {
            blocks.forEach { if (it is RenderBlock.ImageBlock) it.bitmap?.recycle() }
        }
    }

    private fun parseBlocks(content: String, maxImageWidth: Int): List<RenderBlock> {
        if (content.isBlank()) {
            return listOf(RenderBlock.Paragraph("Empty note"))
        }
        val result = mutableListOf<RenderBlock>()
        var inCodeBlock = false
        for (rawLine in content.split('\n')) {
            val trimmed = rawLine.trimStart()
            val imageMatch = MarkdownFormatter.parseImageLine(trimmed)
            when {
                trimmed.startsWith("```") -> inCodeBlock = !inCodeBlock
                inCodeBlock -> result.add(RenderBlock.CodeLine(rawLine))
                imageMatch != null -> {
                    val (alt, path) = imageMatch
                    val bmp = imageManager.loadBitmap(path, maxDimension = maxImageWidth)
                    result.add(RenderBlock.ImageBlock(alt = alt, path = path, bitmap = bmp))
                }
                trimmed.startsWith("### ") -> result.add(RenderBlock.Heading(3, trimmed.removePrefix("### ")))
                trimmed.startsWith("## ") -> result.add(RenderBlock.Heading(2, trimmed.removePrefix("## ")))
                trimmed.startsWith("# ") -> result.add(RenderBlock.Heading(1, trimmed.removePrefix("# ")))
                trimmed.startsWith("- [ ] ") -> result.add(RenderBlock.Checklist(false, trimmed.drop(6)))
                trimmed.startsWith("- [x] ") || trimmed.startsWith("- [X] ") ->
                    result.add(RenderBlock.Checklist(true, trimmed.drop(6)))
                trimmed.startsWith("- ") || trimmed.startsWith("* ") ->
                    result.add(RenderBlock.Bullet(trimmed.drop(2)))
                trimmed.isEmpty() -> result.add(RenderBlock.Spacer)
                else -> result.add(RenderBlock.Paragraph(rawLine))
            }
        }
        return result
    }

    private fun fillBackground(canvas: Canvas, width: Int, height: Int, color: Int) {
        val paint = Paint().apply { this.color = color }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
    }

    private fun measureDocumentHeaderHeight(
        title: String,
        meta: String,
        contentWidth: Float,
        palette: ExportPalette,
        scale: Float
    ): Float {
        val titleLayout = buildStaticLayout(
            text = title,
            paint = titlePaint(palette, scale),
            width = contentWidth.toInt()
        )
        val metaLayout = buildStaticLayout(
            text = meta,
            paint = metaPaint(palette, scale),
            width = contentWidth.toInt()
        )
        return titleLayout.height + (6f * scale) + metaLayout.height + (16f * scale) + (1f * scale) + (16f * scale)
    }

    private fun drawDocumentHeader(
        canvas: Canvas,
        title: String,
        meta: String,
        margin: Float,
        startY: Float,
        contentWidth: Float,
        palette: ExportPalette,
        scale: Float
    ): Float {
        var y = startY
        val titleLayout = buildStaticLayout(
            text = title,
            paint = titlePaint(palette, scale),
            width = contentWidth.toInt()
        )
        drawLayoutAt(canvas, titleLayout, margin, y)
        y += titleLayout.height + 6f * scale

        val metaLayout = buildStaticLayout(
            text = meta,
            paint = metaPaint(palette, scale),
            width = contentWidth.toInt()
        )
        drawLayoutAt(canvas, metaLayout, margin, y)
        y += metaLayout.height + 14f * scale

        val dividerPaint = Paint().apply {
            color = palette.border
            strokeWidth = 1f * scale
        }
        canvas.drawLine(margin, y, margin + contentWidth, y, dividerPaint)
        y += 18f * scale
        return y
    }

    private fun measureBlockHeight(
        block: RenderBlock,
        contentWidth: Float,
        palette: ExportPalette,
        scale: Float
    ): Float {
        return when (block) {
            is RenderBlock.Heading -> {
                val layout = buildStaticLayout(
                    text = block.text,
                    paint = headingPaint(block.level, palette, scale),
                    width = contentWidth.toInt()
                )
                val topGap = if (block.level == 1) 6f * scale else 4f * scale
                topGap + layout.height + 8f * scale
            }
            is RenderBlock.Paragraph -> {
                val layout = buildStaticLayout(
                    text = buildInlineSpannable(block.text, palette, scale),
                    paint = bodyPaint(palette, scale, muted = false, strike = false),
                    width = contentWidth.toInt()
                )
                layout.height + 8f * scale
            }
            is RenderBlock.Checklist -> {
                val indent = 24f * scale
                val layout = buildStaticLayout(
                    text = buildInlineSpannable(block.text, palette, scale),
                    paint = bodyPaint(palette, scale, muted = block.checked, strike = block.checked),
                    width = (contentWidth - indent).toInt().coerceAtLeast(1)
                )
                maxOf(layout.height.toFloat(), 18f * scale) + 8f * scale
            }
            is RenderBlock.Bullet -> {
                val indent = 16f * scale
                val layout = buildStaticLayout(
                    text = buildInlineSpannable(block.text, palette, scale),
                    paint = bodyPaint(palette, scale, muted = false, strike = false),
                    width = (contentWidth - indent).toInt().coerceAtLeast(1)
                )
                layout.height + 8f * scale
            }
            is RenderBlock.CodeLine -> {
                val boxPad = 10f * scale
                val layout = buildStaticLayout(
                    text = block.text.ifEmpty { " " },
                    paint = codePaint(palette, scale),
                    width = (contentWidth - boxPad * 2f).toInt().coerceAtLeast(1)
                )
                layout.height + 12f * scale + 6f * scale
            }
            is RenderBlock.ImageBlock -> {
                val bmp = block.bitmap
                if (bmp == null || bmp.width <= 0 || bmp.height <= 0) {
                    36f * scale + 10f * scale
                } else {
                    val ratio = bmp.height.toFloat() / bmp.width.toFloat()
                    val drawnHeight = (contentWidth * ratio).coerceAtMost(380f * scale)
                    drawnHeight + 12f * scale
                }
            }
            RenderBlock.Spacer -> 10f * scale
        }
    }

    private fun drawBlock(
        canvas: Canvas,
        block: RenderBlock,
        margin: Float,
        startY: Float,
        contentWidth: Float,
        maxAvailableHeight: Float,
        palette: ExportPalette,
        scale: Float
    ): Float {
        var y = startY
        when (block) {
            is RenderBlock.Heading -> {
                y += if (block.level == 1) 6f * scale else 4f * scale
                val layout = buildStaticLayout(
                    text = block.text,
                    paint = headingPaint(block.level, palette, scale),
                    width = contentWidth.toInt()
                )
                drawLayoutAt(canvas, layout, margin, y)
                y += layout.height + 8f * scale
            }
            is RenderBlock.Paragraph -> {
                val layout = buildStaticLayout(
                    text = buildInlineSpannable(block.text, palette, scale),
                    paint = bodyPaint(palette, scale, muted = false, strike = false),
                    width = contentWidth.toInt()
                )
                drawLayoutAt(canvas, layout, margin, y)
                y += layout.height + 8f * scale
            }
            is RenderBlock.Checklist -> {
                val boxSize = 14f * scale
                val indent = 24f * scale
                val boxTop = y + 3f * scale
                val boxRect = RectF(margin, boxTop, margin + boxSize, boxTop + boxSize)
                val radius = 4f * scale
                if (block.checked) {
                    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = palette.primary
                        style = Paint.Style.FILL
                    }
                    canvas.drawRoundRect(boxRect, radius, radius, fillPaint)
                    val checkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = palette.onPrimary
                        style = Paint.Style.STROKE
                        strokeWidth = 1.6f * scale
                        strokeCap = Paint.Cap.ROUND
                        strokeJoin = Paint.Join.ROUND
                    }
                    canvas.drawLine(
                        margin + boxSize * 0.24f,
                        boxTop + boxSize * 0.52f,
                        margin + boxSize * 0.44f,
                        boxTop + boxSize * 0.72f,
                        checkPaint
                    )
                    canvas.drawLine(
                        margin + boxSize * 0.44f,
                        boxTop + boxSize * 0.72f,
                        margin + boxSize * 0.78f,
                        boxTop + boxSize * 0.30f,
                        checkPaint
                    )
                } else {
                    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = palette.muted
                        style = Paint.Style.STROKE
                        strokeWidth = 1.3f * scale
                    }
                    canvas.drawRoundRect(boxRect, radius, radius, strokePaint)
                }

                val layout = buildStaticLayout(
                    text = buildInlineSpannable(block.text, palette, scale),
                    paint = bodyPaint(palette, scale, muted = block.checked, strike = block.checked),
                    width = (contentWidth - indent).toInt().coerceAtLeast(1)
                )
                drawLayoutAt(canvas, layout, margin + indent, y)
                y += maxOf(layout.height.toFloat(), 18f * scale) + 8f * scale
            }
            is RenderBlock.Bullet -> {
                val bulletPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette.primary
                    style = Paint.Style.FILL
                }
                canvas.drawCircle(margin + 5f * scale, y + 8f * scale, 2.5f * scale, bulletPaint)
                val indent = 16f * scale
                val layout = buildStaticLayout(
                    text = buildInlineSpannable(block.text, palette, scale),
                    paint = bodyPaint(palette, scale, muted = false, strike = false),
                    width = (contentWidth - indent).toInt().coerceAtLeast(1)
                )
                drawLayoutAt(canvas, layout, margin + indent, y)
                y += layout.height + 8f * scale
            }
            is RenderBlock.CodeLine -> {
                val boxPadX = 10f * scale
                val boxPadY = 6f * scale
                val layout = buildStaticLayout(
                    text = block.text.ifEmpty { " " },
                    paint = codePaint(palette, scale),
                    width = (contentWidth - boxPadX * 2f).toInt().coerceAtLeast(1)
                )
                val rect = RectF(
                    margin,
                    y,
                    margin + contentWidth,
                    y + layout.height + boxPadY * 2f
                )
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette.surface
                    style = Paint.Style.FILL
                }
                val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette.border
                    style = Paint.Style.STROKE
                    strokeWidth = 1f * scale
                }
                val radius = 6f * scale
                canvas.drawRoundRect(rect, radius, radius, bgPaint)
                canvas.drawRoundRect(rect, radius, radius, borderPaint)
                drawLayoutAt(canvas, layout, margin + boxPadX, y + boxPadY)
                y += rect.height() + 6f * scale
            }
            is RenderBlock.ImageBlock -> {
                val bmp = block.bitmap
                if (bmp == null || bmp.width <= 0 || bmp.height <= 0) {
                    val rect = RectF(margin, y, margin + contentWidth, y + 36f * scale)
                    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = palette.border
                        style = Paint.Style.STROKE
                        strokeWidth = 1f * scale
                    }
                    canvas.drawRoundRect(rect, 8f * scale, 8f * scale, borderPaint)
                    val layout = buildStaticLayout(
                        text = block.alt.ifBlank { "Image unavailable" },
                        paint = metaPaint(palette, scale),
                        width = (contentWidth - 20f * scale).toInt().coerceAtLeast(1)
                    )
                    drawLayoutAt(canvas, layout, margin + 10f * scale, y + 10f * scale)
                    y += rect.height() + 10f * scale
                } else {
                    val maxImgHeight = minOf(380f * scale, (maxAvailableHeight - 12f * scale).coerceAtLeast(120f * scale))
                    val widthScale = contentWidth / bmp.width.toFloat()
                    val heightScale = maxImgHeight / bmp.height.toFloat()
                    val drawScale = minOf(widthScale, heightScale)
                    val drawW = bmp.width * drawScale
                    val drawH = bmp.height * drawScale

                    val rect = RectF(margin, y, margin + drawW, y + drawH)
                    val radius = 10f * scale
                    val clipPath = Path().apply {
                        addRoundRect(rect, radius, radius, Path.Direction.CW)
                    }
                    val saveCount = canvas.save()
                    canvas.clipPath(clipPath)
                    canvas.drawBitmap(bmp, null, rect, Paint(Paint.FILTER_BITMAP_FLAG))
                    canvas.restoreToCount(saveCount)

                    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = palette.border
                        style = Paint.Style.STROKE
                        strokeWidth = 1f * scale
                    }
                    canvas.drawRoundRect(rect, radius, radius, borderPaint)
                    y += drawH + 12f * scale
                }
            }
            RenderBlock.Spacer -> y += 10f * scale
        }
        return y
    }

    private fun drawFooter(
        canvas: Canvas,
        pageWidth: Float,
        pageHeight: Float,
        margin: Float,
        text: String,
        palette: ExportPalette,
        scale: Float
    ) {
        val lineY = pageHeight - margin - 20f * scale
        val borderPaint = Paint().apply {
            color = palette.border
            strokeWidth = 1f * scale
        }
        canvas.drawLine(margin, lineY, pageWidth - margin, lineY, borderPaint)
        val layout = buildStaticLayout(
            text = text,
            paint = metaPaint(palette, scale),
            width = (pageWidth - margin * 2f).toInt().coerceAtLeast(1)
        )
        drawLayoutAt(canvas, layout, margin, lineY + 6f * scale)
    }

    private fun buildInlineSpannable(raw: String, palette: ExportPalette, scale: Float): CharSequence {
        val builder = SpannableStringBuilder()
        var i = 0
        while (i < raw.length) {
            when {
                raw.startsWith("**", i) -> {
                    val end = raw.indexOf("**", i + 2)
                    if (end != -1) {
                        val start = builder.length
                        builder.append(raw.substring(i + 2, end))
                        builder.setSpan(
                            StyleSpan(Typeface.BOLD),
                            start,
                            builder.length,
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                        )
                        i = end + 2
                    } else {
                        builder.append(raw[i])
                        i++
                    }
                }
                raw[i] == '*' -> {
                    val end = raw.indexOf('*', i + 1)
                    if (end != -1) {
                        val start = builder.length
                        builder.append(raw.substring(i + 1, end))
                        builder.setSpan(
                            StyleSpan(Typeface.ITALIC),
                            start,
                            builder.length,
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                        )
                        i = end + 1
                    } else {
                        builder.append(raw[i])
                        i++
                    }
                }
                raw[i] == '`' -> {
                    val end = raw.indexOf('`', i + 1)
                    if (end != -1) {
                        val start = builder.length
                        builder.append(raw.substring(i + 1, end))
                        builder.setSpan(
                            CustomTypefaceSpan(monoTypeface),
                            start,
                            builder.length,
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                        )
                        builder.setSpan(
                            ForegroundColorSpan(palette.primary),
                            start,
                            builder.length,
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                        )
                        builder.setSpan(
                            BackgroundColorSpan(palette.surface),
                            start,
                            builder.length,
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                        )
                        i = end + 1
                    } else {
                        builder.append(raw[i])
                        i++
                    }
                }
                else -> {
                    builder.append(raw[i])
                    i++
                }
            }
        }
        return builder
    }

    private fun titlePaint(palette: ExportPalette, scale: Float): TextPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(interTypeface, Typeface.BOLD)
            textSize = 22f * scale
            color = palette.text
        }

    private fun metaPaint(palette: ExportPalette, scale: Float): TextPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = monoTypeface
            textSize = 10.5f * scale
            color = palette.muted
        }

    private fun headingPaint(level: Int, palette: ExportPalette, scale: Float): TextPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(interTypeface, Typeface.BOLD)
            textSize = when (level) {
                1 -> 19f * scale
                2 -> 16f * scale
                else -> 13.5f * scale
            }
            color = palette.text
        }

    private fun bodyPaint(palette: ExportPalette, scale: Float, muted: Boolean, strike: Boolean): TextPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = interTypeface
            textSize = 12.5f * scale
            color = if (muted) palette.muted else palette.text
            isStrikeThruText = strike
        }

    private fun codePaint(palette: ExportPalette, scale: Float): TextPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = monoTypeface
            textSize = 11f * scale
            color = palette.text
        }

    private fun buildStaticLayout(text: CharSequence, paint: TextPaint, width: Int): StaticLayout {
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(1))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(2f, 1.15f)
            .setIncludePad(false)
            .build()
    }

    private fun drawLayoutAt(canvas: Canvas, layout: StaticLayout, x: Float, y: Float) {
        val save = canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restoreToCount(save)
    }

    private class CustomTypefaceSpan(private val customTypeface: Typeface) : MetricAffectingSpan() {
        override fun updateDrawState(tp: TextPaint) {
            tp.typeface = customTypeface
        }

        override fun updateMeasureState(textPaint: TextPaint) {
            textPaint.typeface = customTypeface
        }
    }
}
