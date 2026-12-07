package com.markeskanderebied.fils.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DeepGreen = Color(0xFF0F2A22)
private val Mint = Color(0xFF3DDC9A)
private val Sand = Color(0xFFF6F3EC)

private val LightColors = lightColorScheme(
    primary = DeepGreen,
    onPrimary = Color.White,
    secondary = Mint,
    onSecondary = DeepGreen,
    background = Sand,
    surface = Color.White,
    surfaceVariant = Color(0xFFE4EFE9)
)

private val DarkColors = darkColorScheme(
    primary = Mint,
    onPrimary = DeepGreen,
    secondary = Mint,
    background = Color(0xFF0B1512),
    surface = Color(0xFF13211D),
    surfaceVariant = Color(0xFF1B2B26)
)

@Composable
fun FilsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
