package com.dayspace.app.data.storage

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

data class SavedImageResult(
    val absolutePath: String,
    val aspectRatio: Float
)

class LocalImageStorage(private val context: Context) {
    val imagesDir: File
        get() = File(context.filesDir, "dayspace_images").apply {
            if (!exists()) mkdirs()
        }

    suspend fun importFromUri(uri: Uri): SavedImageResult? = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = "img_${UUID.randomUUID()}.jpg"
            val destFile = File(imagesDir, fileName)

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            val boundsStream = context.contentResolver.openInputStream(uri) ?: return@withContext null
            boundsStream.use { input ->
                BitmapFactory.decodeStream(input, null, bounds)
            }

            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    destFile.outputStream().use { output -> input.copyTo(output) }
                } ?: return@withContext null
                return@withContext SavedImageResult(destFile.absolutePath, 0.8f)
            }

            val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, MAX_DIMENSION)
            val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input, null, decodeOptions)
            } ?: return@withContext null

            val maxSide = max(decoded.width, decoded.height)
            val finalBitmap = if (maxSide > MAX_DIMENSION) {
                val scale = MAX_DIMENSION.toFloat() / maxSide.toFloat()
                val targetW = (decoded.width * scale).roundToInt().coerceAtLeast(1)
                val targetH = (decoded.height * scale).roundToInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else {
                decoded
            }

            val ratio = (finalBitmap.width.toFloat() / finalBitmap.height.toFloat()).coerceIn(0.55f, 1.8f)
            destFile.outputStream().use { out ->
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            }
            finalBitmap.recycle()

            SavedImageResult(destFile.absolutePath, ratio)
        }.onFailure {
            android.util.Log.e("LocalImageStorage", "importFromUri failed for $uri", it)
        }.getOrNull()
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        var halfW = width / 2
        var halfH = height / 2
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
        private const val MAX_DIMENSION = 1920
        private const val JPEG_QUALITY = 85
    }
}
