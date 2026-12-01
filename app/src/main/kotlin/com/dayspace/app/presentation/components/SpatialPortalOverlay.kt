package com.dayspace.app.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.dayspace.app.domain.model.MainTab
import com.dayspace.app.domain.model.UtilityFolderType
import com.dayspace.app.ui.components.DaySpaceSafeImage
import com.dayspace.app.ui.components.OneDriveProgressBar
import com.dayspace.app.ui.theme.DaySpaceTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

sealed interface PortalDestination {
    val targetTab: MainTab
    val destinationLabelVi: String
    val destinationLabelEn: String

    data class PlanGoal(val goalId: Long) : PortalDestination {
        override val targetTab = MainTab.PLANS
        override val destinationLabelVi = "Kế hoạch"
        override val destinationLabelEn = "Plans"
    }

    data class PlanEvent(val eventId: Long) : PortalDestination {
        override val targetTab = MainTab.PLANS
        override val destinationLabelVi = "Lịch cá nhân"
        override val destinationLabelEn = "Calendar"
    }

    data class PlanHabit(val habitId: Long) : PortalDestination {
        override val targetTab = MainTab.PLANS
        override val destinationLabelVi = "Thói quen"
        override val destinationLabelEn = "Habits"
    }

    data class GalleryTab(val boardId: Long? = null) : PortalDestination {
        override val targetTab = MainTab.PHOTOS
        override val destinationLabelVi = "Bộ sưu tập"
        override val destinationLabelEn = "Gallery"
    }

    data class FilesFolder(val folder: UtilityFolderType) : PortalDestination {
        override val targetTab = MainTab.FILES
        override val destinationLabelVi = folder.titleVi
        override val destinationLabelEn = folder.titleEn
    }
}

data class PortalPreviewItem(
    val label: String,
    val isDone: Boolean = false
)

data class SpatialPortalPayload(
    val cardKey: String,
    val title: String,
    val subtitle: String,
    val progressPercent: Int? = null,
    val sourceRectInRoot: Rect,
    val destination: PortalDestination,
    val previewItems: List<PortalPreviewItem> = emptyList(),
    val previewImagePaths: List<String> = emptyList(),
    val onShortHoldRelease: () -> Unit
)

enum class SpatialPortalPhase {
    IDLE,
    LIFTED,
    GLIDING,
    LANDING
}

@Stable
class SpatialPortalController {
    var phase by mutableStateOf(SpatialPortalPhase.IDLE)
        private set
    var payload by mutableStateOf<SpatialPortalPayload?>(null)
        private set
    var destinationRectInRoot by mutableStateOf<Rect?>(null)
        private set
    var activeFocusDestination by mutableStateOf<PortalDestination?>(null)
        private set
    var highlightedDestination by mutableStateOf<PortalDestination?>(null)
        private set
    var dragOffsetPx by mutableStateOf(Offset.Zero)
        private set
    var manualScrubProgress by mutableFloatStateOf(0f)
        private set
    var autoChargeProgress by mutableFloatStateOf(0f)
        private set
    var isCancelZone by mutableStateOf(false)
        private set

    val isLiftedOrFlying: Boolean
        get() = phase != SpatialPortalPhase.IDLE

    val isWorldGliding: Boolean
        get() = phase == SpatialPortalPhase.GLIDING || phase == SpatialPortalPhase.LANDING

    val effectiveScrubProgress: Float
        get() = when (phase) {
            SpatialPortalPhase.IDLE -> 0f
            SpatialPortalPhase.LIFTED -> maxOf(manualScrubProgress, autoChargeProgress).coerceIn(0f, 1f)
            SpatialPortalPhase.GLIDING, SpatialPortalPhase.LANDING -> 1f
        }

    val liftedCardKey: String?
        get() = if (phase != SpatialPortalPhase.IDLE) payload?.cardKey else null

    fun startLift(newPayload: SpatialPortalPayload) {
        if (phase != SpatialPortalPhase.IDLE) return
        payload = newPayload
        destinationRectInRoot = null
        dragOffsetPx = Offset.Zero
        manualScrubProgress = 0f
        autoChargeProgress = 0f
        isCancelZone = false
        phase = SpatialPortalPhase.LIFTED
    }

