package com.example.musicplayer.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

// ── Static dark colour scheme (fallback on Android < 12) ─────────────────────

private val AppDarkColorScheme = darkColorScheme(
    primary             = Accent,
    onPrimary           = OnAccent,
    primaryContainer    = AccentDim,
    onPrimaryContainer  = OnBackground,
    secondary           = SecondaryAccent,
    onSecondary         = OnBackground,
    background          = Background,
    onBackground        = OnBackground,
    surface             = Surface,
    onSurface           = OnBackground,
    surfaceVariant      = SurfaceVariant,
    onSurfaceVariant    = OnBackgroundSecondary,
    error               = ErrorColor,
    onError             = OnBackground,
    outline             = OnBackgroundTertiary,
    outlineVariant      = SurfaceElevated
)

/**
 * App theme with Material You (dynamic color) support.
 *
 * Behaviour:
 * - Android 12+  : uses the user's wallpaper-extracted palette (Material You),
 *                  blended with our dark background so it never looks jarring.
 *                  Dark mode always uses dark dynamic scheme.
 * - Android < 12 : falls back to our custom dark colour scheme.
 *
 * @param darkTheme   Override for previews/tests; defaults to system setting.
 * @param dynamicColor Enable/disable Material You (default ON on API 31+).
 */
@Composable
fun MusicPlayerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        // Material You: dynamic palette from wallpaper (API 31+)
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> AppDarkColorScheme
        // Light mode fallback (static; matches dark palette with lighter surfaces)
        else -> lightColorScheme(
            primary            = Accent,
            onPrimary          = Color.White,
            primaryContainer   = AccentDim,
            secondary          = SecondaryAccent,
            background         = Color(0xFFF5F5F5),
            onBackground       = Color(0xFF1A1A1A),
            surface            = Color.White,
            onSurface          = Color(0xFF1A1A1A),
            error              = ErrorColor
        )
    }

    // Make status bar and navigation bar transparent and icon-colour-aware
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? android.app.Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars     = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography  = AppTypography,
        shapes      = AppShapes,
        content     = content
    )
}
