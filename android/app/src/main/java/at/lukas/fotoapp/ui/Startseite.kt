package at.lukas.fotoapp.ui

import android.app.Application
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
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
}

/** Startseite nach der Kopplung. Das Fotoraster kommt in einem späteren Schritt hierher. */
@Composable
fun Startseite(
    profil: Profil,
    updates: UpdateViewModel,
    modifier: Modifier = Modifier,
    vm: StartViewModel = viewModel(),
) {
    val v by vm.verbindung.collectAsStateWithLifecycle()
    LaunchedEffect(profil.id) { vm.pruefen() }

    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Fotos von ${profil.name}", style = MaterialTheme.typography.headlineMedium)
        when (val z = v) {
            Verbindung.Pruefe -> CircularProgressIndicator()
            is Verbindung.Verbunden -> Text("Mit dem Heimserver verbunden.")
            Verbindung.NichtErreichbar -> NichtErreichbarHinweis(onErneut = vm::pruefen)
            is Verbindung.Fehler -> Text(z.text, color = MaterialTheme.colorScheme.error)
        }
        UpdateBereich(updates)
    }
}
