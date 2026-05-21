package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val SportsXColorScheme = lightColorScheme(
    primary = SportsXPrimary,
    secondary = SportsXSecondary,
    tertiary = SportsXTertiary,
    background = SportsXBackground,
    surface = SportsXSurface,
    onPrimary = SportsXSurface,
    onSecondary = SportsXSurface,
    onBackground = SportsXTextPrimary,
    onSurface = SportsXTextPrimary
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = false, // Force premium light white theme as explicitly requested!
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SportsXColorScheme,
        typography = Typography,
        content = content
    )
}
