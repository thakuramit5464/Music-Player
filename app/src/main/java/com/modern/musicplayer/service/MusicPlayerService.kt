package com.example.musicplayer.service

import android.app.PendingIntent
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.*
import com.example.musicplayer.MainActivity
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

private const val TAG = "MusicPlayerService"

/**
 * Production-grade [MediaSessionService] for background audio playback.
 *
 * Responsibilities
 * ────────────────
 * 1. Manages ExoPlayer lifecycle tied to the Android service.
 * 2. Exposes a [MediaSession] so any controller (notification, lock-screen,
 *    Wear OS, Android Auto) can drive playback.
 * 3. Handles audio focus, BECOMING_NOISY, and phone-call interruptions
 *    automatically via ExoPlayer's built-in `handleAudioFocus` and
 *    `handleAudioBecomingNoisy` flags (set in [AppModule]).
 * 4. Provides a custom [MediaSession.Callback] to support app-specific
 *    commands (e.g., liked-song toggling) sent from the UI.
 * 5. Controls service lifetime: stays alive while playing; stops itself
 *    when the queue is empty or the app is swiped away while paused.
 *
 * Audio-focus events handled by ExoPlayer automatically (no manual code):
 *  • AUDIOFOCUS_LOSS          → pauses + abandons focus
 *  • AUDIOFOCUS_LOSS_TRANSIENT → pauses (phone call, notification)
 *  • AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK → ducks volume (navigation audio)
 *  • AUDIOFOCUS_GAIN           → resumes & restores volume
 *
 * Audio-becoming-noisy handled by ExoPlayer automatically:
 *  • ACTION_AUDIO_BECOMING_NOISY (headphones unplugged) → pauses
 */
@AndroidEntryPoint
class MusicPlayerService : MediaSessionService() {

    @Inject
    lateinit var player: ExoPlayer

    private var mediaSession: MediaSession? = null

    // ── Lifecycle ──────────────────────────────────────────────────────────────

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "Service created")

        // Add a player listener for logging errors and state changes
        player.addListener(playerListener)

        // Pending intent that opens the app when the notification is tapped
        val activityPendingIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(activityPendingIntent)
            .setCallback(MediaSessionCallback())
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        mediaSession

    /**
     * When the user swipes the app away:
     * - If playing → keep service alive (background playback)
     * - If paused/ended/empty → stop gracefully
     */
    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player ?: return
        if (!player.playWhenReady
            || player.mediaItemCount == 0
            || player.playbackState == Player.STATE_ENDED
        ) {
            Log.d(TAG, "onTaskRemoved: stopping service (not playing)")
            stopSelf()
        }
    }

    override fun onDestroy() {
        Log.d(TAG, "Service destroyed")
        mediaSession?.run {
            player.removeListener(playerListener)
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }

    // ── Player event listener ─────────────────────────────────────────────────

    private val playerListener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            val stateName = when (playbackState) {
                Player.STATE_IDLE     -> "IDLE"
                Player.STATE_BUFFERING -> "BUFFERING"
                Player.STATE_READY    -> "READY"
                Player.STATE_ENDED    -> "ENDED"
                else -> "UNKNOWN"
            }
            Log.d(TAG, "Playback state → $stateName")
        }

        override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
            Log.e(TAG, "Player error [${error.errorCode}]: ${error.message}", error)
            // Media3 automatically retries transient errors;
            // for permanent errors (404, 403), UI will observe via MediaController.
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            Log.d(TAG, "Track changed → ${mediaItem?.mediaMetadata?.title} (reason=$reason)")
        }
    }

    // ── Custom MediaSession callbacks ─────────────────────────────────────────

    /**
     * Extend this to handle custom session commands sent by the UI layer.
     * Example: UI sends COMMAND_LIKE to toggle heart icon in notification.
     */
    private inner class MediaSessionCallback : MediaSession.Callback {

        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo
        ): MediaSession.ConnectionResult {
            // Accept all incoming controllers (app, notification, Bluetooth, etc.)
            val sessionCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS
                .buildUpon()
                .add(SessionCommand(COMMAND_TOGGLE_LIKE, Bundle.EMPTY))
                .build()

            return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                .setAvailableSessionCommands(sessionCommands)
                .build()
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle
        ): ListenableFuture<SessionResult> {
            return when (customCommand.customAction) {
                COMMAND_TOGGLE_LIKE -> {
                    // The ViewModel handles the actual Firestore update;
                    // this just acknowledges the command to the controller.
                    Log.d(TAG, "Custom command: TOGGLE_LIKE")
                    Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
                else -> super.onCustomCommand(session, controller, customCommand, args)
            }
        }
    }

    companion object {
        const val COMMAND_TOGGLE_LIKE = "com.example.musicplayer.TOGGLE_LIKE"
    }
}
