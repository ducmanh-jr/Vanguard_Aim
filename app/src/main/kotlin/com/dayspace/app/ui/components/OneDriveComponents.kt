package com.dayspace.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.dayspace.app.data.update.UpdateDownloadState
import com.dayspace.app.domain.model.MainTab
import com.dayspace.app.ui.theme.DaySpaceTheme
import com.valentinilk.shimmer.shimmer
import kotlinx.coroutines.launch
import java.io.File

/**
 * OneDrive Android Fluent 2 Top Bar:
 * Left: Circular Avatar (34dp)
 * Center-Left: Segmented Pill (matching Screenshot 2: "Ảnh | Tệp" -> "Tệp | Ảnh" or tab title)
 * Right: Notification bell
 */
@Composable
fun OneDriveTopBar(
    userInitials: String,
    avatarPath: String = "",
    selectedTab: MainTab,
    isEnglish: Boolean,
    onAvatarClick: () -> Unit,
    onAvatarHoldActivate: () -> Unit = {},
    enableAvatarTripleTap: Boolean = false,
    onAvatarTripleTap: () -> Unit = {},
    onQuickSwitchTab: (MainTab) -> Unit,
    onNotificationClick: () -> Unit,
    pendingNotificationCount: Int = 0,
    allMissionsCompleted: Boolean = false,
    updateDownloadState: UpdateDownloadState = UpdateDownloadState.Idle,
    includeStatusBarPadding: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.background,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(containerColor)
            .then(if (includeStatusBarPadding) Modifier.statusBarsPadding() else Modifier)
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left circular Avatar (tap -> Me tab, hold -> Home gesture pad, 3x tap in custom space -> Home 1)
        val hasAvatar = avatarPath.isNotBlank() && File(avatarPath).exists()
        val haptic = LocalHapticFeedback.current
        val scope = rememberCoroutineScope()
        val currentOnAvatarClick by rememberUpdatedState(onAvatarClick)
        val currentOnAvatarHoldActivate by rememberUpdatedState(onAvatarHoldActivate)
        val currentEnableTripleTap by rememberUpdatedState(enableAvatarTripleTap)
        val currentOnAvatarTripleTap by rememberUpdatedState(onAvatarTripleTap)
        var isHoldingAvatar by remember { mutableStateOf(false) }
        var holdActivated by remember { mutableStateOf(false) }
        var avatarTapCount by remember { mutableIntStateOf(0) }
        var pendingTapJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
        val holdProgress = remember { androidx.compose.animation.core.Animatable(0f) }

        LaunchedEffect(isHoldingAvatar) {
            if (isHoldingAvatar) {
                holdActivated = false
                holdProgress.snapTo(0f)
                holdProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = androidx.compose.animation.core.tween(
                        durationMillis = 700,
                        easing = androidx.compose.animation.core.LinearEasing
                    )
                )
                if (isHoldingAvatar) {
                    holdActivated = true
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    currentOnAvatarHoldActivate()
                }
            } else {
                holdProgress.snapTo(0f)
            }
        }

        val avatarScale by animateFloatAsState(
            targetValue = if (isHoldingAvatar) 1.16f else 1f,
            animationSpec = DaySpaceMotionSpecs.SnappySpring,
            label = "avatarHoldScale"
        )

        Box(
            modifier = Modifier
                .size(36.dp)
                .graphicsLayer {
                    scaleX = avatarScale
                    scaleY = avatarScale
                },
            contentAlignment = Alignment.Center
        ) {
            if (isHoldingAvatar && holdProgress.value > 0f) {
                val ringColor = MaterialTheme.colorScheme.primary
                val p = holdProgress.value
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Expanding outer halo pulse
                    val haloRadius = (size.minDimension / 2f) * (0.85f + 0.35f * p)
                    drawCircle(
                        color = ringColor.copy(alpha = (1f - p) * 0.35f),
                        radius = haloRadius
                    )
                    // Glowing progress arc
                    drawArc(
                        color = ringColor.copy(alpha = 0.25f),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = 3.dp.toPx())
                    )
                    drawArc(
                        color = ringColor,
                        startAngle = -90f,
                        sweepAngle = 360f * p,
                        useCenter = false,
                        style = Stroke(width = 3.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .border(
                        width = 1.5.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary,
                                Color(0xFF6366F1),
                                Color(0xFF06B6D4)
                            )
                        ),
                        shape = CircleShape
                    )
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            isHoldingAvatar = true
                            val up = waitForUpOrCancellation()
                            val wasActivated = holdActivated
                            isHoldingAvatar = false
                            if (up != null && !wasActivated) {
                                if (!currentEnableTripleTap) {
                                    avatarTapCount = 0
                                    pendingTapJob?.cancel()
                                    currentOnAvatarClick()
                                } else {
                                    avatarTapCount += 1
                                    pendingTapJob?.cancel()
                                    if (avatarTapCount >= 3) {
                                        avatarTapCount = 0
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        currentOnAvatarTripleTap()
                                    } else {
                                        pendingTapJob = scope.launch {
                                            kotlinx.coroutines.delay(380L)
                                            avatarTapCount = 0
                                            currentOnAvatarClick()
                                        }
                                    }
                                }
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                if (hasAvatar) {
                    AsyncImage(
                        model = File(avatarPath),
                        contentDescription = "Avatar",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(30.dp).clip(CircleShape)
                    )
                } else {
                    Text(
                        text = userInitials.ifBlank { "CD" }.take(2).uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Fixed-height slot prevents Scaffold topBar height jumps while swiping across tabs
        Box(
            modifier = Modifier.height(32.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            if (selectedTab == MainTab.PHOTOS || selectedTab == MainTab.FILES) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.height(32.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val photosActive = selectedTab == MainTab.PHOTOS
                        SegmentedPillItem(
                            label = if (isEnglish) "Photos" else "Ảnh",
                            selected = photosActive,
                            onClick = { onQuickSwitchTab(MainTab.PHOTOS) }
                        )
                        SegmentedPillItem(
                            label = if (isEnglish) "Files" else "Tệp",
                            selected = !photosActive,
                            onClick = { onQuickSwitchTab(MainTab.FILES) }
                        )
                    }
                }
            } else {
                Text(
                    text = if (isEnglish) selectedTab.labelEn else selectedTab.labelVi,
                    style = MaterialTheme.typography.titleLarge,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = DaySpaceTheme.colors.textPrimary
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        NotificationBellButton(
            pendingCount = pendingNotificationCount,
            allCompleted = allMissionsCompleted,
            updateDownloadState = updateDownloadState,
            onClick = onNotificationClick
        )
    }
}

@Composable
private fun NotificationBellButton(
    pendingCount: Int,
    allCompleted: Boolean,
    updateDownloadState: UpdateDownloadState = UpdateDownloadState.Idle,
    onClick: () -> Unit
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val successColor = DaySpaceTheme.colors.success
    val goldAccent = Color(0xFFF59E0B)

    var prevCompleted by remember { mutableStateOf(allCompleted) }
    val burstProgress = remember { Animatable(1f) }
    val bellTilt = remember { Animatable(0f) }

    LaunchedEffect(allCompleted) {
        if (allCompleted && !prevCompleted) {
            burstProgress.snapTo(0f)
            bellTilt.snapTo(0f)
            launch {
                bellTilt.animateTo(
                    targetValue = 0f,
                    animationSpec = keyframes {
                        durationMillis = 560
                        -14f at 90
                        12f at 210
                        -8f at 330
                        4f at 450
                    }
                )
            }
            launch {
                burstProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 760, easing = FastOutSlowInEasing)
                )
            }
        }
        prevCompleted = allCompleted
    }

    val bellTint by animateColorAsState(
        targetValue = if (allCompleted) primaryColor else DaySpaceTheme.colors.textPrimary,
        animationSpec = tween(260),
        label = "bellTint"
    )

    val ambientPulseState = if (allCompleted) {
        val ambientTransition = rememberInfiniteTransition(label = "bellAmbient")
        ambientTransition.animateFloat(
            initialValue = 0.90f,
            targetValue = 1.12f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "ambientPulse"
        )
    } else null

    Box(contentAlignment = Alignment.Center) {
        if (updateDownloadState is UpdateDownloadState.Downloading) {
            val progressFraction = (updateDownloadState.progressPercent / 100f).coerceIn(0.05f, 1f)
            Canvas(modifier = Modifier.size(38.dp)) {
                drawArc(
                    color = primaryColor.copy(alpha = 0.20f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = 2.5.dp.toPx())
                )
                drawArc(
                    color = primaryColor,
                    startAngle = -90f,
                    sweepAngle = 360f * progressFraction,
                    useCenter = false,
                    style = Stroke(width = 2.5.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                )
            }
        } else if (updateDownloadState is UpdateDownloadState.ReadyToInstall) {
            Canvas(modifier = Modifier.size(38.dp)) {
                drawCircle(
                    color = successColor.copy(alpha = 0.22f),
                    radius = size.minDimension * 0.48f,
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        } else if (allCompleted) {
            Canvas(
                modifier = Modifier.size(44.dp)
            ) {
                val pulse = ambientPulseState?.value ?: 1f
                val radiusBase = size.minDimension * 0.36f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryColor.copy(alpha = 0.16f),
                            successColor.copy(alpha = 0.10f),
                            Color.Transparent
                        )
                    ),
                    radius = radiusBase * 1.35f * pulse
                )
                val p = burstProgress.value
                if (p < 0.99f) {
                    val burstR = radiusBase * (0.75f + p * 1.15f)
                    val burstAlpha = (1f - p).coerceIn(0f, 1f) * 0.55f
                    drawCircle(
                        brush = Brush.sweepGradient(
                            listOf(primaryColor, successColor, goldAccent, primaryColor)
                        ),
                        radius = burstR,
                        alpha = burstAlpha,
                        style = Stroke(width = 2.dp.toPx() * (1f - p * 0.5f))
                    )
                }
            }
        }

        IconButton(
            onClick = onClick,
            modifier = Modifier.size(38.dp)
        ) {
            Icon(
                imageVector = if (allCompleted) Icons.Filled.Notifications else Icons.Outlined.Notifications,
                contentDescription = "Notifications",
                tint = bellTint,
                modifier = Modifier.graphicsLayer {
                    rotationZ = bellTilt.value
                    transformOrigin = TransformOrigin(0.5f, 0.18f)
                }
            )
        }

        if (updateDownloadState is UpdateDownloadState.Downloading) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 4.dp, end = 3.dp)
                    .defaultMinSize(minWidth = 18.dp, minHeight = 16.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.background)
                    .padding(1.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(primaryColor)
                    .padding(horizontal = 3.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${updateDownloadState.progressPercent}%",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 8.5.sp,
                    lineHeight = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        } else if (updateDownloadState is UpdateDownloadState.ReadyToInstall) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 1.dp, end = 1.dp)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.background)
                    .padding(1.5.dp)
                    .clip(CircleShape)
                    .background(successColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.ArrowUpward,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(10.dp)
                )
            }
        } else if (pendingCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 5.dp, end = 5.dp)
                    .defaultMinSize(minWidth = 17.dp, minHeight = 17.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.background)
                    .padding(1.5.dp)
                    .clip(CircleShape)
                    .background(primaryColor)
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = pendingCount,
                    transitionSpec = {
                        (slideInVertically(tween(200)) { -it / 2 } + fadeIn(tween(160)) + scaleIn(tween(200), initialScale = 0.78f)) togetherWith
                            (slideOutVertically(tween(160)) { it / 2 } + fadeOut(tween(140)) + scaleOut(tween(160), targetScale = 0.78f))
                    },
                    label = "notificationCountBadge"
                ) { count ->
                    Text(
                        text = count.coerceAtMost(99).toString(),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        lineHeight = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        } else if (allCompleted) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 6.dp, end = 6.dp)
                    .size(16.dp)
                    .graphicsLayer {
                        val pulse = ambientPulseState?.value ?: 1f
                        scaleX = pulse
                        scaleY = pulse
                    }
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.background)
                    .padding(1.5.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(primaryColor, successColor)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                FourPointSparkleGlyph(
                    color = Color.White,
                    modifier = Modifier.size(8.dp)
                )
            }
        }
    }
}

