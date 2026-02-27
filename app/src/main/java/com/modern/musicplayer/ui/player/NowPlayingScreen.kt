package com.example.musicplayer.ui.player

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.core.graphics.drawable.toBitmap
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import androidx.palette.graphics.Palette
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.example.musicplayer.ui.components.WaveformVisualizer
import com.example.musicplayer.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

// ─── Entry Point ──────────────────────────────────────────────────────────────

@Composable
fun NowPlayingScreen(
    onDismiss: () -> Unit,
    onSkipNext: (() -> Unit)? = null,
    onSkipPrevious: (() -> Unit)? = null,
    playerViewModel: PlayerViewModel = hiltViewModel()
) {
    val state by playerViewModel.playerState.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // ── Dynamic background color from album art ───────────────────────────────
    var dominantColor by remember { mutableStateOf(Background) }
    var vibrantColor by remember { mutableStateOf(Accent) }

    val albumArtUrl = state.currentSong?.albumArtUrl
    LaunchedEffect(albumArtUrl) {
        if (albumArtUrl.isNullOrEmpty()) return@LaunchedEffect
        withContext(Dispatchers.IO) {
            try {
                val req = ImageRequest.Builder(context)
                    .data(albumArtUrl)
                    .allowHardware(false)
                    .build()
                val result = context.imageLoader.execute(req)
                if (result is SuccessResult) {
                    val bitmap = result.drawable.toBitmap()
                    val palette = Palette.from(bitmap).generate()
                    dominantColor = Color(
                        palette.getDarkMutedColor(
                            palette.getDarkVibrantColor(0xFF0A0A0F.toInt())
                        )
                    )
                    vibrantColor = Color(
                        palette.getVibrantColor(
                            palette.getDominantColor(0xFF1DB954.toInt())
                        )
                    )
                }
            } catch (_: Exception) {}
        }
    }

    // Animate background color transitions smoothly
    val animatedDominant by animateColorAsState(
        targetValue = dominantColor,
        animationSpec = tween(800, easing = FastOutSlowInEasing),
        label = "dominant_color"
    )
    val animatedVibrant by animateColorAsState(
        targetValue = vibrantColor,
        animationSpec = tween(800, easing = FastOutSlowInEasing),
        label = "vibrant_color"
    )

    // ── Swipe gestures ────────────────────────────────────────────────────────
    // Vertical drag offset for swipe-down-to-dismiss
    val dragOffsetY = remember { Animatable(0f) }
    // Horizontal drag offset for swipe left/right to change track
    val dragOffsetX = remember { Animatable(0f) }
    val density = LocalDensity.current

    NowPlayingContent(
        state = state,
        dominantColor = animatedDominant,
        vibrantColor = animatedVibrant,
        dragOffsetY = dragOffsetY.value,
        dragOffsetX = dragOffsetX.value,
        onDismissGesture = { dy ->
            scope.launch {
                dragOffsetY.snapTo(dy)
                if (dy > with(density) { 120.dp.toPx() }) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    dragOffsetY.animateTo(
                        with(density) { 1200.dp.toPx() },
                        spring(stiffness = Spring.StiffnessMedium)
                    )
                    onDismiss()
                } else {
                    dragOffsetY.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                }
            }
        },
        onHorizontalSwipe = { dx ->
            scope.launch {
                dragOffsetX.snapTo(dx)
                val threshold = with(density) { 80.dp.toPx() }
                when {
                    dx < -threshold -> {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        playerViewModel.skipNext()
                        onSkipNext?.invoke()
                        dragOffsetX.animateTo(0f, spring(stiffness = Spring.StiffnessMedium))
                    }
                    dx > threshold -> {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        playerViewModel.skipPrevious()
                        onSkipPrevious?.invoke()
                        dragOffsetX.animateTo(0f, spring(stiffness = Spring.StiffnessMedium))
                    }
                    else -> dragOffsetX.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                }
            }
        },
        onPlayPause = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            playerViewModel.togglePlayPause()
        },
        onNext = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            playerViewModel.skipNext()
        },
        onPrevious = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            playerViewModel.skipPrevious()
        },
        onShuffle = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            playerViewModel.toggleShuffle()
        },
        onRepeat = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            playerViewModel.toggleRepeat()
        },
        onSeek = playerViewModel::seekTo,
        onDismiss = onDismiss
    )
}

