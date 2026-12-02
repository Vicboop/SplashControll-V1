package com.example.splashcontrollv001.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val AuthColorScheme = lightColorScheme(
    primary = TextBlack,
    onPrimary = Color.White,
    secondary = InputBorderIdle,
    background = SkyBlueTop,
    surface = Color.White,
    onBackground = TextBlack,
    onSurface = TextBlack,
    error = ErrorRed,
)

@Composable
fun SplashControllV001Theme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = AuthColorScheme,
        typography = Typography,
        content = content
    )
}
