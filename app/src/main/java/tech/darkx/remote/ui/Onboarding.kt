package tech.darkx.remote.ui

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class Page(val title: String, val body: String)

private val pages = listOf(
    Page(
        "Same Wi-Fi, always",
        "Connect your Android phone and your Android TV / Google TV to the same Wi-Fi network. " +
            "DarkX Remote talks to your TV directly over your local network - no cloud, no account.",
    ),
    Page(
        "Find your TV",
        "DarkX Remote scans your local network for TVs (mDNS and SSDP/DIAL). " +
            "If your TV doesn't show up, you can connect with its IP address from Settings > Network on the TV.",
    ),
    Page(
        "Pair once, control forever",
        "The first time, your TV shows a 6-character code. Enter it in the app to pair securely. " +
            "Your TV is remembered and reconnects automatically on the same network.",
    ),
)

@Composable
fun OnboardingScreen(onDone: () -> Unit) {
    var index by rememberSaveable { mutableIntStateOf(0) }
    DXBackground {
        Column(Modifier.systemBarsPadding().padding(28.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Crossfade(index, label = "onb") { i ->
                Column(Modifier.fillMaxWidth().padding(top = 80.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("DarkX TECH", color = DX.Cyan, letterSpacing = 3.sp, fontSize = 13.sp)
                    Spacer(Modifier.height(24.dp))
                    GlassCard(Modifier.fillMaxWidth()) {
                        Text(pages[i].title, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Spacer(Modifier.height(12.dp))
                        Text(pages[i].body, fontSize = 16.sp, color = DX.Muted, lineHeight = 24.sp)
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pages.indices.forEach {
                        Box(Modifier.size(if (it == index) 22.dp else 8.dp, 8.dp).clip(CircleShape)
                            .background(if (it == index) DX.Blue else Color(0x442D7BFF)))
                    }
                }
                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = { if (index < pages.lastIndex) index++ else onDone() },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DX.Blue),
                ) { Text(if (index < pages.lastIndex) "Next" else "Get started", fontSize = 16.sp) }
                if (index < pages.lastIndex) {
                    Button(
                        onClick = onDone,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = DX.Muted),
                    ) { Text("Skip", textAlign = TextAlign.Center) }
                }
            }
        }
    }
}
