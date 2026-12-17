package com.droidnotes.ui.editor

/**
 * Pure geometry/list helpers for drag-reordering the Markdown formatting
 * toolbar in a `LazyRow`.
 *
 * The previous implementation accumulated drag distance against a fixed
 * 44.dp threshold and moved the dragged chip one index at a time, without
 * moving the chip visually with the finger in between, and without regard
 * for the actual (variable) chip widths of the neighbours it had to pass.
 * Wide chips therefore teleported a full slot after a short drag, then the
 * borrowed accumulator no longer matched the finger position — the
 * "stuck"/jumpy behaviour seen when arranging tools.
 *
 * The mechanism here is the standard lazy-list one:
 *
 * - the dragged item is drawn translated by the accumulated drag offset, so
 *   it stays under the finger;
 * - its target is the (non-dragged) item whose laid-out bounds contain the
 *   dragged item's visual centre — actual neighbour geometry, including
 *   spacing gaps containing no target;
 * - when the order changes, the drag offset is adjusted by exactly the
 *   crossed items' widths plus spacing, so the visual position does not
 *   jump when its layout slot changes; and
 * - near the viewport edges the list auto-scrolls, with the same
 *   offset-compensation applied for the consumed scroll distance, which is
 *   what makes off-screen tools reachable while dragging.
 */

/** Laid-out bounds of one toolbar item, in `LazyRow` viewport coordinates. */
internal data class ToolbarItemBounds(
    val id: String,
    /** Index of the item in the current toolbar order. */
    val index: Int,
    /** Left edge in pixels, relative to the viewport start. */
    val offsetPx: Float,
    val sizePx: Float,
)

/**
 * The item the dragged chip should swap past: the non-dragged item whose
 * bounds contain the dragged chip's visual centre, or null while the centre
 * is over the dragged chip's own slot, over a spacing gap, or outside the
 * laid-out items (auto-scroll territory).
 */
internal fun toolbarDragTarget(
    itemBounds: List<ToolbarItemBounds>,
    draggedId: String,
    draggedIndex: Int,
    draggedVisualCenterPx: Float,
) : ToolbarItemBounds? {
    if (draggedIndex < 0) return null

    // Moving right: select the furthest item whose midpoint
    // has been crossed.
    val crossedRight = itemBounds.asSequence()
        .filter { it.id != draggedId && it.index > draggedIndex }
        .filter {
            draggedVisualCenterPx >= it.offsetPx + it.sizePx / 2f
        }
        .maxByOrNull { it.index }

    if (crossedRight != null) return crossedRight

    // Moving left: require crossing the previous item's midpoint.
    // Mere overlap must not reverse an already completed reorder.
    return itemBounds.asSequence()
        .filter { it.id != draggedId && it.index < draggedIndex }
        .filter {
            draggedVisualCenterPx <= it.offsetPx + it.sizePx / 2f
        }
        .minByOrNull { it.index }
}

/**
 * Adjusts the drag offset after the dragged item's layout slot changes.
 *
 * Moving past [crossedItemSizesPx] shifts the slot by the sum of the crossed
 * items' widths plus one spacing unit per crossed item; subtracting (moving
 * right) or adding (moving left) exactly that shift keeps the chip's visual
 * position unchanged under the finger.
 */
internal fun adjustToolbarDragOffset(
    dragOffsetPx: Float,
    crossedItemSizesPx: List<Float>,
    itemSpacingPx: Float,
    movingRight: Boolean,
): Float {
    val crossedSpanPx = crossedItemSizesPx.sum() + itemSpacingPx * crossedItemSizesPx.size
    return if (movingRight) dragOffsetPx - crossedSpanPx else dragOffsetPx + crossedSpanPx
}

/**
 * Per-frame auto-scroll distance while dragging near a viewport edge.
 *
 * [forwardTriggerPx] is how far the leading (right) visual edge or the
 * pointer has penetrated, [backwardTriggerPx] the trailing one; the scroll
 * speed ramps linearly from 0 at the edge-zone boundary to [maxDeltaPx]
 * when the trigger reaches the viewport edge. Returns a signed pixel
 * distance for `LazyListState.scrollBy` (positive toward the end).
 */
internal fun toolbarAutoScrollDeltaPx(
    visualLeftPx: Float,
    visualRightPx: Float,
    pointerXPx: Float,
    viewportWidthPx: Float,
    edgeZonePx: Float,
    maxDeltaPx: Float,
): Float {
    if (viewportWidthPx <= 0f || edgeZonePx <= 0f || maxDeltaPx <= 0f) return 0f

    val forwardTriggerPx = maxOf(visualRightPx, pointerXPx)
    val backwardTriggerPx = minOf(visualLeftPx, pointerXPx)
    val forwardIntensity = if (forwardTriggerPx > viewportWidthPx - edgeZonePx) {
        ((forwardTriggerPx - (viewportWidthPx - edgeZonePx)) / edgeZonePx).coerceIn(0f, 1f)
    } else {
        0f
    }
    val backwardIntensity = if (backwardTriggerPx < edgeZonePx) {
        ((edgeZonePx - backwardTriggerPx) / edgeZonePx).coerceIn(0f, 1f)
    } else {
        0f
    }
    return maxDeltaPx * (forwardIntensity - backwardIntensity)
}

/** Returns [ids] with [itemId] moved to [targetIndex] (clamped), unchanged if already there/absent. */
internal fun moveToolbarItem(ids: List<String>, itemId: String, targetIndex: Int): List<String> {
    val fromIndex = ids.indexOf(itemId)
    if (fromIndex < 0 || ids.isEmpty()) return ids
    val toIndex = targetIndex.coerceIn(ids.indices)
    if (toIndex == fromIndex) return ids
    val result = ids.toMutableList()
    result.removeAt(fromIndex)
    result.add(toIndex, itemId)
    return result
}
