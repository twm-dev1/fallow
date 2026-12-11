package com.fallow.app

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
}
