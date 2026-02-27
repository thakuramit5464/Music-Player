package com.example.musicplayer.data.model

import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

/**
 * Firestore collection: "recentlyPlayed"
 *
 * Schema:
 * recentlyPlayed/{userId}/tracks/{songId}
 *  ├── songId      : String
 *  ├── playedAt    : Timestamp  (ServerTimestamp)
 *  └── playCount   : Int        (incremented per play)
 *
 * Sub-collection approach keeps each user's history fully isolated.
 */
data class RecentlyPlayed(
    val songId: String = "",
    val title: String = "",          // denormalized for fast display
    val artist: String = "",         // denormalized
    val albumArtUrl: String = "",    // denormalized
    val audioUrl: String = "",       // denormalized
    val duration: Long = 0L,         // denormalized
    @ServerTimestamp
    val playedAt: Date? = null,
    val playCount: Int = 1
)
