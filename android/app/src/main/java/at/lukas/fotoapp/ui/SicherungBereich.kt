package at.lukas.fotoapp.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.text.format.DateUtils
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

/** Welche Fotoberechtigung hat die App? */
private enum class Zugriff { VOLL, TEILWEISE, KEINER }

private fun bildBerechtigungen(): Array<String> = when {
    Build.VERSION.SDK_INT >= 34 -> arrayOf(
        Manifest.permission.READ_MEDIA_IMAGES,
        Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
        Manifest.permission.ACCESS_MEDIA_LOCATION,
    )
    Build.VERSION.SDK_INT >= 33 -> arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.ACCESS_MEDIA_LOCATION)
    else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.ACCESS_MEDIA_LOCATION)
}

private fun zugriff(context: Context): Zugriff {
    fun hat(p: String) = ContextCompat.checkSelfPermission(context, p) == PackageManager.PERMISSION_GRANTED
    val voll = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_IMAGES else Manifest.permission.READ_EXTERNAL_STORAGE
    return when {
        hat(voll) -> Zugriff.VOLL
        Build.VERSION.SDK_INT >= 34 && hat(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) -> Zugriff.TEILWEISE
        else -> Zugriff.KEINER
    }
}

/** Einstellungen der Sicherung: Schalter, Status, manuelles Hochladen. */
@Composable
fun SicherungBereich(vm: SicherungViewModel = viewModel()) {
    val context = LocalContext.current
    val aktiv by vm.aktiv.collectAsStateWithLifecycle()
    val status by vm.status.collectAsStateWithLifecycle()
    val manuell by vm.manuell.collectAsStateWithLifecycle()
    var zugriff by remember { mutableStateOf(zugriff(context)) }

    val berechtigung = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        zugriff = zugriff(context)
        if (zugriff != Zugriff.KEINER) vm.setzen(true)
        vm.zaehlen()
    }
    val auswahl = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia()) { uris ->
        vm.hochladen(uris)
    }

    LaunchedEffect(Unit) { vm.zaehlen() }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Sicherung", style = MaterialTheme.typography.titleMedium)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Automatisch sichern")
                Text(
                    "Neue Kamerafotos nur im WLAN auf den Heimserver. Videos nie.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Switch(
                checked = aktiv,
                onCheckedChange = { an ->
                    if (an && zugriff == Zugriff.KEINER) berechtigung.launch(bildBerechtigungen())
                    else vm.setzen(an)
                },
            )
        }
        if (zugriff == Zugriff.TEILWEISE) {
            Text(
                "Die App darf nur ausgewählte Fotos sehen. Für die automatische Sicherung in den " +
                    "App-Einstellungen unter Berechtigungen → Fotos und Videos „Alle zulassen“ wählen.",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        if (aktiv || status.gesichert > 0) {
            Text("Gesichert: ${status.gesichert} · Ausstehend: ${status.ausstehend}")
            status.zuletzt?.let {
                Text("Zuletzt gesichert: ${DateUtils.getRelativeTimeSpanString(it)}")
            }
            status.fortschritt?.let { Text(it) }
            if (aktiv) {
                OutlinedButton(onClick = vm::jetzt, enabled = !status.laeuft) { Text("Jetzt sichern") }
            }
        }
        OutlinedButton(onClick = {
            auswahl.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }) { Text("Fotos auswählen und hochladen") }
        manuell?.let { Text(it) }
    }
}
