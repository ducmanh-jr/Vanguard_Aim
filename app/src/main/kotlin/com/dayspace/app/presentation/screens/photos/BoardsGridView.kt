package com.dayspace.app.presentation.screens.photos

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PhotoAlbum
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dayspace.app.data.database.CollectionEntity
import com.dayspace.app.data.database.CollectionImageEntity
import com.dayspace.app.ui.components.DaySpaceSafeImage
import com.dayspace.app.ui.theme.DaySpaceTheme

@Composable
fun BoardsGridView(
    collections: List<CollectionEntity>,
    allImages: List<CollectionImageEntity>,
    isEnglish: Boolean,
    selectedBoardIds: Set<Long> = emptySet(),
    isBoardSelectionMode: Boolean = false,
    onBoardClick: (CollectionEntity) -> Unit,
    onBoardLongClick: (CollectionEntity) -> Unit = {},
    onCreateBoardClick: () -> Unit,
    onUploadFolderClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 6.dp, end = 6.dp, top = 8.dp, bottom = 110.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        items(collections, key = { "board_${it.id}" }) { board ->
            val boardImages = remember(allImages, board.id) {
                allImages.filter { it.belongsToBoard(board.id) }
            }
            BoardCollageCard(
                board = board,
                images = boardImages,
                isEnglish = isEnglish,
                isSelectionMode = isBoardSelectionMode,
                isSelected = board.id in selectedBoardIds,
                onClick = { onBoardClick(board) },
                onLongClick = { onBoardLongClick(board) }
            )
        }

        item(key = "board_create_new") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onCreateBoardClick)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.35f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(DaySpaceTheme.colors.surfaceSubtle)
                        .border(
                            width = 1.dp,
                            color = DaySpaceTheme.colors.divider,
                            shape = RoundedCornerShape(16.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(34.dp)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isEnglish) "Create board" else "Tạo bảng mới",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        item(key = "board_upload_folder") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onUploadFolderClick)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.35f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                            shape = RoundedCornerShape(16.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.CreateNewFolder,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(34.dp)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isEnglish) "Upload folder" else "Tải thư mục lên",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = if (isEnglish) "Auto-create board" else "Tự tạo Bảng từ ảnh",
                    style = MaterialTheme.typography.bodySmall,
                    color = DaySpaceTheme.colors.textSecondary
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BoardCollageCard(
    board: CollectionEntity,
    images: List<CollectionImageEntity>,
    isEnglish: Boolean,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.35f)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(
                    width = if (isSelected) 2.5.dp else 0.5.dp,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        DaySpaceTheme.colors.divider.copy(alpha = 0.25f)
                    },
                    shape = RoundedCornerShape(14.dp)
                )
        ) {
            when {
                images.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PhotoAlbum,
                            contentDescription = null,
                            tint = DaySpaceTheme.colors.textSecondary,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
                images.size == 1 -> {
                    DaySpaceSafeImage(
                        path = images[0].localFilePath,
                        contentDescription = board.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                images.size == 2 -> {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        DaySpaceSafeImage(
                            path = images[0].localFilePath,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        DaySpaceSafeImage(
                            path = images[1].localFilePath,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                }
                else -> {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        DaySpaceSafeImage(
                            path = images[0].localFilePath,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .weight(2f)
                                .fillMaxHeight()
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            DaySpaceSafeImage(
                                path = images[1].localFilePath,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            )
                            DaySpaceSafeImage(
                                path = images[2].localFilePath,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            )
                        }
                    }
                }
            }

            if (isSelectionMode) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primary
                            else Color.Black.copy(alpha = 0.45f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isSelected) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = board.name,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = DaySpaceTheme.colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = if (isEnglish) "${images.size} pins" else "${images.size} ghim",
            style = MaterialTheme.typography.bodySmall,
            color = DaySpaceTheme.colors.textSecondary
        )
    }
}

@Composable
fun BoardDetailView(
    board: CollectionEntity,
    images: List<CollectionImageEntity>,
    isEnglish: Boolean,
    selectedIds: Set<Long>,
    isSelectionMode: Boolean,
    onBack: () -> Unit,
    onEditBoard: () -> Unit,
    onAddPhotosToBoard: () -> Unit,
    onPinClick: (CollectionImageEntity) -> Unit,
    onPinLongClick: (CollectionImageEntity) -> Unit,
    onSaveToBoard: (CollectionImageEntity) -> Unit,
    onToggleFavorite: (CollectionImageEntity) -> Unit,
    onTogglePin: (CollectionImageEntity) -> Unit = {},
    onSharePin: (CollectionImageEntity) -> Unit,
    onEditPin: (CollectionImageEntity) -> Unit,
    onDeletePin: (CollectionImageEntity) -> Unit,
    onReportPinRect: ((Long, Rect) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = board.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = DaySpaceTheme.colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val sub = buildString {
                    append(if (isEnglish) "${images.size} pins" else "${images.size} ghim")
                    if (board.description.isNotBlank()) {
                        append(" · ")
                        append(board.description)
                    }
                }
                Text(
                    text = sub,
                    style = MaterialTheme.typography.bodySmall,
                    color = DaySpaceTheme.colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onAddPhotosToBoard) {
                Icon(
                    Icons.Filled.AddPhotoAlternate,
                    contentDescription = "Add photos",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = onEditBoard) {
                Icon(
                    Icons.Filled.Edit,
                    contentDescription = "Edit board",
                    tint = DaySpaceTheme.colors.textSecondary
                )
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)

        if (images.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.PhotoAlbum,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (isEnglish) "This board has no pins yet" else "Bảng này chưa có ghim nào",
                        style = MaterialTheme.typography.titleSmall,
                        color = DaySpaceTheme.colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = onAddPhotosToBoard) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isEnglish) "Add photos" else "Thêm ảnh vào bảng")
                    }
                }
            }
        } else {
            LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 6.dp, end = 6.dp, top = 6.dp, bottom = 96.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalItemSpacing = 8.dp
            ) {
                items(images, key = { "board_pin_${it.id}" }) { img ->
                    PinterestPinCard(
                        image = img,
                        isSelectionMode = isSelectionMode,
                        isSelected = img.id in selectedIds,
                        isEnglish = isEnglish,
                        onClick = { onPinClick(img) },
                        onLongClick = { onPinLongClick(img) },
                        onSaveToBoard = { onSaveToBoard(img) },
                        onToggleFavorite = { onToggleFavorite(img) },
                        onTogglePin = { onTogglePin(img) },
                        onShare = { onSharePin(img) },
                        onEdit = { onEditPin(img) },
                        onDelete = { onDeletePin(img) },
                        onReportRect = onReportPinRect?.let { cb -> { rect -> cb(img.id, rect) } }
                    )
                }
            }
        }
    }
}
