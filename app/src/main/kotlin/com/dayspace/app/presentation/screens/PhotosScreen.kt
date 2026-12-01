package com.dayspace.app.presentation.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.PhotoAlbum
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.ZoneId
import com.dayspace.app.data.database.CollectionEntity
import com.dayspace.app.data.database.CollectionImageEntity
import com.dayspace.app.presentation.DaySpaceUiState
import com.dayspace.app.presentation.screens.photos.BoardDetailView
import com.dayspace.app.presentation.screens.photos.BoardsGridView
import com.dayspace.app.presentation.screens.photos.PinDetailOverlay
import com.dayspace.app.presentation.screens.photos.PinterestPinCard
import com.dayspace.app.presentation.screens.photos.SaveToBoardSheet
import com.dayspace.app.presentation.screens.photos.belongsToBoard
import com.dayspace.app.presentation.screens.photos.masonryDisplayRatio
import com.dayspace.app.presentation.screens.photos.parsedTags
import com.dayspace.app.presentation.screens.photos.shareImageFile
import com.dayspace.app.presentation.screens.photos.withToggledBoard
import com.dayspace.app.ui.theme.DaySpaceTheme

private sealed interface ExploreFeedSegment {
    data class SinglePin(val image: CollectionImageEntity) : ExploreFeedSegment
    data class WideEditorialRow(
        val wideImage: CollectionImageEntity,
        val sideImages: List<CollectionImageEntity>,
        val wideOnLeft: Boolean
    ) : ExploreFeedSegment
    data class FolderGroup(val boardId: Long, val images: List<CollectionImageEntity>) : ExploreFeedSegment
}

private fun isWideLandscapeCandidate(img: CollectionImageEntity): Boolean =
    img.aspectRatio >= 1.22f

private fun buildEditorialSegments(
    images: List<CollectionImageEntity>,
    gridColumns: Int
): List<ExploreFeedSegment> {
    if (images.isEmpty()) return emptyList()
    if (gridColumns < 3) {
        return images.map { ExploreFeedSegment.SinglePin(it) }
    }
    val sideNeeded = gridColumns - 2 // 1 for 3 cols, 2 for 4 cols
    val out = mutableListOf<ExploreFeedSegment>()
    var i = 0
    var wideCounter = 0
    while (i < images.size) {
        val current = images[i]
        val remainingAfter = images.size - 1 - i
        // Alternate: some landscape photos span 2 columns, others stay 1 column for visual variety
        val shouldSpanTwo = isWideLandscapeCandidate(current) &&
            (current.id % 2L == 0L || wideCounter % 2 == 0) &&
            remainingAfter >= sideNeeded
        if (shouldSpanTwo) {
            val sideList = images.subList(i + 1, i + 1 + sideNeeded)
            // Only pair if side images aren't themselves chosen to be wide
            if (sideList.none { isWideLandscapeCandidate(it) && it.aspectRatio > 1.55f }) {
                out.add(
                    ExploreFeedSegment.WideEditorialRow(
                        wideImage = current,
                        sideImages = sideList,
                        wideOnLeft = (wideCounter % 2 == 0)
                    )
                )
                wideCounter++
                i += 1 + sideNeeded
                continue
            }
        }
        if (isWideLandscapeCandidate(current)) wideCounter++
        out.add(ExploreFeedSegment.SinglePin(current))
        i++
    }
    return out
}

private fun segmentExploreImages(
    images: List<CollectionImageEntity>,
    gridColumns: Int
): List<ExploreFeedSegment> {
    if (images.isEmpty()) return emptyList()
    val result = mutableListOf<ExploreFeedSegment>()
    var i = 0
    while (i < images.size) {
        val current = images[i]
        val colId = current.collectionId
        if (colId != null) {
            var j = i + 1
            while (j < images.size && images[j].collectionId == colId) {
                j++
            }
            val groupSize = j - i
            if (groupSize >= 4) {
                result.add(ExploreFeedSegment.FolderGroup(colId, images.subList(i, j)))
            } else {
                result.addAll(buildEditorialSegments(images.subList(i, j), gridColumns))
            }
            i = j
        } else {
            var j = i + 1
            while (j < images.size && images[j].collectionId == null) {
                j++
            }
            result.addAll(buildEditorialSegments(images.subList(i, j), gridColumns))
            i = j
        }
    }
    return result
}

