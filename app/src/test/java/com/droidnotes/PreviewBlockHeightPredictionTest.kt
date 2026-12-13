package com.droidnotes

import com.droidnotes.markdown.ChartPoint
import com.droidnotes.markdown.ChartSpec
import com.droidnotes.markdown.ChartType
import com.droidnotes.markdown.DiagramEdge
import com.droidnotes.markdown.MarkdownBlock
import com.droidnotes.markdown.MarkdownInline
import com.droidnotes.markdown.PreviewBlockHeightInputs
import com.droidnotes.markdown.TableAlign
import com.droidnotes.markdown.predictPreviewBlockHeightPx
import org.junit.Assert.assertEquals
import org.junit.Test

class PreviewBlockHeightPredictionTest {

    // 1dp == 1px and 1sp == 1px so every expectation is plain arithmetic
    // against the renderer's own constants at base font size 16.
    private val inputs = PreviewBlockHeightInputs(
        contentWidthPx = 340f,
        baseFontSizeSp = 16f,
        lineSpacingMultiplier = 1.45f,
        spPx = 1f,
        dpPx = 1f,
        renderLatex = true,
        renderCharts = true,
        hasEditWrapper = false,
    )

    private fun predicted(block: MarkdownBlock) = predictPreviewBlockHeightPx(block, inputs)

    @Test
    fun predictsParagraphHeadingAndCodeHeights() {
        // 80 chars at ~40.9 chars/line (340px, 16px font) with 6% wrap
        // headroom -> 3 lines * 23.2px.
        assertEquals(
            69.6f,
            predicted(
                MarkdownBlock.Paragraph(
                    inlines = listOf(MarkdownInline.PlainText("x".repeat(80))),
                    lineIndex = 0,
                ),
            ),
            0.01f,
        )
        // H1: one line at 16 * 1.65 * 1.25 + 6dp spacer + 1dp divider.
        assertEquals(
            40f,
            predicted(
                MarkdownBlock.Heading(
                    level = 1,
                    inlines = listOf(MarkdownInline.PlainText("Title")),
                    lineIndex = 0,
                ),
            ),
            0.01f,
        )
        // Code: header (8 + max(16, 19)) + divider/box padding (25)
        // + 3 lines at (16-2) * 1.45 = 20.3.
        assertEquals(
            112.9f,
            predicted(MarkdownBlock.CodeBlock(language = "kotlin", code = "a\nb\nc", lineIndex = 0)),
            0.01f,
        )
    }

    @Test
    fun predictsFixedHeightBlocks() {
        assertEquals(13f, predicted(MarkdownBlock.HorizontalRule(lineIndex = 0)), 0.01f)
        // Chart: 28dp padding + 20sp title + 10dp spacer + 190dp canvas.
        assertEquals(
            248f,
            predicted(
                MarkdownBlock.ChartBlock(
                    spec = ChartSpec(ChartType.BAR, "T", listOf(ChartPoint("A", 1f))),
                    lineIndex = 0,
                ),
            ),
            0.01f,
        )
        // Diagram: 28dp padding + 3 nodes * 58dp.
        assertEquals(
            202f,
            predicted(
                MarkdownBlock.DiagramBlock(
                    edges = listOf(DiagramEdge("a", "b"), DiagramEdge("b", "c")),
                    lineIndex = 0,
                ),
            ),
            0.01f,
        )
        // Wrapped blocks add the 48dp edit header + 4dp spacing.
        assertEquals(
            300f,
            predictPreviewBlockHeightPx(
                MarkdownBlock.ChartBlock(
                    spec = ChartSpec(ChartType.BAR, "T", listOf(ChartPoint("A", 1f))),
                    lineIndex = 0,
                ),
                inputs.copy(hasEditWrapper = true),
            ),
            0.01f,
        )
    }

    @Test
    fun predictsTableImageAndMathHeights() {
        // Header (20dp padding + one 20sp line) + 2 rows (1dp divider +
        // 18dp padding + one 20sp line each).
        assertEquals(
            118f,
            predicted(
                MarkdownBlock.TableBlock(
                    headers = listOf(listOf(MarkdownInline.PlainText("H"))),
                    alignments = listOf(TableAlign.LEFT),
                    rows = listOf(
                        listOf(MarkdownInline.PlainText("x")),
                        listOf(MarkdownInline.PlainText("yy")),
                    ),
                    lineIndex = 0,
                ),
            ),
            0.01f,
        )
        // Image before decode: assumed 0.62 aspect of the 340px width.
        assertEquals(
            210.8f,
            predicted(MarkdownBlock.ImageBlock(alt = "", uri = "x", lineIndex = 0)),
            0.01f,
        )
        // LaTeX: 28dp padding + one fraction at 17px font
        // (1 + 0.95 extra lines) * 1.35.
        assertEquals(
            72.7525f,
            predicted(MarkdownBlock.LatexBlock(expression = "\\frac{1}{2}", lineIndex = 0)),
            0.01f,
        )
    }
}
