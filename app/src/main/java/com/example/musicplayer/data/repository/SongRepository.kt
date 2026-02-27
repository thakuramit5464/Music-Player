package com.example.musicplayer.data.repository

import android.content.Context
import com.example.musicplayer.data.local.AppDatabase
import com.example.musicplayer.data.local.SongEntity
import com.example.musicplayer.data.model.Song
import com.example.musicplayer.data.remote.FirestoreRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SongRepository @Inject constructor(
    private val firestoreRepository: FirestoreRepository,
    private val db: AppDatabase,
    @ApplicationContext private val context: Context
) {
    private val songDao = db.songDao()

    /** Real-time Firestore stream of all songs. */
    val songs: Flow<List<Song>> = firestoreRepository.getSongs()

    /** Locally cached downloaded songs from Room. */
    val downloadedSongs: Flow<List<Song>> = songDao.getDownloadedSongs().map { entities ->
        entities.map { it.toSong() }
    }

    suspend fun getSongById(id: String): Song? = firestoreRepository.getSongById(id)

    suspend fun searchSongs(query: String): List<Song> = firestoreRepository.searchSongs(query)

    suspend fun markSongAsDownloaded(song: Song, localPath: String) {
        songDao.upsertSong(song.toEntity().copy(isDownloaded = true, localPath = localPath))
        songDao.markAsDownloaded(song.songId, localPath)
    }

    suspend fun cacheSongs(songs: List<Song>) {
        songDao.upsertSongs(songs.map { it.toEntity() })
    }
}

// ── Entity ↔ Model mappers ────────────────────────────────────────────────────

fun Song.toEntity() = SongEntity(
    id = songId,
    title = title,
    artist = artist,
    album = album,
    duration = duration,
    audioUrl = audioUrl,
    albumArtUrl = albumArtUrl,
    genre = genre,
    uploadedBy = uploadedBy,
    isDownloaded = isDownloaded,
    localPath = localPath
)

fun SongEntity.toSong() = Song(
    songId = id,
    title = title,
    artist = artist,
    album = album,
    duration = duration,
    audioUrl = audioUrl,
    albumArtUrl = albumArtUrl,
    genre = genre,
    uploadedBy = uploadedBy,
    isDownloaded = isDownloaded,
    localPath = localPath
)
