package com.example.musicplayer.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.musicplayer.ui.theme.Accent
import kotlin.math.sin

/**
 * An animated waveform equalizer visualizer.
 * Renders [barCount] vertical bars that animate with sine-wave offsets
 * to simulate a live audio waveform. Runs at 60fps via InfiniteTransition.
 *
 * @param isPlaying  When false, bars slowly settle to a resting height.
 * @param barColor   Color of the waveform bars (defaults to theme Accent).
 * @param barCount   Number of vertical bars to render.
 * @param barWidth   Width of each bar in dp.
 * @param barSpacing Gap between bars in dp.
 * @param maxHeight  Composable height (bars scale within this).
 */
@Composable
fun WaveformVisualizer(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    barColor: Color = Accent,
    barCount: Int = 28,
    barWidth: Dp = 3.dp,
    barSpacing: Dp = 2.dp,
    maxHeight: Dp = 40.dp
) {
    val infiniteTransition = rememberInfiniteTransition(label = "waveform")

    // Master phase drives the animated sine offsets
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "waveform_phase"
    )

    // A secondary slow modulator for natural-feeling amplitude variation
    val ampMod by infiniteTransition.animateFloat(
        initialValue = 0.7f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "waveform_amp"
    )

    // Animate bar amplitudes down to resting state when paused
    val playingFraction by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0.15f,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "playing_fraction"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(maxHeight)
    ) {
        val barWidthPx = barWidth.toPx()
        val barSpacingPx = barSpacing.toPx()
        val totalBarWidth = barWidthPx + barSpacingPx
        val totalBarsWidth = totalBarWidth * barCount
        val startX = (size.width - totalBarsWidth) / 2f

        for (i in 0 until barCount) {
            // Each bar has a unique phase offset proportional to its position
            val barPhase = phase + (i.toFloat() / barCount) * 2f * Math.PI.toFloat()

            // Combine two sine waves for organic feel
            val rawAmplitude = (sin(barPhase.toDouble()) * 0.6 +
                    sin((barPhase * 2.3).toDouble()) * 0.4).toFloat()

            // Map -1..1 to 0.1..1.0, then scale by playing state
            val normalizedHeight =
                ((rawAmplitude + 1f) / 2f * 0.85f + 0.15f) * ampMod * playingFraction

            val barHeight = size.height * normalizedHeight
            val left = startX + i * totalBarWidth
            val top = (size.height - barHeight) / 2f

            drawRoundRect(
                color = barColor.copy(alpha = 0.6f + normalizedHeight * 0.4f),
                topLeft = Offset(left, top),
                size = Size(barWidthPx, barHeight),
                cornerRadius = CornerRadius(barWidthPx / 2f)
            )
        }
    }
}
