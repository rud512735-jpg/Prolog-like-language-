package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val LogicaColorScheme = darkColorScheme(
    primary = StudioBlue,
    secondary = DarculaPanel,
    tertiary = StudioGreen,
    background = PureBlack,
    surface = CarbonGray,
    onPrimary = PureBlack,
    onSecondary = HighContrastText,
    onBackground = HighContrastText,
    onSurface = HighContrastText,
    outline = BorderGray
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true, // Force dark technical canvas as requested
    dynamicColor: Boolean = false, // Respect black as main
    content: @Composable () -> Unit
) {
    // Force our custom LogicaColorScheme
    MaterialTheme(
        colorScheme = LogicaColorScheme,
        typography = Typography,
        content = content
    )
}
