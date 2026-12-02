package com.daytogether.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF305B91),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCEAFF),
    onPrimaryContainer = Color(0xFF122F54),
    secondaryContainer = Color(0xFFDDE7FA),
    onSecondaryContainer = Color(0xFF243956),
    tertiaryContainer = Color(0xFFD9EFEB),
    onTertiaryContainer = Color(0xFF17453D),
    background = Color(0xFFF4F7FC),
    onBackground = Color(0xFF17243A),
    surface = Color.White,
    onSurface = Color(0xFF17243A),
    onSurfaceVariant = Color(0xFF46566C),
    outline = Color(0xFF64748A)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFABC8F5),
    onPrimary = Color(0xFF0D315B),
    primaryContainer = Color(0xFF233F63),
    onPrimaryContainer = Color(0xFFD9E8FF),
    secondaryContainer = Color(0xFF30425D),
    onSecondaryContainer = Color(0xFFD9E6FC),
    tertiaryContainer = Color(0xFF224740),
    onTertiaryContainer = Color(0xFFBDEADF),
    background = Color(0xFF111A29),
    onBackground = Color(0xFFE2EBFA),
    surface = Color(0xFF1A2537),
    onSurface = Color(0xFFE2EBFA),
    onSurfaceVariant = Color(0xFFB8C6DA),
    outline = Color(0xFF94A4BB)
)

@Composable
fun DayTogetherTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = Typography,
        content = content
    )
}
