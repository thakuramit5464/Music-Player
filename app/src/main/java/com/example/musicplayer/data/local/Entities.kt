package com.example.musicplayer.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "songs")
data class SongEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val duration: Long,             // was: durationMs
    val audioUrl: String,           // was: storageUrl
    val albumArtUrl: String,
    val genre: String,
    val uploadedBy: String = "",
    val isDownloaded: Boolean = false,
    val localPath: String? = null,
    val cachedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val createdBy: String,          // was: ownerId
    val songIds: String,            // JSON array serialized
    val coverImage: String,         // was: coverArtUrl
    val createdAt: Long
)
