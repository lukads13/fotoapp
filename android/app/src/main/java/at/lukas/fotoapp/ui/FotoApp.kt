package at.lukas.fotoapp.ui

import android.app.Application
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import at.lukas.fotoapp.BuildConfig

@Composable
fun FotoApp() {
    val context = LocalContext.current
    val farben = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) dynamicLightColorScheme(context) else lightColorScheme()
    MaterialTheme(colorScheme = farben) {
        val vm: UpdateViewModel = viewModel {
            UpdateViewModel(context.applicationContext as Application)
        }
        val zustand by vm.zustand.collectAsStateWithLifecycle()

        LaunchedEffect(Unit) { vm.beimStart() }

        Scaffold { innen ->
            Column(
                modifier = Modifier.fillMaxSize().padding(innen).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text("Fotos", style = MaterialTheme.typography.headlineMedium)
                Text("Version ${BuildConfig.VERSION_NAME}")
                Button(onClick = vm::manuellSuchen, enabled = zustand !is UpdateZustand.Laeuft) {
                    Text("Nach Updates suchen")
                }
                when (val z = zustand) {
                    is UpdateZustand.Laeuft -> Text(z.text)
                    is UpdateZustand.Aktuell -> Text("Die App ist aktuell.")
                    is UpdateZustand.Fehler -> Text("Update-Suche fehlgeschlagen: ${z.text}")
                    else -> {}
                }
            }
        }

        val z = zustand
        if (z is UpdateZustand.Verfuegbar) {
            AlertDialog(
                onDismissRequest = vm::spaeter,
                title = { Text("Update ${z.update.versionName}") },
                text = { Text(z.update.hinweise.ifBlank { "Eine neue Version ist verfügbar." }) },
                confirmButton = { TextButton(onClick = vm::installieren) { Text("Installieren") } },
                dismissButton = { TextButton(onClick = vm::spaeter) { Text("Später") } },
            )
        }
        if (z is UpdateZustand.FreigabeNoetig) {
            AlertDialog(
                onDismissRequest = vm::spaeter,
                title = { Text("Freigabe nötig") },
                text = { Text("Erlaube einmalig, dass diese App Updates installieren darf. Danach erneut auf Installieren tippen.") },
                confirmButton = { TextButton(onClick = vm::freigabeOeffnen) { Text("Einstellungen öffnen") } },
                dismissButton = { TextButton(onClick = vm::spaeter) { Text("Später") } },
            )
        }
    }
}
