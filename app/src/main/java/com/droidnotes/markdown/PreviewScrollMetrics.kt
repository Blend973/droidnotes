package com.droidnotes.markdown

/**
 * Scrollbar geometry for the preview's `LazyColumn`.
 *
 * The editor pane is backed by a `ScrollState`, whose content height is known
 * exactly, so its scrollbar is simply `value / maxValue` with a thumb of
 * `viewport / (viewport + maxValue)`: the thumb size depends only on the
 * document/viewport — never on where the user has scrolled to — and dragging
 * is the exact inverse (`scrollTo(maxValue * fraction)`).
 *
 * A `LazyColumn` never measures items that have not been composed, so the
 * preview cannot know its total height exactly. The previous implementation
 * estimated that height from an exponential moving average of the *currently
 * visible* items only. As the user scrolled between regions of tall blocks
 * (code, images, charts) and short blocks (headings, rules), that local
 * average drifted, which made the thumb grow and shrink depending on the
 * scroll position, made `index * average` a wrong (jumpy) estimate of how
 * far the user had scrolled through heterogeneous blocks, and snapped when
 * the `canScrollForward` endpoint forced progress to 1.
 *
 * These functions instead use every height the lazy list has ever measured
 * (keyed by the lazy item key, so entries survive index shifts):
 *
 * - an item whose height has been measured contributes that exact height,
 *   both to the total height used for the thumb size and to the prefix sum
 *   used for the scroll position, so revisiting a region changes nothing;
 * - an item that has never been measured contributes the average of *all*
 *   measured heights (not just the visible window), so the estimate only
 *   changes when genuinely new items are measured, and converges to a fixed
 *   value instead of oscillating with the scroll position;
 * - progress is the estimated scroll distance (`prefix heights + spacing +
 *   firstVisibleItemScrollOffset`, the same convention as `ScrollState`)
 *   divided by the estimated maximum scroll distance; and
 * - [previewScrollTargetForFraction] inverts that mapping in the same
 *   estimated-height space, so dragging the thumb lands where the thumb is
 *   (the old code mapped the fraction linearly over item *indices* and used
 *   `scrollToItem(index)` with no within-item offset, which disagreed with
 *   the pixel-based progress it reported and made the thumb jump ahead of
 *   the finger).
 */

/** Scrollbar geometry derived from the preview's estimated content height. */
internal data class PreviewScrollMetrics(
    /** Fraction of the maximum scroll distance already scrolled, in `0f..1f`. */
    val progress: Float,
    /** Visible fraction of the estimated total content height, in `0f..1f`. */
    val thumbFraction: Float,
    /** Estimated total content height in pixels, including padding/spacing/spacer. */
    val totalHeightPx: Float,
    /** Estimated maximum scroll distance in pixels (`totalHeight - viewport`). */
    val maxScrollPx: Float,
)

/** A `LazyListState.scrollToItem(index, scrollOffset)` destination. */
internal data class PreviewScrollTarget(
    val index: Int,
    val scrollOffsetPx: Int,
)

/**
 * Heights of the lazy items in the same estimated-height space used by
 * [computePreviewScrollMetrics]: measured block heights where known, the
 * global average of the measured block heights for never-measured blocks,
 * [fallbackBlockHeightPx] when nothing has been measured yet, and the exact
 * trailing spacer height for the final item.
 */
private fun estimatedItemHeightsPx(
    blockItemHeightsPx: List<Float?>,
    trailingSpacerHeightPx: Float,
    fallbackBlockHeightPx: Float,
): List<Float> {
    val measured = blockItemHeightsPx.filterNotNull().filter { it > 0f && it.isFinite() }
    val averageMeasuredHeightPx = if (measured.isEmpty()) {
        fallbackBlockHeightPx.takeIf { it > 0f && it.isFinite() } ?: 1f
    } else {
        measured.average().toFloat()
    }
    val blockHeights = blockItemHeightsPx.map { measuredHeight ->
        if (measuredHeight != null && measuredHeight > 0f && measuredHeight.isFinite()) {
            measuredHeight
        } else {
            averageMeasuredHeightPx
        }
    }
    return blockHeights + trailingSpacerHeightPx.coerceAtLeast(0f)
}

/**
 * Computes preview scrollbar metrics from the heights measured so far.
 *
 * @param blockItemHeightsPx one entry per block, in order: its measured
 *   height in pixels, or null if it has never been composed/measured.
 * @param trailingSpacerHeightPx height of the spacer item after the last block.
 * @param firstVisibleItemIndex / [firstVisibleItemScrollOffsetPx] mirrors
 *   `LazyListState`'s own values, so the caller can pass them straight through.
 */
