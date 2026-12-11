package com.fallow.app

import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.toArgb
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeModeTest {
    @Test
    fun systemFollowsThePhone() {
        assertTrue(ThemeMode.System.isDark(night = true))
        assertFalse(ThemeMode.System.isDark(night = false))
    }

    @Test
    fun lightStaysLight() {
        assertFalse(ThemeMode.Light.isDark(night = true))
        assertFalse(ThemeMode.Light.isDark(night = false))
    }

    @Test
    fun darkStaysDark() {
        assertTrue(ThemeMode.Dark.isDark(night = true))
        assertTrue(ThemeMode.Dark.isDark(night = false))
    }

    @Test
    fun widgetPaletteUsesTheMaterialSurface() {
        val scheme = lightColorScheme()
        val palette = widgetPalette(scheme)
        assertEquals(scheme.surfaceContainerHigh.toArgb(), palette.paper)
        assertEquals(scheme.onSurface.toArgb(), palette.ink)
        assertEquals(scheme.onSurfaceVariant.toArgb(), palette.muted)
    }
}
