package com.notifyupi.notifyupi.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = PitchBlack,
    secondary = EmeraldGreen,
    background = PitchBlack,
    surface = SlateGray,
    onSurface = OffWhite
)

private val LightColorScheme = lightColorScheme(
    primary = ElectricBlue,
    onPrimary = PitchBlack,
    secondary = EmeraldGreen,
    background = Color(0xFFFFFFFF),
    surface = Color(0xFFF5F5F7),
    onSurface = Color(0xFF111827)
)

@Composable
fun NotifyUPITheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colors,
        typography = NotifyTypography,
        content = content
    )
}
