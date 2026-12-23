package com.zenivo.music.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeContrastTest {
    @Test
    fun textColorsHaveReadableContrastInBothThemes() {
        listOf(LightColors, DarkColors).forEach { colors ->
            assertReadable(colors.primary, colors.onPrimary)
            assertReadable(colors.primaryContainer, colors.onPrimaryContainer)
            assertReadable(colors.secondary, colors.onSecondary)
            assertReadable(colors.secondaryContainer, colors.onSecondaryContainer)
            assertReadable(colors.tertiary, colors.onTertiary)
            assertReadable(colors.tertiaryContainer, colors.onTertiaryContainer)
            assertReadable(colors.background, colors.onBackground)
            assertReadable(colors.surface, colors.onSurface)
            assertReadable(colors.surfaceVariant, colors.onSurfaceVariant)
            assertReadable(colors.surface, colors.primary)
            assertReadable(colors.inverseSurface, colors.inverseOnSurface)
        }
    }

    private fun assertReadable(background: Color, foreground: Color) {
        val lighter = maxOf(background.luminance(), foreground.luminance())
        val darker = minOf(background.luminance(), foreground.luminance())
        val contrast = (lighter + 0.05f) / (darker + 0.05f)
        assertTrue("Contrast $contrast for $foreground on $background", contrast >= 4.5f)
    }
}
