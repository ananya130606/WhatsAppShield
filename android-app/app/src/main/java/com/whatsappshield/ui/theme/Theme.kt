
package com.whatsappshield.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ColorContainer = Color(0xFFD5F5ED)

private val DarkColorScheme = darkColorScheme(
    primary = Teal400,
    onPrimary = Navy950,
    primaryContainer = Navy800,
    onPrimaryContainer = Teal400,
    secondary = Teal500,
    onSecondary = Navy950,
    tertiary = WarningAmber,
    background = Navy950,
    onBackground = Slate100,
    surface = Navy900,
    onSurface = Slate100,
    surfaceVariant = Navy800,
    onSurfaceVariant = Slate300,
    error = ScamRed,
    onError = White,
    outline = Slate500
)

private val LightColorScheme = lightColorScheme(
    primary = Teal700,
    onPrimary = White,
    primaryContainer = ColorContainer,
    onPrimaryContainer = Navy900,
    secondary = Teal500,
    onSecondary = White,
    tertiary = WarningAmber,
    background = LightBackground,
    onBackground = LightText,
    surface = LightSurface,
    onSurface = LightText,
    surfaceVariant = Color(0xFFE7EFF4),
    onSurfaceVariant = Slate500,
    error = Color(0xFFD83B55),
    onError = White,
    outline = Color(0xFF9AAABD)
)

@Composable
fun WhatsappShieldTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) {
        DarkColorScheme
    } else {
        LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
