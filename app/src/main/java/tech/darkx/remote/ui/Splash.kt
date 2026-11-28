package tech.darkx.remote.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(3400, easing = LinearEasing))
        delay(300)
        onFinished()
    }

    val inf = rememberInfiniteTransition(label = "fx")
    val t by inf.animateFloat(
        0f, 1f, infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart), label = "t",
    )
    val particles = remember { List(45) { Triple(Random.nextFloat(), Random.nextFloat(), 0.3f + Random.nextFloat()) } }
    val columns = remember { List(14) { Random.nextFloat() } }
    val glyphs = "01ABCDEF{}<>/#"
    val paint = remember {
        Paint().apply { isAntiAlias = true; textSize = 34f; typeface = Typeface.MONOSPACE; color = 0xFF2D7BFF.toInt() }
    }
    val lines = listOf("> boot darkx.core", "> scanning local network...", "> loading secure channel", "> ready")
    val shown = (progress.value * (lines.size + 0.4f)).toInt().coerceIn(0, lines.size)

    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(Brush.verticalGradient(listOf(DX.Navy, DX.Black)))
            // matrix-style falling glyphs
            columns.forEachIndexed { i, off ->
                val x = (i + 0.5f) / columns.size * size.width
                for (j in 0 until 14) {
                    val y = (((t + off + j * 0.045f) % 1f) * size.height)
                    paint.alpha = (255 * 0.22f * (1f - j / 14f)).toInt()
                    drawIntoCanvas { it.nativeCanvas.drawText(glyphs[(i * 7 + j * 3) % glyphs.length].toString(), x, y, paint) }
                }
            }
            // glowing particles
            particles.forEach { (px, py, sp) ->
                val y = ((py - t * sp) % 1f + 1f) % 1f
                val a = 0.25f + 0.5f * (0.5f + 0.5f * sin((t + px) * 6.28f))
                drawCircle(DX.Cyan.copy(alpha = a), radius = 2.5f + sp * 2f, center = Offset(px * size.width, y * size.height))
            }
            // scanning line
            val sy = t * size.height
            drawRect(
                Brush.verticalGradient(listOf(Color.Transparent, DX.Blue.copy(alpha = 0.25f)), startY = sy - 160f, endY = sy),
                topLeft = Offset(0f, sy - 160f), size = androidx.compose.ui.geometry.Size(size.width, 160f),
            )
            drawLine(
                Brush.horizontalGradient(listOf(Color.Transparent, DX.Cyan, Color.Transparent)),
                Offset(0f, sy), Offset(size.width, sy), strokeWidth = 3f,
            )
        }

        Column(
            Modifier.fillMaxSize().padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.size(110.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val c = center
                    val r = size.minDimension / 2.2f
                    val p = Path()
                    for (k in 0 until 6) {
                        val ang = Math.toRadians(60.0 * k - 90.0)
                        val pt = Offset(c.x + r * cos(ang).toFloat(), c.y + r * sin(ang).toFloat())
                        if (k == 0) p.moveTo(pt.x, pt.y) else p.lineTo(pt.x, pt.y)
                    }
                    p.close()
                    drawPath(p, DX.Cyan.copy(alpha = 0.25f), style = Stroke(width = 14f))
                    drawPath(p, DX.Cyan, style = Stroke(width = 4f))
                }
                Text("DX", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Black)
            }
            Spacer(Modifier.height(18.dp))
            Text("DarkX TECH", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold, letterSpacing = 4.sp)
            Spacer(Modifier.height(6.dp))
            Text(
                "Smart Control. Simplified.",
                color = DX.Cyan, fontSize = 15.sp,
                modifier = Modifier.alpha((progress.value * 2.5f - 0.4f).coerceIn(0f, 1f)),
            )
            Spacer(Modifier.height(28.dp))
            Column(Modifier.fillMaxWidth().height(90.dp)) {
                lines.take(shown).forEach {
                    Text(it, color = DX.Good, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
                }
            }
            Spacer(Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { progress.value },
                modifier = Modifier.fillMaxWidth(),
                color = DX.Blue, trackColor = Color(0x332D7BFF),
            )
        }
    }
}
