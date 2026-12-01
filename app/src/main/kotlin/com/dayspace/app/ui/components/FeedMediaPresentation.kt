package com.dayspace.app.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dayspace.app.ui.theme.DaySpaceTheme
import java.io.File
import kotlin.math.abs

enum class FeedMediaLayoutStyle(
    val id: String,
    val labelVi: String,
    val labelEn: String
) {
    STAGGERED("STAGGERED", "Thẻ nhấp nhô", "Staggered"),
    STACK("STACK", "Xấp thẻ lướt", "Card Stack"),
    CAROUSEL("CAROUSEL", "Băng chuyền", "Carousel"),
    GRID("GRID", "Lưới ghép", "Collage Grid")
}

data class DecodedFeedMedia(
    val layout: FeedMediaLayoutStyle,
    val paths: List<String>
)

private const val LAYOUT_TOKEN_PREFIX = "__layout:"
private const val LAYOUT_TOKEN_SUFFIX = "__"

fun encodeFeedMediaPaths(
    paths: List<String>,
    layout: FeedMediaLayoutStyle
): String {
    val cleanPaths = paths.map { it.trim() }.filter { it.isNotBlank() }
    if (cleanPaths.isEmpty()) return ""
    if (cleanPaths.size == 1) return cleanPaths.first()
    return "$LAYOUT_TOKEN_PREFIX${layout.id}$LAYOUT_TOKEN_SUFFIX|" + cleanPaths.joinToString("|")
}

fun decodeFeedMediaPaths(raw: String): DecodedFeedMedia {
    if (raw.isBlank()) return DecodedFeedMedia(FeedMediaLayoutStyle.STAGGERED, emptyList())
    val tokens = raw.split("|").map { it.trim() }.filter { it.isNotBlank() }
    var layout: FeedMediaLayoutStyle? = null
    val paths = mutableListOf<String>()
    tokens.forEach { token ->
        if (token.startsWith(LAYOUT_TOKEN_PREFIX) && token.endsWith(LAYOUT_TOKEN_SUFFIX)) {
            val id = token.removePrefix(LAYOUT_TOKEN_PREFIX).removeSuffix(LAYOUT_TOKEN_SUFFIX)
            layout = FeedMediaLayoutStyle.entries.find { it.id == id }
        } else {
            paths.add(token)
        }
    }
    val resolvedLayout = layout ?: when {
        paths.size >= 3 -> FeedMediaLayoutStyle.STAGGERED
        paths.size == 2 -> FeedMediaLayoutStyle.GRID
        else -> FeedMediaLayoutStyle.STAGGERED
    }
    return DecodedFeedMedia(layout = resolvedLayout, paths = paths)
}

