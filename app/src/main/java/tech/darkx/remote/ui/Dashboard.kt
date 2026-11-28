package tech.darkx.remote.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tech.darkx.remote.data.LinkState
import tech.darkx.remote.data.TvDevice
import tech.darkx.remote.vm.MainViewModel
import tech.darkx.remote.vm.UiState

@Composable
fun DashboardScreen(state: UiState, vm: MainViewModel, onHelp: () -> Unit) {
    var showManual by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<TvDevice?>(null) }

    DXBackground {
        LazyColumn(
            Modifier.systemBarsPadding(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("DarkX Remote", fontSize = 26.sp, fontWeight = FontWeight.Bold)
                        Text("Smart Control. Simplified.", color = DX.Cyan, fontSize = 13.sp)
                    }
                    IconButton(onClick = onHelp) { Icon(Icons.Filled.Info, "Troubleshooting", tint = DX.Muted) }
                }
            }
            if (!state.wifiOk) item {
                GlassCard(Modifier.fillMaxWidth()) {
                    Text("Not on Wi-Fi", color = DX.Warn, fontWeight = FontWeight.SemiBold)
                    Text("Connect to the same Wi-Fi network as your TV, then scan again.", color = DX.Muted, fontSize = 14.sp)
                }
            }

            item { SectionTitle("Saved TVs") }
            if (state.saved.isEmpty()) item {
                Text("No paired TVs yet. Scan below or add one by IP address.", color = DX.Muted, fontSize = 14.sp)
            }
            items(state.saved, key = { "s" + it.host }) { d ->
                SavedCard(d, state.links[d.host] ?: LinkState.UNKNOWN,
                    onReconnect = { vm.checkOne(d) },
                    onRepair = { vm.startPairing(d) },
                    onRename = { renaming = d },
                    onRemove = { vm.remove(d) })
            }

            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    SectionTitle("Nearby TVs", Modifier.weight(1f))
                    if (state.scanning) CircularProgressIndicator(Modifier.height(20.dp).width(20.dp), color = DX.Cyan, strokeWidth = 2.dp)
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { if (state.scanning) vm.stopScan() else vm.startScan() },
                        colors = ButtonDefaults.buttonColors(containerColor = DX.Blue),
                    ) {
                        Icon(Icons.Filled.Search, null); Spacer(Modifier.width(8.dp))
                        Text(if (state.scanning) "Stop" else "Scan network")
                    }
                    OutlinedButton(onClick = { showManual = true }) {
                        Icon(Icons.Filled.Add, null); Spacer(Modifier.width(8.dp)); Text("Add by IP")
                    }
                }
            }
            if (!state.scanning && state.discovered.isEmpty()) item {
                Text("Tap \"Scan network\" to find TVs. Results appear here.", color = DX.Muted, fontSize = 14.sp)
            }
            items(state.discovered, key = { "d" + it.host }) { d ->
                val paired = state.saved.any { it.host == d.host }
                GlassCard(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(d.name, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                            Text("${d.host}  -  ${d.type}", color = DX.Muted, fontSize = 13.sp)
                            Text(if (paired) "Paired" else "Not paired", color = if (paired) DX.Good else DX.Warn, fontSize = 13.sp)
                        }
                        if (!paired) Button(onClick = { vm.startPairing(d) }, colors = ButtonDefaults.buttonColors(containerColor = DX.Blue)) { Text("Pair") }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showManual) ManualIpDialog(onDismiss = { showManual = false }, onConnect = { showManual = false; vm.addManual(it) })
    renaming?.let { d -> RenameDialog(d, onDismiss = { renaming = null }, onSave = { renaming = null; vm.rename(d, it) }) }
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) =
    Text(text, modifier = modifier, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)

@Composable
private fun SavedCard(
    d: TvDevice, link: LinkState,
    onReconnect: () -> Unit, onRepair: () -> Unit, onRename: () -> Unit, onRemove: () -> Unit,
) {
    val (label, color) = when (link) {
        LinkState.READY -> "Connected - TV is ready" to DX.Good
        LinkState.CHECKING -> "Connecting..." to DX.Cyan
        LinkState.NEEDS_PAIRING -> "Reachable, but needs pairing again" to DX.Warn
        LinkState.OFFLINE -> "Offline - TV off or on another network" to DX.Bad
        LinkState.UNKNOWN -> "Not checked yet" to DX.Muted
    }
    GlassCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(d.name, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                Text("${d.host}  -  ${d.type}", color = DX.Muted, fontSize = 13.sp)
                Text(label, color = color, fontSize = 13.sp)
            }
            IconButton(onClick = onReconnect) { Icon(Icons.Filled.Refresh, "Reconnect", tint = DX.Cyan) }
            IconButton(onClick = onRename) { Icon(Icons.Filled.Edit, "Rename", tint = DX.Muted) }
            IconButton(onClick = onRemove) { Icon(Icons.Filled.Delete, "Remove", tint = DX.Bad) }
        }
        if (link == LinkState.NEEDS_PAIRING) {
            TextButton(onClick = onRepair) { Text("Pair again", color = DX.Cyan) }
        }
    }
}

@Composable
private fun ManualIpDialog(onDismiss: () -> Unit, onConnect: (String) -> Unit) {
    var ip by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add TV by IP address") },
        text = {
            Column {
                Text("Find it on the TV under Settings > Network. Phone and TV must be on the same Wi-Fi.", fontSize = 13.sp, color = DX.Muted)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(ip, { ip = it }, singleLine = true, label = { Text("e.g. 192.168.1.50") })
            }
        },
        confirmButton = { TextButton(onClick = { onConnect(ip) }) { Text("Start pairing") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun RenameDialog(d: TvDevice, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var name by remember { mutableStateOf(d.name) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rename TV") },
        text = { OutlinedTextField(name, { name = it }, singleLine = true) },
        confirmButton = { TextButton(onClick = { onSave(name) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
