@file:OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)

package com.fallow.app

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight

val Ink = Color(0xFF12110F)
val Paper = Color(0xFFF3EEE6)
val Dim = Color(0xFFA3988C)
val Faint = Color(0xFF6F675F)
val Line = Color(0xFF2C2925)
val Apricot = Color(0xFFE3B48A)
val Moss = Color(0xFF9AAB96)
val Water = Color(0xFF9BB0C2)

val Serif = FontFamily(
    Font(R.font.instrument_serif, FontWeight.Normal),
)

val Sans = FontFamily(
    Font(
        R.font.instrument_sans,
        FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(440)),
    ),
    Font(
        R.font.instrument_sans,
        FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(560)),
    ),
)

@Composable
fun FallowTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Apricot,
            onPrimary = Ink,
            background = Ink,
            onBackground = Paper,
            surface = Ink,
            onSurface = Paper,
        ),
        content = content,
    )
}
