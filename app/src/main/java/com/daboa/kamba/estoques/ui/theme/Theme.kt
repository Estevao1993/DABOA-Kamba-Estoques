package com.daboa.kamba.estoques.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DaboaDarkColors = darkColorScheme(
    primary = Color(0xFF38BDF8),
    onPrimary = Color(0xFF07111F),
    secondary = Color(0xFF7DD3FC),
    background = Color(0xFF07111F),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF0F1B2D),
    onSurface = Color(0xFFF1F5F9),
    error = Color(0xFFF87171)
)

@Composable
fun DaboaKambaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DaboaDarkColors,
        content = content
    )
}
