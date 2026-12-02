package com.example.digitalguard.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DigitalGuardColorScheme = darkColorScheme(
    primary = ShieldBlue,
    onPrimary = Color.White,
    primaryContainer = ShieldBlueContainer,
    onPrimaryContainer = OnShieldBlueContainer,
    secondary = ShieldBlueLight,
    onSecondary = NavyBackground,
    secondaryContainer = NavySurfaceVariant,
    onSecondaryContainer = TextPrimary,
    background = NavyBackground,
    onBackground = TextPrimary,
    surface = NavySurface,
    onSurface = TextPrimary,
    surfaceVariant = NavySurfaceVariant,
    onSurfaceVariant = TextSecondary,
    outline = NavyBorder,
    error = DangerRed,
    onError = Color.White,
    errorContainer = DangerRedContainer,
    onErrorContainer = DangerRedText
)

@Composable
fun DigitalGuardTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DigitalGuardColorScheme,
        typography = Typography,
        content = content
    )
}
