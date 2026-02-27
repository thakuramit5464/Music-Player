package com.example.musicplayer.data.remote

import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StorageRepository @Inject constructor(
    private val storage: FirebaseStorage
) {
    suspend fun getDownloadUrl(path: String): String {
        return storage.reference.child(path).downloadUrl.await().toString()
    }

    suspend fun getSongStreamUrl(songId: String): String {
        return storage.reference.child("songs/$songId.mp3").downloadUrl.await().toString()
    }

    suspend fun getAlbumArtUrl(songId: String): String {
        return try {
            storage.reference.child("album_art/$songId.jpg").downloadUrl.await().toString()
        } catch (e: Exception) {
            ""
        }
    }
}
