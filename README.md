# SoundWave — Android Music Player

A modern Android music player built with **Kotlin + Jetpack Compose**, featuring Google Sign-In, Firebase backend, ExoPlayer with stream caching, and offline playback.

---

## 🚀 Setup Instructions

### 1. Firebase Configuration (Required)

1. Go to [Firebase Console](https://console.firebase.google.com) → **Add project**
2. Enable these services:
   - **Authentication** → Sign-in providers → Google
   - **Cloud Firestore** → Create database (production mode)
   - **Firebase Storage** → Create bucket
3. Download `google-services.json` → Place in `app/` directory
4. Get your **Web Client ID**: Firebase Console → Project Settings → Your apps → Web app → Copy the "Web Client ID"
5. Open `app/src/main/res/values/strings.xml` → Replace `YOUR_WEB_CLIENT_ID_HERE.apps.googleusercontent.com`
6. Add your **debug SHA-1**: Run `./gradlew signingReport` → Copy SHA-1 → Firebase Console → Project Settings → Android app → Add fingerprint

### 2. Firestore Security Rules

Deploy the included `firestore.rules`:
```bash
firebase deploy --only firestore:rules
```

### 3. Add Songs to Firebase Storage

Upload MP3 files to Firebase Storage at path: `songs/{songId}.mp3`

Then add metadata documents to Firestore collection `songs`:
```json
{
  "title": "Song Title",
  "artist": "Artist Name",
  "album": "Album Name",
  "durationMs": 240000,
  "storageUrl": "gs://your-bucket/songs/song-id.mp3",
  "albumArtUrl": "https://...",
  "genre": "Pop",
  "uploadedAt": 1700000000000,
  "playCount": 0
}
```

### 4. Build & Run

```bash
# Debug build
./gradlew assembleDebug

# Install on connected device
./gradlew installDebug
```

---

## 🏗 Architecture

```
MVVM + Clean Architecture
├── UI Layer          (Jetpack Compose screens + ViewModels)
├── Domain Layer      (Repositories)
└── Data Layer        (Room DB + Firestore + Firebase Storage)
```

### Tech Stack
| Technology | Purpose |
|---|---|
| Kotlin | Language |
| Jetpack Compose | UI framework |
| Hilt | Dependency injection |
| ExoPlayer (Media3) | Audio playback with stream caching |
| MediaSessionService | Background playback + notification |
| Firebase Auth | Google Sign-In |
| Cloud Firestore | Song/Playlist metadata |
| Firebase Storage | MP3 + album art |
| Room | Offline caching |
| Coil | Image loading |

---

## 📱 Features

- ✅ Google Sign-In authentication
- ✅ Stream MP3s from Firebase Storage with 500MB LRU cache
- ✅ Background playback with media notification controls
- ✅ Offline playback (mark songs as downloaded)
- ✅ Home screen with featured banner + song list
- ✅ Library with Songs / Playlists / Downloads tabs
- ✅ Search with 300ms debounce
- ✅ Now Playing screen with rotating album art
- ✅ Mini player bar (persistent above bottom nav)
- ✅ Shuffle + Repeat modes
- ✅ Dark-mode first design

---

## 🎨 Design System

| Token | Value |
|---|---|
| Background | `#0A0A0F` |
| Surface | `#12121A` |
| Accent | `#1DB954` (green) |
| Secondary | `#9B59B6` (purple) |

---

## 📝 License

MIT License