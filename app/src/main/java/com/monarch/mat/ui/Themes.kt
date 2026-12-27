package com.monarch.mat.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

enum class MatThemeMode(val label: String) {
    MIDNIGHT("Midnight"),
    AMOLED("Pure Black"),
    DARK("Dark"),
    LIGHT("Light")
}

fun matColorScheme(mode: MatThemeMode): ColorScheme = when (mode) {
    MatThemeMode.MIDNIGHT -> darkColorScheme(
        primary = Color(0xFF8B6BFF),
        onPrimary = Color.White,
        primaryContainer = Color(0xFF281C52),
        onPrimaryContainer = Color(0xFFE7DFFF),
        secondary = Color(0xFF00E5FF),
        onSecondary = Color(0xFF001F26),
        secondaryContainer = Color(0xFF0E2F3A),
        onSecondaryContainer = Color(0xFFBDF4FF),
        background = Color(0xFF0B0E17),
        onBackground = Color(0xFFE8ECF5),
        surface = Color(0xFF111625),
        onSurface = Color(0xFFE8ECF5),
        surfaceVariant = Color(0xFF192033),
        onSurfaceVariant = Color(0xFFB3BFD6),
        error = Color(0xFFFF5C7C),
        errorContainer = Color(0xFF4A1724)
    )
    MatThemeMode.AMOLED -> darkColorScheme(
        primary = Color(0xFF9C7EFF),
        onPrimary = Color.Black,
        primaryContainer = Color(0xFF1F163D),
        onPrimaryContainer = Color(0xFFEBE4FF),
        secondary = Color(0xFF33E8FF),
        onSecondary = Color.Black,
        secondaryContainer = Color(0xFF0B2229),
        onSecondaryContainer = Color(0xFFC4F7FF),
        background = Color(0xFF000000),
        onBackground = Color(0xFFF0F2F8),
        surface = Color(0xFF050507),
        onSurface = Color(0xFFF0F2F8),
        surfaceVariant = Color(0xFF12131A),
        onSurfaceVariant = Color(0xFFA9B2C7),
        error = Color(0xFFFF5C7C),
        errorContainer = Color(0xFF3B111B)
    )
    MatThemeMode.DARK -> darkColorScheme()
    MatThemeMode.LIGHT -> lightColorScheme()
}