@Composable
private fun SegmentedPillItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
        animationSpec = tween(180),
        label = "segBg"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) DaySpaceTheme.colors.textPrimary else DaySpaceTheme.colors.textSecondary,
        animationSpec = tween(180),
        label = "segText"
    )
    Surface(
        shape = RoundedCornerShape(17.dp),
        color = bgColor,
        shadowElevation = if (selected) 1.5.dp else 0.dp,
        modifier = Modifier
            .clip(RoundedCornerShape(17.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = textColor,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)
        )
    }
}

/**
 * Floating Search Pill + Circular Blue '+' FAB side-by-side at bottom
 * Directly replicating Screenshot 2 of Microsoft OneDrive Android.
 */
@Composable
fun OneDriveFloatingSearchAndFab(
    searchPlaceholder: String,
    onSearchClick: () -> Unit,
    onFabClick: () -> Unit,
    onFabSwipeLeft: (() -> Unit)? = null,
    isCreateOpen: Boolean = false,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val reduceMotion = LocalReduceMotion.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    val scope = rememberCoroutineScope()
    val currentOnFabClick by rememberUpdatedState(onFabClick)
    val currentOnFabSwipeLeft by rememberUpdatedState(onFabSwipeLeft)
    val swipeThresholdPx = with(density) { 38.dp.toPx() }
    val maxPullPx = with(density) { 46.dp.toPx() }
    val dragX = remember { androidx.compose.animation.core.Animatable(0f) }
    var isPressing by remember { mutableStateOf(false) }

    val fabRotation by animateFloatAsState(
        targetValue = if (isCreateOpen && !reduceMotion) 45f else 0f,
        animationSpec = DaySpaceMotionSpecs.SnappySpring,
        label = "fabPlusRotation"
    )
    val fabScale by animateFloatAsState(
        targetValue = if (isPressing && !reduceMotion) 0.92f else 1f,
        animationSpec = DaySpaceMotionSpecs.SnappySpring,
        label = "fabPressScale"
    )
    Surface(
        shape = CircleShape,
        color = DaySpaceTheme.colors.textPrimary,
        contentColor = MaterialTheme.colorScheme.surface,
        shadowElevation = 6.dp,
        modifier = modifier
            .navigationBarsPadding()
            .padding(end = 16.dp, bottom = 14.dp)
            .size(56.dp)
            .border(
                width = 1.25.dp,
                brush = Brush.linearGradient(
                    listOf(
                        Color(0xFF38BDF8).copy(alpha = 0.70f),
                        Color(0xFF818CF8).copy(alpha = 0.65f),
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.75f)
                    )
                ),
                shape = CircleShape
            )
            .graphicsLayer {
                translationX = dragX.value
                scaleX = fabScale
                scaleY = fabScale
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    isPressing = true
                    var totalDx = 0f
                    var totalDy = 0f
                    var swipedLeft = false
                    var cancelled = false
                    val touchSlop = viewConfiguration.touchSlop

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                        if (change == null || !change.pressed) {
                            if (change == null) cancelled = true
                            break
                        }
                        val delta = change.position - change.previousPosition
                        totalDx += delta.x
                        totalDy += delta.y

                        if (currentOnFabSwipeLeft != null && totalDx < 0f && kotlin.math.abs(totalDx) > kotlin.math.abs(totalDy)) {
                            change.consume()
                            val targetPull = totalDx.coerceIn(-maxPullPx, 0f)
                            scope.launch { dragX.snapTo(targetPull) }
                            if (!swipedLeft && totalDx <= -swipeThresholdPx) {
                                swipedLeft = true
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                currentOnFabSwipeLeft?.invoke()
                            }
                        }
                    }

                    isPressing = false
                    scope.launch {
                        dragX.animateTo(0f, animationSpec = DaySpaceMotionSpecs.SnappySpring)
                    }
                    if (!cancelled && !swipedLeft &&
                        kotlin.math.abs(totalDx) <= touchSlop &&
                        kotlin.math.abs(totalDy) <= touchSlop
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        currentOnFabClick()
                    }
                }
            }
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = "Create",
                modifier = Modifier
                    .size(26.dp)
                    .graphicsLayer { rotationZ = fabRotation }
            )
        }
    }
}

