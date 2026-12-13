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
 * - an item that has never been measured contributes a per-block height
 *   predicted from its own type and content (see
 *   [predictPreviewBlockHeightPx]) rather than an average of measured
 *   heights, so the estimate is already close on the very first scroll —
 *   before a single item has been visited — and only improves as items are
 *   measured, instead of jumping as the measured subset grows;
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
 * [computePreviewScrollMetrics]: measured block heights where known,
 * [predictedBlockHeightsPx] for never-measured blocks (falling back to the
 * average measured height only if a prediction is missing/invalid), and the
 * exact trailing spacer height for the final item.
 */
private fun estimatedItemHeightsPx(
    blockItemHeightsPx: List<Float?>,
    predictedBlockHeightsPx: List<Float>,
    trailingSpacerHeightPx: Float,
): List<Float> {
    val measured = blockItemHeightsPx.filterNotNull().filter { it > 0f && it.isFinite() }
    val averageMeasuredHeightPx = if (measured.isEmpty()) 1f else measured.average().toFloat()
    val blockHeights = blockItemHeightsPx.mapIndexed { index, measuredHeight ->
        if (measuredHeight != null && measuredHeight > 0f && measuredHeight.isFinite()) {
            measuredHeight
        } else {
            predictedBlockHeightsPx.getOrNull(index)
                ?.takeIf { it > 0f && it.isFinite() }
                ?: averageMeasuredHeightPx
        }
    }
    return blockHeights + trailingSpacerHeightPx.coerceAtLeast(0f)
}

/**
 * Computes preview scrollbar metrics from the heights measured so far.
 *
 * @param blockItemHeightsPx one entry per block, in order: its measured
 *   height in pixels, or null if it has never been composed/measured.
 * @param predictedBlockHeightsPx one predicted height per block, in order
 *   (see [predictPreviewBlockHeightPx]); used for never-measured blocks.
 * @param trailingSpacerHeightPx height of the spacer item after the last block.
 * @param firstVisibleItemIndex / [firstVisibleItemScrollOffsetPx] mirrors
 *   `LazyListState`'s own values, so the caller can pass them straight through.
 */
