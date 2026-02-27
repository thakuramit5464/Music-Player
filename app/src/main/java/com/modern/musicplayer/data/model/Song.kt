package com.example.musicplayer.data.model

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

/**
 * Firestore collection: "songs"
 *
 * Schema:
 * songs/{songId}
 *  ├── songId        : auto-generated (DocumentId)
 *  ├── title         : String
 *  ├── artist        : String
 *  ├── album         : String
 *  ├── albumArtUrl   : String  (Firebase Storage URL or CDN)
 *  ├── audioUrl      : String  (Firebase Storage signed URL / gs:// path)
 *  ├── duration      : Long    (milliseconds)
 *  ├── genre         : String
 *  ├── uploadedBy    : String  (Firebase Auth UID)
 *  ├── createdAt     : Timestamp
 *  └── playCount     : Long
 */
data class Song(
    @DocumentId
    val songId: String = "",
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val albumArtUrl: String = "",
    val audioUrl: String = "",           // was: storageUrl
    val duration: Long = 0L,             // was: durationMs
    val genre: String = "",
    val uploadedBy: String = "",         // Firebase Auth UID of uploader
    @ServerTimestamp
    val createdAt: Date? = null,
    val playCount: Long = 0L,
    // ── Local-only (not stored in Firestore) ──────────────────────────
    val isDownloaded: Boolean = false,
    val localPath: String? = null
) {
    /** Convenience getter for backward-compat with PlayerViewModel */
    val id: String get() = songId

    fun durationFormatted(): String {
        val totalSeconds = duration / 1000
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return "%d:%02d".format(minutes, seconds)
    }
}
