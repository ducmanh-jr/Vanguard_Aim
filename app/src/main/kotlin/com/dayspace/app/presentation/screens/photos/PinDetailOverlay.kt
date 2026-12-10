package com.dayspace.app.presentation.screens.photos

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.PushPin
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dayspace.app.data.database.CollectionEntity
import com.dayspace.app.data.database.CollectionImageEntity
import com.dayspace.app.ui.components.DaySpaceSafeImage
import com.dayspace.app.ui.components.HeartBurstOverlay
import com.dayspace.app.ui.components.bouncyPress
import com.dayspace.app.ui.theme.DaySpaceTheme
import kotlinx.coroutines.launch
import kotlin.math.abs

private val SharedZoomEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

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
    sourceRectInContainer: Rect? = null,
    onVisualPresenceChange: (Float) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var menuExpanded by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var isDismissing by remember { mutableStateOf(false) }
    var heartBurstCount by remember { mutableIntStateOf(0) }

    // Zoom state
    var scale by remember(pin.id) { mutableFloatStateOf(1f) }
    var offset by remember(pin.id) { mutableStateOf(Offset.Zero) }

    // Shared-element open/close + swipe-down-to-return state
    val openProgress = remember { Animatable(0f) }
    var isDraggingDismiss by remember { mutableStateOf(false) }
    var liveDragOffset by remember { mutableStateOf(Offset.Zero) }
    val snapDragX = remember { Animatable(0f) }
    val snapDragY = remember { Animatable(0f) }
    val latestOnBack by rememberUpdatedState(onBack)
    val latestSourceRect by rememberUpdatedState(sourceRectInContainer)
    val latestOnVisualPresence by rememberUpdatedState(onVisualPresenceChange)

    val triggerAnimatedClose: () -> Unit = {
        if (!isDismissing) {
            isDismissing = true
            val startDrag = if (isDraggingDismiss) liveDragOffset else Offset(snapDragX.value, snapDragY.value)
            scope.launch {
                snapDragX.snapTo(startDrag.x)
                snapDragY.snapTo(startDrag.y)
                isDraggingDismiss = false
                openProgress.animateTo(0f, tween(240, easing = FastOutSlowInEasing))
                latestOnVisualPresence(0f)
                latestOnBack()
            }
        }
    }

    LaunchedEffect(Unit) {
        openProgress.animateTo(1f, tween(300, easing = SharedZoomEasing))
    }

    LaunchedEffect(pin.id) {
        isDraggingDismiss = false
        liveDragOffset = Offset.Zero
        snapDragX.snapTo(0f)
        snapDragY.snapTo(0f)
        listState.scrollToItem(0)
    }

    DisposableEffect(Unit) {
        onDispose {
            latestOnVisualPresence(0f)
        }
    }

    BackHandler(enabled = !isDismissing) {
        triggerAnimatedClose()
    }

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

    BoxWithConstraints(
        modifier = modifier.fillMaxSize()
    ) {
        val containerWidth = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val swipeCommitPx = with(density) { 105.dp.toPx() }
        val slopPx = with(density) { 8.dp.toPx() }

        val p = openProgress.value
        val dragX = if (isDraggingDismiss) liveDragOffset.x else snapDragX.value
        val dragY = if (isDraggingDismiss) liveDragOffset.y else snapDragY.value
        val swipeFrac = (dragY / with(density) { 340.dp.toPx() }).coerceIn(0f, 1f)
        val presence = (p * (1f - swipeFrac * 0.75f)).coerceIn(0f, 1f)

        SideEffect {
            latestOnVisualPresence(presence)
        }

        // Scrim behind the zooming detail sheet
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.42f * presence))
        )

        val heroStillVisible = listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset < 120
        val validSrcRect = if (heroStillVisible) {
            latestSourceRect?.takeIf { it.width > 10f && it.height > 10f }
        } else null
        val hasSourceRect = validSrcRect != null
        val startScale = if (validSrcRect != null) (validSrcRect.width / containerWidth).coerceIn(0.16f, 1f) else 0.92f
        val swipeScale = 1f - swipeFrac * 0.30f
        val currentScale = startScale + (swipeScale - startScale) * p
        val currentTx = if (validSrcRect != null) {
            validSrcRect.left + (dragX - validSrcRect.left) * p
        } else {
            dragX * p
        }
        val currentTy = if (validSrcRect != null) {
            validSrcRect.top + (dragY - validSrcRect.top) * p
        } else {
            with(density) { 40.dp.toPx() } * (1f - p) + dragY * p
        }
        val currentCornerDp = (12f * (1f - p) + 18f * swipeFrac * p).dp

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    transformOrigin = if (hasSourceRect) TransformOrigin(0f, 0f) else TransformOrigin(0.5f, 0.5f)
                    scaleX = currentScale
                    scaleY = currentScale
                    translationX = currentTx
                    translationY = currentTy
                    alpha = (p / 0.25f).coerceIn(0f, 1f)
                }
                .clip(RoundedCornerShape(currentCornerDp))
                .background(MaterialTheme.colorScheme.background)
                .pointerInput(pin.id, isDismissing) {
                    if (isDismissing) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (scale > 1.02f ||
                            listState.firstVisibleItemIndex > 0 ||
                            listState.firstVisibleItemScrollOffset > 0
                        ) {
                            return@awaitEachGesture
                        }

                        var lockedDismiss = false
                        var totalX = 0f
                        var totalY = 0f
                        var prevPos = down.position

                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            if (event.changes.count { it.pressed } > 1) {
                                // Yield immediately to pinch-to-zoom
                                if (lockedDismiss) {
                                    val fromOffset = liveDragOffset
                                    isDraggingDismiss = false
                                    liveDragOffset = Offset.Zero
                                    scope.launch {
                                        snapDragX.snapTo(fromOffset.x)
                                        snapDragY.snapTo(fromOffset.y)
                                        launch { snapDragX.animateTo(0f, tween(180)) }
                                        launch { snapDragY.animateTo(0f, tween(180)) }
                                    }
                                }
                                return@awaitEachGesture
                            }
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break

                            val stepDelta = change.position - prevPos
                            prevPos = change.position

                            if (!lockedDismiss) {
                                totalX += stepDelta.x
                                totalY += stepDelta.y
                                val dist = abs(totalX) + abs(totalY)
                                if (dist > slopPx) {
                                    if (totalY > slopPx && totalY > abs(totalX) * 1.15f) {
                                        lockedDismiss = true
                                        change.consume()
                                        isDraggingDismiss = true
                                        liveDragOffset = Offset(totalX * 0.55f, totalY.coerceAtLeast(0f))
                                    } else {
                                        // Upward scroll or horizontal gesture -> yield completely to LazyColumn
                                        return@awaitEachGesture
                                    }
                                }
                            } else {
                                change.consume()
                                liveDragOffset = Offset(
                                    x = liveDragOffset.x + stepDelta.x * 0.65f,
                                    y = (liveDragOffset.y + stepDelta.y).coerceAtLeast(0f)
                                )
                            }
                        }

                        if (lockedDismiss) {
                            if (liveDragOffset.y >= swipeCommitPx) {
                                triggerAnimatedClose()
                            } else {
                                val fromOffset = liveDragOffset
                                isDraggingDismiss = false
                                liveDragOffset = Offset.Zero
                                scope.launch {
                                    snapDragX.snapTo(fromOffset.x)
                                    snapDragY.snapTo(fromOffset.y)
                                    launch { snapDragX.animateTo(0f, tween(200, easing = FastOutSlowInEasing)) }
                                    launch { snapDragY.animateTo(0f, tween(200, easing = FastOutSlowInEasing)) }
                                }
                            }
                        }
                    }
                }
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 96.dp)
            ) {
                // 1. Full-width Pin Image with Pinch-to-Zoom & Double-tap
                item(key = "detail_image_${pin.id}") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(14.dp))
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
                            onClick = triggerAnimatedClose,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp)
                                .size(38.dp)
                                .bouncyPress(0.88f)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.50f))
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = Color.White
                            )
                        }

                        HeartBurstOverlay(
                            triggerCount = heartBurstCount,
                            modifier = Modifier.align(Alignment.Center)
                        )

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
                        onClick = {
                            if (!pin.isFavorite) heartBurstCount++
                            onUpdateImage(pin.copy(isFavorite = !pin.isFavorite))
                        },
                        modifier = Modifier.bouncyPress(0.85f)
                    ) {
                        Icon(
                            imageVector = if (pin.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (pin.isFavorite) Color(0xFFFF4D6D) else DaySpaceTheme.colors.textPrimary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    IconButton(
                        onClick = { onUpdateImage(pin.copy(isPinned = !pin.isPinned)) },
                        modifier = Modifier.bouncyPress(0.85f)
                    ) {
                        Icon(
                            imageVector = if (pin.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                            contentDescription = if (isEnglish) "Pin to Personal" else "Ghim vào Cá nhân",
                            tint = if (pin.isPinned) MaterialTheme.colorScheme.primary else DaySpaceTheme.colors.textPrimary,
                            modifier = Modifier.size(24.dp)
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
                            .padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                                    onTogglePin = { onUpdateImage(related.copy(isPinned = !related.isPinned)) },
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
                                    onTogglePin = { onUpdateImage(related.copy(isPinned = !related.isPinned)) },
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