    fun updateLiftGesture(dragOffset: Offset, manualScrub: Float, cancelZone: Boolean) {
        if (phase != SpatialPortalPhase.LIFTED) return
        dragOffsetPx = dragOffset
        manualScrubProgress = if (cancelZone) 0f else manualScrub.coerceIn(0f, 1f)
        isCancelZone = cancelZone
    }

    fun updateAutoCharge(progress: Float) {
        if (phase == SpatialPortalPhase.LIFTED && !isCancelZone) {
            autoChargeProgress = progress.coerceIn(0f, 1f)
        }
    }

    fun releaseBeforeFlight() {
        val current = payload
        val cancelled = isCancelZone
        reset()
        if (!cancelled) {
            current?.onShortHoldRelease?.invoke()
        }
    }

    fun cancelLift() {
        if (phase == SpatialPortalPhase.LIFTED) {
            reset()
        }
    }

    fun startWorldGlide(onSwitchTab: (PortalDestination) -> Unit) {
        val current = payload ?: return
        activeFocusDestination = current.destination
        dragOffsetPx = Offset.Zero
        manualScrubProgress = 1f
        autoChargeProgress = 1f
        isCancelZone = false
        phase = SpatialPortalPhase.GLIDING
        onSwitchTab(current.destination)
    }

    fun reportDestinationRect(destination: PortalDestination, rect: Rect) {
        if ((phase == SpatialPortalPhase.GLIDING || phase == SpatialPortalPhase.LANDING) &&
            activeFocusDestination == destination &&
            rect.width > 10f &&
            rect.height > 10f
        ) {
            destinationRectInRoot = rect
        }
    }

    fun beginLanding() {
        if (phase == SpatialPortalPhase.GLIDING) {
            phase = SpatialPortalPhase.LANDING
        }
    }

    fun finishLanding() {
        val landedDest = activeFocusDestination
        phase = SpatialPortalPhase.IDLE
        payload = null
        destinationRectInRoot = null
        dragOffsetPx = Offset.Zero
        manualScrubProgress = 0f
        autoChargeProgress = 0f
        isCancelZone = false
        highlightedDestination = landedDest
    }

    fun clearHighlight() {
        highlightedDestination = null
        activeFocusDestination = null
    }

    private fun reset() {
        phase = SpatialPortalPhase.IDLE
        payload = null
        destinationRectInRoot = null
        dragOffsetPx = Offset.Zero
        manualScrubProgress = 0f
        autoChargeProgress = 0f
        isCancelZone = false
    }
}

/**
 * Clean long-press detector for cards without portal flight: consumes in Initial pass once
 * the 380ms hold threshold triggers so child `clickable` elements never fire a stray tap on release.
 */
fun Modifier.longPressSheetGesture(
    enabled: Boolean = true,
    onLongPress: () -> Unit
): Modifier {
    if (!enabled) return this
    return this.pointerInput(enabled) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val slop = viewConfiguration.touchSlop
            val interrupted = withTimeoutOrNull(380L) {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Main)
                    val change = event.changes.firstOrNull { it.id == down.id } ?: return@withTimeoutOrNull true
                    if (!change.pressed || change.isConsumed) return@withTimeoutOrNull true
                    if ((change.position - down.position).getDistance() > slop) {
                        return@withTimeoutOrNull true
                    }
                }
                @Suppress("UNREACHABLE_CODE")
                true
            }
            if (interrupted == true) return@awaitEachGesture

            onLongPress()
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                change.consume()
                if (!change.pressed) break
            }
        }
    }
}

/**
 * Spatial Hold & Finger-Scrub Portal Gesture:
 * - Before 320ms: reads in Main pass without consuming so clicks/scrolls behave normally.
 * - At 320ms: lifts card with live peek tray & sparkle shimmer; consumes in Initial pass.
 * - While held:
 *   - Drag horizontally > 16dp scrubs the world preview smoothly; >= 96dp launches immediately.
 *   - Drag straight downward >= 88dp enters safe Cancel Zone ("Thả tay để hủy").
 *   - Hold steady ~720ms (total ~1040ms) auto-completes glide unless in Cancel Zone.
 * - Release early (outside Cancel Zone): opens contextual quick-action sheet.
 */
