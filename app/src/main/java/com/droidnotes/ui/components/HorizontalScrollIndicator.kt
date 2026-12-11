package com.droidnotes.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/** A hidden-until-scroll, draggable indicator for a horizontally scrolling pane. */
@Composable
fun HorizontalScrollIndicator(
    progress: () -> Float,
    thumbFraction: () -> Float,
    isScrolling: () -> Boolean,
    onScrollToFraction: suspend (Float) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String,
) {
    val currentProgress = rememberUpdatedState(progress)
    val currentThumbFraction = rememberUpdatedState(thumbFraction)
    val currentIsScrolling = rememberUpdatedState(isScrolling)
    val currentScrollTo = rememberUpdatedState(onScrollToFraction)
    var isVisible by remember { mutableStateOf(false) }
    var isDragging by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        snapshotFlow { currentIsScrolling.value() || isDragging }.collectLatest { scrolling ->
            if (scrolling) {
                isVisible = true
            } else if (isVisible) {
                delay(900L)
                isVisible = false
            }
        }
    }

    Box(
        modifier = modifier
            .alpha(if (isVisible) 1f else 0f)
            .semantics { contentDescription = "Horizontal scroll bar" }
            .testTag(testTag)
            .then(if (isVisible) {
                Modifier.pointerInput(Unit) {
                    kotlinx.coroutines.coroutineScope {
                        val requests = Channel<Float>(Channel.CONFLATED)
                        val scrollJob = launch {
                            for (target in requests) {
                                val latest = requests.tryReceive().getOrNull() ?: target
                                currentScrollTo.value(latest)
                                withFrameNanos { }
                            }
                        }
                        try {
                            var pointerX = 0f
                            detectDragGestures(
                                onDragStart = {
                                    pointerX = it.x
                                    isDragging = true
                                },
                                onDragEnd = { isDragging = false },
                                onDragCancel = { isDragging = false },
                            ) { change, dragAmount ->
                                change.consume()
                                pointerX = (pointerX + dragAmount.x).coerceIn(0f, size.width.toFloat())
                                val thumbWidth = (size.width * currentThumbFraction.value().coerceIn(0.05f, 1f))
                                    .coerceAtLeast(28.dp.toPx())
                                    .coerceAtMost(size.width.toFloat())
                                val travel = (size.width - thumbWidth).coerceAtLeast(1f)
                                requests.trySend(((pointerX - thumbWidth / 2f) / travel).coerceIn(0f, 1f))
                            }
                        } finally {
                            isDragging = false
                            requests.close()
                            scrollJob.cancel()
                        }
                    }
                }
            } else Modifier),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            if (isVisible) {
                val trackHeight = 2.dp.toPx()
                val thumbHeight = 5.dp.toPx()
                val thumbWidth = (size.width * currentThumbFraction.value().coerceIn(0.05f, 1f))
                    .coerceAtLeast(28.dp.toPx())
                    .coerceAtMost(size.width)
                val travel = (size.width - thumbWidth).coerceAtLeast(0f)
                val thumbLeft = travel * currentProgress.value().coerceIn(0f, 1f)
                drawLine(
                    color = Color.White.copy(alpha = 0.16f),
                    start = Offset(0f, size.height / 2f),
                    end = Offset(size.width, size.height / 2f),
                    strokeWidth = trackHeight,
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.76f),
                    start = Offset(thumbLeft, size.height / 2f),
                    end = Offset(thumbLeft + thumbWidth, size.height / 2f),
                    strokeWidth = thumbHeight,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round,
                )
            }
        }
    }
}
