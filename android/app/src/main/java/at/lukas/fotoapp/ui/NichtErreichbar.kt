package at.lukas.fotoapp.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import at.lukas.fotoapp.daten.Tailscale

/** Hinweis, wenn der Heimserver nicht erreichbar ist (meist: Tailscale aus). */
@Composable
fun NichtErreichbarHinweis(onErneut: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Card(modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Heimserver nicht erreichbar", style = MaterialTheme.typography.titleMedium)
            Text(
                "Ist Tailscale eingeschaltet? Tipp: In den Android-Einstellungen unter " +
                    "Netzwerk → VPN → Tailscale „Durchgehend aktives VPN“ einschalten, dann klappt es immer.",
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { Tailscale.oeffnen(context) }) { Text("Tailscale öffnen") }
                OutlinedButton(onClick = onErneut) { Text("Erneut versuchen") }
            }
        }
    }
}
