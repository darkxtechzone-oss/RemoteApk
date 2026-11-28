package tech.darkx.remote.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tech.darkx.remote.vm.MainViewModel
import tech.darkx.remote.vm.PairPhase
import tech.darkx.remote.vm.PairingUi

@Composable
fun PairingScreen(ui: PairingUi, vm: MainViewModel) {
    var code by remember { mutableStateOf("") }
    DXBackground {
        Column(
            Modifier.fillMaxSize().systemBarsPadding().padding(24.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            GlassCard(Modifier.fillMaxWidth()) {
                Text("Pair with ${ui.device.name}", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text(ui.device.host, color = DX.Muted, fontSize = 13.sp)
                Spacer(Modifier.height(18.dp))

                when (ui.phase) {
                    PairPhase.CONNECTING -> Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.height(22.dp), color = DX.Cyan, strokeWidth = 2.dp)
                        Text("  Contacting TV - a code will appear on its screen...", color = DX.Muted)
                    }
                    PairPhase.ENTER_CODE, PairPhase.VERIFYING -> {
                        Text("Enter the 6-character code shown on your TV.", color = DX.Muted)
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = code,
                            onValueChange = { v -> code = v.uppercase().filter { it in "0123456789ABCDEF" }.take(6) },
                            singleLine = true,
                            enabled = ui.phase == PairPhase.ENTER_CODE,
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 28.sp, fontFamily = FontFamily.Monospace, letterSpacing = 6.sp),
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        ui.error?.let { Text(it, color = DX.Bad, fontSize = 14.sp, modifier = Modifier.padding(top = 8.dp)) }
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = { vm.submitCode(code) },
                            enabled = code.length == 6 && ui.phase == PairPhase.ENTER_CODE,
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = DX.Blue),
                        ) { Text(if (ui.phase == PairPhase.VERIFYING) "Verifying..." else "Pair") }
                    }
                    PairPhase.FAILED -> {
                        Text(ui.error ?: "Pairing failed.", color = DX.Bad)
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = { code = ""; vm.startPairing(ui.device) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = DX.Blue),
                        ) { Text("Try again") }
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(onClick = { vm.cancelPairing() }, modifier = Modifier.fillMaxWidth()) { Text("Cancel") }
            }
        }
    }
}
