package com.dayspace.app.ui.components

import androidx.annotation.RawRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.dayspace.app.ui.theme.DaySpaceTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import nl.dionsegijn.konfetti.compose.KonfettiView
import nl.dionsegijn.konfetti.compose.OnParticleSystemUpdateListener
import nl.dionsegijn.konfetti.core.Party
import nl.dionsegijn.konfetti.core.PartySystem
import nl.dionsegijn.konfetti.core.Position
import nl.dionsegijn.konfetti.core.emitter.Emitter
import java.util.concurrent.TimeUnit

val LocalReduceMotion = staticCompositionLocalOf { false }

object DaySpaceMotionSpecs {
    val SnappySpring = spring<Float>(
        dampingRatio = 0.78f,
        stiffness = Spring.StiffnessMedium
    )
    val BouncySpring = spring<Float>(
        dampingRatio = 0.56f,
        stiffness = Spring.StiffnessMediumLow
    )
    val SoftSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )
}

fun computeStaggerDelayMillis(index: Int, reduceMotion: Boolean): Long {
    if (reduceMotion) return 0L
    return (index.coerceIn(0, 7) * 32L)
}

/**
 * Tactile spring press scale that reads down/up without consuming `down`,
 * preserving vertical scrolling, horizontal swiping, and long-press gestures.
 */
fun Modifier.bouncyPress(
    pressedScale: Float = 0.94f,
    enabled: Boolean = true
): Modifier = composed {
    val reduceMotion = LocalReduceMotion.current
    if (!enabled || reduceMotion) return@composed this

    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = DaySpaceMotionSpecs.BouncySpring,
        label = "bouncyPressScale"
    )

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(enabled) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                pressed = true
                waitForUpOrCancellation()
                pressed = false
            }
        }
}

/**
 * Odometer-style vertical counter animation for numeric KPIs, amounts, and timers.
 */