private enum class PhotoTimeFilter(val labelVi: String, val labelEn: String) {
    ALL("Mọi lúc", "All time"),
    TODAY("Hôm nay", "Today"),
    WEEK("7 ngày qua", "Last 7 days"),
    MONTH("Tháng này", "This month")
}

@Composable
fun PhotosScreen(
    state: DaySpaceUiState,
    onAddPhotoClick: () -> Unit,
    onImportMultipleImages: (List<Uri>, Long?) -> Unit = { _, _ -> },
    onImportFolderAsBoard: (Uri) -> Unit = {},
    onSetGridColumns: (Int) -> Unit = {},
    onCreateCollection: (CollectionEntity) -> Unit,
    onDeleteCollection: (CollectionEntity) -> Unit,
    onUpdateImage: (CollectionImageEntity) -> Unit,
    onDeleteImage: (CollectionImageEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val isEn = state.isEnglish
    val context = LocalContext.current

    var selectedSubTab by remember { mutableIntStateOf(0) } // 0: Khám phá, 1: Bảng, 2: Yêu thích
    var openBoardId by remember { mutableStateOf<Long?>(null) }
    var selectedTag by remember { mutableStateOf<String?>(null) }
    var timeFilter by remember { mutableStateOf(PhotoTimeFilter.ALL) }
    var sortOldestFirst by remember { mutableStateOf(false) }
    var showTimeMenu by remember { mutableStateOf(false) }
    val gridColumns = state.photoGridColumns
    var activePinId by remember { mutableStateOf<Long?>(null) }
    var saveToBoardTargets by remember { mutableStateOf<List<CollectionImageEntity>>(emptyList()) }
    var deleteConfirmImages by remember { mutableStateOf<List<CollectionImageEntity>>(emptyList()) }
    var deleteConfirmBoards by remember { mutableStateOf<List<CollectionEntity>>(emptyList()) }
    var showNewAlbumDialog by remember { mutableStateOf(false) }
    var editingCollection by remember { mutableStateOf<CollectionEntity?>(null) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var selectedBoardIds by remember { mutableStateOf<Set<Long>>(emptySet()) }

    val isSelectionMode = selectedIds.isNotEmpty()
    val isBoardSelectionMode = selectedBoardIds.isNotEmpty()
    val activePin = activePinId?.let { id -> state.collectionImages.find { it.id == id } }
    val openBoard = openBoardId?.let { id -> state.collections.find { it.id == id } }

    var pendingImportBoardId by remember { mutableStateOf<Long?>(null) }
    val multiPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(20)
    ) { uris ->
        if (uris.isNotEmpty()) {
            onImportMultipleImages(uris, pendingImportBoardId)
        }
        pendingImportBoardId = null
    }

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            onImportFolderAsBoard(treeUri)
        }
    }

    BackHandler(enabled = activePin != null || openBoard != null || isSelectionMode || isBoardSelectionMode) {
        when {
            activePin != null -> activePinId = null
            isSelectionMode -> selectedIds = emptySet()
            isBoardSelectionMode -> selectedBoardIds = emptySet()
            openBoard != null -> openBoardId = null
        }
    }

    val allTags = remember(state.collectionImages) {
        state.collectionImages
            .flatMap { it.parsedTags() }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { it.key }
            .take(15)
    }

    val filteredImages = remember(state.collectionImages, selectedSubTab, selectedTag, timeFilter, sortOldestFirst) {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now()
        val cutoffMillis = when (timeFilter) {
            PhotoTimeFilter.ALL -> 0L
            PhotoTimeFilter.TODAY -> today.atStartOfDay(zone).toInstant().toEpochMilli()
            PhotoTimeFilter.WEEK -> today.minusDays(6).atStartOfDay(zone).toInstant().toEpochMilli()
            PhotoTimeFilter.MONTH -> today.withDayOfMonth(1).atStartOfDay(zone).toInstant().toEpochMilli()
        }
        val base = state.collectionImages.filter { img ->
            val matchesTab = if (selectedSubTab == 2) img.isFavorite else true
            val matchesTag = selectedTag == null || img.parsedTags().any { it.equals(selectedTag, ignoreCase = true) }
            val matchesTime = timeFilter == PhotoTimeFilter.ALL || img.createdAt >= cutoffMillis
            matchesTab && matchesTag && matchesTime
        }
        if (sortOldestFirst) base.sortedBy { it.createdAt } else base.sortedByDescending { it.createdAt }
    }

    val subTabs = listOf(
        Triple(0, Icons.Filled.Explore, if (isEn) "Explore" else "Khám phá"),
        Triple(1, Icons.Filled.PhotoAlbum, if (isEn) "Boards" else "Bảng"),
        Triple(2, Icons.Filled.Favorite, if (isEn) "Favorites" else "Yêu thích")
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (openBoard != null) {
            val boardImages = remember(state.collectionImages, openBoard.id) {
                state.collectionImages.filter { it.belongsToBoard(openBoard.id) }
            }
            BoardDetailView(
                board = openBoard,
                images = boardImages,
                isEnglish = isEn,
                selectedIds = selectedIds,
                isSelectionMode = isSelectionMode,
                onBack = { openBoardId = null },
                onEditBoard = { editingCollection = openBoard },
                onAddPhotosToBoard = {
                    pendingImportBoardId = openBoard.id
                    multiPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onPinClick = { img ->
                    if (isSelectionMode) {
                        selectedIds = if (img.id in selectedIds) selectedIds - img.id else selectedIds + img.id
                    } else {
                        activePinId = img.id
                    }
                },
                onPinLongClick = { img ->
                    selectedIds = selectedIds + img.id
                },
                onSaveToBoard = { img -> saveToBoardTargets = listOf(img) },
                onToggleFavorite = { img -> onUpdateImage(img.copy(isFavorite = !img.isFavorite)) },
                onSharePin = { img -> shareImageFile(context, img.localFilePath, img.title) },
                onEditPin = { img -> activePinId = img.id },
                onDeletePin = { img -> deleteConfirmImages = listOf(img) }
            )
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                // Sub-navigation row (Khám phá | Bảng | Yêu thích)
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
                                    selectedIds = emptySet()
                                    selectedBoardIds = emptySet()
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

                if (selectedSubTab == 1) {
                    BoardsGridView(
                        collections = state.collections,
                        allImages = state.collectionImages,
                        isEnglish = isEn,
                        selectedBoardIds = selectedBoardIds,
                        isBoardSelectionMode = isBoardSelectionMode,
                        onBoardClick = { board ->
                            if (isBoardSelectionMode) {
                                selectedBoardIds = if (board.id in selectedBoardIds) {
                                    selectedBoardIds - board.id
                                } else {
                                    selectedBoardIds + board.id
                                }
                            } else {
                                openBoardId = board.id
                            }
                        },
                        onBoardLongClick = { board ->
                            selectedBoardIds = selectedBoardIds + board.id
                        },
                        onCreateBoardClick = { showNewAlbumDialog = true },
                        onUploadFolderClick = { folderPicker.launch(null) }
                    )
                } else {
                    // Tag Filter & Batch Import Strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TagChip(
                            label = if (isEn) "All (${state.collectionImages.size})" else "Tất cả (${state.collectionImages.size})",
                            selected = selectedTag == null,
                            onClick = { selectedTag = null }
                        )
                        Box {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (timeFilter != PhotoTimeFilter.ALL || sortOldestFirst) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    DaySpaceTheme.colors.surfaceSubtle
                                },
                                modifier = Modifier
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { showTimeMenu = true }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CalendarMonth,
                                        contentDescription = null,
                                        tint = if (timeFilter != PhotoTimeFilter.ALL || sortOldestFirst) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            DaySpaceTheme.colors.textSecondary
                                        },
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = if (isEn) timeFilter.labelEn else timeFilter.labelVi,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = if (timeFilter != PhotoTimeFilter.ALL || sortOldestFirst) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            DaySpaceTheme.colors.textSecondary
                                        }
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = showTimeMenu,
                                onDismissRequest = { showTimeMenu = false }
                            ) {
                                PhotoTimeFilter.entries.forEach { option ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = if (isEn) option.labelEn else option.labelVi,
                                                fontWeight = if (option == timeFilter) FontWeight.SemiBold else FontWeight.Normal,
                                                color = if (option == timeFilter) MaterialTheme.colorScheme.primary else DaySpaceTheme.colors.textPrimary
                                            )
                                        },
                                        onClick = {
                                            timeFilter = option
                                            showTimeMenu = false
                                        }
                                    )
                                }
                                HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = if (sortOldestFirst) {
                                                if (isEn) "Sort: Oldest first ✓" else "Sắp xếp: Cũ nhất trước ✓"
                                            } else {
                                                if (isEn) "Sort: Newest first ✓" else "Sắp xếp: Mới nhất trước ✓"
                                            }
                                        )
                                    },
                                    onClick = {
                                        sortOldestFirst = !sortOldestFirst
                                        showTimeMenu = false
                                    }
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = DaySpaceTheme.colors.surfaceSubtle,
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .clickable {
                                    onSetGridColumns(
                                        when (gridColumns) {
                                            2 -> 3
                                            3 -> 4
                                            else -> 2
                                        }
                                    )
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.GridView,
                                    contentDescription = null,
                                    tint = DaySpaceTheme.colors.textPrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isEn) "${gridColumns} col" else "$gridColumns cột",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = DaySpaceTheme.colors.textPrimary
                                )
                            }
                        }
                        allTags.forEach { tag ->
                            TagChip(
                                label = "#$tag",
                                selected = selectedTag.equals(tag, ignoreCase = true),
                                onClick = {
                                    selectedTag = if (selectedTag.equals(tag, ignoreCase = true)) null else tag
                                }
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .clickable {
                                    pendingImportBoardId = null
                                    multiPhotoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AddPhotoAlternate,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = if (isEn) "Batch add" else "Thêm nhiều ảnh",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        if (filteredImages.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = DaySpaceTheme.colors.surfaceSubtle,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable {
                                        selectedIds = if (isSelectionMode) emptySet() else setOf(filteredImages.first().id)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Checklist,
                                        contentDescription = null,
                                        tint = DaySpaceTheme.colors.textPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (isEn) "Select" else "Chọn nhiều",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = DaySpaceTheme.colors.textPrimary
                                    )
                                }
                            }
                        }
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
                                    text = if (selectedSubTab == 2) {
                                        if (isEn) "No favorite pins yet" else "Chưa có ảnh yêu thích nào"
                                    } else {
                                        if (isEn) "Your gallery is empty" else "Chưa có ảnh nào trong Bộ sưu tập"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = DaySpaceTheme.colors.textPrimary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = if (isEn) {
                                        "Add one or multiple photos to build your Pinterest-style boards."
                                    } else {
                                        "Thêm một hoặc nhiều ảnh cùng lúc để sắp xếp thành Bảng theo phong cách Pinterest."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DaySpaceTheme.colors.textSecondary
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(onClick = {
                                        pendingImportBoardId = null
                                        multiPhotoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }) {
                                        Text(if (isEn) "Pick multiple" else "Chọn nhiều ảnh")
                                    }
                                    OutlinedButton(onClick = onAddPhotoClick) {
                                        Text(if (isEn) "Single / Camera" else "Chụp / Thêm 1 ảnh")
                                    }
                                }
                            }
                        }
                    } else {
                        val gridGap = if (gridColumns >= 3) 4.dp else 6.dp
                        val cardCorner = when (gridColumns) {
                            4 -> 8
                            3 -> 10
                            else -> 12
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(Unit) {
                                    awaitEachGesture {
                                        awaitFirstDown(requireUnconsumed = false)
                                        var cumulativeZoom = 1f
                                        var changedInGesture = false
                                        do {
                                            val event = awaitPointerEvent()
                                            val pressedCount = event.changes.count { it.pressed }
                                            if (pressedCount >= 2 && !changedInGesture) {
                                                val zoomChange = event.calculateZoom()
                                                cumulativeZoom *= zoomChange
                                                if (cumulativeZoom < 0.80f) {
                                                    onSetGridColumns((gridColumns + 1).coerceAtMost(4))
                                                    changedInGesture = true
                                                    event.changes.forEach { it.consume() }
                                                } else if (cumulativeZoom > 1.22f) {
                                                    onSetGridColumns((gridColumns - 1).coerceAtLeast(2))
                                                    changedInGesture = true
                                                    event.changes.forEach { it.consume() }
                                                }
                                            }
                                        } while (event.changes.any { it.pressed })
                                    }
                                }
                        ) {
                            val feedSegments = remember(filteredImages, selectedSubTab, gridColumns) {
                                if (selectedSubTab == 0) segmentExploreImages(filteredImages, gridColumns)
                                else buildEditorialSegments(filteredImages, gridColumns)
                            }
                            val folderBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                            val folderBgColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.12f)

                            LazyVerticalStaggeredGrid(
                                columns = StaggeredGridCells.Fixed(gridColumns),
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(start = gridGap, end = gridGap, top = 4.dp, bottom = 110.dp),
                                horizontalArrangement = Arrangement.spacedBy(gridGap),
                                verticalItemSpacing = gridGap
                            ) {
                                feedSegments.forEachIndexed { segIdx, segment ->
                                    when (segment) {
                                        is ExploreFeedSegment.SinglePin -> {
                                            val image = segment.image
                                            item(key = "pin_${image.id}") {
                                                PinterestPinCard(
                                                    image = image,
                                                    isSelectionMode = isSelectionMode,
                                                    isSelected = image.id in selectedIds,
                                                    isEnglish = isEn,
                                                    compactMode = gridColumns >= 3,
                                                    cornerRadiusDp = cardCorner,
                                                    onClick = {
                                                        if (isSelectionMode) {
                                                            selectedIds = if (image.id in selectedIds) {
                                                                selectedIds - image.id
                                                            } else {
                                                                selectedIds + image.id
                                                            }
                                                        } else {
                                                            activePinId = image.id
                                                        }
                                                    },
                                                    onLongClick = { selectedIds = selectedIds + image.id },
                                                    onSaveToBoard = { saveToBoardTargets = listOf(image) },
                                                    onToggleFavorite = { onUpdateImage(image.copy(isFavorite = !image.isFavorite)) },
                                                    onShare = { shareImageFile(context, image.localFilePath, image.title) },
                                                    onEdit = { activePinId = image.id },
                                                    onDelete = { deleteConfirmImages = listOf(image) }
                                                )
                                            }
                                        }
                                        is ExploreFeedSegment.WideEditorialRow -> {
                                            item(
                                                key = "wide_row_${segment.wideImage.id}_$segIdx",
                                                span = StaggeredGridItemSpan.FullLine
                                            ) {
                                                EditorialWideSpanRow(
                                                    segment = segment,
                                                    gridGap = gridGap,
                                                    cardCorner = cardCorner,
                                                    isSelectionMode = isSelectionMode,
                                                    selectedIds = selectedIds,
                                                    isEnglish = isEn,
                                                    onToggleOrOpen = { img ->
                                                        if (isSelectionMode) {
                                                            selectedIds = if (img.id in selectedIds) selectedIds - img.id else selectedIds + img.id
                                                        } else {
                                                            activePinId = img.id
                                                        }
                                                    },
                                                    onLongClick = { img -> selectedIds = selectedIds + img.id },
                                                    onSaveToBoard = { img -> saveToBoardTargets = listOf(img) },
                                                    onToggleFavorite = { img -> onUpdateImage(img.copy(isFavorite = !img.isFavorite)) },
                                                    onShare = { img -> shareImageFile(context, img.localFilePath, img.title) },
                                                    onEdit = { img -> activePinId = img.id },
                                                    onDelete = { img -> deleteConfirmImages = listOf(img) }
                                                )
                                            }
                                        }
                                        is ExploreFeedSegment.FolderGroup -> {
                                            item(
                                                key = "folder_group_${segment.boardId}_$segIdx",
                                                span = StaggeredGridItemSpan.FullLine
                                            ) {
                                                val innerSegments = remember(segment.images, gridColumns) {
                                                    buildEditorialSegments(segment.images, gridColumns)
                                                }
                                                val singleQueue = remember(innerSegments) {
                                                    innerSegments.filterIsInstance<ExploreFeedSegment.SinglePin>()
                                                }
                                                val wideRows = remember(innerSegments) {
                                                    innerSegments.filterIsInstance<ExploreFeedSegment.WideEditorialRow>()
                                                }

                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape((cardCorner + 4).dp))
                                                        .background(folderBgColor)
                                                        .border(
                                                            width = 1.dp,
                                                            color = folderBorderColor,
                                                            shape = RoundedCornerShape((cardCorner + 4).dp)
                                                        )
                                                        .padding(gridGap)
                                                ) {
                                                    Column(verticalArrangement = Arrangement.spacedBy(gridGap)) {
                                                        wideRows.forEach { wRow ->
                                                            EditorialWideSpanRow(
                                                                segment = wRow,
                                                                gridGap = gridGap,
                                                                cardCorner = cardCorner,
                                                                isSelectionMode = isSelectionMode,
                                                                selectedIds = selectedIds,
                                                                isEnglish = isEn,
                                                                onToggleOrOpen = { img ->
                                                                    if (isSelectionMode) {
                                                                        selectedIds = if (img.id in selectedIds) selectedIds - img.id else selectedIds + img.id
                                                                    } else {
                                                                        activePinId = img.id
                                                                    }
                                                                },
                                                                onLongClick = { img -> selectedIds = selectedIds + img.id },
                                                                onSaveToBoard = { img -> saveToBoardTargets = listOf(img) },
                                                                onToggleFavorite = { img -> onUpdateImage(img.copy(isFavorite = !img.isFavorite)) },
                                                                onShare = { img -> shareImageFile(context, img.localFilePath, img.title) },
                                                                onEdit = { img -> activePinId = img.id },
                                                                onDelete = { img -> deleteConfirmImages = listOf(img) }
                                                            )
                                                        }
                                                        if (singleQueue.isNotEmpty()) {
                                                            val buckets = remember(singleQueue, gridColumns) {
                                                                val b = List(gridColumns) { mutableListOf<CollectionImageEntity>() }
                                                                val h = FloatArray(gridColumns)
                                                                singleQueue.forEach { sp ->
                                                                    var minCol = 0
                                                                    for (c in 1 until gridColumns) {
                                                                        if (h[c] < h[minCol]) minCol = c
                                                                    }
                                                                    b[minCol].add(sp.image)
                                                                    h[minCol] += 1f / sp.image.masonryDisplayRatio()
                                                                }
                                                                b
                                                            }
                                                            Row(
                                                                modifier = Modifier.fillMaxWidth(),
                                                                horizontalArrangement = Arrangement.spacedBy(gridGap),
                                                                verticalAlignment = Alignment.Top
                                                            ) {
                                                                buckets.forEach { colImages ->
                                                                    Column(
                                                                        modifier = Modifier.weight(1f),
                                                                        verticalArrangement = Arrangement.spacedBy(gridGap)
                                                                    ) {
                                                                        colImages.forEach { image ->
                                                                            PinterestPinCard(
                                                                                image = image,
                                                                                isSelectionMode = isSelectionMode,
                                                                                isSelected = image.id in selectedIds,
                                                                                isEnglish = isEn,
                                                                                compactMode = gridColumns >= 3,
                                                                                cornerRadiusDp = cardCorner,
                                                                                onClick = {
                                                                                    if (isSelectionMode) {
                                                                                        selectedIds = if (image.id in selectedIds) selectedIds - image.id else selectedIds + image.id
                                                                                    } else {
                                                                                        activePinId = image.id
                                                                                    }
                                                                                },
                                                                                onLongClick = { selectedIds = selectedIds + image.id },
                                                                                onSaveToBoard = { saveToBoardTargets = listOf(image) },
                                                                                onToggleFavorite = { onUpdateImage(image.copy(isFavorite = !image.isFavorite)) },
                                                                                onShare = { shareImageFile(context, image.localFilePath, image.title) },
                                                                                onEdit = { activePinId = image.id },
                                                                                onDelete = { deleteConfirmImages = listOf(image) }
                                                                            )
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Multi-select Batch Action Bar
        if (isSelectionMode && activePin == null) {
            val selectedItems = state.collectionImages.filter { it.id in selectedIds }
            Surface(
                tonalElevation = 6.dp,
                shadowElevation = 8.dp,
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 76.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(onClick = { selectedIds = emptySet() }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = "Cancel")
                    }
                    Text(
                        text = if (isEn) "${selectedItems.size} selected" else "Đã chọn ${selectedItems.size}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    TextButton(
                        enabled = selectedItems.isNotEmpty(),
                        onClick = { saveToBoardTargets = selectedItems }
                    ) {
                        Icon(Icons.Filled.BookmarkBorder, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isEn) "Board" else "Lưu Bảng")
                    }
                    TextButton(
                        enabled = selectedItems.isNotEmpty(),
                        onClick = { deleteConfirmImages = selectedItems }
                    ) {
                        Icon(
                            Icons.Filled.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isEn) "Delete" else "Xóa",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }

        // Multi-select Batch Action Bar for Boards
        if (isBoardSelectionMode && openBoard == null && activePin == null) {
            val selectedBoards = state.collections.filter { it.id in selectedBoardIds }
            Surface(
                tonalElevation = 6.dp,
                shadowElevation = 8.dp,
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 76.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(onClick = { selectedBoardIds = emptySet() }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = "Cancel")
                    }
                    Text(
                        text = if (isEn) "${selectedBoards.size} boards" else "Đã chọn ${selectedBoards.size} Bảng",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    TextButton(
                        onClick = {
                            selectedBoardIds = if (selectedBoardIds.size == state.collections.size) {
                                emptySet()
                            } else {
                                state.collections.map { it.id }.toSet()
                            }
                        }
                    ) {
                        Text(
                            if (selectedBoardIds.size == state.collections.size) {
                                if (isEn) "Deselect" else "Bỏ chọn"
                            } else {
                                if (isEn) "Select all" else "Chọn tất cả"
                            }
                        )
                    }
                    TextButton(
                        enabled = selectedBoards.isNotEmpty(),
                        onClick = { deleteConfirmBoards = selectedBoards }
                    ) {
                        Icon(
                            Icons.Filled.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isEn) "Delete" else "Xóa",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }

        // Full-Screen Pin Detail Overlay
        if (activePin != null) {
            PinDetailOverlay(
                pin = activePin,
                allImages = state.collectionImages,
                collections = state.collections,
                isEnglish = isEn,
                onBack = { activePinId = null },
                onUpdateImage = onUpdateImage,
                onDeleteImage = { img -> deleteConfirmImages = listOf(img) },
                onOpenSaveToBoard = { img -> saveToBoardTargets = listOf(img) },
                onSelectRelatedPin = { related -> activePinId = related.id },
                onTagClick = { tag ->
                    selectedTag = tag
                    selectedSubTab = 0
                    openBoardId = null
                    activePinId = null
                }
            )
        }
    }

    // Save to Board BottomSheet (Multi-Board Pinning)
    if (saveToBoardTargets.isNotEmpty()) {
        val currentTargets = saveToBoardTargets.mapNotNull { t ->
            state.collectionImages.find { it.id == t.id }
        }
        SaveToBoardSheet(
            targetImages = currentTargets,
            collections = state.collections,
            allImages = state.collectionImages,
            isEnglish = isEn,
            onDismiss = {
                saveToBoardTargets = emptyList()
                selectedIds = emptySet()
            },
            onToggleBoard = { board ->
                val allInBoard = currentTargets.isNotEmpty() && currentTargets.all { it.belongsToBoard(board.id) }
                currentTargets.forEach { img ->
                    val updated = if (allInBoard) {
                        img.withToggledBoard(board.id)
                    } else if (!img.belongsToBoard(board.id)) {
                        img.withToggledBoard(board.id)
                    } else {
                        img
                    }
                    onUpdateImage(updated)
                }
            },
            onCreateBoard = onCreateCollection
        )
    }

    // Create Board Dialog
    if (showNewAlbumDialog) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewAlbumDialog = false },
            title = { Text(if (isEn) "Create new board" else "Tạo Bảng mới") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(if (isEn) "Board name" else "Tên Bảng") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text(if (isEn) "Description" else "Mô tả") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = name.isNotBlank(),
                    onClick = {
                        onCreateCollection(CollectionEntity(name = name.trim(), description = desc.trim()))
                        showNewAlbumDialog = false
                    }
                ) { Text(if (isEn) "Create" else "Tạo") }
            },
            dismissButton = {
                TextButton(onClick = { showNewAlbumDialog = false }) {
                    Text(if (isEn) "Cancel" else "Hủy")
                }
            }
        )
    }

    // Edit / Delete Board Dialog
    editingCollection?.let { col ->
        var name by remember(col.id) { mutableStateOf(col.name) }
        var desc by remember(col.id) { mutableStateOf(col.description) }
        AlertDialog(
            onDismissRequest = { editingCollection = null },
            title = { Text(if (isEn) "Manage board" else "Quản lý Bảng") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(if (isEn) "Board name" else "Tên Bảng") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text(if (isEn) "Description" else "Mô tả") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = name.isNotBlank(),
                    onClick = {
                        onCreateCollection(col.copy(name = name.trim(), description = desc.trim()))
                        editingCollection = null
                    }
                ) { Text(if (isEn) "Save" else "Lưu") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        onDeleteCollection(col)
                        if (openBoardId == col.id) openBoardId = null
                        editingCollection = null
                    }) {
                        Text(
                            if (isEn) "Delete board" else "Xóa Bảng",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    TextButton(onClick = { editingCollection = null }) {
                        Text(if (isEn) "Cancel" else "Hủy")
                    }
                }
            }
        )
    }

    // Delete Pin(s) Confirmation Dialog
    if (deleteConfirmImages.isNotEmpty()) {
        val count = deleteConfirmImages.size
        AlertDialog(
            onDismissRequest = { deleteConfirmImages = emptyList() },
            title = { Text(if (isEn) "Confirm delete" else "Xác nhận xóa") },
            text = {
                Text(
                    if (count == 1) {
                        if (isEn) "Delete this pin from your gallery?" else "Bạn có chắc muốn xóa ảnh này khỏi Bộ sưu tập?"
                    } else {
                        if (isEn) "Delete $count selected pins?" else "Bạn có chắc muốn xóa $count ảnh đã chọn?"
                    }
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        deleteConfirmImages.forEach { img ->
                            if (activePinId == img.id) activePinId = null
                            onDeleteImage(img)
                        }
                        selectedIds = emptySet()
                        deleteConfirmImages = emptyList()
                    }
                ) { Text(if (isEn) "Delete" else "Xóa") }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmImages = emptyList() }) {
                    Text(if (isEn) "Cancel" else "Hủy")
                }
            }
        )
    }

    // Delete Board(s) Confirmation Dialog
    if (deleteConfirmBoards.isNotEmpty()) {
        val count = deleteConfirmBoards.size
        AlertDialog(
            onDismissRequest = { deleteConfirmBoards = emptyList() },
            title = { Text(if (isEn) "Delete selected boards" else "Xóa Bảng đã chọn") },
            text = {
                Text(
                    if (isEn) {
                        "Delete $count selected board(s)? Photos belonging only to these boards will also be removed."
                    } else {
                        "Bạn có chắc muốn xóa $count Bảng đã chọn? Các ảnh chỉ thuộc Bảng này cũng sẽ bị xóa khỏi Bộ sưu tập."
                    }
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        deleteConfirmBoards.forEach { board -> onDeleteCollection(board) }
                        selectedBoardIds = emptySet()
                        deleteConfirmBoards = emptyList()
                    }
                ) { Text(if (isEn) "Delete" else "Xóa") }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmBoards = emptyList() }) {
                    Text(if (isEn) "Cancel" else "Hủy")
                }
            }
        )
    }
}

