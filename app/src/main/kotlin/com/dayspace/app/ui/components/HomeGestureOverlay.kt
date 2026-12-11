package com.dayspace.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.dayspace.app.domain.model.CustomGestureLetter
import com.dayspace.app.ui.theme.DaySpaceTheme
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

enum class RecognizedHomeGesture {
    CIRCLE_O,
    CROSS_X,
    LETTER_L,
    CUSTOM_P,
    CUSTOM_V,
    CUSTOM_Z,
    CUSTOM_C,
    CUSTOM_S,
    CUSTOM_M,
    NONE;

    fun toCustomLetter(): CustomGestureLetter? = when (this) {
        CUSTOM_P -> CustomGestureLetter.P
        CUSTOM_V -> CustomGestureLetter.V
        CUSTOM_Z -> CustomGestureLetter.Z
        CUSTOM_C -> CustomGestureLetter.C
        CUSTOM_S -> CustomGestureLetter.S
        CUSTOM_M -> CustomGestureLetter.M
        else -> null
    }
}

object HomeGestureClassifier {

    fun classify(
        strokes: List<List<Pair<Float, Float>>>,
        enabledCustomLetters: Set<CustomGestureLetter> = emptySet()
    ): RecognizedHomeGesture {
        if (strokes.isEmpty()) return RecognizedHomeGesture.NONE

        // 1. Two-stroke 'X'
        if (strokes.size >= 2) {
            val s1 = strokes[strokes.size - 2]
            val s2 = strokes[strokes.size - 1]
            if (isCrossX(s1, s2)) return RecognizedHomeGesture.CROSS_X
        }

        // 2. Single-stroke shapes
        val last = strokes.last()
        if (isCircleO(last)) return RecognizedHomeGesture.CIRCLE_O

        val norm = normalize(last) ?: return RecognizedHomeGesture.NONE
        if (isLetterL(norm)) return RecognizedHomeGesture.LETTER_L

        if (CustomGestureLetter.P in enabledCustomLetters && isLetterP(norm)) return RecognizedHomeGesture.CUSTOM_P
        if (CustomGestureLetter.V in enabledCustomLetters && isLetterV(norm)) return RecognizedHomeGesture.CUSTOM_V
        if (CustomGestureLetter.Z in enabledCustomLetters && isLetterZ(norm)) return RecognizedHomeGesture.CUSTOM_Z
        if (CustomGestureLetter.C in enabledCustomLetters && isLetterC(norm)) return RecognizedHomeGesture.CUSTOM_C
        if (CustomGestureLetter.S in enabledCustomLetters && isLetterS(norm)) return RecognizedHomeGesture.CUSTOM_S
        if (CustomGestureLetter.M in enabledCustomLetters && isLetterM(norm)) return RecognizedHomeGesture.CUSTOM_M

        return RecognizedHomeGesture.NONE
    }

    private fun normalize(points: List<Pair<Float, Float>>): List<Pair<Float, Float>>? {
        if (points.size < 4) return null
        var minX = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        for ((x, y) in points) {
            minX = min(minX, x); maxX = max(maxX, x)
            minY = min(minY, y); maxY = max(maxY, y)
        }
        val w = maxX - minX
        val h = maxY - minY
        if (w < 35f || h < 35f) return null
        return points.map { (x, y) -> ((x - minX) / w) to ((y - minY) / h) }
    }

    private fun isLetterL(n: List<Pair<Float, Float>>): Boolean {
        val start = n.first()
        val end = n.last()
        if (start.first > 0.42f || start.second > 0.35f) return false
        if (end.first < 0.62f || end.second < 0.62f) return false
        val corner = n.drop(1).dropLast(1).any { it.first < 0.42f && it.second > 0.62f }
        val neverReturnsUp = n.drop(n.size / 2).all { it.second > 0.55f }
        return corner && neverReturnsUp
    }

    private fun isLetterV(n: List<Pair<Float, Float>>): Boolean {
        val start = n.first()
        val end = n.last()
        if (start.first > 0.38f || start.second > 0.38f) return false
        if (end.first < 0.62f || end.second > 0.38f) return false
        val midMinIdx = n.indices.maxByOrNull { n[it].second } ?: return false
        val apex = n[midMinIdx]
        return apex.second > 0.68f && apex.first in 0.25f..0.75f
    }

    private fun isLetterC(n: List<Pair<Float, Float>>): Boolean {
        val start = n.first()
        val end = n.last()
        if (start.first < 0.55f || start.second > 0.42f) return false
        if (end.first < 0.55f || end.second < 0.58f) return false
        val midLeft = n.any { it.first < 0.25f && it.second in 0.25f..0.75f }
        val openRight = hypot(end.first - start.first, end.second - start.second) > 0.35f
        return midLeft && openRight
    }

    private fun isLetterZ(n: List<Pair<Float, Float>>): Boolean {
        val start = n.first()
        val end = n.last()
        if (start.first > 0.38f || start.second > 0.35f) return false
        if (end.first < 0.62f || end.second < 0.65f) return false
        val topRightIdx = n.indexOfFirst { it.first > 0.65f && it.second < 0.38f }
        val bottomLeftIdx = n.indexOfLast { it.first < 0.38f && it.second > 0.62f }
        return topRightIdx > 0 && bottomLeftIdx > topRightIdx
    }

