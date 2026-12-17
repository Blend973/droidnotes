package com.droidnotes

import com.droidnotes.ui.editor.ToolbarItemBounds
import com.droidnotes.ui.editor.adjustToolbarDragOffset
import com.droidnotes.ui.editor.moveToolbarItem
import com.droidnotes.ui.editor.toolbarAutoScrollDeltaPx
import com.droidnotes.ui.editor.toolbarDragTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ToolbarReorderTest {

    // Slots for widths [80, 60, 100] with 8px spacing and no content padding:
    // a@[0,80) b@[88,148) c@[156,256)
    private val bounds = listOf(
        ToolbarItemBounds(id = "a", index = 0, offsetPx = 0f, sizePx = 80f),
        ToolbarItemBounds(id = "b", index = 1, offsetPx = 88f, sizePx = 60f),
        ToolbarItemBounds(id = "c", index = 2, offsetPx = 156f, sizePx = 100f),
    )

    @Test
    fun dragTargetRequiresCrossingTargetMidpoint() {
        // A: [0,80), B: [88,148), C: [156,256).
        assertNull(toolbarDragTarget(bounds, "a", 0, 90f))
        assertEquals("b", toolbarDragTarget(bounds, "a", 0, 118f)?.id)
        assertEquals("c", toolbarDragTarget(bounds, "a", 0, 220f)?.id)
        assertEquals("c", toolbarDragTarget(bounds, "a", 0, 500f)?.id)
    }

    @Test
    fun dragTargetUsesOppositeDirectionWhenMovingLeft() {
        assertEquals("a", toolbarDragTarget(bounds, "b", 1, 40f)?.id)
        assertNull(toolbarDragTarget(bounds, "b", 1, 70f))
    }

    @Test
    fun passedItemDoesNotBecomeReverseTargetWhileStillOverlapping() {
        val before = listOf(
            ToolbarItemBounds("a", 0, 0f, 80f),
            ToolbarItemBounds("b", 1, 88f, 200f),
        )

        assertEquals("b", toolbarDragTarget(before, "a", 0, 190f)?.id)

        // After reorder, A is at [208,288) and B at [0,200).
        // The dragged centre remains inside B but must not reverse.
        val after = listOf(
            ToolbarItemBounds("b", 0, 0f, 200f),
            ToolbarItemBounds("a", 1, 208f, 80f),
        )

        assertNull(toolbarDragTarget(after, "a", 1, 190f))
    }

    @Test
    fun dragTargetIsNullInSpacingGapsAndBeforeFirstItem() {
        assertNull(toolbarDragTarget(bounds, "a", 0, 84f))
        assertNull(toolbarDragTarget(bounds, "a", 0, -10f))
    }

    @Test
    fun moveItemReordersAndClamps() {
        val ids = listOf("a", "b", "c", "d")

        assertEquals(listOf("b", "c", "a", "d"), moveToolbarItem(ids, "a", 2))
        assertEquals(listOf("d", "a", "b", "c"), moveToolbarItem(ids, "d", 0))
        assertEquals(listOf("b", "c", "d", "a"), moveToolbarItem(ids, "a", 99))
        assertEquals(listOf("b", "a", "c", "d"), moveToolbarItem(ids, "b", -5))
        assertEquals(ids, moveToolbarItem(ids, "b", 1))
        assertEquals(ids, moveToolbarItem(ids, "missing", 0))
    }

    @Test
    fun dragOffsetAdjustmentKeepsChipUnderFingerWhenMovingRight() {
        // "a" (80px) dragged right by 50px: visualLeft=50, centre=90 is over "b".
        // After the move "a" sits after "b" at 60+8=68, so the offset must
        // become 50-(60+8)=-18 for the visual position (50) to be unchanged.
        val adjusted = adjustToolbarDragOffset(
            dragOffsetPx = 50f,
            crossedItemSizesPx = listOf(60f),
            itemSpacingPx = 8f,
            movingRight = true,
        )
        assertEquals(-18f, adjusted, 0.0001f)
        assertEquals(50f, 68f + adjusted, 0.0001f)
    }

    @Test
    fun dragOffsetAdjustmentKeepsChipUnderFingerWhenMovingLeft() {
        // "b" (60px, slot at 88) dragged left by 40px: visualLeft=48, centre=78
        // is over "a". After the move "b" is at slot 0, so the offset must
        // become -40+(80+8)=48 for the visual position (48) to be unchanged.
        val adjusted = adjustToolbarDragOffset(
            dragOffsetPx = -40f,
            crossedItemSizesPx = listOf(80f),
            itemSpacingPx = 8f,
            movingRight = false,
        )
        assertEquals(48f, adjusted, 0.0001f)
        assertEquals(48f, 0f + adjusted, 0.0001f)
    }

    @Test
    fun dragOffsetAdjustmentHandlesMultiStepCrossing() {
        // "a" dragged right by 170px past "b" (60) and "c" (100): after the
        // move "a" is at slot 60+8+100+8=176, offset 170-(160+16)=-6.
        val adjusted = adjustToolbarDragOffset(
            dragOffsetPx = 170f,
            crossedItemSizesPx = listOf(60f, 100f),
            itemSpacingPx = 8f,
            movingRight = true,
        )
        assertEquals(-6f, adjusted, 0.0001f)
        assertEquals(170f, 176f + adjusted, 0.0001f)
    }

    @Test
    fun autoScrollDeltaIsZeroAwayFromEdgesAndRampsAtEdges() {
        fun delta(
            visualLeftPx: Float,
            visualRightPx: Float,
            pointerXPx: Float,
            viewportWidthPx: Float = 400f,
        ) = toolbarAutoScrollDeltaPx(
            visualLeftPx = visualLeftPx,
            visualRightPx = visualRightPx,
            pointerXPx = pointerXPx,
            viewportWidthPx = viewportWidthPx,
            edgeZonePx = 56f,
            maxDeltaPx = 16f,
        )

        // Well inside the viewport: no scrolling.
        assertEquals(0f, delta(100f, 180f, 150f), 0.0001f)
        // Right edge halfway into the 56px zone (372 = 400-56+28): half speed.
        assertEquals(8f, delta(292f, 372f, 330f), 0.0001f)
        // Right edge at/past the viewport edge: full speed.
        assertEquals(16f, delta(320f, 400f, 400f), 0.0001f)
        // Left edge halfway into the zone: half reverse speed.
        assertEquals(-8f, delta(28f, 108f, 80f), 0.0001f)
        // Left edge at the viewport start: full reverse speed.
        assertEquals(-16f, delta(0f, 80f, 0f), 0.0001f)
        // No viewport yet: never scroll.
        assertEquals(0f, delta(0f, 80f, 0f, viewportWidthPx = 0f), 0.0001f)
    }
}
