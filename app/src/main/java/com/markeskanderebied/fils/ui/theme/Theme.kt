package com.markeskanderebied.fils.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DeepGreen = Color(0xFF0F2A22)
private val Mint = Color(0xFF3DDC9A)
private val Sand = Color(0xFFF6F3EC)

/** What the app looks like when the wallpaper does not get a say. */
private val LightColors = lightColorScheme(
    primary = DeepGreen,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFBFE9D8),
    onPrimaryContainer = DeepGreen,
    secondary = Mint,
    onSecondary = DeepGreen,
    secondaryContainer = Color(0xFFD6F2E6),
    onSecondaryContainer = DeepGreen,
    background = Sand,
    surface = Color.White,
    surfaceVariant = Color(0xFFE4EFE9),
    onSurfaceVariant = Color(0xFF40534C)
)

private val DarkColors = darkColorScheme(
    primary = Mint,
    onPrimary = DeepGreen,
    primaryContainer = Color(0xFF1F4A3C),
    onPrimaryContainer = Color(0xFFB7F2DA),
    secondary = Mint,
    onSecondary = DeepGreen,
    secondaryContainer = Color(0xFF24443A),
    onSecondaryContainer = Color(0xFFD3F5E7),
    background = Color(0xFF0B1512),
    surface = Color(0xFF13211D),
    surfaceVariant = Color(0xFF1B2B26),
    onSurfaceVariant = Color(0xFFB6C9C1)
)

/**
 * The app's colours. From Android 12 the wallpaper supplies them, which is what people
 * expect from a Material 3 app on a modern phone; everywhere else, and whenever
 * [dynamicColor] is turned off, the green palette above is used instead. Both paths
 * follow the system's light or dark setting.
 */
@Composable
fun FilsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColors
        else -> LightColors
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
