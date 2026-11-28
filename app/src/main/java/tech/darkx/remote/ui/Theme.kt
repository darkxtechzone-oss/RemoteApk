package tech.darkx.remote.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

object DX {
    val Black = Color(0xFF05070D)
    val Navy = Color(0xFF0A1020)
    val Blue = Color(0xFF2D7BFF)
    val Cyan = Color(0xFF00D4FF)
    val Muted = Color(0xFF8FA3C7)
    val Good = Color(0xFF3DDC97)
    val Warn = Color(0xFFFFB84D)
    val Bad = Color(0xFFFF5C7A)
}

@Composable
fun DarkXTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = DX.Blue, secondary = DX.Cyan, background = DX.Black, surface = DX.Navy,
            onPrimary = Color.White, onBackground = Color.White, onSurface = Color.White,
        ),
        content = content,
    )
}

@Composable
fun DXBackground(content: @Composable () -> Unit) {
    Box(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(DX.Navy, DX.Black))),
    ) { content() }
}

/** Glassmorphism-style card. */
@Composable
fun GlassCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0x26FFFFFF), Color(0x0AFFFFFF))))
            .border(1.dp, Color(0x442D7BFF), shape)
            .padding(16.dp),
        content = content,
    )
}
