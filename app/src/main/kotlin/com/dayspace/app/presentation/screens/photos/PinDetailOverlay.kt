package com.dayspace.app.presentation.screens.photos

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dayspace.app.data.database.CollectionEntity
import com.dayspace.app.data.database.CollectionImageEntity
import com.dayspace.app.ui.components.DaySpaceSafeImage
import com.dayspace.app.ui.theme.DaySpaceTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PinDetailOverlay(
    pin: CollectionImageEntity,
    allImages: List<CollectionImageEntity>,
    collections: List<CollectionEntity>,
    isEnglish: Boolean,
    onBack: () -> Unit,
    onUpdateImage: (CollectionImageEntity) -> Unit,
    onDeleteImage: (CollectionImageEntity) -> Unit,
    onOpenSaveToBoard: (CollectionImageEntity) -> Unit,
    onSelectRelatedPin: (CollectionImageEntity) -> Unit,
    onTagClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var menuExpanded by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }

    // Zoom state
    var scale by remember(pin.id) { mutableFloatStateOf(1f) }
    var offset by remember(pin.id) { mutableStateOf(Offset.Zero) }

    val pinBoards = remember(collections, pin.collectionId, pin.extraCollectionIds) {
        val ids = pin.allCollectionIds()
        collections.filter { it.id in ids }
    }
    val pinTags = remember(pin.tags) { pin.parsedTags() }

    val relatedPins = remember(allImages, pin.id, pin.collectionId, pin.extraCollectionIds, pin.tags) {
        val myBoards = pin.allCollectionIds()
        val myTags = pinTags.map { it.lowercase() }.toSet()
        allImages
            .filter { it.id != pin.id }
            .sortedByDescending { other ->
                val sharedBoards = other.allCollectionIds().intersect(myBoards).size * 3
                val sharedTags = other.parsedTags().count { it.lowercase() in myTags } * 2
                sharedBoards + sharedTags
            }
            .take(10)
    }

    val detailRatio = pin.aspectRatio.coerceIn(0.40f, 2.50f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 96.dp)
        ) {
            // 1. Full-width Pin Image with Pinch-to-Zoom & Double-tap
            item(key = "detail_image_${pin.id}") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .clipToBounds()
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    DaySpaceSafeImage(
                        path = pin.localFilePath,
                        contentDescription = pin.title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(detailRatio)
                            .pointerInput(pin.id) {
                                detectTapGestures(
                                    onDoubleTap = {
                                        if (scale > 1.05f) {
                                            scale = 1f
                                            offset = Offset.Zero
                                        } else {
                                            scale = 2.2f
                                        }
                                    }
                                )
                            }
                            .pointerInput(pin.id) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    val nextScale = (scale * zoom).coerceIn(1f, 3.5f)
                                    scale = nextScale
                                    offset = if (nextScale > 1.01f) {
                                        offset + pan
                                    } else {
                                        Offset.Zero
                                    }
                                }
                            }
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                translationX = offset.x,
                                translationY = offset.y
                            )
                    )

                    // Floating Back & More buttons
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.50f))
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                    ) {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.50f))
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreHoriz,
                                contentDescription = "More",
                                tint = Color.White
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(if (isEnglish) "Edit info" else "Sửa thông tin") },
                                leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    showEditDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(if (isEnglish) "Delete pin" else "Xóa ảnh", color = MaterialTheme.colorScheme.error) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Filled.DeleteOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onDeleteImage(pin)
                                }
                            )
                        }
                    }
                }
            }

            // 2. Pinterest Action Bar (Heart, Share, Save to Board)
            item(key = "detail_actions") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { onUpdateImage(pin.copy(isFavorite = !pin.isFavorite)) }
                    ) {
                        Icon(
                            imageVector = if (pin.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (pin.isFavorite) Color(0xFFFF4D6D) else DaySpaceTheme.colors.textPrimary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    IconButton(
                        onClick = { shareImageFile(context, pin.localFilePath, pin.title) }
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Share",
                            tint = DaySpaceTheme.colors.textPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    IconButton(onClick = { showEditDialog = true }) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Edit",
                            tint = DaySpaceTheme.colors.textPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Button(
                        onClick = { onOpenSaveToBoard(pin) },
                        shape = RoundedCornerShape(24.dp),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = if (pinBoards.isNotEmpty()) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (pinBoards.isNotEmpty()) {
                                pinBoards.first().name
                            } else {
                                if (isEnglish) "Save" else "Lưu vào Bảng"
                            },
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // 3. Pin Info, Tags, Boards
            item(key = "detail_info") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (pin.title.isNotBlank()) {
                        Text(
                            text = pin.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = DaySpaceTheme.colors.textPrimary
                        )
                    }
                    if (pin.description.isNotBlank()) {
                        Text(
                            text = pin.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = DaySpaceTheme.colors.textSecondary
                        )
                    }
                    if (pinBoards.isNotEmpty()) {
                        Text(
                            text = (if (isEnglish) "Boards: " else "Thuộc Bảng: ") +
                                pinBoards.joinToString(", ") { it.name },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    if (pinTags.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pinTags.forEach { tag ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = DaySpaceTheme.colors.surfaceSubtle,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { onTagClick(tag) }
                                ) {
                                    Text(
                                        text = "#$tag",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = DaySpaceTheme.colors.textPrimary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Related Pins 2-column Masonry Grid
            if (relatedPins.isNotEmpty()) {
                item(key = "detail_related_header") {
                    Spacer(modifier = Modifier.height(18.dp))
                    HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
                    Text(
                        text = if (isEnglish) "More like this" else "Ghim liên quan",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = DaySpaceTheme.colors.textPrimary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                    )
                }

                // Render 2-column staggered-like pairs cleanly inside LazyColumn
                val leftCol = relatedPins.filterIndexed { i, _ -> i % 2 == 0 }
                val rightCol = relatedPins.filterIndexed { i, _ -> i % 2 == 1 }
                item(key = "detail_related_grid") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            leftCol.forEach { related ->
                                PinterestPinCard(
                                    image = related,
                                    isSelectionMode = false,
                                    isSelected = false,
                                    isEnglish = isEnglish,
                                    onClick = { onSelectRelatedPin(related) },
                                    onLongClick = { onOpenSaveToBoard(related) },
                                    onSaveToBoard = { onOpenSaveToBoard(related) },
                                    onToggleFavorite = { onUpdateImage(related.copy(isFavorite = !related.isFavorite)) },
                                    onShare = { shareImageFile(context, related.localFilePath, related.title) },
                                    onEdit = { onSelectRelatedPin(related) },
                                    onDelete = { onDeleteImage(related) }
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rightCol.forEach { related ->
                                PinterestPinCard(
                                    image = related,
                                    isSelectionMode = false,
                                    isSelected = false,
                                    isEnglish = isEnglish,
                                    onClick = { onSelectRelatedPin(related) },
                                    onLongClick = { onOpenSaveToBoard(related) },
                                    onSaveToBoard = { onOpenSaveToBoard(related) },
                                    onToggleFavorite = { onUpdateImage(related.copy(isFavorite = !related.isFavorite)) },
                                    onShare = { shareImageFile(context, related.localFilePath, related.title) },
                                    onEdit = { onSelectRelatedPin(related) },
                                    onDelete = { onDeleteImage(related) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditDialog) {
        var title by remember(pin.id) { mutableStateOf(pin.title) }
        var desc by remember(pin.id) { mutableStateOf(pin.description) }
        var tags by remember(pin.id) { mutableStateOf(pin.tags) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text(if (isEnglish) "Edit pin" else "Sửa thông tin Ghim") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(if (isEnglish) "Title" else "Tiêu đề") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text(if (isEnglish) "Caption" else "Chú thích") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = tags,
                        onValueChange = { tags = it },
                        label = { Text(if (isEnglish) "Tags (comma separated)" else "Thẻ (phân cách bằng dấu phẩy)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateImage(
                            pin.copy(
                                title = title.trim(),
                                description = desc.trim(),
                                tags = tags.trim()
                            )
                        )
                        showEditDialog = false
                    }
                ) { Text(if (isEnglish) "Save" else "Lưu") }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) {
                    Text(if (isEnglish) "Cancel" else "Hủy")
                }
            }
        )
    }
}
