package com.fallow.app

import android.content.Context

internal object FallowPrefs {
    const val NAME = "fallow"
    const val UNIT = "weight_unit"
    const val THEME = "theme_mode"
    const val CLOCK = "clock_style"

    fun themeMode(context: Context): ThemeMode {
        val stored = context.getSharedPreferences(NAME, Context.MODE_PRIVATE)
            .getString(THEME, ThemeMode.System.name)
        return when (stored) {
            ThemeMode.Light.name -> ThemeMode.Light
            ThemeMode.Dark.name -> ThemeMode.Dark
            else -> ThemeMode.System
        }
    }

    fun clockStyle(context: Context): ClockStyle {
        val stored = context.getSharedPreferences(NAME, Context.MODE_PRIVATE)
            .getString(CLOCK, ClockStyle.Digital.name)
        return when (stored) {
            ClockStyle.Analog.name -> ClockStyle.Analog
            else -> ClockStyle.Digital
        }
    }
}
