package at.lukas.fotoapp.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

/** Ersteinrichtung: Profil wählen, Kopplungscode eingeben. */
@Composable
fun Einrichtung(modifier: Modifier = Modifier, vm: EinrichtungViewModel = viewModel()) {
    val z by vm.zustand.collectAsStateWithLifecycle()

    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Einrichtung", style = MaterialTheme.typography.headlineMedium)

        if (z.nichtErreichbar) {
            NichtErreichbarHinweis(onErneut = vm::profileLaden)
            return@Column
        }

        val gewaehlt = z.gewaehlt
        if (gewaehlt == null) {
            Text("Wer benutzt dieses Handy?")
            if (z.laedt) CircularProgressIndicator()
            z.profile.forEach { profil ->
                OutlinedButton(onClick = { vm.waehlen(profil) }, modifier = Modifier.fillMaxWidth()) {
                    Text(profil.name)
                }
            }
        } else {
            Text("Profil: ${gewaehlt.name}")
            Text("Gib den Kopplungscode ein. Er steht auf dem Pi in /srv/apps/.env.")
            OutlinedTextField(
                value = z.code,
                onValueChange = vm::codeAendern,
                label = { Text("Kopplungscode") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { vm.koppeln() }),
                modifier = Modifier.fillMaxWidth(),
            )
            Button(onClick = vm::koppeln, enabled = !z.laedt && z.code.isNotBlank()) {
                Text("Koppeln")
            }
            if (z.laedt) CircularProgressIndicator()
            TextButton(onClick = vm::zurueck) { Text("Anderes Profil") }
        }

        z.fehler?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    }
}
