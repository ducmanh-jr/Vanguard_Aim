package com.dayspace.app.presentation.screens.photos

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.dayspace.app.data.database.CollectionImageEntity
import java.io.File

/**
 * Display ratio on the 2-column Pinterest Masonry grid:
 * Clamps extreme tall (<0.50) and extreme wide (>1.65) images while preserving
 * natural portrait, square, and standard landscape proportions.
 */
fun CollectionImageEntity.masonryDisplayRatio(): Float = aspectRatio.coerceIn(0.50f, 1.65f)

fun CollectionImageEntity.allCollectionIds(): Set<Long> {
    val extras = extraCollectionIds
        .split(",")
        .mapNotNull { it.trim().toLongOrNull() }
    return buildSet {
        collectionId?.let { add(it) }
        addAll(extras)
    }
}

fun CollectionImageEntity.belongsToBoard(boardId: Long): Boolean = boardId in allCollectionIds()

fun CollectionImageEntity.withUpdatedBoards(boardIds: Set<Long>): CollectionImageEntity {
    val ordered = boardIds.toList().sorted()
    val primary = ordered.firstOrNull()
    val extras = if (ordered.size > 1) ordered.drop(1).joinToString(",") else ""
    return copy(collectionId = primary, extraCollectionIds = extras)
}

fun CollectionImageEntity.withToggledBoard(boardId: Long): CollectionImageEntity {
    val current = allCollectionIds().toMutableSet()
    if (!current.add(boardId)) {
        current.remove(boardId)
    }
    return withUpdatedBoards(current)
}

fun CollectionImageEntity.parsedTags(): List<String> =
    tags.split(",", "#")
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .distinct()

fun shareImageFile(context: Context, localPath: String, title: String) {
    val file = File(localPath)
    if (!file.exists()) return
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "image/jpeg"
        putExtra(Intent.EXTRA_STREAM, uri)
        if (title.isNotBlank()) putExtra(Intent.EXTRA_TEXT, title)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Chia sẻ ảnh"))
}