// ─── Main Content Composable ───────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NowPlayingContent(
    state: PlayerState,
    dominantColor: Color,
    vibrantColor: Color,
    dragOffsetY: Float,
    dragOffsetX: Float,
    onDismissGesture: (Float) -> Unit,
    onHorizontalSwipe: (Float) -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onShuffle: () -> Unit,
    onRepeat: () -> Unit,
    onSeek: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    var showLyricsSheet by remember { mutableStateOf(false) }
    var isLiked by remember { mutableStateOf(false) }
    val song = state.currentSong

    // Compute alpha for dismiss drag feedback
    val dragAlpha = (1f - (dragOffsetY / 800f)).coerceIn(0.4f, 1f)
    val dragScale = (1f - (dragOffsetY / 3000f)).coerceIn(0.9f, 1f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                translationY = dragOffsetY.coerceAtLeast(0f)
                alpha = dragAlpha
                scaleX = dragScale
                scaleY = dragScale
            }
            // Swipe-down to dismiss + swipe left/right for tracks
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {},
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val (dx, dy) = dragAmount
                        if (abs(dy) > abs(dx)) {
                            // Predominantly vertical → dismiss
                            onDismissGesture(dragOffsetY + dy)
                        } else {
                            // Predominantly horizontal → skip track
                            onHorizontalSwipe(dragOffsetX + dx)
                        }
                    }
                )
            }
    ) {
        // ── Dynamic gradient background ─────────────────────────────────────
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Radial glow from top-center (album art region)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(dominantColor.copy(alpha = 0.9f), Color.Transparent),
                    center = Offset(size.width / 2f, size.height * 0.2f),
                    radius = size.width * 0.85f
                )
            )
            // Secondary accent orb bottom-right
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(vibrantColor.copy(alpha = 0.25f), Color.Transparent),
                    center = Offset(size.width * 0.8f, size.height * 0.75f),
                    radius = size.width * 0.5f
                )
            )
        }
        // Dark base + vignette
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Background.copy(alpha = 0.55f))
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            Background.copy(alpha = 0.7f)
                        ),
                        radius = 1200f
                    )
                )
        )

        // ── Screen content ──────────────────────────────────────────────────
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Swipe handle pill
            Box(
                modifier = Modifier
                    .padding(top = 8.dp, bottom = 12.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(OnBackgroundTertiary.copy(alpha = 0.5f))
            )

            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        Icons.Rounded.KeyboardArrowDown,
                        "Minimize",
                        tint = OnBackground,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "NOW PLAYING",
                        style = MaterialTheme.typography.labelSmall,
                        color = OnBackgroundTertiary,
                        letterSpacing = 2.sp
                    )
                    Text(
                        song?.album ?: "",
                        style = MaterialTheme.typography.labelMedium,
                        color = OnBackgroundSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = {}) {
                    Icon(Icons.Rounded.MoreVert, "More", tint = OnBackground)
                }
            }

            Spacer(Modifier.height(20.dp))

            // ── Album Art ────────────────────────────────────────────────────
            AlbumArtCard(
                albumArtUrl = song?.albumArtUrl,
                isPlaying = state.isPlaying,
                vibrantColor = vibrantColor,
                dragOffsetX = dragOffsetX,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 8.dp)
            )

            Spacer(Modifier.height(20.dp))

            // ── Song Info + Like ─────────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song?.title ?: "No song playing",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = OnBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = song?.artist ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = OnBackgroundSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                LikeButton(isLiked = isLiked, vibrantColor = vibrantColor) {
                    isLiked = !isLiked
                }
            }

            Spacer(Modifier.height(16.dp))

            // ── Waveform Visualizer ──────────────────────────────────────────
            WaveformVisualizer(
                isPlaying = state.isPlaying,
                barColor = vibrantColor,
                barCount = 36,
                barWidth = 2.5.dp,
                barSpacing = 2.dp,
                maxHeight = 36.dp,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(12.dp))

            // ── Progress Bar ─────────────────────────────────────────────────
            EnhancedSeekBar(
                progress = state.progress,
                currentPositionMs = state.currentPositionMs,
                durationMs = state.durationMs,
                accentColor = vibrantColor,
                onSeek = onSeek
            )

            Spacer(Modifier.height(24.dp))

            // ── Playback Controls ────────────────────────────────────────────
            PlaybackControlRow(
                isPlaying = state.isPlaying,
                isShuffled = state.isShuffled,
                repeatMode = state.repeatMode,
                vibrantColor = vibrantColor,
                onPlayPause = onPlayPause,
                onNext = onNext,
                onPrevious = onPrevious,
                onShuffle = onShuffle,
                onRepeat = onRepeat
            )

            Spacer(Modifier.height(20.dp))

            // ── Bottom row: Queue + Lyrics + Airplay ─────────────────────────
            BottomActionsRow(
                onLyricsClick = { showLyricsSheet = true }
            )

            Spacer(Modifier.height(12.dp))
        }
    }

    // ── Lyrics Bottom Sheet ───────────────────────────────────────────────────
    if (showLyricsSheet) {
        LyricsBottomSheet(
            songTitle = song?.title,
            onDismiss = { showLyricsSheet = false }
        )
    }
}

