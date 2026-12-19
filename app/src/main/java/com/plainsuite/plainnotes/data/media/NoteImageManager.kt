package com.plainsuite.plainnotes.data.media

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class NoteImageManager(private val context: Context) {

    private val imagesDir: File
        get() = File(context.filesDir, IMAGE_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }

    fun resolveImageFile(relativePath: String): File? {
        if (!relativePath.startsWith("$IMAGE_DIR_NAME/")) return null
        val fileName = relativePath.removePrefix("$IMAGE_DIR_NAME/")
        if (fileName.isEmpty() || fileName.contains('/') || fileName.contains('\\') || fileName == "..") {
            return null
        }
        val file = File(imagesDir, fileName)
        return if (file.exists() && file.isFile) file else null
    }

    suspend fun importFromUri(contentResolver: ContentResolver, uri: Uri): String? =
        withContext(Dispatchers.IO) {
            val mimeType = contentResolver.getType(uri).orEmpty()
            val orientation = readExifOrientation(contentResolver, uri)

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

            val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, MAX_DIMENSION)
            val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            } ?: return@withContext null

            val oriented = applyExifOrientation(decoded, orientation)
            val finalBitmap = scaleDownIfNeeded(oriented, MAX_DIMENSION)

            val usePng = mimeType.equals("image/png", ignoreCase = true) && finalBitmap.hasAlpha()
            val extension = if (usePng) "png" else "jpg"
            val format = if (usePng) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
            val quality = if (usePng) 100 else 90

            val fileName = "img_${UUID.randomUUID()}.$extension"
            val destFile = File(imagesDir, fileName)
            FileOutputStream(destFile).use { out ->
                finalBitmap.compress(format, quality, out)
            }

            if (finalBitmap !== oriented) finalBitmap.recycle()
            if (oriented !== decoded) oriented.recycle()
            decoded.recycle()

            "$IMAGE_DIR_NAME/$fileName"
        }

    fun loadBitmap(relativePath: String, maxDimension: Int = 1600): Bitmap? {
        val file = resolveImageFile(relativePath) ?: return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDimension)
        }
        return BitmapFactory.decodeFile(file.absolutePath, decodeOptions)
    }

    fun saveRawImageBytes(fileName: String, bytes: ByteArray): String? {
        val cleanName = fileName.substringAfterLast('/').substringAfterLast('\\').trim()
        if (cleanName.isEmpty() || cleanName.startsWith(".") || cleanName.contains("..")) return null
        if (!isSupportedImageName(cleanName)) return null
        val destFile = File(imagesDir, cleanName)
        FileOutputStream(destFile).use { out ->
            out.write(bytes)
        }
        return "$IMAGE_DIR_NAME/$cleanName"
    }

    fun deleteIfExists(relativePath: String) {
        resolveImageFile(relativePath)?.delete()
    }

    private fun readExifOrientation(contentResolver: ContentResolver, uri: Uri): Int {
        return runCatching {
            contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            }
        }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val maxSide = maxOf(bitmap.width, bitmap.height)
        if (maxSide <= maxDimension) return bitmap
        val ratio = maxDimension.toFloat() / maxSide.toFloat()
        val targetWidth = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val targetHeight = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetWidth, targetHeight, true)
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDimension: Int): Int {
        var inSampleSize = 1
        while (width / inSampleSize > maxDimension || height / inSampleSize > maxDimension) {
            inSampleSize *= 2
        }
        return inSampleSize
    }

    companion object {
        const val IMAGE_DIR_NAME = "note_images"
        private const val MAX_DIMENSION = 2048
        private val IMAGE_REGEX = Regex("""!\[[^\]]*\]\((note_images/[^)\s]+)\)""")

        fun extractImagePaths(markdown: String): List<String> {
            return IMAGE_REGEX.findAll(markdown)
                .map { it.groupValues[1] }
                .distinct()
                .toList()
        }

        fun isSupportedImageName(name: String): Boolean {
            val lower = name.lowercase()
            return lower.endsWith(".jpg") ||
                lower.endsWith(".jpeg") ||
                lower.endsWith(".png") ||
                lower.endsWith(".webp")
        }
    }
}
