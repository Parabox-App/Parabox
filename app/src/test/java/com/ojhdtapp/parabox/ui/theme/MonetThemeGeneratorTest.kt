package com.ojhdtapp.parabox.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MonetThemeGeneratorTest {

    @Test
    fun generateColorScheme_lightAndDarkProduceDistinctSurfaces() {
        val blueSeed = 0xFF1E88E5.toInt()
        val light = MonetThemeGenerator.generateColorScheme(seedColor = blueSeed, isDark = false)
        val dark = MonetThemeGenerator.generateColorScheme(seedColor = blueSeed, isDark = true)

        assertTrue("Light surface should have high luminance", light.surface.luminance() > 0.7f)
        assertTrue("Dark surface should have low luminance", dark.surface.luminance() < 0.2f)
        assertNotEquals(light.primary, dark.primary)
        assertNotEquals(light.surfaceContainer, dark.surfaceContainer)
    }

    @Test
    fun generateColorScheme_differentSeedsProduceDifferentPrimaryColors() {
        val redSeed = 0xFFD32F2F.toInt()
        val greenSeed = 0xFF2E7D32.toInt()
        val redScheme = MonetThemeGenerator.generateColorScheme(seedColor = redSeed, isDark = false)
        val greenScheme = MonetThemeGenerator.generateColorScheme(seedColor = greenSeed, isDark = false)

        assertNotEquals(redScheme.primary, greenScheme.primary)
        assertNotEquals(redScheme.primaryContainer, greenScheme.primaryContainer)
        assertNotEquals(redScheme.secondaryContainer, greenScheme.secondaryContainer)
    }

    @Test
    fun computePixelsLuminance_distinguishesDarkAndLightPixels() {
        val darkPixels = IntArray(16) { 0xFF101010.toInt() }
        val lightPixels = IntArray(16) { 0xFFF5F5F5.toInt() }

        assertTrue(MonetThemeGenerator.computePixelsLuminance(darkPixels) < 0.1f)
        assertTrue(MonetThemeGenerator.computePixelsLuminance(lightPixels) > 0.85f)
        assertEquals(0.5f, MonetThemeGenerator.computePixelsLuminance(IntArray(0)), 0.001f)
    }

    @Test
    fun shouldUseLightContentOnBlurBar_adaptsToBackgroundLuminanceAcrossThemes() {
        // Light theme + very dark background -> should switch to light (white) content
        assertTrue(
            MonetThemeGenerator.shouldUseLightContentOnBlurBar(
                regionLuminance = 0.08f,
                isDarkTheme = false,
                barTintColor = Color(0xFFF3EDF7),
                barTintAlpha = 0.32f,
            )
        )
        // Light theme + bright background -> should keep dark content
        assertFalse(
            MonetThemeGenerator.shouldUseLightContentOnBlurBar(
                regionLuminance = 0.85f,
                isDarkTheme = false,
                barTintColor = Color(0xFFF3EDF7),
                barTintAlpha = 0.32f,
            )
        )
        // Dark theme + very bright background (even with 25% dark scrim) -> should switch to dark content
        assertFalse(
            MonetThemeGenerator.shouldUseLightContentOnBlurBar(
                regionLuminance = 0.98f,
                isDarkTheme = true,
                barTintColor = Color(0xFF211F26),
                barTintAlpha = 0.32f,
            )
        )
        // Dark theme + dark/medium background -> should use light (white) content
        assertTrue(
            MonetThemeGenerator.shouldUseLightContentOnBlurBar(
                regionLuminance = 0.35f,
                isDarkTheme = true,
                barTintColor = Color(0xFF211F26),
                barTintAlpha = 0.32f,
            )
        )
    }
}
