package com.example.musicplayer.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Unified shape system — consistent rounding across the whole app.
 *
 * Material 3 shape scale:
 *  extraSmall  → chips, badges, text fields
 *  small       → buttons, small cards
 *  medium      → cards, dialogs, bottom sheets (default)
 *  large       → song artwork, featured cards
 *  extraLarge  → bottom sheets header, drawers
 */
val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small      = RoundedCornerShape(8.dp),
    medium     = RoundedCornerShape(16.dp),
    large      = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)
