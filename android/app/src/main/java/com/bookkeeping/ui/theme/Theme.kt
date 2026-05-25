package com.bookkeeping.ui.theme

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF0984E3),
    secondary = Color(0xFF00B894),
    background = Color(0xFFF5F6FA),
    surface = Color.White,
    error = Color(0xFFD63031),
)

@Composable
fun BookkeepingTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = LightColors, content = content)
}