internal fun computePreviewScrollMetrics(
    blockItemHeightsPx: List<Float?>,
    trailingSpacerHeightPx: Float,
    viewportHeightPx: Float,
    firstVisibleItemIndex: Int,
    firstVisibleItemScrollOffsetPx: Int,
    canScrollBackward: Boolean,
    canScrollForward: Boolean,
    itemSpacingPx: Float,
    contentVerticalPaddingPx: Float,
    fallbackBlockHeightPx: Float,
): PreviewScrollMetrics {
    val itemHeightsPx = estimatedItemHeightsPx(
        blockItemHeightsPx = blockItemHeightsPx,
        trailingSpacerHeightPx = trailingSpacerHeightPx,
        fallbackBlockHeightPx = fallbackBlockHeightPx,
    )
    val spacingPx = itemSpacingPx.coerceAtLeast(0f)
    val paddingPx = contentVerticalPaddingPx.coerceAtLeast(0f)
    val totalHeightPx = paddingPx +
        itemHeightsPx.sum() +
        spacingPx * (itemHeightsPx.size - 1).coerceAtLeast(0)
    val viewportPx = viewportHeightPx.coerceAtLeast(0f)
    val maxScrollPx = (totalHeightPx - viewportPx).coerceAtLeast(0f)

    // Scroll distance from the first item's top, in the same coordinate
    // convention as ScrollState.value: exact heights for every measured
    // item before the first visible one, spacing between items, plus the
    // within-item offset reported by the lazy list.
    val firstVisibleIndex = firstVisibleItemIndex.coerceIn(0, itemHeightsPx.lastIndex.coerceAtLeast(0))
    var scrollPx = spacingPx * firstVisibleIndex + firstVisibleItemScrollOffsetPx.coerceAtLeast(0)
    for (index in 0 until firstVisibleIndex) {
        scrollPx += itemHeightsPx[index]
    }

    val progress = when {
        maxScrollPx <= 0f -> 0f
        !canScrollBackward -> 0f
        !canScrollForward -> 1f
        else -> (scrollPx / maxScrollPx).coerceIn(0f, 1f)
    }
    val thumbFraction = if (totalHeightPx > 0f) {
        (viewportPx / totalHeightPx).coerceIn(0f, 1f)
    } else {
        1f
    }
    return PreviewScrollMetrics(
        progress = progress,
        thumbFraction = thumbFraction,
        totalHeightPx = totalHeightPx,
        maxScrollPx = maxScrollPx,
    )
}

/**
 * Inverse of [computePreviewScrollMetrics]: converts a scrollbar
 * fraction (as reported in [PreviewScrollMetrics.progress]) back into the
 * lazy item index and within-item offset that place the viewport at that
 * fraction of the estimated maximum scroll distance.
 */
internal fun previewScrollTargetForFraction(
    fraction: Float,
    blockItemHeightsPx: List<Float?>,
    trailingSpacerHeightPx: Float,
    maxScrollPx: Float,
    itemSpacingPx: Float,
    fallbackBlockHeightPx: Float,
): PreviewScrollTarget {
    val itemHeightsPx = estimatedItemHeightsPx(
        blockItemHeightsPx = blockItemHeightsPx,
        trailingSpacerHeightPx = trailingSpacerHeightPx,
        fallbackBlockHeightPx = fallbackBlockHeightPx,
    )
    if (itemHeightsPx.isEmpty()) return PreviewScrollTarget(index = 0, scrollOffsetPx = 0)

    val spacingPx = itemSpacingPx.coerceAtLeast(0f)
    val targetScrollPx = fraction.coerceIn(0f, 1f) * maxScrollPx.coerceAtLeast(0f)

    var itemTopPx = 0f
    for (index in itemHeightsPx.indices) {
        val itemHeightPx = itemHeightsPx[index]
        val itemBottomPx = itemTopPx + itemHeightPx
        if (targetScrollPx < itemBottomPx || index == itemHeightsPx.lastIndex) {
            // A target falling in the spacing gap before this item clamps
            // to the item's top (an error of at most one spacing unit).
            val withinItemPx = (targetScrollPx - itemTopPx).coerceIn(0f, itemHeightPx)
            return PreviewScrollTarget(index = index, scrollOffsetPx = withinItemPx.toInt())
        }
        itemTopPx = itemBottomPx + spacingPx
    }
    return PreviewScrollTarget(index = itemHeightsPx.lastIndex, scrollOffsetPx = 0)
}
