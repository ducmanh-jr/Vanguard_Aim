package com.dayspace.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Scroll-aware state holder for the Home screen's Facebook-style auto-hiding top header.
 *
 * Tracks actual vertical scroll deltas via [nestedScrollConnection] with directional hysteresis
 * so small jitters never flicker, enforces visibility when near the top of the feed, and drives
 * GPU translation via [currentTranslationY] without triggering layout passes.
 */
@Stable
class HomeHeaderScrollState(
    initialHeaderHeightPx: Float,
    private val hideThresholdPx: Float,
    private val showThresholdPx: Float,
    internal val nearTopThresholdPx: Float
) {
    var headerHeightPx by mutableFloatStateOf(initialHeaderHeightPx.coerceAtLeast(1f))
        private set

    var isHeaderVisible by mutableStateOf(true)
        private set

    private var accumulatedDeltaPx: Float = 0f
    private var topScrollPxProvider: () -> Float = { 0f }
    private val offsetAnimatable = Animatable(0f)

    val nestedScrollConnection: NestedScrollConnection = object : NestedScrollConnection {
        override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource
        ): Offset {
            onScrollConsumed(consumed.y)
            return Offset.Zero
        }
    }

    fun updateHeaderHeightPx(heightPx: Float) {
        if (heightPx > 0f && heightPx != headerHeightPx) {
            headerHeightPx = heightPx
        }
    }

    fun bindTopScrollProvider(provider: () -> Float) {
        topScrollPxProvider = provider
    }

    fun unbindTopScrollProvider() {
        topScrollPxProvider = { 0f }
    }

    fun bindListState(listState: LazyListState) {
        bindTopScrollProvider {
            if (listState.firstVisibleItemIndex == 0) {
                listState.firstVisibleItemScrollOffset.toFloat()
            } else {
                Float.MAX_VALUE
            }
        }
    }

    /**
     * Processes actual consumed vertical scroll delta (negative = scrolling down, positive = scrolling up).
     */
    fun onScrollConsumed(consumedY: Float) {
        if (consumedY == 0f) return

        val topScrollPx = topScrollPxProvider()
        if (topScrollPx <= nearTopThresholdPx) {
            if (!isHeaderVisible) {
                isHeaderVisible = true
            }
            accumulatedDeltaPx = 0f
            return
        }

        if (consumedY < 0f) {
            // Scrolling down: reset opposite accumulator on direction reversal
            if (accumulatedDeltaPx > 0f) {
                accumulatedDeltaPx = 0f
            }
            accumulatedDeltaPx += consumedY
            if (isHeaderVisible &&
                accumulatedDeltaPx <= -hideThresholdPx &&
                topScrollPx > hideThresholdPx
            ) {
                isHeaderVisible = false
                accumulatedDeltaPx = 0f
            }
        } else {
            // Scrolling up: reveal immediately once upward threshold is crossed
            if (accumulatedDeltaPx < 0f) {
                accumulatedDeltaPx = 0f
            }
            accumulatedDeltaPx += consumedY
            if (!isHeaderVisible && accumulatedDeltaPx >= showThresholdPx) {
                isHeaderVisible = true
                accumulatedDeltaPx = 0f
            }
        }
    }

    /**
     * Keeps header state consistent with programmatic scroll-to-top or idle rests near the top.
     */
    fun onListStateChanged(
        firstVisibleItemIndex: Int,
        firstVisibleItemScrollOffset: Int,
        isScrollInProgress: Boolean
    ) {
        val effectiveTopPx = if (firstVisibleItemIndex == 0) {
            firstVisibleItemScrollOffset.toFloat()
        } else {
            Float.MAX_VALUE
        }
        if (effectiveTopPx <= nearTopThresholdPx) {
            isHeaderVisible = true
            accumulatedDeltaPx = 0f
        } else if (!isScrollInProgress && effectiveTopPx < headerHeightPx && !isHeaderVisible) {
            // Do not leave the header half-clipped if the user stops scrolling near the top
            isHeaderVisible = true
            accumulatedDeltaPx = 0f
        }
    }

    fun resetVisible() {
        isHeaderVisible = true
        accumulatedDeltaPx = 0f
    }

    fun ensureVisibleNearTop() {
        if (!isHeaderVisible) {
            isHeaderVisible = true
        }
        accumulatedDeltaPx = 0f
    }

    /**
     * Returns the current vertical translation in pixels (0f when visible, -headerHeightPx when hidden).
     * Clamped against the live top scroll offset so no blank gap ever opens above the first feed card.
     */
    fun currentTranslationY(homeTabWeight: Float = 1f): Float {
        val topScrollPx = topScrollPxProvider()
        val clamped = max(offsetAnimatable.value, -topScrollPx)
            .coerceIn(-headerHeightPx, 0f)
        return clamped * homeTabWeight.coerceIn(0f, 1f)
    }

    internal suspend fun syncAnimation() {
        val target = if (isHeaderVisible) 0f else -headerHeightPx
        if (isHeaderVisible) {
            val visibleFloor = max(offsetAnimatable.value, -topScrollPxProvider())
                .coerceIn(-headerHeightPx, 0f)
            if (offsetAnimatable.value < visibleFloor) {
                offsetAnimatable.snapTo(visibleFloor)
            }
        }
        val distance = abs(target - offsetAnimatable.value)
        if (distance > 0.5f) {
            val baseDuration = if (isHeaderVisible) 210 else 230
            val fraction = (distance / headerHeightPx.coerceAtLeast(1f)).coerceIn(0.25f, 1f)
            val durationMillis = (baseDuration * fraction).roundToInt().coerceAtLeast(80)
            offsetAnimatable.animateTo(
                targetValue = target,
                animationSpec = tween(
                    durationMillis = durationMillis,
                    easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
                )
            )
        } else if (offsetAnimatable.value != target) {
            offsetAnimatable.snapTo(target)
        }
    }
}

@Composable
fun rememberHomeHeaderScrollState(): HomeHeaderScrollState {
    val density = LocalDensity.current
    // Combined height of OneDriveTopBar content (68.dp) + OneDriveBottomNav (58.5.dp)
    val initialHeightPx = with(density) { 126.5.dp.toPx() }
    val hideThresholdPx = with(density) { 12.dp.toPx() }
    val showThresholdPx = with(density) { 10.dp.toPx() }
    val nearTopThresholdPx = with(density) { 4.dp.toPx() }

    val state = remember(density) {
        HomeHeaderScrollState(
            initialHeaderHeightPx = initialHeightPx,
            hideThresholdPx = hideThresholdPx,
            showThresholdPx = showThresholdPx,
            nearTopThresholdPx = nearTopThresholdPx
        )
    }

    LaunchedEffect(state, state.isHeaderVisible, state.headerHeightPx) {
        state.syncAnimation()
    }

    return state
}