fun Modifier.portalHoldGesture(
    enabled: Boolean = true,
    controller: SpatialPortalController,
    buildPayload: () -> SpatialPortalPayload?,
    onStartGlide: (PortalDestination) -> Unit
): Modifier {
    if (!enabled) return this
    return this.pointerInput(enabled, controller) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val slop = viewConfiguration.touchSlop
            val scrubStartPx = with(density) { 16.dp.toPx() }
            val scrubFullPx = with(density) { 96.dp.toPx() }
            val cancelDownPx = with(density) { 88.dp.toPx() }

            var lifted = false
            var flightStarted = false
            try {
                val interruptedBeforeLift = withTimeoutOrNull(320L) {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: return@withTimeoutOrNull true
                        if (!change.pressed || change.isConsumed) return@withTimeoutOrNull true
                        if ((change.position - down.position).getDistance() > slop) {
                            return@withTimeoutOrNull true
                        }
                    }
                    @Suppress("UNREACHABLE_CODE")
                    true
                }
                if (interruptedBeforeLift == true) {
                    return@awaitEachGesture
                }

                val built = buildPayload() ?: return@awaitEachGesture
                if (built.sourceRectInRoot.width <= 10f || built.sourceRectInRoot.height <= 10f) {
                    return@awaitEachGesture
                }
                lifted = true
                controller.startLift(built)

                var activeHoldMs = 0L
                var lastEventTime = System.currentTimeMillis()
                val autoGlideHoldMs = 720L
                var releasedEarly = false

                while (true) {
                    val event = withTimeoutOrNull(32L) {
                        awaitPointerEvent(PointerEventPass.Initial)
                    }
                    val now = System.currentTimeMillis()
                    val dt = (now - lastEventTime).coerceIn(0L, 64L)
                    lastEventTime = now

                    if (event == null) {
                        if (!controller.isCancelZone) {
                            activeHoldMs += dt
                            val autoFrac = (activeHoldMs.toFloat() / autoGlideHoldMs).coerceIn(0f, 1f)
                            controller.updateAutoCharge(autoFrac)
                            if (autoFrac >= 1f) {
                                break
                            }
                        }
                        continue
                    }

                    val change = event.changes.firstOrNull { it.id == down.id }
                    if (change == null) {
                        releasedEarly = true
                        break
                    }
                    change.consume()
                    if (!change.pressed) {
                        releasedEarly = true
                        break
                    }

                    val delta = change.position - down.position
                    val absDx = abs(delta.x)
                    val cancelZone = delta.y >= cancelDownPx && absDx < cancelDownPx * 0.72f
                    val manualScrub = if (!cancelZone && absDx > scrubStartPx) {
                        ((absDx - scrubStartPx) / scrubFullPx).coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    controller.updateLiftGesture(
                        dragOffset = delta,
                        manualScrub = manualScrub,
                        cancelZone = cancelZone
                    )

                    if (cancelZone) {
                        // Gentle decay while inside cancel zone
                        activeHoldMs = (activeHoldMs - dt).coerceAtLeast(0L)
                        controller.updateAutoCharge(0f)
                    } else {
                        activeHoldMs += dt
                        val autoFrac = (activeHoldMs.toFloat() / autoGlideHoldMs).coerceIn(0f, 1f)
                        controller.updateAutoCharge(autoFrac)
                        if (manualScrub >= 1f || autoFrac >= 1f) {
                            break
                        }
                    }
                }

                if (releasedEarly) {
                    controller.releaseBeforeFlight()
                    return@awaitEachGesture
                }

                flightStarted = true
                controller.startWorldGlide(onStartGlide)

                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    change.consume()
                    if (!change.pressed) break
                }
            } finally {
                if (lifted && !flightStarted && controller.phase == SpatialPortalPhase.LIFTED) {
                    controller.cancelLift()
                }
            }
        }
    }
}

private val PortalGlideEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