// ─── Album Art Card with swipe offset ─────────────────────────────────────────

@Composable
private fun AlbumArtCard(
    albumArtUrl: String?,
    isPlaying: Boolean,
    vibrantColor: Color,
    dragOffsetX: Float,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0.88f,
        animationSpec = spring(stiffness = Spring.StiffnessLow, dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "art_scale"
    )

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .aspectRatio(1f)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = dragOffsetX * 0.4f // parallax lag
                    shadowElevation = if (isPlaying) 32.dp.toPx() else 16.dp.toPx()
                }
        ) {
            // Glow shadow layer
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .offset(y = 8.dp)
                    .blur(24.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(vibrantColor.copy(alpha = 0.4f))
            )

            // Actual album art
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(24.dp))
                    .background(SurfaceVariant)
            ) {
                if (!albumArtUrl.isNullOrEmpty()) {
                    AsyncImage(
                        model = albumArtUrl,
                        contentDescription = "Album Art",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(SurfaceVariant, SurfaceElevated)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("♫", fontSize = 80.sp, color = OnBackgroundTertiary)
                    }
                }
            }
        }
    }
}

// ─── Like Button with scale animation ─────────────────────────────────────────

@Composable
private fun LikeButton(
    isLiked: Boolean,
    vibrantColor: Color,
    onClick: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (isLiked) 1.2f else 1f,
        animationSpec = spring(
            stiffness = Spring.StiffnessMedium,
            dampingRatio = Spring.DampingRatioMediumBouncy
        ),
        label = "like_scale"
    )
    val tintColor by animateColorAsState(
        targetValue = if (isLiked) vibrantColor else OnBackgroundSecondary,
        animationSpec = tween(200),
        label = "like_color"
    )

    IconButton(
        onClick = onClick,
        modifier = Modifier.scale(scale)
    ) {
        Icon(
            if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            "Like",
            tint = tintColor,
            modifier = Modifier.size(28.dp)
        )
    }
}

// ─── Enhanced Seek Bar ────────────────────────────────────────────────────────

@Composable
private fun EnhancedSeekBar(
    progress: Float,
    currentPositionMs: Long,
    durationMs: Long,
    accentColor: Color,
    onSeek: (Float) -> Unit
) {
    Column {
        Slider(
            value = progress.coerceIn(0f, 1f),
            onValueChange = onSeek,
            modifier = Modifier.fillMaxWidth(),
            colors = SliderDefaults.colors(
                thumbColor = accentColor,
                activeTrackColor = accentColor,
                inactiveTrackColor = SurfaceElevated
            )
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                formatMs(currentPositionMs),
                style = MaterialTheme.typography.labelSmall,
                color = OnBackgroundTertiary
            )
            Text(
                formatMs(durationMs),
                style = MaterialTheme.typography.labelSmall,
                color = OnBackgroundTertiary
            )
        }
    }
}

// ─── Playback Controls ────────────────────────────────────────────────────────

