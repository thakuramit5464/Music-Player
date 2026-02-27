package com.example.musicplayer.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.musicplayer.data.model.Song
import com.example.musicplayer.ui.theme.*

@Composable
fun SongListItem(
    song: Song,
    onClick: () -> Unit,
    onMoreClick: (() -> Unit)? = null,
    isCurrentlyPlaying: Boolean = false,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .background(
                if (isCurrentlyPlaying) AccentGlow else androidx.compose.ui.graphics.Color.Transparent
            )
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Album Art
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(SurfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            if (song.albumArtUrl.isNotEmpty()) {
                AsyncImage(
                    model = song.albumArtUrl,
                    contentDescription = "Album Art",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Icon(Icons.Rounded.MusicNote, "Music", tint = OnBackgroundTertiary)
            }
        }

        Spacer(Modifier.width(12.dp))

        // Song Info
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (isCurrentlyPlaying) FontWeight.Bold else FontWeight.Medium,
                color = if (isCurrentlyPlaying) Accent else OnBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${song.artist} • ${song.durationFormatted()}",
                style = MaterialTheme.typography.bodySmall,
                color = OnBackgroundSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Downloaded indicator
        if (song.isDownloaded) {
            Icon(
                Icons.Rounded.Download,
                "Downloaded",
                tint = Accent,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(8.dp))
        }

        // More options
        IconButton(onClick = { onMoreClick?.invoke() }, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Rounded.MoreVert, "More", tint = OnBackgroundTertiary, modifier = Modifier.size(20.dp))
        }
    }
}

// ─── Shimmer Effect ────────────────────────────────────────────────────────────

@Composable
fun ShimmerBox(modifier: Modifier = Modifier) {
    val shimmerColors = listOf(
        ShimmerBase,
        ShimmerHighlight,
        ShimmerBase
    )
    val transition = rememberInfiniteTransition(label = "shimmer")
    val translateAnimation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_translate"
    )

    Box(
        modifier = modifier.background(
            Brush.linearGradient(
                colors = shimmerColors,
                start = Offset(translateAnimation - 600f, 0f),
                end = Offset(translateAnimation, 0f)
            )
        )
    )
}

// ─── Mini Player Bar ────────────────────────────────────────────────────────────

@Composable
fun MiniPlayerBar(
    song: Song?,
    isPlaying: Boolean,
    progress: Float = 0f,
    onTogglePlayPause: () -> Unit,
    onSkipNext: (() -> Unit)? = null,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (song == null) return

    // Animate progress color width
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(500),
        label = "mini_progress"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(72.dp)
            .background(SurfaceElevated)
            .clickable(onClick = onExpand)
    ) {
        // Track progress bar at top (replaces static accent line)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(Surface)
                .align(Alignment.TopStart)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(animatedProgress)
                .height(2.dp)
                .background(Brush.horizontalGradient(listOf(Accent, SecondaryAccent)))
                .align(Alignment.TopStart)
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Thumbnail
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(SurfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                if (song.albumArtUrl.isNotEmpty()) {
                    AsyncImage(
                        model = song.albumArtUrl,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(Icons.Rounded.MusicNote, null, tint = OnBackgroundTertiary)
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = OnBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = song.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = OnBackgroundSecondary,
                    maxLines = 1
                )
            }

            // Play/Pause
            IconButton(onClick = onTogglePlayPause) {
                AnimatedContent(
                    targetState = isPlaying,
                    transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(150)) },
                    label = "mini_play_icon"
                ) { playing ->
                    Icon(
                        if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        if (playing) "Pause" else "Play",
                        tint = OnBackground,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            // Skip Next
            IconButton(onClick = { onSkipNext?.invoke() }) {
                Icon(
                    Icons.Rounded.SkipNext,
                    "Next",
                    tint = OnBackgroundSecondary,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}



