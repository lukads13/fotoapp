package at.lukas.fotoapp.ui

import android.os.Build
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import at.lukas.fotoapp.FotoAppKontext
import at.lukas.fotoapp.daten.Kopplung
import at.lukas.fotoapp.daten.Profil

/** Wurzel der App: ohne Kopplung die Einrichtung, sonst die Startseite. */
@Composable
fun FotoApp() {
    val context = LocalContext.current
    val farben = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) dynamicLightColorScheme(context) else lightColorScheme()
    MaterialTheme(colorScheme = farben) {
        val konto = FotoAppKontext.von(context).konto
        // Startwert "unbekannt", damit nicht kurz die Einrichtung aufblitzt.
        val kopplung by konto.kopplung.collectAsState(initial = UNBEKANNT)

        val updates: UpdateViewModel = viewModel()
        LaunchedEffect(Unit) { updates.beimStart() }

        Scaffold { innen ->
            val m = Modifier.padding(innen)
            when (val k = kopplung) {
                UNBEKANNT -> {}
                null -> Einrichtung(m)
                else -> Startseite(k.profil, updates, m)
            }
        }
        UpdateDialoge(updates)
    }
}

private val UNBEKANNT = Kopplung(Profil("", ""), "")
