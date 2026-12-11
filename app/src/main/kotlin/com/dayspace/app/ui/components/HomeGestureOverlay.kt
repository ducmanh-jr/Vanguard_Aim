package com.dayspace.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dayspace.app.ui.theme.DaySpaceTheme
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

enum class RecognizedHomeGesture {
    CIRCLE_O,
    CROSS_X,
    NONE
}

object HomeGestureClassifier {

    fun classify(strokes: List<List<Pair<Float, Float>>>): RecognizedHomeGesture {
        if (strokes.isEmpty()) return RecognizedHomeGesture.NONE

        // 1. Check 2-stroke 'X' (two intersecting diagonal strokes)
        if (strokes.size >= 2) {
            val s1 = strokes[strokes.size - 2]
            val s2 = strokes[strokes.size - 1]
            if (isCrossX(s1, s2)) return RecognizedHomeGesture.CROSS_X
        }

        // 2. Check single-stroke 'O' (closed loop)
        val last = strokes.last()
        if (isCircleO(last)) return RecognizedHomeGesture.CIRCLE_O

        return RecognizedHomeGesture.NONE
    }

    private fun isCircleO(points: List<Pair<Float, Float>>): Boolean {
        if (points.size < 8) return false
        var minX = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        var pathLen = 0f

        for (i in points.indices) {
            val (x, y) = points[i]
            minX = min(minX, x)
            maxX = max(maxX, x)
            minY = min(minY, y)
            maxY = max(maxY, y)
            if (i > 0) {
                pathLen += hypot(x - points[i - 1].first, y - points[i - 1].second)
            }
        }

        val w = maxX - minX
        val h = maxY - minY
        if (w < 40f || h < 40f) return false
        val diag = hypot(w, h)
        val startEndDist = hypot(
            points.last().first - points.first().first,
            points.last().second - points.first().second
        )
        val aspect = w / h

        // Closed loop: start and end close together, reasonable aspect ratio, path covers perimeter
        return startEndDist <= diag * 0.45f &&
            aspect in 0.45f..2.2f &&
            pathLen >= max(w, h) * 2.1f
    }

    private fun isCrossX(
        s1: List<Pair<Float, Float>>,
        s2: List<Pair<Float, Float>>
    ): Boolean {
        if (s1.size < 2 || s2.size < 2) return false
        val a1 = s1.first()
        val a2 = s1.last()
        val b1 = s2.first()
        val b2 = s2.last()

        val len1 = hypot(a2.first - a1.first, a2.second - a1.second)
        val len2 = hypot(b2.first - b1.first, b2.second - b1.second)
        if (len1 < 40f || len2 < 40f) return false

        // Must have different diagonal directions (one \ and one /)
        val dx1 = a2.first - a1.first
        val dy1 = a2.second - a1.second
        val dx2 = b2.first - b1.first
        val dy2 = b2.second - b1.second
        if (abs(dx1) < 15f || abs(dy1) < 15f || abs(dx2) < 15f || abs(dy2) < 15f) return false

        val dot = (dx1 * dx2 + dy1 * dy2) / (len1 * len2)
        if (abs(dot) > 0.72f) return false // nearly parallel strokes are not an X

        return segmentsIntersect(a1, a2, b1, b2)
    }

    private fun segmentsIntersect(
        p1: Pair<Float, Float>,
        p2: Pair<Float, Float>,
        q1: Pair<Float, Float>,
        q2: Pair<Float, Float>
    ): Boolean {
        fun ccw(a: Pair<Float, Float>, b: Pair<Float, Float>, c: Pair<Float, Float>): Float {
            return (c.second - a.second) * (b.first - a.first) - (b.second - a.second) * (c.first - a.first)
        }
        val d1 = ccw(p1, q1, q2)
        val d2 = ccw(p2, q1, q2)
        val d3 = ccw(p1, p2, q1)
        val d4 = ccw(p1, p2, q2)
        return ((d1 > 0f && d2 < 0f) || (d1 < 0f && d2 > 0f)) &&
            ((d3 > 0f && d4 < 0f) || (d3 < 0f && d4 > 0f))
    }
}

@Composable
fun HomeGestureOverlay(
    isEnglish: Boolean,
    onSwitchHomePage: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    var activeStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }
    val inkColor = MaterialTheme.colorScheme.primary

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val current = mutableListOf(down.position)
                    activeStroke = current.toList()
                    down.consume()

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: break
                        if (!change.pressed) {
                            change.consume()
                            break
                        }
                        current.add(change.position)
                        activeStroke = current.toList()
                        change.consume()
                    }

                    if (current.size >= 2) {
                        strokes.add(current.toList())
                        activeStroke = emptyList()
                        val raw = strokes.map { s -> s.map { it.x to it.y } }
                        when (HomeGestureClassifier.classify(raw)) {
                            RecognizedHomeGesture.CIRCLE_O -> {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onSwitchHomePage(2)
                                onDismiss()
                            }
                            RecognizedHomeGesture.CROSS_X -> {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onSwitchHomePage(3)
                                onDismiss()
                            }
                            RecognizedHomeGesture.NONE -> {
                                if (strokes.size >= 3) strokes.clear()
                            }
                        }
                    } else {
                        activeStroke = emptyList()
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeStyle = Stroke(
                width = 8.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
            (strokes + listOf(activeStroke)).forEach { pts ->
                if (pts.size >= 2) {
                    val path = Path().apply {
                        moveTo(pts.first().x, pts.first().y)
                        for (i in 1 until pts.size) {
                            lineTo(pts[i].x, pts[i].y)
                        }
                    }
                    drawPath(path, color = inkColor, style = strokeStyle)
                }
            }
        }

        Surface(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 56.dp, start = 20.dp, end = 20.dp)
                .border(1.dp, DaySpaceTheme.colors.divider, RoundedCornerShape(16.dp)),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Icon(
                    imageVector = Icons.Filled.Gesture,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isEnglish) "Draw O → Home 2 · Draw X → Home 3" else "Vẽ chữ O → Trang 2 · Vẽ chữ X → Trang 3",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = DaySpaceTheme.colors.textPrimary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1, 2, 3).forEach { page ->
                            Text(
                                text = if (isEnglish) "Page $page" else "Trang $page",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable {
                                        onSwitchHomePage(page)
                                        onDismiss()
                                    }
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}
