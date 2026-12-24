package com.chessbot.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ChessColors = darkColorScheme(
    primary = Color(0xFFFFB703),
    onPrimary = Color(0xFF101828),
    background = Color(0xFF0E1726),
    surface = Color(0xFF1B2A3D),
    onSurface = Color.White
)

@Composable
fun ChessBotTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = ChessColors, content = content)
}