@Composable
fun FeedMediaRenderer(
    paths: List<String>,
    layout: FeedMediaLayoutStyle,
    onImageClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (paths.isEmpty()) return

    if (paths.size == 1) {
        val singlePath = paths.first()
        val aspect = remember(singlePath) {
            readFileAspectRatio(singlePath).coerceIn(0.72f, 1.85f)
        }
        DaySpaceSafeImage(
            path = singlePath,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .fillMaxWidth()
                .aspectRatio(aspect)
                .clip(RoundedCornerShape(16.dp))
                .border(0.75.dp, DaySpaceTheme.colors.divider, RoundedCornerShape(16.dp))
                .clickable { onImageClick(0) }
        )
        return
    }

    when (layout) {
        FeedMediaLayoutStyle.STAGGERED -> {
            if (paths.size == 2) {
                Row(
                    modifier = modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    paths.forEachIndexed { idx, path ->
                        val topOffset = if (idx % 2 == 0) 0.dp else 18.dp
                        val heightDp = if (idx % 2 == 0) 196.dp else 182.dp
                        val tilt = if (idx % 2 == 0) -1.2f else 1.2f
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(top = topOffset)
                                .height(heightDp)
                                .graphicsLayer { rotationZ = tilt }
                                .shadow(3.dp, RoundedCornerShape(16.dp), clip = false)
                                .clip(RoundedCornerShape(16.dp))
                                .border(1.dp, MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp))
                                .clickable { onImageClick(idx) }
                        ) {
                            DaySpaceSafeImage(
                                path = path,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            } else {
                LazyRow(
                    modifier = modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    itemsIndexed(paths, key = { idx, path -> "${idx}_$path" }) { idx, path ->
                        val isOdd = idx % 2 == 1
                        val topPad = if (isOdd) 18.dp else 0.dp
                        val cardHeight = if (isOdd) 182.dp else 198.dp
                        val cardTilt = if (isOdd) 1.5f else -1.5f
                        Box(
                            modifier = Modifier
                                .padding(top = topPad)
                                .width(154.dp)
                                .height(cardHeight)
                                .graphicsLayer { rotationZ = cardTilt }
                                .shadow(3.dp, RoundedCornerShape(16.dp), clip = false)
                                .clip(RoundedCornerShape(16.dp))
                                .border(1.dp, MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp))
                                .clickable { onImageClick(idx) }
                        ) {
                            DaySpaceSafeImage(
                                path = path,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.Black.copy(alpha = 0.52f),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(8.dp)
                            ) {
                                Text(
                                    text = "${idx + 1}/${paths.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        FeedMediaLayoutStyle.STACK -> {
            val pagerState = rememberPagerState(pageCount = { paths.size })
            Box(modifier = modifier.fillMaxWidth()) {
                HorizontalPager(
                    state = pagerState,
                    contentPadding = PaddingValues(end = 36.dp),
                    pageSpacing = (-16).dp,
                    modifier = Modifier.fillMaxWidth()
                ) { page ->
                    val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                        .coerceIn(-1f, 1f)
                    val scale = 1f - abs(pageOffset) * 0.08f
                    val alpha = 1f - abs(pageOffset) * 0.18f
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(232.dp)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                this.alpha = alpha
                            }
                            .shadow(4.dp, RoundedCornerShape(18.dp), clip = false)
                            .clip(RoundedCornerShape(18.dp))
                            .border(1.2.dp, MaterialTheme.colorScheme.surface, RoundedCornerShape(18.dp))
                            .clickable { onImageClick(page) }
                    ) {
                        DaySpaceSafeImage(
                            path = paths[page],
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.Black.copy(alpha = 0.62f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 10.dp, end = 46.dp)
                ) {
                    Text(
                        text = "${pagerState.currentPage + 1}/${paths.size}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        FeedMediaLayoutStyle.CAROUSEL -> {
            LazyRow(
                modifier = modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(paths, key = { idx, path -> "${idx}_$path" }) { idx, path ->
                    DaySpaceSafeImage(
                        path = path,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .width(172.dp)
                            .height(206.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(0.75.dp, DaySpaceTheme.colors.divider, RoundedCornerShape(14.dp))
                            .clickable { onImageClick(idx) }
                    )
                }
            }
        }

        FeedMediaLayoutStyle.GRID -> {
            when (paths.size) {
                2 -> {
                    Row(
                        modifier = modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        paths.forEachIndexed { idx, path ->
                            DaySpaceSafeImage(
                                path = path,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(190.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onImageClick(idx) }
                            )
                        }
                    }
                }

                3 -> {
                    Row(
                        modifier = modifier
                            .fillMaxWidth()
                            .height(226.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DaySpaceSafeImage(
                            path = paths[0],
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .weight(1.25f)
                                .fillMaxSize()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onImageClick(0) }
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            DaySpaceSafeImage(
                                path = paths[1],
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onImageClick(1) }
                            )
                            DaySpaceSafeImage(
                                path = paths[2],
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onImageClick(2) }
                            )
                        }
                    }
                }

                else -> {
                    Column(
                        modifier = modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            (0..1).forEach { idx ->
                                DaySpaceSafeImage(
                                    path = paths[idx],
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(132.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onImageClick(idx) }
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            DaySpaceSafeImage(
                                path = paths[2],
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(132.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onImageClick(2) }
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(132.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onImageClick(3) }
                            ) {
                                DaySpaceSafeImage(
                                    path = paths[3],
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                if (paths.size > 4) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color.Black.copy(alpha = 0.48f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "+${paths.size - 4}",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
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

private fun readFileAspectRatio(path: String): Float {
    return runCatching {
        val f = File(path)
        if (!f.exists()) return 1f
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f.absolutePath, opts)
        if (opts.outWidth > 0 && opts.outHeight > 0) {
            opts.outWidth.toFloat() / opts.outHeight.toFloat()
        } else 1f
    }.getOrDefault(1f)
}
