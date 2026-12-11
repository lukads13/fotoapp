package at.lukas.fotoapp.ui

import android.app.Application
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import at.lukas.fotoapp.FotoAppKontext
import at.lukas.fotoapp.daten.ApiFehler
import at.lukas.fotoapp.daten.Profil
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EinrichtungZustand(
    val profile: List<Profil> = emptyList(),
    val gewaehlt: Profil? = null,
    val code: String = "",
    val laedt: Boolean = false,
    val nichtErreichbar: Boolean = false,
    val fehler: String? = null,
)

class EinrichtungViewModel(app: Application) : AndroidViewModel(app) {
    private val k = FotoAppKontext.von(app)
    private val _zustand = MutableStateFlow(EinrichtungZustand())
    val zustand: StateFlow<EinrichtungZustand> = _zustand

    init { profileLaden() }

    fun profileLaden() {
        viewModelScope.launch {
            _zustand.update { it.copy(laedt = true, fehler = null, nichtErreichbar = false) }
            try {
                val liste = k.api.profile()
                _zustand.update { it.copy(profile = liste, laedt = false) }
            } catch (e: ApiFehler.NichtErreichbar) {
                _zustand.update { it.copy(laedt = false, nichtErreichbar = true) }
            } catch (e: Exception) {
                _zustand.update { it.copy(laedt = false, fehler = e.message) }
            }
        }
    }

    fun waehlen(profil: Profil) = _zustand.update { it.copy(gewaehlt = profil, fehler = null) }

    fun zurueck() = _zustand.update { it.copy(gewaehlt = null, code = "", fehler = null) }

    fun codeAendern(code: String) = _zustand.update { it.copy(code = code, fehler = null) }

    /** Koppelt das Gerät. Bei Erfolg wird die Kopplung gespeichert; die App wechselt dann von selbst. */
    fun koppeln() {
        val z = _zustand.value
        val profil = z.gewaehlt ?: return
        if (z.code.isBlank()) return
        viewModelScope.launch {
            _zustand.update { it.copy(laedt = true, fehler = null, nichtErreichbar = false) }
            try {
                val antwort = k.api.koppeln(profil.id, geraetename(), z.code.trim())
                k.konto.speichern(antwort.profile, antwort.token)
                _zustand.update { it.copy(laedt = false, code = "") }
            } catch (e: ApiFehler.FalscherCode) {
                _zustand.update { it.copy(laedt = false, fehler = "Der Code stimmt nicht. Du findest ihn auf dem Pi in /srv/apps/.env (FOTO_PAIR_CODE).") }
            } catch (e: ApiFehler.NichtErreichbar) {
                _zustand.update { it.copy(laedt = false, nichtErreichbar = true) }
            } catch (e: Exception) {
                _zustand.update { it.copy(laedt = false, fehler = e.message) }
            }
        }
    }

    private fun geraetename(): String = "${Build.MANUFACTURER} ${Build.MODEL}".trim()
}
