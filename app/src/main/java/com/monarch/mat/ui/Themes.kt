package com.monarch.mat.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

enum class MatThemeMode(val label: String) {
    MIDNIGHT("Midnight Cyber"),
    DARK("Obsidian Dark"),
    LIGHT("Daylight")
}

fun matColorScheme(mode: MatThemeMode): ColorScheme = when (mode) {
    MatThemeMode.MIDNIGHT -> darkColorScheme(
        primary = Color(0xFF7C4DFF),
        onPrimary = Color.White,
        primaryContainer = Color(0xFF2B1F54),
        onPrimaryContainer = Color(0xFFE6DDFF),
        secondary = Color(0xFF00E5FF),
        onSecondary = Color(0xFF001F26),
        secondaryContainer = Color(0xFF10303B),
        onSecondaryContainer = Color(0xFFB8F3FF),
        background = Color(0xFF0B0E17),
        onBackground = Color(0xFFE8ECF5),
        surface = Color(0xFF111625),
        onSurface = Color(0xFFE8ECF5),
        surfaceVariant = Color(0xFF1A2135),
        onSurfaceVariant = Color(0xFFB7C2D9),
        error = Color(0xFFFF5370),
        errorContainer = Color(0xFF4B1622)
    )
    MatThemeMode.DARK -> darkColorScheme()
    MatThemeMode.LIGHT -> lightColorScheme()
}
