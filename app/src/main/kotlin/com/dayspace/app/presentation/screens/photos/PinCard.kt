package com.dayspace.app.presentation.screens.photos

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dayspace.app.data.database.CollectionImageEntity
import com.dayspace.app.ui.components.DaySpaceMotionSpecs
import com.dayspace.app.ui.components.DaySpaceSafeImage
import com.dayspace.app.ui.components.bouncyPress
import com.dayspace.app.ui.theme.DaySpaceTheme

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PinterestPinCard(
    image: CollectionImageEntity,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    isEnglish: Boolean,
    compactMode: Boolean = false,
    showPinBadge: Boolean = false,
    cornerRadiusDp: Int = 12,
    overrideAspectRatio: Float? = null,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onSaveToBoard: () -> Unit,
    onToggleFavorite: () -> Unit,
    onTogglePin: () -> Unit = {},
    onShare: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onReportRect: ((Rect) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val displayRatio = overrideAspectRatio ?: image.masonryDisplayRatio()
    val shape = RoundedCornerShape(cornerRadiusDp.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .bouncyPress(0.97f)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (onReportRect != null) {
                        Modifier.onGloballyPositioned { coords ->
                            onReportRect(coords.boundsInRoot())
                        }
                    } else Modifier
                )
                .clip(shape)
                .border(
                    width = if (isSelected) 2.dp else 0.5.dp,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        DaySpaceTheme.colors.divider.copy(alpha = 0.25f)
                    },
                    shape = shape
                )
        ) {
            DaySpaceSafeImage(
                path = image.localFilePath,
                contentDescription = image.title.ifBlank { "Pin" },
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(displayRatio)
                    .clip(shape)
            )

            androidx.compose.animation.AnimatedVisibility(
                visible = isSelectionMode,
                enter = scaleIn(DaySpaceMotionSpecs.BouncySpring, initialScale = 0.7f) + fadeIn(),
                exit = scaleOut(targetScale = 0.7f) + fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
            ) {
                Box(
                    modifier = Modifier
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
            if (!isSelectionMode) {
                if (showPinBadge && image.isPinned) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PushPin,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
                androidx.compose.animation.AnimatedVisibility(
                    visible = image.isFavorite,
                    enter = scaleIn(DaySpaceMotionSpecs.BouncySpring, initialScale = 0.6f) + fadeIn(),
                    exit = scaleOut(targetScale = 0.6f) + fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Favorite,
                            contentDescription = null,
                            tint = Color(0xFFFF4D6D),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            if (!compactMode && !isSelectionMode && image.title.isBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                ) {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.42f))
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MoreHoriz,
                            contentDescription = "Options",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    PinContextMenu(
                        expanded = menuExpanded,
                        isFavorite = image.isFavorite,
                        isPinned = image.isPinned,
                        isEnglish = isEnglish,
                        onDismiss = { menuExpanded = false },
                        onSaveToBoard = onSaveToBoard,
                        onToggleFavorite = onToggleFavorite,
                        onTogglePin = onTogglePin,
                        onShare = onShare,
                        onEdit = onEdit,
                        onDelete = onDelete
                    )
                }
            }
        }

        if (!compactMode && image.title.isNotBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp, end = 0.dp, top = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = image.title,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = DaySpaceTheme.colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (!isSelectionMode) {
                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreHoriz,
                                contentDescription = "Options",
                                tint = DaySpaceTheme.colors.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        PinContextMenu(
                            expanded = menuExpanded,
                            isFavorite = image.isFavorite,
                            isPinned = image.isPinned,
                            isEnglish = isEnglish,
                            onDismiss = { menuExpanded = false },
                            onSaveToBoard = onSaveToBoard,
                            onToggleFavorite = onToggleFavorite,
                            onTogglePin = onTogglePin,
                            onShare = onShare,
                            onEdit = onEdit,
                            onDelete = onDelete
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.size(4.dp))
                }
            }
        }
    }
}

@Composable
private fun PinContextMenu(
    expanded: Boolean,
    isFavorite: Boolean,
    isPinned: Boolean,
    isEnglish: Boolean,
    onDismiss: () -> Unit,
    onSaveToBoard: () -> Unit,
    onToggleFavorite: () -> Unit,
    onTogglePin: () -> Unit,
    onShare: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        DropdownMenuItem(
            text = {
                Text(
                    if (isPinned) (if (isEnglish) "Unpin from Personal" else "Bỏ ghim khỏi Cá nhân")
                    else (if (isEnglish) "Pin to Personal" else "Ghim vào Cá nhân")
                )
            },
            leadingIcon = {
                Icon(
                    if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                    contentDescription = null
                )
            },
            onClick = { onDismiss(); onTogglePin() }
        )
        DropdownMenuItem(
            text = { Text(if (isEnglish) "Save to board" else "Lưu vào Bảng") },
            leadingIcon = { Icon(Icons.Filled.BookmarkBorder, contentDescription = null) },
            onClick = { onDismiss(); onSaveToBoard() }
        )
        DropdownMenuItem(
            text = {
                Text(
                    if (isFavorite) (if (isEnglish) "Unfavorite" else "Bỏ yêu thích")
                    else (if (isEnglish) "Favorite" else "Yêu thích")
                )
            },
            leadingIcon = {
                Icon(
                    if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = null
                )
            },
            onClick = { onDismiss(); onToggleFavorite() }
        )
        DropdownMenuItem(
            text = { Text(if (isEnglish) "Share" else "Chia sẻ ảnh") },
            leadingIcon = { Icon(Icons.Filled.Share, contentDescription = null) },
            onClick = { onDismiss(); onShare() }
        )
        DropdownMenuItem(
            text = { Text(if (isEnglish) "Edit info" else "Sửa thông tin") },
            leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
            onClick = { onDismiss(); onEdit() }
        )
        DropdownMenuItem(
            text = { Text(if (isEnglish) "Delete" else "Xóa", color = MaterialTheme.colorScheme.error) },
            leadingIcon = {
                Icon(
                    Icons.Filled.DeleteOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            onClick = { onDismiss(); onDelete() }
        )
    }
}
