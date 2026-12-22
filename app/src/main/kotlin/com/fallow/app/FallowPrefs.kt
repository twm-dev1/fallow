package com.fallow.app

import android.content.Context

internal object FallowPrefs {
    const val NAME = "fallow"
    const val UNIT = "weight_unit"
    const val THEME = "theme_mode"
    const val PALETTE = "color_palette"
    const val CLOCK = "clock_style"
    const val FAST_GOAL = "fast_goal_millis"
    const val WEIGHT_GOAL = "weight_goal_grams"

    fun weightUnit(context: Context): WeightUnit {
        return when (context.getSharedPreferences(NAME, Context.MODE_PRIVATE).getString(UNIT, WeightUnit.Metric.name)) {
            WeightUnit.Imperial.name -> WeightUnit.Imperial
            else -> WeightUnit.Metric
        }
    }

    fun themeMode(context: Context): ThemeMode {
        val stored = context.getSharedPreferences(NAME, Context.MODE_PRIVATE)
            .getString(THEME, ThemeMode.System.name)
        return when (stored) {
            ThemeMode.Light.name -> ThemeMode.Light
            ThemeMode.Dark.name -> ThemeMode.Dark
            else -> ThemeMode.System
        }
    }

    fun colorPalette(context: Context): ColorPalette {
        val stored = context.getSharedPreferences(NAME, Context.MODE_PRIVATE)
            .getString(PALETTE, ColorPalette.Editorial.name)
        return when (stored) {
            ColorPalette.Dynamic.name -> ColorPalette.Dynamic
            else -> ColorPalette.Editorial
        }
    }

    fun clockStyle(context: Context): ClockStyle {
        val stored = context.getSharedPreferences(NAME, Context.MODE_PRIVATE)
            .getString(CLOCK, ClockStyle.Ring.name)
        return when (stored) {
            ClockStyle.Analog.name -> ClockStyle.Analog
            ClockStyle.Digital.name -> ClockStyle.Digital
            else -> ClockStyle.Ring
        }
    }

    fun fastGoal(context: Context): Long {
        val stored = context.getSharedPreferences(NAME, Context.MODE_PRIVATE)
            .getLong(FAST_GOAL, 16 * FastPresets.HOUR)
        return FastPresets.sanitize(stored)
    }

    fun weightGoalGrams(context: Context): Int {
        val stored = context.getSharedPreferences(NAME, Context.MODE_PRIVATE)
            .getInt(WEIGHT_GOAL, 0)
        return if (stored in 20_000..400_000) stored else 0
    }
}
