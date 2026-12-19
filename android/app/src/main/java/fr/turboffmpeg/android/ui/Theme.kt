package fr.turboffmpeg.android.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Gold = Color(0xFFD4A437)
private val GoldDark = Color(0xFF8A6A1F)

private val DarkColors = darkColorScheme(
    primary = Gold,
    onPrimary = Color(0xFF1A1400),
    secondary = Color(0xFF7FB7C9),
    background = Color(0xFF0E1116),
    surface = Color(0xFF161B22),
    surfaceVariant = Color(0xFF1F2630),
    onBackground = Color(0xFFE6E9EF),
    onSurface = Color(0xFFE6E9EF),
    onSurfaceVariant = Color(0xFFB8C0CC),
    error = Color(0xFFFF6B6B)
)

private val LightColors = lightColorScheme(
    primary = GoldDark,
    onPrimary = Color.White,
    secondary = Color(0xFF2E6F86),
    background = Color(0xFFF6F4EF),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFEDE8DC),
    onBackground = Color(0xFF1B1B1B),
    onSurface = Color(0xFF1B1B1B),
    onSurfaceVariant = Color(0xFF4A4A4A),
    error = Color(0xFFB3261E)
)

/** themeMode : "system", "light" ou "dark". */
@Composable
fun TurboTheme(themeMode: String, content: @Composable () -> Unit) {
    val dark = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    MaterialTheme(colorScheme = if (dark) DarkColors else LightColors, content = content)
}