@Composable
fun SpatialPortalOverlay(
    controller: SpatialPortalController,
    isEnglish: Boolean,
    modifier: Modifier = Modifier
) {
    val currentPayload = controller.payload ?: return
    val phase = controller.phase
    if (phase == SpatialPortalPhase.IDLE) return

    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val latestController by rememberUpdatedState(controller)

    val liftScale = remember(currentPayload.cardKey) { Animatable(1f) }
    val landAnim = remember(currentPayload.cardKey) { Animatable(0f) }
    val fadeOut = remember(currentPayload.cardKey) { Animatable(1f) }

    LaunchedEffect(phase, currentPayload.cardKey) {
        when (phase) {
            SpatialPortalPhase.LIFTED -> {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                liftScale.animateTo(1.035f, tween(220, easing = FastOutSlowInEasing))
            }
            SpatialPortalPhase.GLIDING -> {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                // Wait for 520ms parallax world glide + layout settle so destinationRect is measured
                delay(560L)
                latestController.beginLanding()
            }
            SpatialPortalPhase.LANDING -> {
                landAnim.animateTo(1f, tween(320, easing = PortalGlideEasing))
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                liftScale.animateTo(1f, tween(140, easing = FastOutSlowInEasing))
                fadeOut.animateTo(0f, tween(140))
                latestController.finishLanding()
            }
            SpatialPortalPhase.IDLE -> Unit
        }
    }

    LaunchedEffect(controller.isCancelZone, phase) {
        if (phase == SpatialPortalPhase.LIFTED && controller.isCancelZone) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "portalSparkle")
    val shimmerPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1150, easing = LinearEasing), RepeatMode.Restart),
        label = "shimmer"
    )
    val bobPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart),
        label = "bob"
    )

    val primaryColor = MaterialTheme.colorScheme.primary
    val amberColor = DaySpaceTheme.colors.folderAmber
    val errorColor = MaterialTheme.colorScheme.error

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val screenWidthPx = with(density) { maxWidth.toPx() }
        val screenHeightPx = with(density) { maxHeight.toPx() }
        val sideInsetPx = with(density) { 14.dp.toPx() }
        val topSafePx = with(density) { 112.dp.toPx() }
        val bottomSafePx = with(density) { 235.dp.toPx() }

        val rawSource = currentPayload.sourceRectInRoot
        val liftedLeft = sideInsetPx.coerceAtLeast(rawSource.left)
        val liftedRight = (screenWidthPx - sideInsetPx).coerceAtMost(rawSource.right)
        val liftedWidth = (liftedRight - liftedLeft).coerceAtLeast(with(density) { 220.dp.toPx() })
        val liftedTop = rawSource.top.coerceIn(topSafePx, (screenHeightPx - bottomSafePx).coerceAtLeast(topSafePx))

        val fallbackTargetTop = (liftedTop * 0.48f).coerceAtLeast(with(density) { 150.dp.toPx() })
        val fallbackTarget = Rect(
            left = sideInsetPx,
            top = fallbackTargetTop,
            right = screenWidthPx - sideInsetPx,
            bottom = fallbackTargetTop + rawSource.height
        )
        val target = controller.destinationRectInRoot ?: fallbackTarget

        val t = landAnim.value
        val curLeft = liftedLeft + (target.left - liftedLeft) * t
        val curTop = liftedTop + (target.top - liftedTop) * t
        val curWidth = liftedWidth + (target.width - liftedWidth) * t

        // Finger-following spring offset when lifted (returns cleanly to 0 when gliding/landing)
        val fingerFollowX by animateFloatAsState(
            targetValue = if (phase == SpatialPortalPhase.LIFTED) {
                (controller.dragOffsetPx.x * 0.22f).coerceIn(
                    -with(density) { 36.dp.toPx() },
                    with(density) { 36.dp.toPx() }
                )
            } else 0f,
            animationSpec = tween(if (phase == SpatialPortalPhase.LIFTED) 60 else 240, easing = FastOutSlowInEasing),
            label = "fingerFollowX"
        )
        val fingerFollowY by animateFloatAsState(
            targetValue = if (phase == SpatialPortalPhase.LIFTED) {
                (controller.dragOffsetPx.y * 0.16f).coerceIn(
                    -with(density) { 24.dp.toPx() },
                    with(density) { 48.dp.toPx() }
                )
            } else 0f,
            animationSpec = tween(if (phase == SpatialPortalPhase.LIFTED) 60 else 240, easing = FastOutSlowInEasing),
            label = "fingerFollowY"
        )
        val fingerTiltDeg by animateFloatAsState(
            targetValue = if (phase == SpatialPortalPhase.LIFTED) {
                (controller.dragOffsetPx.x / screenWidthPx * 6f).coerceIn(-2.5f, 2.5f)
            } else 0f,
            animationSpec = tween(120, easing = FastOutSlowInEasing),
            label = "fingerTilt"
        )

        val bobPx = if (phase == SpatialPortalPhase.LANDING || controller.isCancelZone) {
            0f
        } else {
            sin(bobPhase) * with(density) { 2.2.dp.toPx() }
        }

        val backdropAlpha by animateFloatAsState(
            targetValue = when {
                phase == SpatialPortalPhase.LIFTED && controller.isCancelZone -> 0.14f
                phase == SpatialPortalPhase.LIFTED -> 0.24f
                phase == SpatialPortalPhase.GLIDING -> 0.14f
                else -> 0f
            },
            animationSpec = tween(220),
            label = "backdropAlpha"
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = backdropAlpha))
        )

        val cardWidthDp = with(density) { curWidth.toDp() }.coerceAtLeast(180.dp)
        // Morphing corner radius 16.dp -> 12.dp & border width 1.6.dp -> 1.dp upon landing
        val morphCornerDp = (16f - 4f * t).dp
        val morphBorderDp = (1.6f - 0.6f * t).dp
        val isCancel = phase == SpatialPortalPhase.LIFTED && controller.isCancelZone

        Column(
            modifier = Modifier
                .offset {
                    IntOffset(
                        (curLeft + fingerFollowX).roundToInt(),
                        (curTop + bobPx + fingerFollowY).roundToInt()
                    )
                }
                .width(cardWidthDp)
                .graphicsLayer {
                    val activeScale = if (isCancel) 0.96f else liftScale.value
                    scaleX = activeScale
                    scaleY = activeScale
                    rotationZ = fingerTiltDeg
                    alpha = fadeOut.value
                },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = (20f * (1f - t * 0.85f)).dp,
                        shape = RoundedCornerShape(morphCornerDp),
                        ambientColor = if (isCancel) errorColor.copy(alpha = 0.30f) else primaryColor.copy(alpha = 0.48f),
                        spotColor = if (isCancel) errorColor.copy(alpha = 0.35f) else primaryColor.copy(alpha = 0.58f)
                    )
                    .clip(RoundedCornerShape(morphCornerDp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(
                        width = morphBorderDp,
                        brush = if (isCancel) {
                            Brush.linearGradient(listOf(errorColor.copy(alpha = 0.65f), errorColor.copy(alpha = 0.40f)))
                        } else {
                            Brush.linearGradient(
                                colors = listOf(
                                    primaryColor.copy(alpha = 0.85f),
                                    amberColor.copy(alpha = 0.95f),
                                    Color(0xFF4CC2FF).copy(alpha = 0.85f),
                                    primaryColor.copy(alpha = 0.85f)
                                ),
                                start = Offset(shimmerPhase * curWidth - 180f, 0f),
                                end = Offset(shimmerPhase * curWidth + 240f, 180f)
                            )
                        },
                        shape = RoundedCornerShape(morphCornerDp)
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (isCancel) Icons.Filled.Close else Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = if (isCancel) errorColor else amberColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = currentPayload.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = DaySpaceTheme.colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (currentPayload.subtitle.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = currentPayload.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = DaySpaceTheme.colors.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    currentPayload.progressPercent?.let { pct ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isEnglish) "Progress" else "Tiến độ",
                                style = MaterialTheme.typography.labelSmall,
                                color = DaySpaceTheme.colors.textSecondary
                            )
                            Text(
                                text = "$pct%",
                                style = MaterialTheme.typography.labelSmall,
                                color = primaryColor,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        OneDriveProgressBar(progress = pct / 100f)
                    }

                    // Peek-and-Act live preview items (steps, tasks, habits) while lifted/gliding
                    AnimatedVisibility(
                        visible = currentPayload.previewItems.isNotEmpty() && !isCancel && phase != SpatialPortalPhase.LANDING,
                        enter = expandVertically(tween(200)) + fadeIn(tween(180)),
                        exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
                    ) {
                        Column(modifier = Modifier.padding(top = 8.dp)) {
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = DaySpaceTheme.colors.divider.copy(alpha = 0.6f)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            currentPayload.previewItems.take(3).forEach { item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (item.isDone) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                        contentDescription = null,
                                        tint = if (item.isDone) DaySpaceTheme.colors.success else DaySpaceTheme.colors.textSecondary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (item.isDone) DaySpaceTheme.colors.textSecondary else DaySpaceTheme.colors.textPrimary,
                                        textDecoration = if (item.isDone) TextDecoration.LineThrough else TextDecoration.None,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // Cascade photo thumbnails for Gallery portal
                    AnimatedVisibility(
                        visible = currentPayload.previewImagePaths.isNotEmpty() && !isCancel && phase != SpatialPortalPhase.LANDING,
                        enter = expandVertically(tween(200)) + fadeIn(tween(180)),
                        exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            currentPayload.previewImagePaths.take(3).forEachIndexed { idx, path ->
                                val fanDeg = when (idx) {
                                    0 -> -3f
                                    2 -> 3f
                                    else -> 0f
                                } * (1f - t)
                                DaySpaceSafeImage(
                                    path = path,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp)
                                        .graphicsLayer { rotationZ = fanDeg }
                                        .clip(RoundedCornerShape(8.dp))
                                )
                            }
                        }
                    }
                }

                // Shimmer & sparkle overlay (muted when in Cancel Zone or fading at Landing)
                if (!isCancel) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val sparkleAlphaScale = (1f - t * 0.85f).coerceIn(0f, 1f)
                        val sweepX = (size.width + 220f) * shimmerPhase - 110f
                        drawRoundRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.26f * sparkleAlphaScale),
                                    Color.Transparent
                                ),
                                start = Offset(sweepX - 95f, 0f),
                                end = Offset(sweepX + 95f, size.height)
                            ),
                            cornerRadius = CornerRadius(morphCornerDp.toPx())
                        )

                        val sparkleAnchors = listOf(
                            Offset(size.width * 0.12f, size.height * 0.22f),
                            Offset(size.width * 0.89f, size.height * 0.20f),
                            Offset(size.width * 0.78f, size.height * 0.80f),
                            Offset(size.width * 0.22f, size.height * 0.82f),
                            Offset(size.width * 0.52f, size.height * 0.14f),
                            Offset(size.width * 0.92f, size.height * 0.56f)
                        )
                        sparkleAnchors.forEachIndexed { idx, pt ->
                            val angle = shimmerPhase * 2f * PI.toFloat() + idx * 1.05f
                            val pulse = ((sin(angle) + 1f) * 0.5f).coerceIn(0.12f, 1f)
                            val r = (3.5.dp.toPx() + (idx % 2) * 2.dp.toPx()) * pulse
                            val starColor = when (idx % 3) {
                                0 -> amberColor
                                1 -> Color.White
                                else -> Color(0xFF66D1FF)
                            }
                            drawSparkleStar(
                                center = pt,
                                radius = r,
                                color = starColor.copy(alpha = pulse * 0.90f * sparkleAlphaScale)
                            )
                        }
                    }
                }
            }

            if (phase == SpatialPortalPhase.LIFTED || phase == SpatialPortalPhase.GLIDING) {
                Spacer(modifier = Modifier.height(8.dp))
                val destName = if (isEnglish) {
                    currentPayload.destination.destinationLabelEn
                } else {
                    currentPayload.destination.destinationLabelVi
                }
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    shadowElevation = 6.dp,
                    modifier = Modifier.border(
                        width = 0.8.dp,
                        color = if (isCancel) errorColor.copy(alpha = 0.50f) else primaryColor.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(20.dp)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (isCancel) Icons.Filled.Close else Icons.Filled.Flag,
                                contentDescription = null,
                                tint = if (isCancel) errorColor else primaryColor,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when {
                                    isCancel && isEnglish -> "Release to cancel"
                                    isCancel -> "Thả tay để hủy"
                                    phase == SpatialPortalPhase.GLIDING && isEnglish -> "Gliding to $destName..."
                                    phase == SpatialPortalPhase.GLIDING -> "Đang lướt sang $destName..."
                                    isEnglish -> "Slide or hold → Fly to $destName · ↓ Cancel"
                                    else -> "Giữ hoặc kéo ngang → $destName · ↓ Hủy"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isCancel) errorColor else DaySpaceTheme.colors.textPrimary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        if (phase == SpatialPortalPhase.LIFTED && !isCancel) {
                            Spacer(modifier = Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { controller.effectiveScrubProgress },
                                modifier = Modifier
                                    .width(196.dp)
                                    .height(2.5.dp)
                                    .clip(RoundedCornerShape(2.dp)),
                                color = primaryColor,
                                trackColor = DaySpaceTheme.colors.surfaceSubtle
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSparkleStar(
    center: Offset,
    radius: Float,
    color: Color
) {
    val inner = radius * 0.32f
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + inner, center.y - inner)
        lineTo(center.x + radius, center.y)
        lineTo(center.x + inner, center.y + inner)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - inner, center.y + inner)
        lineTo(center.x - radius, center.y)
        lineTo(center.x - inner, center.y - inner)
        close()
    }
    drawPath(path = path, color = color)
}
