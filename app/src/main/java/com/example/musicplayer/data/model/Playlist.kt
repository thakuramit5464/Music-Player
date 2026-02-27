package com.example.musicplayer.data.model

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

/**
 * Firestore collection: "playlists"
 *
 * Schema:
 * playlists/{playlistId}
 *  ├── playlistId    : auto-generated (DocumentId)
 *  ├── name          : String
 *  ├── description   : String
 *  ├── coverImage    : String  (album art URL)
 *  ├── songIds       : Array<String>
 *  ├── createdBy     : String  (Firebase Auth UID)
 *  ├── createdAt     : Timestamp
 *  └── isPublic      : Boolean
 */
data class Playlist(
    @DocumentId
    val playlistId: String = "",
    val name: String = "",
    val description: String = "",
    val coverImage: String = "",         // was: coverArtUrl
    val songIds: List<String> = emptyList(),
    val createdBy: String = "",          // was: ownerId
    @ServerTimestamp
    val createdAt: Date? = null,
    val isPublic: Boolean = false
) {
    /** Convenience getter for backward-compat */
    val id: String get() = playlistId
    val songCount: Int get() = songIds.size
}
