package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.AudioQuality
import com.example.audio.AudioTrackInfo
import com.example.audio.PlaybackState
import com.example.audio.formatArabicMinutesSeconds
import com.example.audio.formatBytesArabicFriendly
import com.example.audio.formatTimeMmSs
import com.example.ui.components.DeveloperFooter
import com.example.ui.components.SkyHeaderBanner
import com.example.ui.theme.SkyBackground
import com.example.ui.theme.SkyCardBorder
import com.example.ui.theme.SkyOnSoftContainer
import com.example.ui.theme.SkyPrimary
import com.example.ui.theme.SkyPrimaryBright
import com.example.ui.theme.SkyPrimaryDark
import com.example.ui.theme.SkySoftContainer
import com.example.ui.theme.SkySoftPill
import com.example.ui.theme.SkySurfaceVariant
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WaveformInactive
import com.example.ui.theme.WaveformSelectionBg
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun EditorScreen(
    track: AudioTrackInfo,
    startSeconds: Int,
    endSeconds: Int,
    playbackState: PlaybackState,
    onRangeChange: (Int, Int) -> Unit,
    onAdjustStart: (Int) -> Unit,
    onAdjustEnd: (Int) -> Unit,
    onSeekSecond: (Int) -> Unit,
    onTogglePlay: () -> Unit,
    onSaveClick: () -> Unit,
    onBackClick: () -> Unit,
    onExitClick: () -> Unit
) {
    val trimmedSeconds = (endSeconds - startSeconds).coerceAtLeast(1)
    val estimatedBytes = AudioQuality.STANDARD.estimateBytes(trimmedSeconds)
    val isEditorPlaying = playbackState.isPlaying && playbackState.activeTag == "editor"
    val displayTimeSec = if (isEditorPlaying) {
        (playbackState.currentPositionMs / 1000L).toInt().coerceIn(0, track.durationSeconds)
    } else {
        startSeconds
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SkyBackground)
    ) {
        SkyHeaderBanner(
            title = track.displayName,
            subtitle = "المدة الكلية : ${formatTimeMmSs(track.durationSeconds)} (${track.durationSeconds} ث)",
            showBackButton = true,
            onBackClick = onBackClick,
            onExitClick = onExitClick
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Summary card: trimmed duration + estimated size
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, SkyCardBorder),
                    shadowElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = stringResource(R.string.editor_trimmed_duration_label),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Text(
                                text = formatArabicMinutesSeconds(trimmedSeconds),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp
                                ),
                                color = SkyPrimaryDark,
                                modifier = Modifier.testTag("trimmed_duration_text")
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.editor_estimated_size_label),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = SkySoftPill
                            ) {
                                Text(
                                    text = formatBytesArabicFriendly(estimatedBytes),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SkyOnSoftContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                // Waveform + Drag Handles + Fine Tuning Card
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, SkyCardBorder),
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.editor_drag_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                            Text(
                                text = formatTimeMmSs(displayTimeSec),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = SkyPrimary
                            )
                        }

                        // Always lay out audio timeline Left-to-Right (00:00 -> Total)
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                WaveformTrimSelector(
                                    waveformBars = track.waveformBars,
                                    totalDurationSec = track.durationSeconds,
                                    startSeconds = startSeconds,
                                    endSeconds = endSeconds,
                                    currentPlayheadSec = if (isEditorPlaying) displayTimeSec.toFloat() else null,
                                    onRangeChange = onRangeChange,
                                    onTapSeek = onSeekSecond
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    val t1 = track.durationSeconds / 3
                                    val t2 = (track.durationSeconds * 2) / 3
                                    Text(
                                        text = "00:00",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                    Text(
                                        text = formatTimeMmSs(t1),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                    Text(
                                        text = formatTimeMmSs(t2),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                    Text(
                                        text = formatTimeMmSs(track.durationSeconds),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }

                        // Fine-tuning second steppers
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SecondStepperCard(
                                label = stringResource(R.string.editor_start_sec_label),
                                secondsValue = startSeconds,
                                onDecrement = { onAdjustStart(-1) },
                                onIncrement = { onAdjustStart(1) },
                                canDecrement = startSeconds > 0,
                                canIncrement = startSeconds + 1 < endSeconds,
                                testTagPrefix = "start_sec",
                                modifier = Modifier.weight(1f)
                            )

                            SecondStepperCard(
                                label = stringResource(R.string.editor_end_sec_label),
                                secondsValue = endSeconds,
                                onDecrement = { onAdjustEnd(-1) },
                                onIncrement = { onAdjustEnd(1) },
                                canDecrement = endSeconds - 1 > startSeconds,
                                canIncrement = endSeconds < track.durationSeconds,
                                testTagPrefix = "end_sec",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Bottom dual action buttons: Play/Stop + Save
        Surface(
            color = Color.White,
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onTogglePlay,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SkySoftPill,
                            contentColor = SkyOnSoftContainer
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .testTag("editor_play_pause_button")
                    ) {
                        Icon(
                            imageVector = if (isEditorPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(
                                if (isEditorPlaying) R.string.editor_pause else R.string.editor_play
                            ),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    Button(
                        onClick = onSaveClick,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SkyPrimary,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .testTag("editor_save_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Save,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.editor_save),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White
                        ) {
                            Text(
                                text = formatTimeMmSs(trimmedSeconds),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = SkyPrimaryDark,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                DeveloperFooter()
            }
        }
    }
}

@Composable
private fun WaveformTrimSelector(
    waveformBars: List<Float>,
    totalDurationSec: Int,
    startSeconds: Int,
    endSeconds: Int,
    currentPlayheadSec: Float?,
    onRangeChange: (Int, Int) -> Unit,
    onTapSeek: (Int) -> Unit
) {
    val safeTotal = totalDurationSec.coerceAtLeast(1)
    var canvasWidthPx by remember { mutableStateOf(1f) }
    val latestStart by rememberUpdatedState(startSeconds)
    val latestEnd by rememberUpdatedState(endSeconds)
    val latestOnRangeChange by rememberUpdatedState(onRangeChange)

    var draggingStartHandle by remember { mutableStateOf(false) }
    var draggingEndHandle by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(176.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(SkySurfaceVariant)
            .onSizeChanged { size ->
                canvasWidthPx = size.width.toFloat().coerceAtLeast(1f)
            }
            .pointerInput(safeTotal) {
                detectTapGestures { offset ->
                    val horizontalPadding = 24f
                    val usableWidth = (canvasWidthPx - horizontalPadding * 2).coerceAtLeast(1f)
                    val fraction = ((offset.x - horizontalPadding) / usableWidth).coerceIn(0f, 1f)
                    val tappedSec = (fraction * safeTotal).roundToInt()
                    onTapSeek(tappedSec)
                }
            }
            .pointerInput(safeTotal) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        val horizontalPadding = 24f
                        val usableWidth = (canvasWidthPx - horizontalPadding * 2).coerceAtLeast(1f)
                        val startX = horizontalPadding + (latestStart.toFloat() / safeTotal) * usableWidth
                        val endX = horizontalPadding + (latestEnd.toFloat() / safeTotal) * usableWidth
                        val distStart = abs(offset.x - startX)
                        val distEnd = abs(offset.x - endX)
                        if (distStart <= distEnd) {
                            draggingStartHandle = true
                            draggingEndHandle = false
                        } else {
                            draggingStartHandle = false
                            draggingEndHandle = true
                        }
                    },
                    onDragEnd = {
                        draggingStartHandle = false
                        draggingEndHandle = false
                    },
                    onDragCancel = {
                        draggingStartHandle = false
                        draggingEndHandle = false
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val horizontalPadding = 24f
                        val usableWidth = (canvasWidthPx - horizontalPadding * 2).coerceAtLeast(1f)
                        val fraction = ((change.position.x - horizontalPadding) / usableWidth).coerceIn(0f, 1f)
                        val targetSec = (fraction * safeTotal).roundToInt()
                        if (draggingStartHandle) {
                            val clampedStart = targetSec.coerceIn(0, (latestEnd - 1).coerceAtLeast(0))
                            latestOnRangeChange(clampedStart, latestEnd)
                        } else if (draggingEndHandle) {
                            val clampedEnd = targetSec.coerceIn((latestStart + 1).coerceAtMost(safeTotal), safeTotal)
                            latestOnRangeChange(latestStart, clampedEnd)
                        }
                    }
                )
            }
            .testTag("waveform_trim_canvas")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val horizontalPad = 24f
            val usableWidth = (size.width - horizontalPad * 2).coerceAtLeast(1f)
            val startFrac = (startSeconds.toFloat() / safeTotal).coerceIn(0f, 1f)
            val endFrac = (endSeconds.toFloat() / safeTotal).coerceIn(0f, 1f)

            val startX = horizontalPad + startFrac * usableWidth
            val endX = horizontalPad + endFrac * usableWidth

            // Selection translucent highlight
            drawRect(
                color = WaveformSelectionBg,
                topLeft = Offset(startX, 16.dp.toPx()),
                size = Size((endX - startX).coerceAtLeast(4f), size.height - 32.dp.toPx())
            )

            // Top & bottom selection border lines
            drawLine(
                color = SkyPrimaryDark,
                start = Offset(startX, 16.dp.toPx()),
                end = Offset(endX, 16.dp.toPx()),
                strokeWidth = 2.dp.toPx()
            )
            drawLine(
                color = SkyPrimaryDark,
                start = Offset(startX, size.height - 16.dp.toPx()),
                end = Offset(endX, size.height - 16.dp.toPx()),
                strokeWidth = 2.dp.toPx()
            )

            // Waveform bars
            val bars = waveformBars.ifEmpty { List(36) { 0.5f } }
            val barSlot = usableWidth / bars.size
            val barWidth = (barSlot * 0.45f).coerceIn(4.dp.toPx(), 10.dp.toPx())
            val maxBarHeight = size.height - 54.dp.toPx()
            val centerY = size.height / 2f

            bars.forEachIndexed { idx, amplitude ->
                val barCenterX = horizontalPad + (idx + 0.5f) * barSlot
                val barSec = ((idx + 0.5f) / bars.size) * safeTotal
                val isSelected = barSec in startSeconds.toFloat()..endSeconds.toFloat()
                val barColor = when {
                    !isSelected -> WaveformInactive
                    idx % 2 == 0 -> SkyPrimary
                    else -> SkyPrimaryBright
                }
                val h = (amplitude * maxBarHeight).coerceAtLeast(14.dp.toPx())
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(barCenterX - barWidth / 2f, centerY - h / 2f),
                    size = Size(barWidth, h),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                )
            }

            // Live playback playhead
            if (currentPlayheadSec != null) {
                val playFrac = (currentPlayheadSec / safeTotal).coerceIn(0f, 1f)
                val playX = horizontalPad + playFrac * usableWidth
                drawLine(
                    color = SkyPrimaryDark,
                    start = Offset(playX, 18.dp.toPx()),
                    end = Offset(playX, size.height - 18.dp.toPx()),
                    strokeWidth = 2.5.dp.toPx()
                )
            }

            // Start & End Draggable Handles
            listOf(startX, endX).forEach { hx ->
                val topY = 16.dp.toPx()
                val bottomY = size.height - 16.dp.toPx()
                drawLine(
                    color = SkyPrimaryDark,
                    start = Offset(hx, topY),
                    end = Offset(hx, bottomY),
                    strokeWidth = 3.dp.toPx()
                )
                // Top grip badge
                val gripRadius = 12.dp.toPx()
                drawCircle(
                    color = SkyPrimaryDark,
                    radius = gripRadius,
                    center = Offset(hx, topY)
                )
                // 4 small dots inside top grip
                val dotOff = 3.dp.toPx()
                val dotRadius = 1.4.dp.toPx()
                listOf(
                    Offset(hx - dotOff, topY - dotOff),
                    Offset(hx + dotOff, topY - dotOff),
                    Offset(hx - dotOff, topY + dotOff),
                    Offset(hx + dotOff, topY + dotOff)
                ).forEach { dotPos ->
                    drawCircle(color = Color.White, radius = dotRadius, center = dotPos)
                }

                // Bottom anchor circle
                drawCircle(
                    color = SkyPrimaryDark,
                    radius = 6.dp.toPx(),
                    center = Offset(hx, bottomY)
                )
                drawCircle(
                    color = Color.White,
                    radius = 6.dp.toPx(),
                    center = Offset(hx, bottomY),
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }
    }
}

@Composable
private fun SecondStepperCard(
    label: String,
    secondsValue: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    canDecrement: Boolean,
    canIncrement: Boolean,
    testTagPrefix: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SkySurfaceVariant,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            Text(
                text = formatTimeMmSs(secondsValue),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                ),
                color = SkyPrimaryDark,
                modifier = Modifier.testTag("${testTagPrefix}_value")
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (canDecrement) Color.White else Color.White.copy(alpha = 0.5f),
                    shadowElevation = if (canDecrement) 2.dp else 0.dp,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(enabled = canDecrement, onClick = onDecrement)
                        .testTag("${testTagPrefix}_minus")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Remove,
                            contentDescription = "إنقاص ثانية",
                            tint = if (canDecrement) TextPrimary else TextSecondary.copy(alpha = 0.4f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = if (canIncrement) Color.White else Color.White.copy(alpha = 0.5f),
                    shadowElevation = if (canIncrement) 2.dp else 0.dp,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(enabled = canIncrement, onClick = onIncrement)
                        .testTag("${testTagPrefix}_plus")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "زيادة ثانية",
                            tint = if (canIncrement) TextPrimary else TextSecondary.copy(alpha = 0.4f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
