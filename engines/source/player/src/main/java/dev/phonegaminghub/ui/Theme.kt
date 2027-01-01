package dev.phonegaminghub.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** True black, so that an OLED screen turns those pixels off. */
val Black = Color(0xFF000000)
val Raised = Color(0xFF111114)
val Lifted = Color(0xFF222227)
val Line = Color(0xFF26262B)
val White = Color(0xFFF3F3F5)
val Muted = Color(0xFF9C9CA6)
val Amber = Color(0xFFF2B84B)
val Green = Color(0xFF6CCB8B)

val Rounded = RoundedCornerShape(12.dp)

val HubColors = darkColorScheme(
    primary = Amber, onPrimary = Black, background = Black, onBackground = White, surface = Black, onSurface = White,
    surfaceVariant = Raised, onSurfaceVariant = Muted, outline = Line,
)
