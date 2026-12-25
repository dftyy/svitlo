package com.mishuz.svitlo.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

private val ColorScheme = lightColorScheme(
    primary = Blue,
    onPrimary = Color.White,
    secondaryContainer = MistDark,
    onSecondaryContainer = Ink,
    background = Mist,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    onSurfaceVariant = Gray,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = MistDark,
)

private val DarkColorScheme = darkColorScheme(
    primary = NightBlue,
    onPrimary = NightOnBlue,
    primaryContainer = Color(0xFF1F3270),
    onPrimaryContainer = Color(0xFFDBE5FD),
    secondaryContainer = NightRaised,
    onSecondaryContainer = NightInk,
    background = Night,
    onBackground = NightInk,
    surface = NightCard,
    onSurface = NightInk,
    onSurfaceVariant = NightGray,
    surfaceContainer = NightCard,
    surfaceContainerHigh = NightCard,
    surfaceContainerHighest = NightRaised,
)

/** Whether [SvitloTheme] is dark, for colors that are not part of the color scheme. */
val LocalDarkTheme = staticCompositionLocalOf { false }

@Composable
fun SvitloTheme(darkTheme: Boolean = false, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColorScheme else ColorScheme,
            typography = Typography,
            content = content,
        )
    }
}
