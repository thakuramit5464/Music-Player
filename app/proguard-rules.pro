# Add project specific ProGuard rules here.

# ── Kotlin ────────────────────────────────────────────────────────────────────
-keepattributes *Annotation*
-keepattributes Signature
-keepattributes InnerClasses
-keepattributes EnclosingMethod
-keepattributes SourceFile,LineNumberTable   # keep line numbers for crash reports

# ── App data models (used by Firestore deserialization) ──────────────────────
-keep class com.example.musicplayer.data.model.** { *; }
-keep class com.example.musicplayer.playback.** { *; }

# ── Firebase / Google services ────────────────────────────────────────────────
-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.** { *; }
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**

# ── Firebase Auth Credential Manager ─────────────────────────────────────────
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.** { *; }

# ── Media3 / ExoPlayer ────────────────────────────────────────────────────────
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# ── Hilt ─────────────────────────────────────────────────────────────────────
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }
-keepclasseswithmembers class * {
    @dagger.hilt.android.lifecycle.HiltViewModel <init>(...);
}

# ── Room ──────────────────────────────────────────────────────────────────────
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-dontwarn androidx.room.**

# ── Coroutines ────────────────────────────────────────────────────────────────
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.coroutines.** { volatile <fields>; }

# ── Coil ─────────────────────────────────────────────────────────────────────
-keep class coil.** { *; }
-dontwarn coil.**

# ── Palette API ───────────────────────────────────────────────────────────────
-keep class androidx.palette.graphics.** { *; }

# ── OkHttp (used by Coil and firebase-storage internally) ────────────────────
-dontwarn okhttp3.**
-dontwarn okio.**

# ── Compose (general guidance; most kept by plugin) ──────────────────────────
-keep class androidx.compose.** { *; }
-dontwarn androidx.compose.**

# ── Suppress known harmless missing-class warnings ───────────────────────────
-dontwarn sun.misc.Unsafe
-dontwarn java.lang.invoke.**