/**
 * Borderless Fluent 2 pill strip (replaces Material 3 bordered FilterChips).
 */
@Composable
fun OneDrivePillStrip(
    items: List<Pair<String, String>>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { (key, label) ->
            val selected = key == selectedKey
            val bg by animateColorAsState(
                targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                animationSpec = tween(160),
                label = "pillBg"
            )
            val fg by animateColorAsState(
                targetValue = if (selected) MaterialTheme.colorScheme.primary else DaySpaceTheme.colors.textPrimary,
                animationSpec = tween(160),
                label = "pillFg"
            )
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = bg,
                modifier = Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onSelect(key) }
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = fg,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@Composable
fun OneDriveBottomNav(
    selectedTab: MainTab,
    isEnglish: Boolean,
    onSelectTab: (MainTab) -> Unit,
    selectedTabFractionProvider: () -> Float = { selectedTab.ordinal.toFloat() },
    containerColor: Color = MaterialTheme.colorScheme.surface,
    modifier: Modifier = Modifier
) {
    val tabs = MainTab.entries
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = containerColor,
        tonalElevation = 0.dp
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEach { tab ->
                        val selected = tab == selectedTab
                        val icon = when (tab) {
                            MainTab.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
                            MainTab.FILES -> if (selected) Icons.Filled.Folder else Icons.Outlined.Folder
                            MainTab.PLANS -> if (selected) Icons.Filled.CalendarMonth else Icons.Outlined.CalendarMonth
                            MainTab.PHOTOS -> if (selected) Icons.Filled.PhotoLibrary else Icons.Outlined.PhotoLibrary
                            MainTab.ME -> if (selected) Icons.Filled.Person else Icons.Outlined.Person
                        }
                        val tint by animateColorAsState(
                            targetValue = if (selected) MaterialTheme.colorScheme.primary else DaySpaceTheme.colors.textSecondary,
                            animationSpec = tween(180),
                            label = "navTint_${tab.name}"
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tab_${tab.route}")
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectTab(tab) }
                                .padding(top = 3.dp, bottom = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            AnimatedMainTabIcon(
                                tab = tab,
                                icon = icon,
                                selected = selected,
                                tint = tint,
                                contentDescription = if (isEnglish) tab.labelEn else tab.labelVi
                            )
                            Spacer(modifier = Modifier.height(1.dp))
                            Text(
                                text = if (isEnglish) tab.labelEn else tab.labelVi,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                color = tint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Sliding monochrome black underline indicator tracking swipe 1:1 on GPU
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(1f / tabs.size.toFloat())
                            .graphicsLayer {
                                val slotWidthPx = size.width
                                val fraction = selectedTabFractionProvider()
                                    .coerceIn(0f, (tabs.size - 1).toFloat())
                                translationX = fraction * slotWidthPx
                            }
                            .padding(bottom = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(24.dp)
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.primary,
                                            Color(0xFF6366F1),
                                            Color(0xFF06B6D4)
                                        )
                                    )
                                )
                        )
                    }
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
        }
    }
}

