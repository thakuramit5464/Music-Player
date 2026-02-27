package com.example.musicplayer.data.model

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

/**
 * Firestore collection: "users"
 *
 * Schema:
 * users/{userId}
 *  ├── uid           : String  (Firebase Auth UID = document ID)
 *  ├── displayName   : String
 *  ├── email         : String
 *  ├── photoUrl      : String
 *  ├── createdAt     : Timestamp
 *  ├── likedSongIds  : Array<String>
 *  └── storageUsedBytes : Long
 *
 * Sub-collections:
 *  └── recentlyPlayed/{songId}  → RecentlyPlayed documents
 */
data class User(
    @DocumentId
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String = "",
    @ServerTimestamp
    val createdAt: Date? = null,
    val likedSongIds: List<String> = emptyList(),
    val storageUsedBytes: Long = 0L
)
