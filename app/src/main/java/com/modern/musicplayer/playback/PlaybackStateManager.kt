package com.example.musicplayer.playback

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private val Context.playbackDataStore: DataStore<Preferences>
    by preferencesDataStore(name = "playback_state")

/**
 * Persists the last known playback position so the app can
 * resume from exactly where the user left off after restart or kill.
 *
 * Stored fields:
 *  - lastMediaId       (song ID)
 *  - lastPositionMs    (milliseconds)
 *  - lastShuffled      (boolean)
 *  - lastRepeatMode    (int 0/1/2)
 *  - lastVolume        (float 0..1)
 */
@Singleton
class PlaybackStateManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val LAST_MEDIA_ID    = stringPreferencesKey("last_media_id")
        val LAST_POSITION_MS = longPreferencesKey("last_position_ms")
        val LAST_SHUFFLED    = booleanPreferencesKey("last_shuffled")
        val LAST_REPEAT_MODE = intPreferencesKey("last_repeat_mode")
        val LAST_VOLUME      = floatPreferencesKey("last_volume")
    }

    data class SavedState(
        val lastMediaId: String = "",
        val lastPositionMs: Long = 0L,
        val isShuffled: Boolean = false,
        val repeatMode: Int = 0,
        val volume: Float = 1f
    )

    val savedState: Flow<SavedState> = context.playbackDataStore.data
        .catch { e ->
            if (e is IOException) emit(emptyPreferences()) else throw e
        }
        .map { prefs ->
            SavedState(
                lastMediaId    = prefs[Keys.LAST_MEDIA_ID]    ?: "",
                lastPositionMs = prefs[Keys.LAST_POSITION_MS] ?: 0L,
                isShuffled     = prefs[Keys.LAST_SHUFFLED]    ?: false,
                repeatMode     = prefs[Keys.LAST_REPEAT_MODE] ?: 0,
                volume         = prefs[Keys.LAST_VOLUME]      ?: 1f
            )
        }

    suspend fun saveState(
        mediaId: String,
        positionMs: Long,
        isShuffled: Boolean,
        repeatMode: Int,
        volume: Float = 1f
    ) {
        context.playbackDataStore.edit { prefs ->
            prefs[Keys.LAST_MEDIA_ID]    = mediaId
            prefs[Keys.LAST_POSITION_MS] = positionMs
            prefs[Keys.LAST_SHUFFLED]    = isShuffled
            prefs[Keys.LAST_REPEAT_MODE] = repeatMode
            prefs[Keys.LAST_VOLUME]      = volume
        }
    }

    suspend fun clearState() {
        context.playbackDataStore.edit { it.clear() }
    }
}
