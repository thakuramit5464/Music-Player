package com.example.musicplayer.ui.player

import android.content.ComponentName
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.musicplayer.data.model.Song
import com.example.musicplayer.playback.PlaybackStateManager
import com.example.musicplayer.service.MusicPlayerService
import com.google.common.util.concurrent.ListenableFuture
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

// ─── State ────────────────────────────────────────────────────────────────────

enum class BufferingState { IDLE, BUFFERING, READY, ERROR }

data class PlayerState(
    val currentSong: Song? = null,
    val isPlaying: Boolean = false,
    val bufferingState: BufferingState = BufferingState.IDLE,
    val progress: Float = 0f,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val queue: List<Song> = emptyList(),
    val isShuffled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val errorMessage: String? = null
)

// ─── ViewModel ────────────────────────────────────────────────────────────────

@HiltViewModel
class PlayerViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val playbackStateManager: PlaybackStateManager
) : ViewModel() {

    private var controller: MediaController? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null

    private val _playerState = MutableStateFlow(PlayerState())
    val playerState: StateFlow<PlayerState> = _playerState.asStateFlow()

    init {
        connectToService()
        startProgressUpdater()
        startStatePersistence()
    }

    // ── Service Connection ────────────────────────────────────────────────────

    private fun connectToService() {
        val token = SessionToken(context, ComponentName(context, MusicPlayerService::class.java))
        controllerFuture = MediaController.Builder(context, token).buildAsync()
        controllerFuture?.addListener({
            val c = runCatching { controllerFuture?.get() }.getOrNull() ?: return@addListener
            controller = c
            c.addListener(playerListener)
            restorePlaybackState(c)
        }, { it.run() })
    }

    // ── Restore state after app restart ──────────────────────────────────────

    /**
     * On fresh app start (queue is empty) restores shuffle, repeat, and seeks
     * to the last position so the user can resume from exactly where they left.
     * Intentionally does NOT auto-play — the user taps play.
     */
    private fun restorePlaybackState(c: MediaController) {
        if (c.mediaItemCount > 0) return          // service already has items → no restore
        viewModelScope.launch {
            val saved = playbackStateManager.savedState.first()
            if (saved.lastMediaId.isBlank()) return@launch

            c.shuffleModeEnabled = saved.isShuffled
            c.repeatMode = saved.repeatMode
            // Items are loaded lazily via UI — we store position for when playSong is called
            _playerState.value = _playerState.value.copy(
                isShuffled  = saved.isShuffled,
                repeatMode  = saved.repeatMode
            )
        }
    }

    // ── Progress loop (500ms tick) ────────────────────────────────────────────

    private fun startProgressUpdater() {
        viewModelScope.launch {
            while (true) {
                delay(500)
                updateProgress()
            }
        }
    }

    private fun updateProgress() {
        val c = controller ?: return
        val duration = c.duration.takeIf { it > 0 } ?: return
        val position = c.currentPosition
        _playerState.value = _playerState.value.copy(
            currentPositionMs = position,
            durationMs        = duration,
            progress          = (position.toFloat() / duration.toFloat()).coerceIn(0f, 1f),
            isPlaying         = c.isPlaying
        )
    }

    // ── Persist state every 5 seconds while playing ───────────────────────────

    private fun startStatePersistence() {
        viewModelScope.launch {
            while (true) {
                delay(5_000)
                val c = controller ?: continue
                val song = _playerState.value.currentSong ?: continue
                if (!c.isPlaying) continue             // only save during active playback
                playbackStateManager.saveState(
                    mediaId    = song.songId,
                    positionMs = c.currentPosition,
                    isShuffled = c.shuffleModeEnabled,
                    repeatMode = c.repeatMode
                )
            }
        }
    }

    // ── Player listener ───────────────────────────────────────────────────────

    private val playerListener = object : Player.Listener {

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _playerState.value = _playerState.value.copy(isPlaying = isPlaying)
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val buffering = when (playbackState) {
                Player.STATE_BUFFERING -> BufferingState.BUFFERING
                Player.STATE_READY     -> BufferingState.READY
                Player.STATE_ENDED     -> BufferingState.IDLE
                else                   -> BufferingState.IDLE
            }
            _playerState.value = _playerState.value.copy(bufferingState = buffering)
            updateProgress()
        }

        override fun onPlayerError(error: PlaybackException) {
            val msg = when (error.errorCode) {
                PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ->
                    "No network connection"
                PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ->
                    "Connection timed out"
                PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS ->
                    "Track unavailable (server error)"
                PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW ->
                    "Stream expired, reloading…"
                else ->
                    "Playback error: ${error.message}"
            }
            _playerState.value = _playerState.value.copy(
                errorMessage  = msg,
                bufferingState = BufferingState.ERROR
            )
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            _playerState.value = _playerState.value.copy(repeatMode = repeatMode)
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            _playerState.value = _playerState.value.copy(isShuffled = shuffleModeEnabled)
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            updateCurrentSongFromController()
            _playerState.value = _playerState.value.copy(errorMessage = null)
        }
    }

    // ── Public playback commands ──────────────────────────────────────────────

    /**
     * Sets the full queue and starts playing [song].
     * Also restores last saved position if [song.songId] matches the persisted ID
     * (allows resume from exact position after app restart).
     */
    fun playSong(song: Song, queue: List<Song> = listOf(song)) {
        val c = controller ?: return
        val mediaItems = queue.map { s ->
            MediaItem.Builder()
                .setMediaId(s.songId)
                .setUri(s.localPath ?: s.audioUrl)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(s.title)
                        .setArtist(s.artist)
                        .setAlbumTitle(s.album)
                        .setArtworkUri(
                            s.albumArtUrl.takeIf { it.isNotEmpty() }
                                ?.let { android.net.Uri.parse(it) }
                        )
                        .build()
                )
                .build()
        }
        val startIndex = queue.indexOfFirst { it.songId == song.songId }.coerceAtLeast(0)

        viewModelScope.launch {
            val saved = playbackStateManager.savedState.first()
            val startPosition = if (saved.lastMediaId == song.songId) saved.lastPositionMs else 0L

            c.setMediaItems(mediaItems, startIndex, startPosition)
            c.prepare()
            c.play()
        }

        _playerState.value = _playerState.value.copy(
            currentSong  = song,
            queue        = queue,
            errorMessage = null
        )
    }

    fun togglePlayPause() {
        val c = controller ?: return
        if (c.isPlaying) c.pause() else c.play()
    }

    fun skipNext() {
        controller?.seekToNextMediaItem()
        updateCurrentSongFromController()
    }

    fun skipPrevious() {
        val c = controller ?: return
        // Within first 3s → go to previous; after → restart current track
        if (c.currentPosition > 3_000) c.seekTo(0) else c.seekToPreviousMediaItem()
        updateCurrentSongFromController()
    }

    /**
     * Seek to an absolute fraction [0..1] of the current track duration.
     * Media3 performs seek immediately without re-buffering from start,
     * using the cached segments whenever possible (smooth seek).
     */
    fun seekTo(fraction: Float) {
        val c = controller ?: return
        val duration = c.duration.takeIf { it > 0 } ?: return
        c.seekTo((fraction * duration).toLong())
    }

    fun toggleShuffle() {
        val c = controller ?: return
        c.shuffleModeEnabled = !c.shuffleModeEnabled
    }

    fun toggleRepeat() {
        val c = controller ?: return
        c.repeatMode = when (c.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else                   -> Player.REPEAT_MODE_OFF
        }
    }

    fun dismissError() {
        _playerState.value = _playerState.value.copy(errorMessage = null)
    }

    // ── Internals ─────────────────────────────────────────────────────────────

    private fun updateCurrentSongFromController() {
        val c = controller ?: return
        val idx = c.currentMediaItemIndex
        val queue = _playerState.value.queue
        if (idx in queue.indices) {
            _playerState.value = _playerState.value.copy(currentSong = queue[idx])
        }
    }

    override fun onCleared() {
        controller?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        super.onCleared()
    }
}
