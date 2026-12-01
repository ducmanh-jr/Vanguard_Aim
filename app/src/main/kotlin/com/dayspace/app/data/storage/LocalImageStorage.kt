package com.dayspace.app.data.storage

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

data class SavedImageResult(
    val absolutePath: String,
    val aspectRatio: Float,
    val capturedAtMillis: Long = System.currentTimeMillis()
)

data class ImageCropSpec(
    val aspectRatio: Float? = null, // null = keep original ratio; otherwise width/height (1f, 0.8f, 16f/9f)
    val panXFraction: Float = 0f,   // -1f..1f
    val panYFraction: Float = 0f,   // -1f..1f
    val zoom: Float = 1f            // 1f..4f
) {
    val isIdentity: Boolean
        get() = aspectRatio == null && zoom <= 1.001f &&
            kotlin.math.abs(panXFraction) < 0.001f && kotlin.math.abs(panYFraction) < 0.001f
}

data class CropPixelRect(
    val left: Int,
    val top: Int,
    val width: Int,
    val height: Int
)

fun computeCropPixelRect(
    srcWidth: Int,
    srcHeight: Int,
    spec: ImageCropSpec
): CropPixelRect {
    if (srcWidth <= 0 || srcHeight <= 0) return CropPixelRect(0, 0, srcWidth.coerceAtLeast(1), srcHeight.coerceAtLeast(1))
    val srcRatio = srcWidth.toFloat() / srcHeight.toFloat()
    val targetRatio = (spec.aspectRatio ?: srcRatio).coerceIn(0.25f, 4f)
    val (fitW, fitH) = if (srcRatio > targetRatio) {
        (srcHeight * targetRatio) to srcHeight.toFloat()
    } else {
        srcWidth.toFloat() to (srcWidth / targetRatio)
    }
    val zoom = spec.zoom.coerceIn(1f, 4f)
    val cropW = (fitW / zoom).roundToInt().coerceIn(1, srcWidth)
    val cropH = (fitH / zoom).roundToInt().coerceIn(1, srcHeight)
    val slackX = (srcWidth - cropW) / 2f
    val slackY = (srcHeight - cropH) / 2f
    val centerX = srcWidth / 2f - spec.panXFraction.coerceIn(-1f, 1f) * slackX
    val centerY = srcHeight / 2f - spec.panYFraction.coerceIn(-1f, 1f) * slackY
    val left = (centerX - cropW / 2f).roundToInt().coerceIn(0, (srcWidth - cropW).coerceAtLeast(0))
    val top = (centerY - cropH / 2f).roundToInt().coerceIn(0, (srcHeight - cropH).coerceAtLeast(0))
    return CropPixelRect(left = left, top = top, width = cropW, height = cropH)
}

class LocalImageStorage(private val context: Context) {
    val imagesDir: File
        get() = File(context.filesDir, "dayspace_images").apply {
            if (!exists()) mkdirs()
        }

    suspend fun importFromUri(uri: Uri, cropSpec: ImageCropSpec? = null): SavedImageResult? = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = "img_${UUID.randomUUID()}.jpg"
            val destFile = File(imagesDir, fileName)