@Composable
fun AnimatedCounterText(
    value: String,
    style: TextStyle,
    color: Color,
    fontWeight: FontWeight? = null,
    maxLines: Int = 1,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    if (reduceMotion) {
        Text(
            text = value,
            style = style,
            color = color,
            fontWeight = fontWeight,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = modifier
        )
        return
    }

    AnimatedContent(
        targetState = value,
        transitionSpec = {
            (slideInVertically(tween(190, easing = FastOutSlowInEasing)) { it / 3 } +
                fadeIn(tween(160))) togetherWith
                (slideOutVertically(tween(150, easing = FastOutSlowInEasing)) { -it / 3 } +
                    fadeOut(tween(130)))
        },
        label = "animatedCounter",
        modifier = modifier
    ) { target ->
        Text(
            text = target,
            style = style,
            color = color,
            fontWeight = fontWeight,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Lightweight 1-shot GPU staggered entrance for folder & list items (capped at index 7).
 */
@Composable
fun StaggeredItemReveal(
    index: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    val alpha = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val offsetY = remember { Animatable(if (reduceMotion) 0f else 18f) }

    LaunchedEffect(index, reduceMotion) {
        if (reduceMotion) {
            alpha.snapTo(1f)
            offsetY.snapTo(0f)
            return@LaunchedEffect
        }
        val delayMs = computeStaggerDelayMillis(index, reduceMotion = false)
        if (delayMs > 0L) delay(delayMs)
        launch {
            alpha.animateTo(1f, tween(durationMillis = 220, easing = FastOutSlowInEasing))
        }
        launch {
            offsetY.animateTo(0f, DaySpaceMotionSpecs.SnappySpring)
        }
    }

    Box(
        modifier = modifier.graphicsLayer {
            this.alpha = alpha.value
            this.translationY = offsetY.value
        }
    ) {
        content()
    }
}

/**
 * Pop spring + ring burst when a task or habit transitions to checked/completed.
 */
@Composable
fun AnimatedCheckBurst(
    checked: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    var wasChecked by remember { mutableStateOf(checked) }
    val popScale = remember { Animatable(1f) }
    val ringProgress = remember { Animatable(1f) }

    LaunchedEffect(checked, reduceMotion) {
        if (!reduceMotion && checked && !wasChecked) {
            ringProgress.snapTo(0f)
            popScale.snapTo(0.75f)
            launch {
                popScale.animateTo(1f, DaySpaceMotionSpecs.BouncySpring)
            }
            launch {
                ringProgress.animateTo(1f, tween(durationMillis = 420, easing = FastOutSlowInEasing))
            }
        } else {
            popScale.snapTo(1f)
            ringProgress.snapTo(1f)
        }
        wasChecked = checked
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        val p = ringProgress.value
        if (!reduceMotion && p < 0.99f) {
            Canvas(modifier = Modifier.size(34.dp)) {
                val r = size.minDimension * (0.28f + p * 0.34f)
                val alpha = (1f - p).coerceIn(0f, 1f) * 0.55f
                drawCircle(
                    color = tint.copy(alpha = alpha),
                    radius = r,
                    style = Stroke(width = 2.dp.toPx() * (1f - p * 0.4f))
                )
            }
        }
        Box(
            modifier = Modifier.graphicsLayer {
                scaleX = popScale.value
                scaleY = popScale.value
            }
        ) {
            content()
        }
    }
}

@Composable
fun DaySpaceLottieAnimation(
    @RawRes rawRes: Int,
    size: Dp = 88.dp,
    iterations: Int = LottieConstants.IterateForever,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(rawRes))
    val progress by animateLottieCompositionAsState(
        composition = composition,
        iterations = if (reduceMotion) 1 else iterations,
        isPlaying = !reduceMotion
    )

    LottieAnimation(
        composition = composition,
        progress = { if (reduceMotion) 0.5f else progress },
        modifier = modifier.size(size)
    )
}

val LocalCelebrationOrigin = staticCompositionLocalOf<(Offset) -> Unit> { {} }

@Composable
fun CelebrationConfettiOverlay(
    triggerCount: Int,
    originFraction: Pair<Float, Float>? = null,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    var activeParties by remember { mutableStateOf<List<Party>?>(null) }

    LaunchedEffect(triggerCount, reduceMotion) {
        if (triggerCount > 0 && !reduceMotion) {
            val pos = originFraction?.let { (fx, fy) ->
                Position.Relative(fx.toDouble(), fy.toDouble())
            } ?: Position.Relative(0.5, 0.22)
            activeParties = listOf(
                Party(
                    speed = 8f,
                    maxSpeed = 28f,
                    damping = 0.9f,
                    angle = 270,
                    spread = 115,
                    colors = listOf(0x0F6CBD, 0x479EF5, 0x107C10, 0xF2C811, 0xD83B01),
                    position = pos,
                    emitter = Emitter(duration = 140, TimeUnit.MILLISECONDS).max(55)
                )
            )
        }
    }

    activeParties?.let { parties ->
        KonfettiView(
            parties = parties,
            updateListener = object : OnParticleSystemUpdateListener {
                override fun onParticleSystemEnded(system: PartySystem, activeSystems: Int) {
                    if (activeSystems == 0) {
                        activeParties = null
                    }
                }
            },
            modifier = modifier.fillMaxSize()
        )
    }
}

@Composable
fun AnimatedStarRatingRow(
    rating: Int,
    onSelect: (Int) -> Unit,
    starSize: Dp = 32.dp,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        (1..5).forEach { star ->
            val selected = star <= rating
            val scale = remember { Animatable(1f) }
            val tilt = remember { Animatable(0f) }

            LaunchedEffect(rating, reduceMotion) {
                if (!reduceMotion && selected) {
                    delay((star - 1) * 28L)
                    scale.snapTo(0.74f)
                    tilt.snapTo(-14f)
                    launch { scale.animateTo(1.18f, DaySpaceMotionSpecs.BouncySpring); scale.animateTo(1f, DaySpaceMotionSpecs.SnappySpring) }
                    launch { tilt.animateTo(0f, DaySpaceMotionSpecs.BouncySpring) }
                } else {
                    scale.snapTo(1f)
                    tilt.snapTo(0f)
                }
            }

            IconButton(
                onClick = { onSelect(star) },
                modifier = Modifier
                    .size(starSize + 10.dp)
                    .bouncyPress(0.84f)
            ) {
                Icon(
                    imageVector = if (selected) Icons.Filled.Star else Icons.Outlined.StarOutline,
                    contentDescription = "Star $star",
                    tint = if (selected) DaySpaceTheme.colors.folderAmber else DaySpaceTheme.colors.textSecondary,
                    modifier = Modifier
                        .size(starSize)
                        .graphicsLayer {
                            scaleX = scale.value
                            scaleY = scale.value
                            rotationZ = tilt.value
                        }
                )
            }
        }
    }
}

@Composable
fun HeartBurstOverlay(
    triggerCount: Int,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    val scale = remember { Animatable(0f) }
    val alpha = remember { Animatable(0f) }
    val ring = remember { Animatable(0f) }

    LaunchedEffect(triggerCount, reduceMotion) {
        if (triggerCount > 0 && !reduceMotion) {
            scale.snapTo(0.35f)
            alpha.snapTo(1f)
            ring.snapTo(0f)
            launch {
                scale.animateTo(1.25f, DaySpaceMotionSpecs.BouncySpring)
                scale.animateTo(1f, DaySpaceMotionSpecs.SnappySpring)
            }
            launch {
                ring.animateTo(1f, tween(460, easing = FastOutSlowInEasing))
            }
            delay(360L)
            alpha.animateTo(0f, tween(220, easing = FastOutSlowInEasing))
        }
    }

    if (!reduceMotion && alpha.value > 0.01f) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            val r = ring.value
            if (r < 0.99f) {
                Canvas(modifier = Modifier.size(110.dp)) {
                    drawCircle(
                        color = Color(0xFFFF4D6D).copy(alpha = (1f - r).coerceIn(0f, 1f) * 0.45f),
                        radius = size.minDimension * (0.28f + r * 0.25f),
                        style = Stroke(width = 3.dp.toPx() * (1f - r * 0.5f))
                    )
                }
            }
            Icon(
                imageVector = Icons.Filled.Favorite,
                contentDescription = null,
                tint = Color(0xFFFF4D6D),
                modifier = Modifier
                    .size(76.dp)
                    .graphicsLayer {
                        this.alpha = alpha.value
                        scaleX = scale.value
                        scaleY = scale.value
                    }
            )
        }
    }
}

@Composable
fun AnimatedCopyActionButton(
    isEnglish: Boolean,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1400L)
            copied = false
        }
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .bouncyPress(0.92f)
            .clickable {
                onCopy()
                copied = true
            }
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AnimatedContent(
            targetState = copied,
            transitionSpec = {
                if (reduceMotion) {
                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                } else {
                    (scaleIn(tween(180), initialScale = 0.8f) + fadeIn(tween(160))) togetherWith
                        (scaleOut(tween(140), targetScale = 0.8f) + fadeOut(tween(120)))
                }
            },
            label = "copyButtonMorph"
        ) { isCopied ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (isCopied) Icons.Filled.Check else Icons.Filled.ContentCopy,
                    contentDescription = if (isEnglish) "Copy code" else "Sao chép code",
                    tint = if (isCopied) DaySpaceTheme.colors.success else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (isCopied) {
                        if (isEnglish) "Copied" else "Đã chép"
                    } else {
                        if (isEnglish) "Copy" else "Sao chép"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isCopied) DaySpaceTheme.colors.success else MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
