package tech.darkx.remote.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val topics = listOf(
    "Wi-Fi requirements" to "Phone and TV must be on the same Wi-Fi network and the same subnet (for example both 192.168.1.x). " +
        "A TV on Ethernet works if its router bridges Ethernet and Wi-Fi. Mobile data cannot reach your TV.",
    "Network isolation" to "Guest networks, \"AP / client isolation\" and some mesh or hotel/campus Wi-Fi block devices from seeing each other. " +
        "Turn isolation off or use the main network. VPNs on the phone can also block local traffic - pause them.",
    "TV not found" to "Make sure the TV is on (not deep standby) and that \"Android TV Remote Service\" is up to date in the Play Store on the TV. " +
        "Scan again, or use Add by IP (TV: Settings > Network & Internet > your network > IP address).",
    "No pairing code appears" to "The TV may not support the Android TV Remote v2 service (older Android TV, some Fire TV, Roku, Samsung and LG sets). " +
        "Only Android TV / Google TV devices are supported. Restart the TV and try pairing again.",
    "Code rejected" to "The code is 6 characters, digits 0-9 and letters A-F. Pairing codes expire - if it keeps failing, cancel and start pairing again to get a fresh code.",
    "Shows \"needs pairing again\"" to "The TV forgot this phone (factory reset, or remote service data cleared). Tap Pair again on the saved TV.",
    "Offline" to "The TV is off, asleep, or on a different network, or its IP address changed. Turn the TV on and tap Reconnect, " +
        "or remove it and add it again. A DHCP reservation in your router keeps the IP stable.",
    "Privacy" to "DarkX Remote only talks to the TV you pick, on your local network. Nothing is sent to the internet.",
)

@Composable
fun TroubleshootScreen(onBack: () -> Unit) {
    DXBackground {
        Column(Modifier.systemBarsPadding().verticalScroll(rememberScrollState()).padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Back") }
                Text("Troubleshooting", fontSize = 24.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(12.dp))
            topics.forEach { (title, body) ->
                GlassCard(Modifier.fillMaxWidth()) {
                    Text(title, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = DX.Cyan)
                    Spacer(Modifier.height(6.dp))
                    Text(body, color = DX.Muted, fontSize = 14.sp, lineHeight = 21.sp)
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}