@Composable
private fun PlaybackControlRow(
    isPlaying: Boolean,
    isShuffled: Boolean,
    repeatMode: Int,
    vibrantColor: Color,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onShuffle: () -> Unit,
    onRepeat: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Shuffle
        IconButton(onClick = onShuffle) {
            Icon(
                Icons.Rounded.Shuffle,
                "Shuffle",
                tint = if (isShuffled) vibrantColor else OnBackgroundTertiary,
                modifier = Modifier.size(24.dp)
            )
        }

        // Previous
        IconButton(onClick = onPrevious, modifier = Modifier.size(52.dp)) {
            Icon(
                Icons.Rounded.SkipPrevious,
                "Previous",
                tint = OnBackground,
                modifier = Modifier.size(40.dp)
            )
        }

        // Floating Play/Pause (main action)
        FloatingPlayPauseButton(
            isPlaying = isPlaying,
            accentColor = vibrantColor,
            onClick = onPlayPause
        )

        // Next
        IconButton(onClick = onNext, modifier = Modifier.size(52.dp)) {
            Icon(
                Icons.Rounded.SkipNext,
                "Next",
                tint = OnBackground,
                modifier = Modifier.size(40.dp)
            )
        }

        // Repeat
        IconButton(onClick = onRepeat) {
            Icon(
                when (repeatMode) {
                    Player.REPEAT_MODE_ONE -> Icons.Rounded.RepeatOne
                    else -> Icons.Rounded.Repeat
                },
                "Repeat",
                tint = if (repeatMode != Player.REPEAT_MODE_OFF) vibrantColor else OnBackgroundTertiary,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

// ─── Floating Play/Pause with glow + press animation ─────────────────────────

@Composable
private fun FloatingPlayPauseButton(
    isPlaying: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "fab_scale"
    )

    // Pulsing ring when playing
    val ringAlpha by rememberInfiniteTransition(label = "ring").animateFloat(
        initialValue = 0.3f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_alpha"
    )
    val ringScale by rememberInfiniteTransition(label = "ring_scale").animateFloat(
        initialValue = 1f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_scale"
    )

    Box(
        modifier = Modifier.size(76.dp),
        contentAlignment = Alignment.Center
    ) {
        // Animated glow ring (only when playing)
        if (isPlaying) {
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .scale(ringScale)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = ringAlpha))
            )
        }

        // Glow blur layer
        Box(
            modifier = Modifier
                .size(68.dp)
                .blur(12.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.5f))
        )

        // Button face
        Box(
            modifier = Modifier
                .size(68.dp)
                .scale(scale)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(accentColor, accentColor.copy(alpha = 0.7f))
                    )
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    pressed = true
                    onClick()
                },
            contentAlignment = Alignment.Center
        ) {
            LaunchedEffect(pressed) {
                if (pressed) {
                    kotlinx.coroutines.delay(100)
                    pressed = false
                }
            }
            AnimatedContent(
                targetState = isPlaying,
                transitionSpec = {
                    (scaleIn(
                        initialScale = 0.6f,
                        animationSpec = spring(stiffness = Spring.StiffnessMedium)
                    ) + fadeIn()) togetherWith
                            (scaleOut(targetScale = 0.6f) + fadeOut())
                },
                label = "play_icon_switch"
            ) { playing ->
                Icon(
                    if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    if (playing) "Pause" else "Play",
                    tint = Color.Black,
                    modifier = Modifier.size(36.dp)
                )
            }
        }
    }
}

// ─── Bottom Actions Row ────────────────────────────────────────────────────────

@Composable
private fun BottomActionsRow(onLyricsClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = {}) {
            Icon(Icons.Rounded.QueueMusic, "Queue", tint = OnBackgroundSecondary)
        }

        // Lyrics pill button
        Surface(
            onClick = onLyricsClick,
            shape = RoundedCornerShape(20.dp),
            color = SurfaceElevated.copy(alpha = 0.7f),
            border = BorderStroke(1.dp, OnBackgroundTertiary.copy(alpha = 0.3f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    Icons.Rounded.TextFields,
                    "Lyrics",
                    tint = OnBackgroundSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    "Lyrics",
                    style = MaterialTheme.typography.labelLarge,
                    color = OnBackgroundSecondary
                )
            }
        }

        IconButton(onClick = {}) {
            Icon(Icons.Rounded.DeviceHub, "Devices", tint = OnBackgroundSecondary)
        }
    }
}

// ─── Lyrics Bottom Sheet ──────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LyricsBottomSheet(
    songTitle: String?,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceVariant,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(OnBackgroundTertiary.copy(alpha = 0.5f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Lyrics",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = OnBackground
            )
            Text(
                text = songTitle ?: "",
                style = MaterialTheme.typography.bodySmall,
                color = OnBackgroundSecondary
            )

            Spacer(Modifier.height(32.dp))

            Icon(
                Icons.Rounded.TextFields,
                null,
                tint = OnBackgroundTertiary,
                modifier = Modifier.size(48.dp)
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = "Lyrics not available",
                style = MaterialTheme.typography.bodyLarge,
                color = OnBackgroundTertiary
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Connect a lyrics provider in Settings\nto see synchronized lyrics here.",
                style = MaterialTheme.typography.bodySmall,
                color = OnBackgroundTertiary,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

// ─── Helpers ──────────────────────────────────────────────────────────────────

private fun formatMs(ms: Long): String {
    if (ms <= 0) return "0:00"
    val totalSeconds = ms / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%d:%02d".format(minutes, seconds)
}
