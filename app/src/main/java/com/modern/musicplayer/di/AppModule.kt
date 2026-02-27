package com.example.musicplayer.di

import android.content.Context
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.room.Room
import com.example.musicplayer.data.local.AppDatabase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    // ─── Firebase ─────────────────────────────────────────────────────────────

    @Provides @Singleton
    fun provideFirebaseAuth(): FirebaseAuth = FirebaseAuth.getInstance()

    @Provides @Singleton
    fun provideFirebaseFirestore(): FirebaseFirestore = FirebaseFirestore.getInstance()

    @Provides @Singleton
    fun provideFirebaseStorage(): FirebaseStorage = FirebaseStorage.getInstance()

    // ─── Room DB ──────────────────────────────────────────────────────────────

    @Provides @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, AppDatabase.DATABASE_NAME)
            .fallbackToDestructiveMigration()
            .build()

    // ─── Cache: 500 MB LRU on disk ────────────────────────────────────────────

    @Provides @Singleton
    fun provideSimpleCache(@ApplicationContext context: Context): SimpleCache {
        val cacheDir = File(context.cacheDir, "audio_cache")
        val evictor  = LeastRecentlyUsedCacheEvictor(500L * 1024 * 1024)
        val dbProvider = StandaloneDatabaseProvider(context)
        return SimpleCache(cacheDir, evictor, dbProvider)
    }

    /**
     * HTTP data source with tuned timeouts for mobile reliability.
     * - connectTimeoutMs  : 15s (avoids hanging on slow first request)
     * - readTimeoutMs     : 20s (handles slow CDNs)
     * - allowCrossProtocolRedirects ensures Firebase Storage signed URLs work.
     */
    @Provides @Singleton
    fun provideHttpDataSourceFactory(): DefaultHttpDataSource.Factory =
        DefaultHttpDataSource.Factory()
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(20_000)
            .setAllowCrossProtocolRedirects(true)
            .setUserAgent("SoundWave/1.0 (Android)")

    @Provides @Singleton
    fun provideCacheDataSourceFactory(
        simpleCache: SimpleCache,
        httpFactory: DefaultHttpDataSource.Factory
    ): CacheDataSource.Factory =
        CacheDataSource.Factory()
            .setCache(simpleCache)
            .setUpstreamDataSourceFactory(httpFactory)
            // If cache read fails, fall back to network silently
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)

    /**
     * Tuned [DefaultLoadControl] for music streaming:
     *
     * | Parameter               | Value   | Rationale                                    |
     * |-------------------------|---------|----------------------------------------------|
     * | minBufferMs             | 15 s    | Keeps playing through short network dips      |
     * | maxBufferMs             | 50 s    | Limits RAM usage; enough headroom to skip     |
     * | bufferForPlaybackMs     | 2.5 s   | Starts playing quickly without full buffer    |
     * | bufferForPlaybackAfterRebuffer | 5 s | Re-buffers faster after a stall        |
     * | targetBufferBytes       | 5 MB    | Caps in-memory buffer before handing off to  |
     *                                        the disk cache                                |
     * | prioritizeTimeOverSizeThresholds | true | Prefer keeping time-span over byte-size |
     */
    @Provides @Singleton
    fun provideLoadControl(): DefaultLoadControl =
        DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs              */ 15_000,
                /* maxBufferMs              */ 50_000,
                /* bufferForPlaybackMs      */ 2_500,
                /* bufferForPlaybackAfterRebufferMs */ 5_000
            )
            .setTargetBufferBytes(5 * 1024 * 1024)
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

    /**
     * ExoPlayer configured for music:
     * - CONTENT_TYPE_MUSIC → correct audio ducking for calls & media playback
     * - handleAudioFocus = true → automatically pauses when audio focus is lost
     * - handleAudioBecomingNoisy = true → pauses when headphones are unplugged
     * - TrackSelector with audio-renderer preference for low memory
     */
    @Provides @Singleton
    fun provideExoPlayer(
        @ApplicationContext context: Context,
        cacheDataSourceFactory: CacheDataSource.Factory,
        loadControl: DefaultLoadControl
    ): ExoPlayer {
        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build()

        val trackSelector = DefaultTrackSelector(context).apply {
            setParameters(
                buildUponParameters()
                    .setMaxVideoSizeSd()          // ignore video tracks in audio files
                    .setPreferredAudioLanguage("en")
            )
        }

        return ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(cacheDataSourceFactory))
            .setLoadControl(loadControl)
            .setTrackSelector(trackSelector)
            .setAudioAttributes(audioAttributes, /* handleAudioFocus= */ true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)    // keeps CPU awake during buffering
            .build()
    }
}
