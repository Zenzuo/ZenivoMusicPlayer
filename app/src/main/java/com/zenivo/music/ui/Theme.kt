package com.zenivo.music.ui

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

private val Cyan = Color(0xFF41E7FA)
private val Navy = Color(0xFF011948)
private val Charcoal = Color(0xFF14141E)

internal val DarkColors = darkColorScheme(
    primary = Cyan,
    onPrimary = Navy,
    primaryContainer = Navy,
    onPrimaryContainer = Cyan,
    secondary = Color(0xFFB5D9DE),
    onSecondary = Color(0xFF18363A),
    secondaryContainer = Color(0xFF304D51),
    onSecondaryContainer = Color(0xFFD1F5FA),
    tertiary = Color(0xFFC2C9F0),
    onTertiary = Color(0xFF2C3151),
    tertiaryContainer = Color(0xFF434869),
    onTertiaryContainer = Color(0xFFE0E2FF),
    background = Charcoal,
    onBackground = Color(0xFFE4E2EB),
    surface = Charcoal,
    onSurface = Color(0xFFE4E2EB),
    surfaceVariant = Color(0xFF3D4950),
    onSurfaceVariant = Color(0xFFBDC9CF),
    surfaceContainerLowest = Color(0xFF0D0E17),
    surfaceContainerLow = Color(0xFF1C1C27),
    surfaceContainer = Color(0xFF20212C),
    surfaceContainerHigh = Color(0xFF2B2C37),
    surfaceContainerHighest = Color(0xFF363742),
    outline = Color(0xFF879399),
    outlineVariant = Color(0xFF3D4950),
    inverseSurface = Color(0xFFE4E2EB),
    inverseOnSurface = Color(0xFF30303A),
    inversePrimary = Color(0xFF006874),
)

internal val LightColors = lightColorScheme(
    primary = Navy,
    onPrimary = Cyan,
    primaryContainer = Cyan,
    onPrimaryContainer = Navy,
    secondary = Color(0xFF00616D),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFB8EFF5),
    onSecondaryContainer = Color(0xFF002024),
    tertiary = Color(0xFF414D80),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDDE1FF),
    onTertiaryContainer = Color(0xFF111A46),
    background = Color(0xFFF7FBFF),
    onBackground = Charcoal,
    surface = Color(0xFFF7FBFF),
    onSurface = Charcoal,
    surfaceVariant = Color(0xFFD9E5EB),
    onSurfaceVariant = Color(0xFF3D4950),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF1F6FA),
    surfaceContainer = Color(0xFFEBF0F5),
    surfaceContainerHigh = Color(0xFFE5EAF0),
    surfaceContainerHighest = Color(0xFFDFE5EA),
    outline = Color(0xFF6D7A80),
    outlineVariant = Color(0xFFBDC9CF),
    inverseSurface = Color(0xFF2C3034),
    inverseOnSurface = Color(0xFFEFF1F5),
    inversePrimary = Cyan,
)
