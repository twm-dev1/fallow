package com.fallow.app

import android.app.Activity
import android.content.Context
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

enum class ThemeMode { System, Light, Dark }

fun ThemeMode.isDark(night: Boolean): Boolean = when (this) {
    ThemeMode.System -> night
    ThemeMode.Light -> false
    ThemeMode.Dark -> true
}

fun fallowColorScheme(context: Context, dark: Boolean): ColorScheme = when {
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && dark -> dynamicDarkColorScheme(context)
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> dynamicLightColorScheme(context)
    dark -> darkColorScheme()
    else -> lightColorScheme()
}

data class WidgetPalette(val paper: Int, val ink: Int, val muted: Int)

fun widgetPalette(scheme: ColorScheme): WidgetPalette = WidgetPalette(
    paper = scheme.surfaceContainerHigh.toArgb(),
    ink = scheme.onSurface.toArgb(),
    muted = scheme.onSurfaceVariant.toArgb(),
)

fun widgetPalette(context: Context, dark: Boolean): WidgetPalette =
    widgetPalette(fallowColorScheme(context, dark))

@Composable
fun FallowTheme(mode: ThemeMode = ThemeMode.System, content: @Composable () -> Unit) {
    val dark = mode.isDark(isSystemInDarkTheme())
    val context = LocalContext.current
    val scheme = fallowColorScheme(context, dark)
    val view = LocalView.current
    if (!view.isInEditMode) {
        val activity = view.context as? Activity
        if (activity != null) {
            SideEffect {
                val controller = WindowCompat.getInsetsController(activity.window, view)
                controller.isAppearanceLightStatusBars = !dark
                controller.isAppearanceLightNavigationBars = !dark
            }
        }
    }
    MaterialTheme(colorScheme = scheme, content = content)
}
