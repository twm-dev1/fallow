package com.fallow.app

import android.content.Context

internal object FallowPrefs {
    const val NAME = "fallow"
    const val UNIT = "weight_unit"
    const val THEME = "theme_mode"
    const val CLOCK = "clock_style"
    const val FAST_GOAL = "fast_goal_millis"
    const val WEIGHT_GOAL = "weight_goal_grams"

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
            ClockStyle.Ring.name -> ClockStyle.Ring
            else -> ClockStyle.Digital
        }
    }

    fun fastGoal(context: Context): Long {
        val stored = context.getSharedPreferences(NAME, Context.MODE_PRIVATE)
            .getLong(FAST_GOAL, 0L)
        return FastPresets.orZero(stored)
    }

    fun weightGoalGrams(context: Context): Int {
        val stored = context.getSharedPreferences(NAME, Context.MODE_PRIVATE)
            .getInt(WEIGHT_GOAL, 0)
        return if (stored in 20_000..400_000) stored else 0
    }
}
