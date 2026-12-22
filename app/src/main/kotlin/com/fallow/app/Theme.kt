package com.fallow.app

import android.app.Activity
import android.content.Context
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

enum class ThemeMode { System, Light, Dark }

enum class ColorPalette { Editorial, Dynamic }

fun ThemeMode.isDark(night: Boolean): Boolean = when (this) {
    ThemeMode.System -> night
    ThemeMode.Light -> false
    ThemeMode.Dark -> true
}

val FallowEditorialDark = darkColorScheme(
    primary = Color(0xFFF27D42),
    onPrimary = Color(0xFF1F0C02),
    primaryContainer = Color(0xFF3A2114),
    onPrimaryContainer = Color(0xFFFFD8C4),
    secondary = Color(0xFF47C1A0),
    onSecondary = Color(0xFF042019),
    secondaryContainer = Color(0xFF14352C),
    onSecondaryContainer = Color(0xFFC2F5E5),
    tertiary = Color(0xFFA28DF7),
    onTertiary = Color(0xFF160B33),
    tertiaryContainer = Color(0xFF281F47),
    onTertiaryContainer = Color(0xFFE4DCFF),
    background = Color(0xFF0E1015),
    onBackground = Color(0xFFF3EFE7),
    surface = Color(0xFF0E1015),
    onSurface = Color(0xFFF3EFE7),
    surfaceVariant = Color(0xFF222732),
    onSurfaceVariant = Color(0xFF9EA4B2),
    surfaceContainerLowest = Color(0xFF0A0C10),
    surfaceContainerLow = Color(0xFF14171F),
    surfaceContainer = Color(0xFF1A1E28),
    surfaceContainerHigh = Color(0xFF212633),
    surfaceContainerHighest = Color(0xFF2A3040),
    outline = Color(0xFF444C5E),
    outlineVariant = Color(0xFF292F3D),
    error = Color(0xFFFF6E6E),
    onError = Color(0xFF2A0707),
    errorContainer = Color(0xFF441818),
    onErrorContainer = Color(0xFFFFD6D6),
)

val FallowEditorialLight = lightColorScheme(
    primary = Color(0xFFD65A22),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFE3D4),
    onPrimaryContainer = Color(0xFF431602),
    secondary = Color(0xFF1D8A6D),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD2F3E8),
    onSecondaryContainer = Color(0xFF042B20),
    tertiary = Color(0xFF6950C4),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFEBE4FF),
    onTertiaryContainer = Color(0xFF220E5E),
    background = Color(0xFFF7F4EE),
    onBackground = Color(0xFF18191D),
    surface = Color(0xFFF7F4EE),
    onSurface = Color(0xFF18191D),
    surfaceVariant = Color(0xFFE7E2D8),
    onSurfaceVariant = Color(0xFF5D616C),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFBF9F5),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFF0ECE3),
    surfaceContainerHighest = Color(0xFFE5E0D5),
    outline = Color(0xFFB7B1A6),
    outlineVariant = Color(0xFFE2DDD3),
    error = Color(0xFFC93434),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFE2E2),
    onErrorContainer = Color(0xFF410808),
)

object StageColors {
    fun color(stage: FastStage, dark: Boolean): Color = if (dark) {
        when (stage) {
            FastStage.Anabolic -> Color(0xFFF0B443)
            FastStage.Catabolic -> Color(0xFFF27D42)
            FastStage.Ketogenic -> Color(0xFF47C1A0)
            FastStage.DeepKetogenic -> Color(0xFFA28DF7)
        }
    } else {
        when (stage) {
            FastStage.Anabolic -> Color(0xFFC48414)
            FastStage.Catabolic -> Color(0xFFD65A22)
            FastStage.Ketogenic -> Color(0xFF1D8A6D)
            FastStage.DeepKetogenic -> Color(0xFF6950C4)
        }
    }

    fun container(stage: FastStage, dark: Boolean): Color = if (dark) {
        when (stage) {
            FastStage.Anabolic -> Color(0xFF342812)
            FastStage.Catabolic -> Color(0xFF3A2114)
            FastStage.Ketogenic -> Color(0xFF14352C)
            FastStage.DeepKetogenic -> Color(0xFF281F47)
        }
    } else {
        when (stage) {
            FastStage.Anabolic -> Color(0xFFFCF0D5)
            FastStage.Catabolic -> Color(0xFFFFE3D4)
            FastStage.Ketogenic -> Color(0xFFD2F3E8)
            FastStage.DeepKetogenic -> Color(0xFFEBE4FF)
        }
    }
}

val LocalFallowDark = staticCompositionLocalOf { false }

val FallowTypography = Typography(
    displayLarge = TextStyle(
        fontSize = 52.sp,
        lineHeight = 58.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-1.2).sp,
    ),
    displayMedium = TextStyle(
        fontSize = 42.sp,
        lineHeight = 48.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.8).sp,
    ),
    displaySmall = TextStyle(
        fontSize = 32.sp,
        lineHeight = 38.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.4).sp,
    ),
    headlineMedium = TextStyle(
        fontSize = 24.sp,
        lineHeight = 30.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.2).sp,
    ),
    headlineSmall = TextStyle(
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    titleLarge = TextStyle(
        fontSize = 18.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    titleMedium = TextStyle(
        fontSize = 15.sp,
        lineHeight = 21.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.1.sp,
    ),
    titleSmall = TextStyle(
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.2.sp,
    ),
    bodyLarge = TextStyle(
        fontSize = 15.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Normal,
    ),
    bodyMedium = TextStyle(
        fontSize = 13.sp,
        lineHeight = 19.sp,
        fontWeight = FontWeight.Normal,
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Normal,
    ),
    labelLarge = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.1.sp,
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.4.sp,
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.7.sp,
    ),
)

fun fallowColorScheme(
    context: Context,
    dark: Boolean,
    palette: ColorPalette = ColorPalette.Editorial,
): ColorScheme = when {
    palette == ColorPalette.Dynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && dark ->
        dynamicDarkColorScheme(context)
    palette == ColorPalette.Dynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
        dynamicLightColorScheme(context)
    palette == ColorPalette.Dynamic && dark -> darkColorScheme()
    palette == ColorPalette.Dynamic -> lightColorScheme()
    dark -> FallowEditorialDark
    else -> FallowEditorialLight
}

data class WidgetPalette(
    val paper: Int,
    val ink: Int,
    val muted: Int,
    val accent: Int,
)

fun widgetPalette(scheme: ColorScheme): WidgetPalette = WidgetPalette(
    paper = scheme.surfaceContainerHigh.toArgb(),
    ink = scheme.onSurface.toArgb(),
    muted = scheme.onSurfaceVariant.toArgb(),
    accent = scheme.primary.toArgb(),
)

fun widgetPalette(
    context: Context,
    dark: Boolean,
    palette: ColorPalette = FallowPrefs.colorPalette(context),
): WidgetPalette = widgetPalette(fallowColorScheme(context, dark, palette))

@Composable
fun FallowTheme(
    mode: ThemeMode = ThemeMode.System,
    palette: ColorPalette = ColorPalette.Editorial,
    content: @Composable () -> Unit,
) {
    val dark = mode.isDark(isSystemInDarkTheme())
    val context = LocalContext.current
    val scheme = fallowColorScheme(context, dark, palette)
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
    CompositionLocalProvider(LocalFallowDark provides dark) {
        MaterialTheme(
            colorScheme = scheme,
            typography = FallowTypography,
            content = content,
        )
    }
}