@Composable
private fun AnimatedMainTabIcon(
    tab: MainTab,
    icon: ImageVector,
    selected: Boolean,
    tint: Color,
    contentDescription: String
) {
    val iconScale = remember { Animatable(1f) }
    val iconScaleY = remember { Animatable(1f) }
    val iconRotZ = remember { Animatable(0f) }
    val iconRotX = remember { Animatable(0f) }
    val iconTransYDp = remember { Animatable(0f) }
    val accentProgress = remember { Animatable(1f) }

    LaunchedEffect(selected, tab) {
        if (selected) {
            when (tab) {
                MainTab.HOME -> {
                    iconScale.snapTo(1.06f)
                    iconScaleY.snapTo(0.86f)
                    accentProgress.snapTo(0f)
                    launch {
                        iconScaleY.animateTo(1.07f, tween(130, easing = FastOutSlowInEasing))
                        iconScaleY.animateTo(
                            1f,
                            spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessMedium)
                        )
                    }
                    launch {
                        iconScale.animateTo(
                            1f,
                            spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium)
                        )
                    }
                    launch {
                        accentProgress.animateTo(1f, tween(430, easing = FastOutSlowInEasing))
                    }
                }

                MainTab.FILES -> {
                    iconScale.snapTo(0.90f)
                    iconRotZ.snapTo(0f)
                    launch {
                        iconScale.animateTo(1.06f, tween(120, easing = FastOutSlowInEasing))
                        iconScale.animateTo(1f, tween(240, easing = FastOutSlowInEasing))
                    }
                    launch {
                        iconRotZ.animateTo(
                            0f,
                            keyframes {
                                durationMillis = 380
                                -11f at 95
                                4f at 220
                                -1.5f at 300
                            }
                        )
                    }
                }

                MainTab.PLANS -> {
                    iconScale.snapTo(0.90f)
                    iconRotX.snapTo(0f)
                    launch {
                        iconScale.animateTo(1.05f, tween(130, easing = FastOutSlowInEasing))
                        iconScale.animateTo(1f, tween(250, easing = FastOutSlowInEasing))
                    }
                    launch {
                        iconRotX.animateTo(
                            0f,
                            keyframes {
                                durationMillis = 400
                                -30f at 110
                                8f at 240
                            }
                        )
                    }
                }

                MainTab.PHOTOS -> {
                    iconScale.snapTo(0.90f)
                    iconRotZ.snapTo(0f)
                    accentProgress.snapTo(0f)
                    launch {
                        iconScale.animateTo(1.08f, tween(120, easing = FastOutSlowInEasing))
                        iconScale.animateTo(1f, tween(240, easing = FastOutSlowInEasing))
                    }
                    launch {
                        iconRotZ.animateTo(
                            0f,
                            keyframes {
                                durationMillis = 380
                                7f at 90
                                -4.5f at 210
                            }
                        )
                    }
                    launch {
                        accentProgress.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
                    }
                }

                MainTab.ME -> {
                    iconScale.snapTo(0.90f)
                    iconTransYDp.snapTo(4f)
                    launch {
                        iconScale.animateTo(1.05f, tween(140, easing = FastOutSlowInEasing))
                        iconScale.animateTo(1f, tween(220, easing = FastOutSlowInEasing))
                    }
                    launch {
                        iconTransYDp.animateTo(-2f, tween(150, easing = FastOutSlowInEasing))
                        iconTransYDp.animateTo(0f, tween(210, easing = FastOutSlowInEasing))
                    }
                }
            }
        } else {
            iconScale.snapTo(1f)
            iconScaleY.snapTo(1f)
            iconRotZ.snapTo(0f)
            iconRotX.snapTo(0f)
            iconTransYDp.snapTo(0f)
            accentProgress.snapTo(1f)
        }
    }

    val glintPath = remember { Path() }
    Box(
        modifier = Modifier
            .size(26.dp)
            .drawBehind {
                val effectP = accentProgress.value
                if (effectP < 0.99f) {
                    when (tab) {
                        MainTab.HOME -> {
                            val radius = size.minDimension * (0.34f + effectP * 0.36f)
                            val alpha = (1f - effectP).coerceIn(0f, 1f) * 0.34f
                            drawCircle(
                                color = tint.copy(alpha = alpha),
                                radius = radius,
                                style = Stroke(width = 1.25.dp.toPx())
                            )
                        }

                        MainTab.PHOTOS -> {
                            val glintAlpha = if (effectP < 0.5f) effectP * 2f else (1f - effectP) * 2f
                            val r = 4.2.dp.toPx() * (0.6f + 0.4f * glintAlpha)
                            val cx = size.width * 0.84f
                            val cy = size.height * 0.16f
                            val inner = r * 0.28f
                            glintPath.reset()
                            glintPath.moveTo(cx, cy - r)
                            glintPath.quadraticTo(cx + inner * 0.45f, cy - inner * 0.45f, cx + r, cy)
                            glintPath.quadraticTo(cx + inner * 0.45f, cy + inner * 0.45f, cx, cy + r)
                            glintPath.quadraticTo(cx - inner * 0.45f, cy + inner * 0.45f, cx - r, cy)
                            glintPath.quadraticTo(cx - inner * 0.45f, cy - inner * 0.45f, cx, cy - r)
                            glintPath.close()
                            drawPath(
                                path = glintPath,
                                color = tint.copy(alpha = glintAlpha.coerceIn(0f, 1f) * 0.85f)
                            )
                        }

                        else -> Unit
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {

        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier
                .size(21.dp)
                .graphicsLayer {
                    scaleX = iconScale.value
                    scaleY = iconScaleY.value
                    rotationZ = iconRotZ.value
                    rotationX = iconRotX.value
                    translationY = iconTransYDp.value * density
                    if (tab == MainTab.FILES) {
                        transformOrigin = TransformOrigin(0.5f, 0.85f)
                    }
                    if (tab == MainTab.PLANS) {
                        cameraDistance = 10f * density
                    }
                }
        )
    }
}

@Composable
fun OneDriveFolderRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .bouncyPress(0.985f)
            .clickable(onClick = onClick)
            .padding(start = 16.dp, end = 6.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Filled.Folder,
            contentDescription = null,
            tint = DaySpaceTheme.colors.folderAmber,
            modifier = Modifier.size(34.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = DaySpaceTheme.colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = DaySpaceTheme.colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = onMoreClick) {
            Icon(
                imageVector = Icons.Filled.MoreVert,
                contentDescription = "More options",
                tint = DaySpaceTheme.colors.textSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OneDriveFileRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    iconContainerColor: Color = Color.Transparent,
    isStarred: Boolean = false,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .bouncyPress(0.985f)
            .then(
                if (onLongClick != null) {
                    Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
                } else {
                    Modifier.clickable(onClick = onClick)
                }
            )
            .padding(start = 18.dp, end = 6.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Direct Fluent icon (no bulky Material box container)
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(28.dp)
        )
        Spacer(modifier = Modifier.width(18.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = DaySpaceTheme.colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = DaySpaceTheme.colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (isStarred) {
            val starScale by animateFloatAsState(
                targetValue = 1f,
                animationSpec = DaySpaceMotionSpecs.BouncySpring,
                label = "rowStarScale"
            )
            Icon(
                imageVector = Icons.Filled.Star,
                contentDescription = "Starred",
                tint = DaySpaceTheme.colors.folderAmber,
                modifier = Modifier
                    .padding(end = 4.dp)
                    .size(18.dp)
                    .graphicsLayer {
                        scaleX = starScale
                        scaleY = starScale
                    }
            )
        }
        IconButton(onClick = onMoreClick) {
            Icon(
                imageVector = Icons.Filled.MoreVert,
                contentDescription = "More options",
                tint = DaySpaceTheme.colors.textSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun OneDriveSectionHeader(
    title: String,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = DaySpaceTheme.colors.textPrimary
        )
        if (actionText != null && onActionClick != null) {
            Text(
                text = actionText,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onActionClick)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
fun OneDriveProgressBar(
    progress: Float,
    color: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    val clamped = progress.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = clamped,
        animationSpec = if (reduceMotion) tween(0) else DaySpaceMotionSpecs.SoftSpring,
        label = "progressAnim"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(5.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animatedProgress)
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color)
                .then(
                    if (!reduceMotion && clamped in 0.01f..0.99f) Modifier.shimmer() else Modifier
                )
        )
    }
}

@Composable
fun DaySpaceSafeImage(
    path: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val file = File(path)
    val reduceMotion = LocalReduceMotion.current
    if (path.isNotBlank() && file.exists()) {
        var isLoaded by remember(path) { mutableStateOf(false) }
        Box(modifier = modifier) {
            if (!isLoaded) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .then(if (!reduceMotion) Modifier.shimmer() else Modifier)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                )
            }
            AsyncImage(
                model = file,
                contentDescription = contentDescription,
                contentScale = contentScale,
                onSuccess = { isLoaded = true },
                onError = { isLoaded = true },
                modifier = Modifier.matchParentSize()
            )
        }
    } else {
        Box(
            modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.PhotoLibrary,
                contentDescription = contentDescription,
                tint = DaySpaceTheme.colors.textSecondary,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}
