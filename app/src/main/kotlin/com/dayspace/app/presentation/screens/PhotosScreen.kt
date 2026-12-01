package com.dayspace.app.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.PhotoAlbum
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.dayspace.app.data.database.CollectionEntity
import com.dayspace.app.data.database.CollectionImageEntity
import com.dayspace.app.presentation.DaySpaceUiState
import com.dayspace.app.ui.theme.DaySpaceTheme
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PhotosScreen(
    state: DaySpaceUiState,
    onAddPhotoClick: () -> Unit,
    onCreateCollection: (CollectionEntity) -> Unit,
    onDeleteCollection: (CollectionEntity) -> Unit,
    onUpdateImage: (CollectionImageEntity) -> Unit,
    onDeleteImage: (CollectionImageEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSubTab by remember { mutableIntStateOf(0) } // 0: Tất cả, 1: Bộ sưu tập, 2: Yêu thích
    var selectedCollectionId by remember { mutableStateOf<Long?>(null) }
    var photoSearch by remember { mutableStateOf("") }
    var detailImage by remember { mutableStateOf<CollectionImageEntity?>(null) }
    var deleteConfirmImage by remember { mutableStateOf<CollectionImageEntity?>(null) }
    var showNewAlbumDialog by remember { mutableStateOf(false) }
    var editingCollection by remember { mutableStateOf<CollectionEntity?>(null) }

    val subTabs = listOf(
        Triple(0, Icons.Filled.PhotoLibrary, "Khoảnh khắc"),
        Triple(1, Icons.Filled.PhotoAlbum, "Album"),
        Triple(2, Icons.Filled.Favorite, "Yêu thích")
    )

    val filteredImages = state.collectionImages.filter { img ->
        val matchesSubTab = when (selectedSubTab) {
            2 -> img.isFavorite
            else -> true
        }
        val matchesAlbum = selectedCollectionId == null || img.collectionId == selectedCollectionId
        val matchesQuery = photoSearch.isBlank() ||
            img.title.contains(photoSearch, true) ||
            img.tags.contains(photoSearch, true) ||
            img.description.contains(photoSearch, true)
        matchesSubTab && matchesAlbum && matchesQuery
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // OneDrive Photos sub-navigation icon row (matching Screenshot 2)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            subTabs.forEach { (idx, icon, label) ->
                val active = selectedSubTab == idx
                val tint = if (active) MaterialTheme.colorScheme.primary else DaySpaceTheme.colors.textSecondary
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            selectedSubTab = idx
                            if (idx != 1) selectedCollectionId = null
                        }
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                        color = tint
                    )
                    if (active) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Box(
                            modifier = Modifier
                                .width(28.dp)
                                .height(2.5.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    }
                }
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)

        // Album filter chips when viewing Albums or All (borderless Fluent 2 pills)
        if (selectedSubTab == 1 || state.collections.isNotEmpty()) {
            val selectedCol = state.collections.find { it.id == selectedCollectionId }
            val albumItems = buildList {
                add("ALL" to "Tất cả (${state.collectionImages.size})")
                state.collections.forEach { add(it.id.toString() to it.name) }
                if (selectedCol != null) add("EDIT_ALBUM" to "Sửa album")
                add("NEW" to "+ Album")
            }
            com.dayspace.app.ui.components.OneDrivePillStrip(
                items = albumItems,
                selectedKey = selectedCollectionId?.toString() ?: "ALL",
                onSelect = { key ->
                    when (key) {
                        "ALL" -> selectedCollectionId = null
                        "NEW" -> showNewAlbumDialog = true
                        "EDIT_ALBUM" -> editingCollection = selectedCol
                        else -> selectedCollectionId = key.toLongOrNull()
                    }
                }
            )
        }

        if (filteredImages.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.Collections,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Chưa có ảnh nào trong Bộ sưu tập",
                        style = MaterialTheme.typography.titleMedium,
                        color = DaySpaceTheme.colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Thêm ảnh từ thư viện hoặc camera để hiển thị dạng lưới Masonry.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DaySpaceTheme.colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(onClick = onAddPhotoClick) {
                        Text("Thêm ảnh ngay")
                    }
                }
            }
        } else {
            // Pinterest-style 2-column Masonry Grid inside OneDrive Photos shell
            LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 96.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalItemSpacing = 10.dp
            ) {
                items(filteredImages, key = { it.id }) { image ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(DaySpaceTheme.colors.surfaceSubtle)
                            .clickable { detailImage = image }
                    ) {
                        Box {
                            com.dayspace.app.ui.components.DaySpaceSafeImage(
                                path = image.localFilePath,
                                contentDescription = image.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(image.aspectRatio.coerceIn(0.55f, 1.6f))
                                    .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                            )
                            IconButton(
                                onClick = { onUpdateImage(image.copy(isFavorite = !image.isFavorite)) },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.8f))
                            ) {
                                Icon(
                                    imageVector = if (image.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                    contentDescription = "Favorite",
                                    tint = if (image.isFavorite) MaterialTheme.colorScheme.error else DaySpaceTheme.colors.textPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        if (image.title.isNotBlank() || image.tags.isNotBlank()) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                if (image.title.isNotBlank()) {
                                    Text(
                                        text = image.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = DaySpaceTheme.colors.textPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (image.tags.isNotBlank()) {
                                    Text(
                                        text = image.tags,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Create Album dialog
    if (showNewAlbumDialog) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewAlbumDialog = false },
            title = { Text("Tạo bộ sưu tập mới") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Tên bộ sưu tập") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Mô tả") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    enabled = name.isNotBlank(),
                    onClick = {
                        onCreateCollection(CollectionEntity(name = name.trim(), description = desc.trim()))
                        showNewAlbumDialog = false
                    }
                ) { Text("Tạo") }
            },
            dismissButton = { TextButton(onClick = { showNewAlbumDialog = false }) { Text("Hủy") } }
        )
    }

    // Edit / Delete Album dialog
    editingCollection?.let { col ->
        var name by remember(col.id) { mutableStateOf(col.name) }
        var desc by remember(col.id) { mutableStateOf(col.description) }
        AlertDialog(
            onDismissRequest = { editingCollection = null },
            title = { Text("Quản lý bộ sưu tập") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Tên bộ sưu tập") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Mô tả") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    enabled = name.isNotBlank(),
                    onClick = {
                        onCreateCollection(col.copy(name = name.trim(), description = desc.trim()))
                        editingCollection = null
                    }
                ) { Text("Lưu") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        onDeleteCollection(col)
                        if (selectedCollectionId == col.id) selectedCollectionId = null
                        editingCollection = null
                    }) { Text("Xóa album", color = MaterialTheme.colorScheme.error) }
                    TextButton(onClick = { editingCollection = null }) { Text("Hủy") }
                }
            }
        )
    }

    // Image Detail & Edit Dialog
    detailImage?.let { img ->
        var title by remember(img.id) { mutableStateOf(img.title) }
        var desc by remember(img.id) { mutableStateOf(img.description) }
        var tags by remember(img.id) { mutableStateOf(img.tags) }
        var colId by remember(img.id) { mutableStateOf(img.collectionId) }
        AlertDialog(
            onDismissRequest = { detailImage = null },
            title = { Text(img.title.ifBlank { "Chi tiết hình ảnh" }) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    com.dayspace.app.ui.components.DaySpaceSafeImage(
                        path = img.localFilePath,
                        contentDescription = img.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Tiêu đề") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Chú thích") }, minLines = 2)
                    OutlinedTextField(value = tags, onValueChange = { tags = it }, label = { Text("Thẻ (tag)") }, singleLine = true)
                    if (state.collections.isNotEmpty()) {
                        Text("Album:", style = MaterialTheme.typography.labelMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(selected = colId == null, onClick = { colId = null }, label = { Text("Không có") })
                            state.collections.forEach { col ->
                                FilterChip(selected = colId == col.id, onClick = { colId = col.id }, label = { Text(col.name) })
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateImage(img.copy(title = title.trim(), description = desc.trim(), tags = tags.trim(), collectionId = colId))
                    detailImage = null
                }) { Text("Lưu") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        deleteConfirmImage = img
                        detailImage = null
                    }) { Text("Xóa", color = MaterialTheme.colorScheme.error) }
                    TextButton(onClick = { detailImage = null }) { Text("Đóng") }
                }
            }
        )
    }

    deleteConfirmImage?.let { img ->
        AlertDialog(
            onDismissRequest = { deleteConfirmImage = null },
            title = { Text("Xác nhận xóa ảnh") },
            text = { Text("Bạn có chắc muốn xóa ảnh này khỏi Bộ sưu tập?") },
            confirmButton = {
                Button(onClick = { onDeleteImage(img); deleteConfirmImage = null }) { Text("Xóa") }
            },
            dismissButton = { TextButton(onClick = { deleteConfirmImage = null }) { Text("Hủy") } }
        )
    }
}