    private fun isLetterS(n: List<Pair<Float, Float>>): Boolean {
        val start = n.first()
        val end = n.last()
        if (start.first < 0.50f || start.second > 0.35f) return false
        if (end.first > 0.50f || end.second < 0.65f) return false
        val upperLeftIdx = n.indexOfFirst { it.first < 0.32f && it.second in 0.15f..0.55f }
        val lowerRightIdx = n.indexOfLast { it.first > 0.68f && it.second in 0.45f..0.85f }
        return upperLeftIdx > 0 && lowerRightIdx > upperLeftIdx
    }

    private fun isLetterP(n: List<Pair<Float, Float>>): Boolean {
        val start = n.first()
        val end = n.last()
        // Drawn bottom-up stem -> top loop -> middle-left
        val bottomUpLoop = start.first < 0.42f && start.second > 0.68f &&
            n.any { it.second < 0.25f } &&
            n.any { it.first > 0.68f && it.second < 0.58f } &&
            end.first < 0.55f && end.second in 0.25f..0.68f
        // Drawn top-down stem -> retraced -> top loop
        val topDownLoop = start.first < 0.42f && start.second < 0.35f &&
            n.any { it.first < 0.45f && it.second > 0.72f } &&
            n.drop(n.size / 2).any { it.first > 0.68f && it.second < 0.58f } &&
            end.first < 0.55f && end.second in 0.25f..0.68f
        return bottomUpLoop || topDownLoop
    }

    private fun isLetterM(n: List<Pair<Float, Float>>): Boolean {
        val start = n.first()
        val end = n.last()
        if (start.first > 0.35f || start.second < 0.62f) return false
        if (end.first < 0.65f || end.second < 0.62f) return false
        val leftPeak = n.indexOfFirst { it.first in 0.15f..0.48f && it.second < 0.35f }
        val valley = if (leftPeak > 0) n.drop(leftPeak).indexOfFirst { it.second > 0.45f } + leftPeak else -1
        val rightPeak = if (valley > leftPeak) n.drop(valley).indexOfFirst { it.first > 0.52f && it.second < 0.35f } + valley else -1
        return leftPeak > 0 && valley > leftPeak && rightPeak > valley
    }

    private fun isCircleO(points: List<Pair<Float, Float>>): Boolean {
        if (points.size < 6) return false
        var minX = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        var pathLen = 0f

        for (i in points.indices) {
            val (x, y) = points[i]
            minX = min(minX, x); maxX = max(maxX, x)
            minY = min(minY, y); maxY = max(maxY, y)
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

        return startEndDist <= diag * 0.28f &&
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

        val dx1 = a2.first - a1.first
        val dy1 = a2.second - a1.second
        val dx2 = b2.first - b1.first
        val dy2 = b2.second - b1.second
        if (abs(dx1) < 15f || abs(dy1) < 15f || abs(dx2) < 15f || abs(dy2) < 15f) return false

        val dot = (dx1 * dx2 + dy1 * dy2) / (len1 * len2)
        if (abs(dot) > 0.72f) return false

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
    enabledCustomLetters: Set<CustomGestureLetter> = emptySet(),
    onGestureRecognized: (RecognizedHomeGesture) -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    var activeStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }
    val inkColor = MaterialTheme.colorScheme.primary
    val backdropAlpha = remember { Animatable(0f) }
    val burstProgress = remember { Animatable(0f) }
    var burstCenter by remember { mutableStateOf<Offset?>(null) }

    LaunchedEffect(Unit) {
        backdropAlpha.animateTo(0.52f, tween(220))
    }

    fun triggerRecognizedBurst(gesture: RecognizedHomeGesture, center: Offset) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        burstCenter = center
        scope.launch {
            burstProgress.snapTo(0f)
            burstProgress.animateTo(1f, tween(260, easing = FastOutSlowInEasing))
            onGestureRecognized(gesture)
            onDismiss()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = backdropAlpha.value))
            .pointerInput(enabledCustomLetters) {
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
                        val avgX = current.map { it.x }.average().toFloat()
                        val avgY = current.map { it.y }.average().toFloat()
                        val center = Offset(avgX, avgY)
                        val gesture = HomeGestureClassifier.classify(raw, enabledCustomLetters)
                        if (gesture != RecognizedHomeGesture.NONE) {
                            triggerRecognizedBurst(gesture, center)
                        } else if (strokes.size >= 3) {
                            strokes.clear()
                        }
                    } else {
                        activeStroke = emptyList()
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val glowStyle = Stroke(
                width = 18.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
            val coreStyle = Stroke(
                width = 6.dp.toPx(),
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
                    drawPath(path, color = inkColor.copy(alpha = 0.28f), style = glowStyle)
                    drawPath(path, color = Color.White.copy(alpha = 0.92f), style = coreStyle)
                }
            }
            activeStroke.lastOrNull()?.let { tip ->
                drawCircle(color = inkColor.copy(alpha = 0.35f), radius = 16.dp.toPx(), center = tip)
                drawCircle(color = Color.White, radius = 6.dp.toPx(), center = tip)
            }
            burstCenter?.let { center ->
                val p = burstProgress.value
                if (p > 0f) {
                    val radius = (size.minDimension * 0.45f) * p
                    drawCircle(
                        color = inkColor.copy(alpha = (1f - p) * 0.6f),
                        radius = radius,
                        center = center,
                        style = Stroke(width = 6.dp.toPx() * (1f - p * 0.5f))
                    )
                }
            }
        }

        Surface(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 52.dp, end = 16.dp)
                .border(1.dp, DaySpaceTheme.colors.divider, RoundedCornerShape(20.dp)),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
        ) {
            IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Filled.Close, contentDescription = "Close", modifier = Modifier.size(18.dp))
            }
        }
    }
}
