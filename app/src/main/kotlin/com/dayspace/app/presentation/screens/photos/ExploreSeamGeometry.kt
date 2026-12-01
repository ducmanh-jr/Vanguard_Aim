package com.dayspace.app.presentation.screens.photos

import androidx.compose.ui.graphics.Path
import com.dayspace.app.data.database.CollectionImageEntity
import kotlin.math.abs

internal sealed interface ExploreFeedSegment {
    data class SinglePin(val image: CollectionImageEntity) : ExploreFeedSegment
    data class FolderGroup(val boardId: Long, val images: List<CollectionImageEntity>) : ExploreFeedSegment
}

internal data class ExploreGridItem(
    val image: CollectionImageEntity,
    val regionIndex: Int,
    val isFolderRegion: Boolean
)

internal data class ExploreGridLayoutPlan(
    val items: List<ExploreGridItem>,
    val regionCount: Int
)

internal data class VisibleGridSlot(
    val itemIndex: Int,
    val lane: Int,
    val regionIndex: Int,
    val left: Float,
    val right: Float,
    val top: Float,
    val bottom: Float
)

internal sealed interface LaneAnchor {
    val y: Float

    data object None : LaneAnchor {
        override val y: Float = 0f
    }

    data class Horizontal(override val y: Float) : LaneAnchor

    data class EdgeAnchor(override val y: Float, val isAbove: Boolean) : LaneAnchor
}

internal fun segmentExploreImages(
    images: List<CollectionImageEntity>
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
                for (k in i until j) {
                    result.add(ExploreFeedSegment.SinglePin(images[k]))
                }
            }
            i = j
        } else {
            var j = i + 1
            while (j < images.size && images[j].collectionId == null) {
                j++
            }
            for (k in i until j) {
                result.add(ExploreFeedSegment.SinglePin(images[k]))
            }
            i = j
        }
    }
    return result
}

/**
 * Flattens segments for a single continuous LazyVerticalStaggeredGrid so upper and lower
 * images interlock seamlessly with no FullLine horizontal gaps. Consecutive SinglePin items
 * share one non-folder region so boundary seams appear only around FolderGroups.
 */
internal fun buildExploreGridLayoutPlan(
    images: List<CollectionImageEntity>,
    enableFolderGrouping: Boolean
): ExploreGridLayoutPlan {
    if (images.isEmpty()) return ExploreGridLayoutPlan(emptyList(), 0)
    if (!enableFolderGrouping) {
        return ExploreGridLayoutPlan(
            items = images.map { ExploreGridItem(it, regionIndex = 0, isFolderRegion = false) },
            regionCount = 1
        )
    }

    val segments = segmentExploreImages(images)
    val flatItems = ArrayList<ExploreGridItem>(images.size)
    var currentRegion = -1
    var inSingleRun = false

    segments.forEach { segment ->
        when (segment) {
            is ExploreFeedSegment.SinglePin -> {
                if (!inSingleRun) {
                    currentRegion++
                    inSingleRun = true
                }
                flatItems.add(
                    ExploreGridItem(
                        image = segment.image,
                        regionIndex = currentRegion,
                        isFolderRegion = false
                    )
                )
            }
            is ExploreFeedSegment.FolderGroup -> {
                inSingleRun = false
                currentRegion++
                segment.images.forEach { img ->
                    flatItems.add(
                        ExploreGridItem(
                            image = img,
                            regionIndex = currentRegion,
                            isFolderRegion = true
                        )
                    )
                }
            }
        }
    }

    return ExploreGridLayoutPlan(
        items = flatItems,
        regionCount = currentRegion + 1
    )
}

internal fun resolveBoundaryLaneAnchors(
    byLane: Array<List<VisibleGridSlot>>,
    gridColumns: Int,
    boundaryIndex: Int,
    gapPx: Float
): List<LaneAnchor> {
    return List(gridColumns) { lane ->
        val laneSlots = byLane[lane]
        if (laneSlots.isEmpty()) {
            LaneAnchor.None
        } else {
            var seam: LaneAnchor? = null
            for (idx in 0 until laneSlots.size - 1) {
                val upper = laneSlots[idx]
                val lower = laneSlots[idx + 1]
                if (upper.regionIndex <= boundaryIndex && lower.regionIndex > boundaryIndex) {
                    seam = LaneAnchor.Horizontal((upper.bottom + lower.top) / 2f)
                    break
                }
            }
            seam ?: if (laneSlots.first().regionIndex > boundaryIndex) {
                LaneAnchor.EdgeAnchor(laneSlots.first().top - gapPx / 2f, isAbove = true)
            } else {
                LaneAnchor.EdgeAnchor(laneSlots.last().bottom + gapPx / 2f, isAbove = false)
            }
        }
    }
}