internal fun computePreviewScrollMetrics(
    blockItemHeightsPx: List<Float?>,
    predictedBlockHeightsPx: List<Float>,
    trailingSpacerHeightPx: Float,
    viewportHeightPx: Float,
    firstVisibleItemIndex: Int,
    firstVisibleItemScrollOffsetPx: Int,
    canScrollBackward: Boolean,
    canScrollForward: Boolean,
    itemSpacingPx: Float,
    contentVerticalPaddingPx: Float,
): PreviewScrollMetrics {
    val itemHeightsPx = estimatedItemHeightsPx(
        blockItemHeightsPx = blockItemHeightsPx,
        predictedBlockHeightsPx = predictedBlockHeightsPx,
        trailingSpacerHeightPx = trailingSpacerHeightPx,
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
    predictedBlockHeightsPx: List<Float>,
    trailingSpacerHeightPx: Float,
    maxScrollPx: Float,
    itemSpacingPx: Float,
): PreviewScrollTarget {
    val itemHeightsPx = estimatedItemHeightsPx(
        blockItemHeightsPx = blockItemHeightsPx,
        predictedBlockHeightsPx = predictedBlockHeightsPx,
        trailingSpacerHeightPx = trailingSpacerHeightPx,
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

/**
 * Inputs for [predictPreviewBlockHeightPx]. All sizes are already converted
 * to pixels by the caller (density/font-scale aware), so the predictor stays
 * a pure function of document + geometry.
 */
internal data class PreviewBlockHeightInputs(
    /** Width available to block content (viewport minus horizontal padding). */
    val contentWidthPx: Float,
    val baseFontSizeSp: Float,
    val lineSpacingMultiplier: Float,
    /** Pixels per sp unit (density * fontScale). */
    val spPx: Float,
    /** Pixels per dp unit (density). */
    val dpPx: Float,
    val renderLatex: Boolean,
    val renderCharts: Boolean,
    /** Whether blocks are wrapped by EditablePreviewWrapper (edit header shown). */
    val hasEditWrapper: Boolean,
)

private fun PreviewBlockHeightInputs.dp(value: Float): Float = value * dpPx

private fun PreviewBlockHeightInputs.sp(value: Float): Float = value * spPx

/** Plain text of [inlines] for length estimation (no LaTeX parsing needed). */
private fun predictionPlainText(inlines: List<MarkdownInline>): String = buildString {
    inlines.forEach { inline ->
        when (inline) {
            is MarkdownInline.PlainText -> append(inline.text)
            is MarkdownInline.Bold -> append(predictionPlainText(inline.children))
            is MarkdownInline.Italic -> append(predictionPlainText(inline.children))
            is MarkdownInline.BoldItalic -> append(predictionPlainText(inline.children))
            is MarkdownInline.Strikethrough -> append(predictionPlainText(inline.children))
            is MarkdownInline.Highlight -> append(predictionPlainText(inline.children))
            is MarkdownInline.InlineCode -> append(inline.code)
            is MarkdownInline.InlineLatex -> append(inline.expression)
            is MarkdownInline.Link -> append(inline.label)
            is MarkdownInline.WikiLink -> append("[[${inline.display}]]")
            is MarkdownInline.CitationRef -> append("[${inline.id}]")
            is MarkdownInline.TagToken -> append(inline.tag)
            is MarkdownInline.InlineImage -> append(inline.alt.ifBlank { inline.uri })
        }
    }
}

/** Estimated wrapped line count: explicit breaks plus word-wrap per segment. */
private fun estimatedLineCount(text: String, charsPerLine: Float): Int {
    if (text.isEmpty()) return 1
    val chars = charsPerLine.coerceAtLeast(1f)
    return text.split('\n').sumOf { segment ->
        if (segment.isEmpty()) {
            1
        } else {
            // 6% headroom for word-boundary wrap waste.
            kotlin.math.ceil(segment.length * 1.06f / chars).toInt().coerceAtLeast(1)
        }
    }
}

private fun sansCharsPerLine(availableWidthPx: Float, fontPx: Float): Float =
    (availableWidthPx / (fontPx * 0.52f)).coerceAtLeast(1f)

private fun monoCharsPerLine(availableWidthPx: Float, fontPx: Float): Float =
    (availableWidthPx / (fontPx * 0.60f)).coerceAtLeast(1f)

private fun countOccurrences(text: String, needle: String): Int {
    var count = 0
    var index = text.indexOf(needle)
    while (index >= 0) {
        count++
        index = text.indexOf(needle, startIndex = index + needle.length)
    }
    return count
}

/** Rough rendered height of a LaTeX block body (excluding its 28dp padding). */
private fun estimatedMathHeightPx(expression: String, fontPx: Float): Float {
    if (expression.isBlank()) return fontPx * 1.35f
    val fractions = countOccurrences(expression, "\\frac")
    val roots = countOccurrences(expression, "\\sqrt")
    val bigOperators = listOf("\\sum", "\\prod", "\\int", "\\oint", "\\lim", "\\bigcup", "\\bigcap")
        .sumOf { countOccurrences(expression, it) }
    val estimatedLines = 1f + fractions * 0.95f + roots * 0.35f + bigOperators * 0.75f
    val matrixLines = if (expression.contains("\\begin")) {
        expression.split("\\\\").size * 1.25f
    } else {
        0f
    }
    return fontPx * 1.35f * maxOf(estimatedLines, matrixLines, 1f)
}

/**
 * Predicts a block's rendered height in pixels from its type/content and the
 * same constants the renderer uses (font sizes, line heights, fixed canvas
 * heights, paddings). This is what makes the preview scrollbar stable from
 * the first scroll: every block already has a close-to-final height before
 * it is ever composed, and the exact measured height simply replaces the
 * prediction as the user scrolls.
 */
internal fun predictPreviewBlockHeightPx(
    block: MarkdownBlock,
    inputs: PreviewBlockHeightInputs,
): Float {
    val baseFontPx = inputs.sp(inputs.baseFontSizeSp)
    val linePx = baseFontPx * inputs.lineSpacingMultiplier
    val widthPx = inputs.contentWidthPx.coerceAtLeast(1f)
    // EditablePreviewWrapper header (48dp row) + 4dp column spacing.
    val wrapperPx = if (inputs.hasEditWrapper) inputs.dp(52f) else 0f

    val heightPx = when (block) {
        is MarkdownBlock.Heading -> {
            val scale = when (block.level) {
                1 -> 1.65f
                2 -> 1.38f
                3 -> 1.18f
                4 -> 1.06f
                else -> 0.98f
            }
            val fontPx = baseFontPx * scale
            val lines = estimatedLineCount(
                predictionPlainText(block.inlines),
                sansCharsPerLine(widthPx, fontPx),
            )
            lines * (fontPx * 1.25f) + if (block.level <= 2) inputs.dp(7f) else 0f
        }

        is MarkdownBlock.Paragraph -> {
            val lines = estimatedLineCount(
                predictionPlainText(block.inlines),
                sansCharsPerLine(widthPx, baseFontPx),
            )
            lines * linePx
        }

        is MarkdownBlock.TreeBlock -> {
            // Never wraps (horizontal scroll): one rendered line per source line,
            // at the base line height like the renderer style.
            block.lines.size.coerceAtLeast(1) * linePx
        }

        is MarkdownBlock.CodeBlock -> {
            val codeFontPx = inputs.sp((inputs.baseFontSizeSp - 2f).coerceAtLeast(11f))
            val codeLines = block.code.split('\n').size.coerceAtLeast(1)
            // Header row (8dp padding + taller of label line / copy button),
            // divider, then the 12dp-padded code box (no wrapping).
            val headerPx = inputs.dp(8f) + maxOf(inputs.sp(16f), inputs.dp(19f))
            headerPx + inputs.dp(25f) + codeLines * (codeFontPx * 1.45f)
        }

        is MarkdownBlock.LatexBlock -> {
            wrapperPx + if (!inputs.renderLatex) {
                val lines = estimatedLineCount(
                    block.expression,
                    monoCharsPerLine(widthPx, baseFontPx),
                )
                lines * (baseFontPx * 1.3f)
            } else {
                inputs.dp(28f) + estimatedMathHeightPx(
                    block.expression,
                    inputs.sp(inputs.baseFontSizeSp + 1f),
                )
            }
        }

        is MarkdownBlock.ChartBlock -> {
            wrapperPx + if (!inputs.renderCharts) {
                val fontPx = inputs.sp((inputs.baseFontSizeSp - 2f).coerceAtLeast(1f))
                estimatedLineCount(block.raw, monoCharsPerLine(widthPx, fontPx)) * (fontPx * 1.3f)
            } else if (block.spec.points.isEmpty()) {
                inputs.dp(28f) + estimatedLineCount(
                    "Chart block has no valid numeric data rows (use: Label, 42).",
                    sansCharsPerLine(widthPx, inputs.sp(12f)),
                ) * inputs.sp(16f)
            } else {
                val titlePx = if (block.spec.title.isNotEmpty()) {
                    inputs.sp(20f) + inputs.dp(10f)
                } else {
                    0f
                }
                val canvasPx = when (block.spec.type) {
                    ChartType.PIE -> inputs.dp(140f)
                    else -> inputs.dp(190f)
                }
                inputs.dp(28f) + titlePx + canvasPx
            }
        }

        is MarkdownBlock.DiagramBlock -> {
            wrapperPx + if (!inputs.renderCharts) {
                val fontPx = inputs.sp((inputs.baseFontSizeSp - 2f).coerceAtLeast(1f))
                estimatedLineCount(block.raw, monoCharsPerLine(widthPx, fontPx)) * (fontPx * 1.3f)
            } else {
                val nodeCount = (block.edges.flatMap { listOf(it.from, it.to) } +
                    block.standaloneNodes).distinct().size
                if (nodeCount == 0) {
                    inputs.dp(28f) + estimatedLineCount(
                        "Diagram block expects edges like: Source -> Target : Label",
                        sansCharsPerLine(widthPx, inputs.sp(12f)),
                    ) * inputs.sp(16f)
                } else {
                    inputs.dp(28f) + inputs.dp((nodeCount * 58).coerceIn(150, 320).toFloat())
                }
            }
        }

        is MarkdownBlock.TableBlock -> {
            wrapperPx + predictTableHeightPx(block, inputs, widthPx)
        }

        is MarkdownBlock.Blockquote -> {
            val innerInputs = inputs.copy(
                contentWidthPx = (widthPx - inputs.dp(25f)).coerceAtLeast(inputs.dp(40f)),
            )
            val innerHeightPx = block.blocks.fold(0f) { acc, inner ->
                acc + predictPreviewBlockHeightPx(inner, innerInputs)
            }
            val spacingPx = (block.blocks.size - 1).coerceAtLeast(0) * inputs.dp(6f)
            inputs.dp(16f) + innerHeightPx + spacingPx
        }

        is MarkdownBlock.BulletList -> {
            val availablePx = (widthPx - (baseFontPx * 0.6f + inputs.dp(10f))).coerceAtLeast(1f)
            val charsPerLine = sansCharsPerLine(availablePx, baseFontPx)
            val itemsHeightPx = block.items.fold(0f) { acc, item ->
                acc + estimatedLineCount(predictionPlainText(item), charsPerLine) * linePx
            }
            itemsHeightPx + (block.items.size - 1).coerceAtLeast(0) * inputs.dp(6f)
        }

        is MarkdownBlock.OrderedList -> {
            val markerFontPx = inputs.sp(inputs.baseFontSizeSp - 1f)
            val itemsHeightPx = block.items.mapIndexed { index, item ->
                val markerWidthPx = "${block.startNumber + index}.".length * 0.6f * markerFontPx +
                    inputs.dp(10f)
                val availablePx = (widthPx - markerWidthPx).coerceAtLeast(1f)
                estimatedLineCount(
                    predictionPlainText(item),
                    sansCharsPerLine(availablePx, baseFontPx),
                ) * linePx
            }.sum()
            itemsHeightPx + (block.items.size - 1).coerceAtLeast(0) * inputs.dp(6f)
        }

        is MarkdownBlock.TaskList -> {
            val availablePx = (widthPx - inputs.dp(32f)).coerceAtLeast(1f)
            val charsPerLine = sansCharsPerLine(availablePx, baseFontPx)
            val itemsHeightPx = block.items.fold(0f) { acc, task ->
                acc + maxOf(
                    estimatedLineCount(predictionPlainText(task.inlines), charsPerLine) * linePx,
                    inputs.dp(22f),
                )
            }
            itemsHeightPx + (block.items.size - 1).coerceAtLeast(0) * inputs.dp(6f)
        }

        is MarkdownBlock.ImageBlock -> {
            // Loaded state: FillWidth capped at 320dp. Aspect before decode is
            // unknown here, so assume a typical landscape ratio; the measured
            // height replaces this once the bitmap loads.
            val loadedHeightPx = minOf(widthPx * 0.62f, inputs.dp(320f))
            val altHeightPx = if (block.alt.isBlank()) {
                0f
            } else {
                inputs.dp(12f) + estimatedLineCount(
                    block.alt,
                    monoCharsPerLine((widthPx - inputs.dp(20f)).coerceAtLeast(1f), inputs.sp(11f)),
                ) * inputs.sp(16f)
            }
            loadedHeightPx + altHeightPx
        }

        is MarkdownBlock.HorizontalRule -> inputs.dp(13f)

        is MarkdownBlock.CitationDefinition -> {
            val idFontPx = inputs.sp((inputs.baseFontSizeSp - 2f).coerceAtLeast(11f))
            val idWidthPx = "[${block.id}]".length * 0.6f * idFontPx + inputs.dp(8f)
            val availablePx = (widthPx - inputs.dp(20f) - idWidthPx).coerceAtLeast(1f)
            val defFontPx = inputs.sp((inputs.baseFontSizeSp - 1f).coerceAtLeast(1f))
            val defLines = estimatedLineCount(
                predictionPlainText(block.inlines),
                sansCharsPerLine(availablePx, defFontPx),
            )
            inputs.dp(16f) + maxOf(defLines * inputs.sp(20f), idFontPx * 1.3f)
        }
    }
    return if (heightPx.isFinite() && heightPx > 0f) heightPx else 1f
}

/** Table height mirroring the renderer's column-width and cell-padding rules. */
private fun predictTableHeightPx(
    block: MarkdownBlock.TableBlock,
    inputs: PreviewBlockHeightInputs,
    widthPx: Float,
): Float {
    val colCount = maxOf(
        block.headers.size,
        block.rows.maxOfOrNull { it.size } ?: 0,
    ).coerceAtLeast(1)
    val headerFontSp = (inputs.baseFontSizeSp - 1.5f).coerceAtLeast(11f)
    val bodyFontSp = (inputs.baseFontSizeSp - 2f).coerceAtLeast(11f)
    // Renderer measures a monospace sample character; 0.6em is that advance.
    val sampleCharDp = if (inputs.dpPx > 0f) {
        0.60f * headerFontSp * inputs.spPx / inputs.dpPx
    } else {
        0.60f * headerFontSp
    }

    fun colWidthDp(column: Int): Float {
        var maxChars = 0
        val rawHeader = block.rawHeaders.getOrNull(column)
            ?: predictionPlainText(block.headers.getOrNull(column).orEmpty())
        if (rawHeader.isNotEmpty()) maxChars = maxOf(maxChars, rawHeader.length)
        block.rows.forEachIndexed { rowIndex, rowCells ->
            val rawCell = block.rawRows.getOrNull(rowIndex)?.getOrNull(column)
                ?: predictionPlainText(rowCells.getOrNull(column).orEmpty())
            if (rawCell.isNotEmpty()) maxChars = maxOf(maxChars, rawCell.length)
        }
        return (maxChars * sampleCharDp + 26f).coerceIn(92f, 220f)
    }

    fun cellLines(text: String, column: Int, fontSp: Float): Int {
        val availablePx = ((colWidthDp(column) - 24f) * inputs.dpPx).coerceAtLeast(1f)
        return estimatedLineCount(text, monoCharsPerLine(availablePx, inputs.sp(fontSp)))
    }

    val headerLines = (0 until colCount).maxOfOrNull { column ->
        cellLines(
            text = block.rawHeaders.getOrNull(column)
                ?: predictionPlainText(block.headers.getOrNull(column).orEmpty()),
            column = column,
            fontSp = headerFontSp,
        )
    } ?: 1
    val headerHeightPx = inputs.dp(20f) + headerLines * inputs.sp(20f)

    val rowsHeightPx = block.rows.foldIndexed(0f) { rowIndex, acc, rowCells ->
        val rowLines = (0 until colCount).maxOfOrNull { column ->
            cellLines(
                text = block.rawRows.getOrNull(rowIndex)?.getOrNull(column)
                    ?: predictionPlainText(rowCells.getOrNull(column).orEmpty()),
                column = column,
                fontSp = bodyFontSp,
            )
        } ?: 1
        acc + inputs.dp(19f) + rowLines * inputs.sp(20f)
    }

    return headerHeightPx + rowsHeightPx
}