@Composable
private fun EditorialWideSpanRow(
    segment: ExploreFeedSegment.WideEditorialRow,
    gridGap: androidx.compose.ui.unit.Dp,
    cardCorner: Int,
    isSelectionMode: Boolean,
    selectedIds: Set<Long>,
    isEnglish: Boolean,
    onToggleOrOpen: (CollectionImageEntity) -> Unit,
    onLongClick: (CollectionImageEntity) -> Unit,
    onSaveToBoard: (CollectionImageEntity) -> Unit,
    onToggleFavorite: (CollectionImageEntity) -> Unit,
    onShare: (CollectionImageEntity) -> Unit,
    onEdit: (CollectionImageEntity) -> Unit,
    onDelete: (CollectionImageEntity) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(gridGap),
        verticalAlignment = Alignment.Top
    ) {
        val wideBlock: @Composable () -> Unit = {
            PinterestPinCard(
                image = segment.wideImage,
                isSelectionMode = isSelectionMode,
                isSelected = segment.wideImage.id in selectedIds,
                isEnglish = isEnglish,
                compactMode = true,
                cornerRadiusDp = cardCorner,
                overrideAspectRatio = segment.wideImage.aspectRatio.coerceIn(1.25f, 1.85f),
                onClick = { onToggleOrOpen(segment.wideImage) },
                onLongClick = { onLongClick(segment.wideImage) },
                onSaveToBoard = { onSaveToBoard(segment.wideImage) },
                onToggleFavorite = { onToggleFavorite(segment.wideImage) },
                onShare = { onShare(segment.wideImage) },
                onEdit = { onEdit(segment.wideImage) },
                onDelete = { onDelete(segment.wideImage) },
                modifier = Modifier.weight(2f)
            )
        }
        val sideBlocks: @Composable () -> Unit = {
            segment.sideImages.forEach { side ->
                PinterestPinCard(
                    image = side,
                    isSelectionMode = isSelectionMode,
                    isSelected = side.id in selectedIds,
                    isEnglish = isEnglish,
                    compactMode = true,
                    cornerRadiusDp = cardCorner,
                    onClick = { onToggleOrOpen(side) },
                    onLongClick = { onLongClick(side) },
                    onSaveToBoard = { onSaveToBoard(side) },
                    onToggleFavorite = { onToggleFavorite(side) },
                    onShare = { onShare(side) },
                    onEdit = { onEdit(side) },
                    onDelete = { onDelete(side) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        if (segment.wideOnLeft) {
            wideBlock()
            sideBlocks()
        } else {
            sideBlocks()
            wideBlock()
        }
    }
}

@Composable
private fun TagChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (selected) DaySpaceTheme.colors.textPrimary else DaySpaceTheme.colors.surfaceSubtle,
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.background else DaySpaceTheme.colors.textSecondary,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
        )
    }
}
