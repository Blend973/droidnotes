package com.droidnotes

import com.droidnotes.markdown.PreviewScrollMetrics
import com.droidnotes.markdown.computePreviewScrollMetrics
import com.droidnotes.markdown.previewScrollTargetForFraction
import org.junit.Assert.assertEquals
import org.junit.Test

class PreviewScrollMetricsTest {

    private fun computeMetrics(
        blockItemHeightsPx: List<Float?>,
        firstVisibleItemIndex: Int = 0,
        firstVisibleItemScrollOffsetPx: Int = 0,
        canScrollBackward: Boolean = true,
        canScrollForward: Boolean = true,
        trailingSpacerHeightPx: Float = 0f,
        viewportHeightPx: Float = 100f,
        itemSpacingPx: Float = 0f,
        contentVerticalPaddingPx: Float = 0f,
        predictedBlockHeightsPx: List<Float>? = null,
    ): PreviewScrollMetrics = computePreviewScrollMetrics(
        blockItemHeightsPx = blockItemHeightsPx,
        predictedBlockHeightsPx = predictedBlockHeightsPx
            ?: blockItemHeightsPx.map { measured -> measured ?: 50f },
        trailingSpacerHeightPx = trailingSpacerHeightPx,
        viewportHeightPx = viewportHeightPx,
        firstVisibleItemIndex = firstVisibleItemIndex,
        firstVisibleItemScrollOffsetPx = firstVisibleItemScrollOffsetPx,
        canScrollBackward = canScrollBackward,
        canScrollForward = canScrollForward,
        itemSpacingPx = itemSpacingPx,
        contentVerticalPaddingPx = contentVerticalPaddingPx,
    )

    @Test
    fun thumbSizeDoesNotDependOnScrollPositionOnceMeasured() {
        // Tall first block, then short blocks: the old visible-window
        // average made the thumb grow/shrink as the user moved between
        // these regions. With every height measured it must be constant.
        val heights = listOf(400f, 50f, 50f, 50f, 50f)

        val atTop = computeMetrics(heights, canScrollBackward = false)
        val nearBottom = computeMetrics(
            heights,
            firstVisibleItemIndex = 3,
            firstVisibleItemScrollOffsetPx = 25,
        )

        assertEquals(100f / 600f, atTop.thumbFraction, 0.0001f)
        assertEquals(atTop.thumbFraction, nearBottom.thumbFraction, 0.0001f)
    }

    @Test
    fun progressUsesActualPrefixHeightsNotAverageTimesIndex() {
        val heights = listOf(400f, 50f, 50f, 50f, 50f)

        // Scrolling one short block past the 400px first block is 400/500,
        // not the ~1/5 an index-based estimate would report.
        val metrics = computeMetrics(heights, firstVisibleItemIndex = 1)

        assertEquals(600f, metrics.totalHeightPx, 0.0001f)
        assertEquals(500f, metrics.maxScrollPx, 0.0001f)
        assertEquals(0.8f, metrics.progress, 0.0001f)
    }

    @Test
    fun unmeasuredItemsUsePredictedHeights() {
        // Blocks 1 and 2 have never been measured; their predicted heights
        // (200 each, as the predictor would estimate for them) are used, so
        // the metrics are already final before any scrolling happens.
        val heights = listOf(100f, null, null, 300f)

        val metrics = computeMetrics(
            heights,
            firstVisibleItemIndex = 2,
            predictedBlockHeightsPx = listOf(100f, 200f, 200f, 300f),
        )

        assertEquals(800f, metrics.totalHeightPx, 0.0001f)
        assertEquals(0.125f, metrics.thumbFraction, 0.0001f)
        assertEquals(300f / 700f, metrics.progress, 0.0001f)
    }

    @Test
    fun fallsBackForEveryItemWhenNothingMeasuredYet() {
        val metrics = computeMetrics(
            blockItemHeightsPx = listOf(null, null),
            viewportHeightPx = 80f,
            predictedBlockHeightsPx = listOf(80f, 80f),
        )

        assertEquals(160f, metrics.totalHeightPx, 0.0001f)
        assertEquals(0.5f, metrics.thumbFraction, 0.0001f)
    }

    @Test
    fun spacingPaddingAndTrailingSpacerAreCountedOnce() {
        val metrics = computeMetrics(
            blockItemHeightsPx = listOf(100f, 100f),
            firstVisibleItemIndex = 1,
            trailingSpacerHeightPx = 50f,
            itemSpacingPx = 10f,
            contentVerticalPaddingPx = 28f,
        )

        // 28 padding + 100 + 100 + 50 spacer + 2 gaps of 10.
        assertEquals(298f, metrics.totalHeightPx, 0.0001f)
        assertEquals(100f / 298f, metrics.thumbFraction, 0.0001f)
        assertEquals(110f / 198f, metrics.progress, 0.0001f)
    }

    @Test
    fun dragTargetIsInverseOfReportedProgress() {
        val heterogeneous = listOf(400f, 50f, 50f, 50f, 50f)
        val uniform = listOf(100f, 100f, 100f, 100f)

        for ((heights, fraction) in listOf(
            heterogeneous to 0.8f,
            heterogeneous to 0.5f,
            heterogeneous to 0.05f,
            uniform to 0.5f,
            uniform to 0.25f,
            uniform to 1f,
        )) {
            val current = computeMetrics(heights)
            val target = previewScrollTargetForFraction(
                fraction = fraction,
                blockItemHeightsPx = heights,
                trailingSpacerHeightPx = 0f,
                maxScrollPx = current.maxScrollPx,
                itemSpacingPx = 0f,
                predictedBlockHeightsPx = heights,
            )
            val afterDrag = computeMetrics(
                heights,
                firstVisibleItemIndex = target.index,
                firstVisibleItemScrollOffsetPx = target.scrollOffsetPx,
            )
            assertEquals(
                "fraction $fraction for heights $heights",
                fraction,
                afterDrag.progress,
                0.0001f,
            )
        }
    }

    @Test
    fun endpointsAreExactlyZeroAndOne() {
        val heights = listOf(100f, 100f, 100f, 100f)

        assertEquals(
            0f,
            computeMetrics(heights, canScrollBackward = false).progress,
            0.0001f,
        )
        assertEquals(
            1f,
            computeMetrics(
                heights,
                firstVisibleItemIndex = 3,
                firstVisibleItemScrollOffsetPx = 90,
                canScrollForward = false,
            ).progress,
            0.0001f,
        )
    }
}
