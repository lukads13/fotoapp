package at.lukas.fotoapp.ui

import android.app.Application
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.paging.LoadState
import at.lukas.fotoapp.FotoAppKontext
import at.lukas.fotoapp.daten.ApiFehler
import at.lukas.fotoapp.daten.Profil
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

sealed interface Verbindung {
    data object Pruefe : Verbindung
    data class Verbunden(val anzahlFotos: Int) : Verbindung
    data object NichtErreichbar : Verbindung
    data class Fehler(val text: String) : Verbindung
}

class StartViewModel(app: Application) : AndroidViewModel(app) {
    private val k = FotoAppKontext.von(app)
    private val _verbindung = MutableStateFlow<Verbindung>(Verbindung.Pruefe)
    val verbindung: StateFlow<Verbindung> = _verbindung

    /** Prüft Erreichbarkeit und Kopplung. Bei 401 wird entkoppelt, die App zeigt dann die Einrichtung. */
    fun pruefen() {
        viewModelScope.launch {
            _verbindung.value = Verbindung.Pruefe
            _verbindung.value = try {
                val g = k.api.gesundheit()
                k.api.ich()
                Verbindung.Verbunden(g.photos)
            } catch (e: ApiFehler.NichtErreichbar) {
                Verbindung.NichtErreichbar
            } catch (e: ApiFehler.NichtGekoppelt) {
                k.konto.abmelden()
                Verbindung.Pruefe
            } catch (e: Exception) {
                Verbindung.Fehler(e.message ?: "unbekannter Fehler")
            }
        }
    }

    fun entkoppeln() {
        viewModelScope.launch { k.konto.abmelden() }
    }
}

/** Startseite nach der Kopplung: Fotoraster, Vollbild und Einstellungen. */
@Composable
fun Startseite(
    profil: Profil,
    updates: UpdateViewModel,
    modifier: Modifier = Modifier,
    vm: StartViewModel = viewModel(),
) {
    val v by vm.verbindung.collectAsStateWithLifecycle()
    LaunchedEffect(profil.id) { vm.pruefen() }

    val fotos = fotosLaden()
    var vollbild by rememberSaveable { mutableStateOf<Int?>(null) }
    var einstellungen by rememberSaveable { mutableStateOf(false) }

    // 401 beim Laden der Fotos: entkoppeln, die App zeigt dann die Einrichtung.
    val ladeFehler = (fotos.loadState.refresh as? LoadState.Error)?.error
    LaunchedEffect(ladeFehler) {
        if (ladeFehler is ApiFehler.NichtGekoppelt) vm.entkoppeln()
    }

    vollbild?.let { start ->
        Vollbild(fotos, start, onSchliessen = { vollbild = null })
        return
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Fotos von ${profil.name}", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            TextButton(onClick = {
                // Nach dem Schließen neu laden, damit gerade gesicherte Fotos erscheinen
                if (einstellungen) fotos.refresh()
                einstellungen = !einstellungen
            }) {
                Text(if (einstellungen) "Fertig" else "Einstellungen")
            }
        }

        if (einstellungen) {
            Column(
                Modifier.padding(16.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                SicherungBereich()
                UpdateBereich(updates)
            }
            return@Column
        }

        when {
            v == Verbindung.NichtErreichbar || ladeFehler is ApiFehler.NichtErreichbar ->
                NichtErreichbarHinweis(
                    onErneut = { vm.pruefen(); fotos.refresh() },
                    modifier = Modifier.padding(16.dp),
                )
            v is Verbindung.Fehler -> Text((v as Verbindung.Fehler).text, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp))
            ladeFehler != null -> Text(ladeFehler.message ?: "Fehler beim Laden", color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp))
            fotos.loadState.refresh is LoadState.Loading && fotos.itemCount == 0 ->
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            fotos.itemCount == 0 -> Text("Noch keine Fotos.", modifier = Modifier.padding(16.dp))
            else -> FotoRaster(fotos, onOeffnen = { vollbild = it })
        }
    }
}
