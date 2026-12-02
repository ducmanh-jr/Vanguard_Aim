package com.dayspace.app.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Scroll-aware state holder for the Home screen's Facebook-style collapsible header + tab bar.
 *
 * Uses [NestedScrollConnection.onPreScroll] so the header block and the feed below it move
 * together edge-to-edge (at the exact 1:1 finger speed, never overlapping feed posts) before
 * handing off seamlessly to [LazyListState], and settles any partial remainder with a soft
 * non-bouncing spring in [onPostFling].
 */
@Stable
class HomeHeaderScrollState(
    initialHeaderHeightPx: Float,
    internal val nearTopThresholdPx: Float,
    private val coroutineScope: CoroutineScope? = null
) {
    var headerHeightPx by mutableFloatStateOf(initialHeaderHeightPx.coerceAtLeast(1f))
        private set

    /**
     * Vertical translation offset in pixels, always within `[-headerHeightPx, 0f]`.
     * `0f` = fully visible, `-headerHeightPx` = fully hidden.
     */
    var heightOffsetPx by mutableFloatStateOf(0f)
        private set

    private var lastScrollDeltaY: Float = 0f
    private var canScrollForwardProvider: () -> Boolean = { true }
    private var snapJob: Job? = null

    val nestedScrollConnection: NestedScrollConnection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            return consumePreScroll(available.y)
        }

        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
            settleSnapIfNeeded(velocityY = available.y)
            return Velocity.Zero
        }
    }

    fun updateHeaderHeightPx(heightPx: Float) {
        if (heightPx > 0f && heightPx != headerHeightPx) {
            val wasFullyHidden = heightOffsetPx <= -headerHeightPx + 0.5f
            headerHeightPx = heightPx
            heightOffsetPx = if (wasFullyHidden) {
                -heightPx
            } else {
                heightOffsetPx.coerceIn(-heightPx, 0f)
            }
        }
    }

    fun bindListState(listState: LazyListState) {
        canScrollForwardProvider = { listState.canScrollForward }
    }

    fun unbindListState() {
        canScrollForwardProvider = { true }
    }

    /**
     * Consumes vertical scroll delta 1:1 before the feed scrolls so the header and feed
     * move continuously together as one unit without overlapping feed items.
     */
    internal fun consumePreScroll(availableY: Float): Offset {
        if (availableY == 0f) return Offset.Zero
        snapJob?.cancel()

        if (availableY < 0f && !canScrollForwardProvider() && heightOffsetPx >= -0.5f) {
            return Offset.Zero
        }

        val next = (heightOffsetPx + availableY).coerceIn(-headerHeightPx, 0f)
        val consumedY = next - heightOffsetPx
        if (consumedY != 0f) {
            heightOffsetPx = next
            lastScrollDeltaY = consumedY
        }
        return Offset(0f, consumedY)
    }

    /**
     * Computes the snap target (`0f` or `-headerHeightPx`) when a scroll/fling ends
     * with the header partially visible, or `null` if already settled at an edge.
     */
    internal fun computeSnapTarget(velocityY: Float = 0f): Float? {
        val current = heightOffsetPx
        if (current >= -0.5f) return if (current == 0f) null else 0f
        if (current <= -headerHeightPx + 0.5f) {
            return if (abs(current + headerHeightPx) < 0.01f) null else -headerHeightPx
        }

        return when {
            velocityY > 300f -> 0f
            velocityY < -300f -> -headerHeightPx
            lastScrollDeltaY < 0f && current < -headerHeightPx * 0.25f -> -headerHeightPx
            lastScrollDeltaY > 0f && current > -headerHeightPx * 0.75f -> 0f
            abs(current) < headerHeightPx * 0.5f -> 0f
            else -> -headerHeightPx
        }
    }

    internal fun settleSnapIfNeeded(velocityY: Float = 0f) {
        val target = computeSnapTarget(velocityY) ?: return
        val scope = coroutineScope
        if (scope == null) {
            heightOffsetPx = target
            return
        }
        snapJob?.cancel()
        snapJob = scope.launch {
            animate(
                initialValue = heightOffsetPx,
                targetValue = target,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) { value, _ ->
                heightOffsetPx = value.coerceIn(-headerHeightPx, 0f)
            }
        }
    }

    fun resetVisible() {
        snapJob?.cancel()
        heightOffsetPx = 0f
        lastScrollDeltaY = 0f
    }

    fun ensureVisibleNearTop() {
        if (heightOffsetPx == 0f) return
        val scope = coroutineScope
        if (scope == null) {
            heightOffsetPx = 0f
            return
        }
        if (snapJob?.isActive == true) return
        snapJob = scope.launch {
            animate(
                initialValue = heightOffsetPx,
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) { value, _ ->
                heightOffsetPx = value.coerceIn(-headerHeightPx, 0f)
            }
        }
    }

    /**
     * Translation for the `[OneDriveTopBar + OneDriveBottomNav]` overlay block (`0f` .. `-headerHeightPx`).
     */
    fun headerTranslationY(homeTabWeight: Float = 1f): Float {
        return heightOffsetPx.coerceIn(-headerHeightPx, 0f) * homeTabWeight.coerceIn(0f, 1f)
    }

    /**
     * Translation for the Home feed container so its top edge stays joined 1:1 with the
     * bottom divider of `OneDriveBottomNav` (`headerHeightPx` .. `0f`).
     */
    fun contentTranslationY(homeTabWeight: Float = 1f): Float {
        return headerHeightPx + headerTranslationY(homeTabWeight)
    }
}

@Composable
fun rememberHomeHeaderScrollState(): HomeHeaderScrollState {
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()
    // Combined height of OneDriveTopBar content (68.dp) + OneDriveBottomNav (58.5.dp)
    val initialHeightPx = with(density) { 126.5.dp.toPx() }
    val nearTopThresholdPx = with(density) { 4.dp.toPx() }

    return remember(density, coroutineScope) {
        HomeHeaderScrollState(
            initialHeaderHeightPx = initialHeightPx,
            nearTopThresholdPx = nearTopThresholdPx,
            coroutineScope = coroutineScope
        )
    }
}
