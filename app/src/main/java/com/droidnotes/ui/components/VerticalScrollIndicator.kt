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
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

/** A low-overhead, draggable indicator for a vertically scrolling pane. */
@Composable
fun VerticalScrollIndicator(
    progress: () -> Float,
    thumbFraction: () -> Float,
    isScrolling: () -> Boolean,
    onScrollToFraction: suspend (Float) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String,
) {
    val currentProgress = rememberUpdatedState(progress)
    val currentThumbFraction = rememberUpdatedState(thumbFraction)
    val currentScrollTo = rememberUpdatedState(onScrollToFraction)
    val currentIsScrolling = rememberUpdatedState(isScrolling)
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
            .semantics { contentDescription = "Vertical scroll bar" }
            .testTag(testTag)
            .then(if (isVisible) {
                Modifier.pointerInput(Unit) {
                    kotlinx.coroutines.coroutineScope {
                        // Keep at most the latest drag position pending while a lazy list is
                        // performing its immediate scroll. This avoids a coroutine per event.
                        val requests = Channel<Float>(Channel.CONFLATED)
                        val scrollJob = launch {
                            for (target in requests) {
                                val latestTarget = requests.tryReceive().getOrNull() ?: target
                                currentScrollTo.value(latestTarget)
                                withFrameNanos { }
                            }
                        }
                        try {
                            var pointerY = 0f
                            detectDragGestures(
                                onDragStart = {
                                    pointerY = it.y
                                    isDragging = true
                                },
                                onDragEnd = { isDragging = false },
                                onDragCancel = { isDragging = false },
                            ) { change, dragAmount ->
                                change.consume()
                                pointerY = (pointerY + dragAmount.y).coerceIn(0f, size.height.toFloat())
                                val trackHeight = size.height.toFloat()
                                val thumbHeight = (trackHeight * currentThumbFraction.value().coerceIn(0.05f, 1f))
                                    .coerceAtLeast(28.dp.toPx())
                                    .coerceAtMost(trackHeight)
                                val travel = (trackHeight - thumbHeight).coerceAtLeast(1f)
                                val target = ((pointerY - thumbHeight / 2f) / travel).coerceIn(0f, 1f)
                                requests.trySend(target)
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
            val trackWidth = 2.dp.toPx()
            val thumbWidth = 5.dp.toPx()
            val trackLeft = size.width - trackWidth
            val thumbLeft = size.width - thumbWidth
            if (isVisible) {
                val progressValue = currentProgress.value().coerceIn(0f, 1f)
                val thumbHeight = (size.height * currentThumbFraction.value().coerceIn(0.05f, 1f))
                    .coerceAtLeast(28.dp.toPx())
                    .coerceAtMost(size.height)
                val travel = (size.height - thumbHeight).coerceAtLeast(0f)
                val thumbTop = travel * progressValue
                drawLine(
                    color = Color.White.copy(alpha = 0.16f),
                    start = Offset(trackLeft + trackWidth / 2f, 0f),
                    end = Offset(trackLeft + trackWidth / 2f, size.height),
                    strokeWidth = trackWidth,
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.76f),
                    start = Offset(thumbLeft + thumbWidth / 2f, thumbTop),
                    end = Offset(thumbLeft + thumbWidth / 2f, thumbTop + thumbHeight),
                    strokeWidth = thumbWidth,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round,
                )
            }
        }
    }
}