            val (exifRotation, exifCapturedAt) = readExifMetadata(uri)
            val capturedAtMillis = exifCapturedAt ?: readContentTimestampMillis(uri) ?: System.currentTimeMillis()

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            val boundsStream = context.contentResolver.openInputStream(uri) ?: return@withContext null
            boundsStream.use { input ->
                BitmapFactory.decodeStream(input, null, bounds)
            }

            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    destFile.outputStream().use { output -> input.copyTo(output) }
                } ?: return@withContext null
                return@withContext SavedImageResult(destFile.absolutePath, 0.8f, capturedAtMillis)
            }

            val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, MAX_DIMENSION)
            val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input, null, decodeOptions)
            } ?: return@withContext null

            val uprightBitmap = rotateBitmapIfNeeded(decoded, exifRotation)
            val croppedBitmap = if (cropSpec != null && !cropSpec.isIdentity) {
                val rect = computeCropPixelRect(uprightBitmap.width, uprightBitmap.height, cropSpec)
                Bitmap.createBitmap(uprightBitmap, rect.left, rect.top, rect.width, rect.height).also {
                    if (it !== uprightBitmap) uprightBitmap.recycle()
                }
            } else {
                uprightBitmap
            }

            val maxSide = max(croppedBitmap.width, croppedBitmap.height)
            val finalBitmap = if (maxSide > MAX_DIMENSION) {
                val scale = MAX_DIMENSION.toFloat() / maxSide.toFloat()
                val targetW = (croppedBitmap.width * scale).roundToInt().coerceAtLeast(1)
                val targetH = (croppedBitmap.height * scale).roundToInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(croppedBitmap, targetW, targetH, true).also {
                    if (it !== croppedBitmap) croppedBitmap.recycle()
                }
            } else {
                croppedBitmap
            }

            // Store true un-clamped aspect ratio (width / height) for accurate Pin Detail & Masonry clamping
            val rawRatio = (finalBitmap.width.toFloat() / finalBitmap.height.toFloat()).coerceAtLeast(0.1f)
            destFile.outputStream().use { out ->
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            }
            finalBitmap.recycle()

            SavedImageResult(destFile.absolutePath, rawRatio, capturedAtMillis)
        }.onFailure {
            android.util.Log.e("LocalImageStorage", "importFromUri failed for $uri", it)
        }.getOrNull()
    }

    suspend fun cropSavedFile(sourcePath: String, cropSpec: ImageCropSpec): SavedImageResult? = withContext(Dispatchers.IO) {
        if (cropSpec.isIdentity) return@withContext null
        runCatching {
            val srcFile = File(sourcePath)
            if (!srcFile.exists()) return@withContext null
            val decoded = BitmapFactory.decodeFile(srcFile.absolutePath) ?: return@withContext null
            val rect = computeCropPixelRect(decoded.width, decoded.height, cropSpec)
            val cropped = Bitmap.createBitmap(decoded, rect.left, rect.top, rect.width, rect.height).also {
                if (it !== decoded) decoded.recycle()
            }
            val destFile = File(imagesDir, "img_${UUID.randomUUID()}.jpg")
            val rawRatio = (cropped.width.toFloat() / cropped.height.toFloat()).coerceAtLeast(0.1f)
            destFile.outputStream().use { out ->
                cropped.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            }
            cropped.recycle()
            SavedImageResult(destFile.absolutePath, rawRatio)
        }.onFailure {
            android.util.Log.e("LocalImageStorage", "cropSavedFile failed for $sourcePath", it)
        }.getOrNull()
    }

    private fun readExifMetadata(uri: Uri): Pair<Int, Long?> {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val exif = ExifInterface(input)
                val rotation = when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270
                    else -> 0
                }
                val dateStr = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
                    ?: exif.getAttribute(ExifInterface.TAG_DATETIME_DIGITIZED)
                    ?: exif.getAttribute(ExifInterface.TAG_DATETIME)
                val millis = parseExifDateMillis(dateStr)
                rotation to millis
            } ?: (0 to null)
        }.getOrDefault(0 to null)
    }

    private fun parseExifDateMillis(dateStr: String?): Long? {
        if (dateStr.isNullOrBlank()) return null
        return runCatching {
            val ldt = LocalDateTime.parse(dateStr.trim(), EXIF_DATE_FORMATTER)
            ldt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        }.getOrNull()
    }

    private fun readContentTimestampMillis(uri: Uri): Long? {
        return runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(
                    MediaStore.Images.Media.DATE_TAKEN,
                    DocumentsContract.Document.COLUMN_LAST_MODIFIED,
                    MediaStore.MediaColumns.DATE_MODIFIED
                ),
                null,
                null,
                null
            )?.use { cursor ->
                if (!cursor.moveToFirst()) return@use null
                val dateTakenIdx = cursor.getColumnIndex(MediaStore.Images.Media.DATE_TAKEN)
                if (dateTakenIdx >= 0 && !cursor.isNull(dateTakenIdx)) {
                    val v = cursor.getLong(dateTakenIdx)
                    if (v > 0L) return@use v
                }
                val docModIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
                if (docModIdx >= 0 && !cursor.isNull(docModIdx)) {
                    val v = cursor.getLong(docModIdx)
                    if (v > 0L) return@use v
                }
                val dateModIdx = cursor.getColumnIndex(MediaStore.MediaColumns.DATE_MODIFIED)
                if (dateModIdx >= 0 && !cursor.isNull(dateModIdx)) {
                    val sec = cursor.getLong(dateModIdx)
                    if (sec > 0L) return@use sec * 1000L
                }
                null
            }
        }.getOrNull()
    }

    private fun rotateBitmapIfNeeded(bitmap: Bitmap, degrees: Int): Bitmap {
        if (degrees == 0) return bitmap
        val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true).also {
            if (it !== bitmap) bitmap.recycle()
        }
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        val halfW = width / 2
        val halfH = height / 2
        while ((halfW / inSampleSize) >= maxDim && (halfH / inSampleSize) >= maxDim) {
            inSampleSize *= 2
        }
        return inSampleSize
    }

    suspend fun deleteFile(path: String) = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(path)
            if (file.exists() && file.parentFile?.name == "dayspace_images") {
                file.delete()
            }
        }
    }

    suspend fun clearAllImages() = withContext(Dispatchers.IO) {
        runCatching {
            imagesDir.listFiles()?.forEach { it.delete() }
            File(context.cacheDir, "camera_cache").deleteRecursively()
        }
    }

    suspend fun clearCameraCache() = withContext(Dispatchers.IO) {
        runCatching {
            File(context.cacheDir, "camera_cache").listFiles()?.forEach { it.delete() }
        }
    }

    suspend fun cleanupOrphanFiles(referencedPaths: Set<String>): Int = withContext(Dispatchers.IO) {
        var deleted = 0
        runCatching {
            imagesDir.listFiles()?.forEach { file ->
                if (file.isFile && file.absolutePath !in referencedPaths) {
                    if (file.delete()) deleted++
                }
            }
        }
        deleted
    }

    fun calculateStorageBytes(): Long {
        return imagesDir.listFiles()?.sumOf { it.length() } ?: 0L
    }

    companion object {
        private const val MAX_DIMENSION = 1600
        private const val JPEG_QUALITY = 86
        private val EXIF_DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy:MM:dd HH:mm:ss")
    }
}
