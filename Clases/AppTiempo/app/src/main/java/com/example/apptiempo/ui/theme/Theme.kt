package com.example.apptiempo.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Periwinkle,
    onPrimary = Color.White,
    background = LavenderMist,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    onSurfaceVariant = InkMuted,
    tertiary = SunYellow,
)

private val DarkColors = darkColorScheme(
    primary = PeriwinkleLight,
    onPrimary = Ink,
    background = NightBackground,
    onBackground = Color.White,
    surface = NightSurface,
    onSurface = Color.White,
    tertiary = SunYellow,
)

/** Tema Material 3 de la app. Sin colores dinámicos para mantener los del diseño. */
@Composable
fun AppTiempoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