internal fun buildExploreSeamsPath(
    slots: List<VisibleGridSlot>,
    regionCount: Int,
    gridColumns: Int,
    viewportWidth: Float,
    gapPx: Float,
    cornerRadiusPx: Float
): Path {
    val path = Path()
    if (slots.isEmpty() || regionCount <= 1 || gridColumns <= 0) return path

    val byLaneMutable = Array(gridColumns) { mutableListOf<VisibleGridSlot>() }
    var minVisibleRegion = Int.MAX_VALUE
    var maxVisibleRegion = Int.MIN_VALUE

    slots.forEach { slot ->
        if (slot.lane in 0 until gridColumns) {
            byLaneMutable[slot.lane].add(slot)
            if (slot.regionIndex < minVisibleRegion) minVisibleRegion = slot.regionIndex
            if (slot.regionIndex > maxVisibleRegion) maxVisibleRegion = slot.regionIndex
        }
    }

    if (minVisibleRegion >= maxVisibleRegion) return path

    val byLane: Array<List<VisibleGridSlot>> = Array(gridColumns) { lane ->
        byLaneMutable[lane].apply { sortBy { it.top } }
    }

    val fallbackColWidth = ((viewportWidth - gapPx * (gridColumns + 1)) / gridColumns).coerceAtLeast(1f)
    val laneLeft = FloatArray(gridColumns) { c ->
        byLane[c].firstOrNull()?.left ?: (gapPx + c * (fallbackColWidth + gapPx))
    }
    val laneRight = FloatArray(gridColumns) { c ->
        byLane[c].firstOrNull()?.right ?: (laneLeft[c] + fallbackColWidth)
    }
    val avgColWidth = (0 until gridColumns)
        .map { laneRight[it] - laneLeft[it] }
        .average()
        .toFloat()
        .coerceAtLeast(1f)

    fun gutterX(leftLane: Int): Float = (laneRight[leftLane] + laneLeft[leftLane + 1]) / 2f

    fun bridgeRadius(yA: Float, yB: Float): Float =
        minOf(cornerRadiusPx, abs(yB - yA) / 2f, avgColWidth / 3f).coerceAtLeast(0f)

    for (boundaryIdx in minVisibleRegion until maxVisibleRegion) {
        val anchors = resolveBoundaryLaneAnchors(
            byLane = byLane,
            gridColumns = gridColumns,
            boundaryIndex = boundaryIdx,
            gapPx = gapPx
        )

        for (c in 0 until gridColumns) {
            val anchor = anchors[c]
            if (anchor !is LaneAnchor.Horizontal) continue

            val leftAnchor = if (c > 0) anchors[c - 1] else LaneAnchor.None
            val hasLeftBend = c > 0 && leftAnchor !is LaneAnchor.None && abs(leftAnchor.y - anchor.y) > 0.5f
            val rLeft = if (hasLeftBend) bridgeRadius(leftAnchor.y, anchor.y) else 0f

            val rightAnchor = if (c < gridColumns - 1) anchors[c + 1] else LaneAnchor.None
            val hasRightBend = c < gridColumns - 1 && rightAnchor !is LaneAnchor.None && abs(anchor.y - rightAnchor.y) > 0.5f
            val rRight = if (hasRightBend) bridgeRadius(anchor.y, rightAnchor.y) else 0f

            val startX = when {
                c == 0 || leftAnchor is LaneAnchor.None -> laneLeft[c]
                hasLeftBend -> gutterX(c - 1) + rLeft
                else -> gutterX(c - 1)
            }
            val endX = when {
                c == gridColumns - 1 || rightAnchor is LaneAnchor.None -> laneRight[c]
                hasRightBend -> gutterX(c) - rRight
                else -> gutterX(c)
            }

            if (endX > startX) {
                path.moveTo(startX, anchor.y)
                path.lineTo(endX, anchor.y)
            }
        }

        for (c in 0 until gridColumns - 1) {
            val leftAnchor = anchors[c]
            val rightAnchor = anchors[c + 1]
            if (leftAnchor is LaneAnchor.None || rightAnchor is LaneAnchor.None) continue

            val shouldBridge = when {
                leftAnchor is LaneAnchor.Horizontal || rightAnchor is LaneAnchor.Horizontal -> true
                leftAnchor is LaneAnchor.EdgeAnchor && rightAnchor is LaneAnchor.EdgeAnchor ->
                    leftAnchor.isAbove != rightAnchor.isAbove
                else -> false
            }
            if (!shouldBridge) continue

            val yL = leftAnchor.y
            val yR = rightAnchor.y
            val diff = yR - yL
            if (abs(diff) <= 0.5f) continue

            val gx = gutterX(c)
            val dir = if (diff > 0f) 1f else -1f
            val r = bridgeRadius(yL, yR)

            if (leftAnchor is LaneAnchor.Horizontal) {
                path.moveTo(gx - r, yL)
                path.quadraticTo(gx, yL, gx, yL + dir * r)
            } else {
                path.moveTo(gx, yL)
            }

            if (rightAnchor is LaneAnchor.Horizontal) {
                path.lineTo(gx, yR - dir * r)
                path.quadraticTo(gx, yR, gx + r, yR)
            } else {
                path.lineTo(gx, yR)
            }
        }
    }

    return path
}
