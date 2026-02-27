package com.example.musicplayer.data.remote

import com.example.musicplayer.data.model.Playlist
import com.example.musicplayer.data.model.RecentlyPlayed
import com.example.musicplayer.data.model.Song
import com.example.musicplayer.data.model.User
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirestoreRepository @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    // ── Collection references ────────────────────────────────────────────────
    private val songsCol     = firestore.collection("songs")
    private val playlistsCol = firestore.collection("playlists")
    private val usersCol     = firestore.collection("users")

    /** Sub-collection path: users/{uid}/recentlyPlayed */
    private fun recentlyPlayedCol(userId: String) =
        usersCol.document(userId).collection("recentlyPlayed")

    // ═══════════════════════════════════════════════════════════════════════
    // SONGS
    // ═══════════════════════════════════════════════════════════════════════

    /** Real-time stream of all songs, newest first. */
    fun getSongs(): Flow<List<Song>> = callbackFlow {
        val listener = songsCol
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) { close(error); return@addSnapshotListener }
                val songs = snapshot?.documents
                    ?.mapNotNull { it.toObject(Song::class.java) }
                    ?: emptyList()
                trySend(songs)
            }
        awaitClose { listener.remove() }
    }

    /** Firestore prefix search on `title` field. */
    suspend fun searchSongs(query: String): List<Song> = try {
        songsCol
            .orderBy("title")
            .startAt(query)
            .endAt(query + "\uf8ff")
            .limit(30)
            .get()
            .await()
            .documents
            .mapNotNull { it.toObject(Song::class.java) }
    } catch (e: Exception) { emptyList() }

    suspend fun getSongById(songId: String): Song? = try {
        songsCol.document(songId).get().await().toObject(Song::class.java)
    } catch (e: Exception) { null }

    /** Atomically increment playCount (fire-and-forget). */
    suspend fun incrementPlayCount(songId: String) {
        try {
            songsCol.document(songId)
                .update("playCount", FieldValue.increment(1))
                .await()
        } catch (_: Exception) {}
    }

    // ═══════════════════════════════════════════════════════════════════════
    // PLAYLISTS
    // ═══════════════════════════════════════════════════════════════════════

    /** Real-time stream of playlists owned by [userId]. */
    fun getPlaylists(userId: String): Flow<List<Playlist>> = callbackFlow {
        val listener = playlistsCol
            .whereEqualTo("createdBy", userId)      // ← was "ownerId"
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) { close(error); return@addSnapshotListener }
                val playlists = snapshot?.documents
                    ?.mapNotNull { it.toObject(Playlist::class.java) }
                    ?: emptyList()
                trySend(playlists)
            }
        awaitClose { listener.remove() }
    }

    suspend fun createPlaylist(playlist: Playlist): String {
        val ref = playlistsCol.add(playlist).await()
        return ref.id
    }

    suspend fun addSongToPlaylist(playlistId: String, songId: String) {
        playlistsCol.document(playlistId)
            .update("songIds", FieldValue.arrayUnion(songId))
            .await()
    }

    suspend fun removeSongFromPlaylist(playlistId: String, songId: String) {
        playlistsCol.document(playlistId)
            .update("songIds", FieldValue.arrayRemove(songId))
            .await()
    }

    suspend fun deletePlaylist(playlistId: String) {
        playlistsCol.document(playlistId).delete().await()
    }

    // ═══════════════════════════════════════════════════════════════════════
    // RECENTLY PLAYED  (sub-collection: users/{uid}/recentlyPlayed)
    // ═══════════════════════════════════════════════════════════════════════

    /**
     * Real-time stream of the last 20 recently played tracks for [userId].
     * Ordered by `playedAt` descending.
     */
    fun getRecentlyPlayed(userId: String): Flow<List<RecentlyPlayed>> = callbackFlow {
        val listener = recentlyPlayedCol(userId)
            .orderBy("playedAt", Query.Direction.DESCENDING)
            .limit(20)
            .addSnapshotListener { snapshot, error ->
                if (error != null) { close(error); return@addSnapshotListener }
                val items = snapshot?.documents
                    ?.mapNotNull { it.toObject(RecentlyPlayed::class.java) }
                    ?: emptyList()
                trySend(items)
            }
        awaitClose { listener.remove() }
    }

    /**
     * Record a song play event.
     * Uses `set` with merge so that subsequent plays increment playCount
     * and update playedAt without duplicating the document.
     */
    suspend fun recordPlay(userId: String, song: Song) {
        val doc = recentlyPlayedCol(userId).document(song.songId)
        val existing = doc.get().await()
        if (existing.exists()) {
            doc.update(
                mapOf(
                    "playedAt" to FieldValue.serverTimestamp(),
                    "playCount" to FieldValue.increment(1)
                )
            ).await()
        } else {
            doc.set(
                RecentlyPlayed(
                    songId = song.songId,
                    title = song.title,
                    artist = song.artist,
                    albumArtUrl = song.albumArtUrl,
                    audioUrl = song.audioUrl,
                    duration = song.duration,
                    playCount = 1
                )
            ).await()
        }
        // Also bump global play count
        incrementPlayCount(song.songId)
    }

    // ═══════════════════════════════════════════════════════════════════════
    // USERS
    // ═══════════════════════════════════════════════════════════════════════

    suspend fun createOrUpdateUser(user: User) {
        usersCol.document(user.uid).set(user).await()
    }

    suspend fun getUser(userId: String): User? = try {
        usersCol.document(userId).get().await().toObject(User::class.java)
    } catch (e: Exception) { null }

    suspend fun toggleLikeSong(userId: String, songId: String, liked: Boolean) {
        val op = if (liked) FieldValue.arrayUnion(songId) else FieldValue.arrayRemove(songId)
        usersCol.document(userId).update("likedSongIds", op).await()
    }
}
