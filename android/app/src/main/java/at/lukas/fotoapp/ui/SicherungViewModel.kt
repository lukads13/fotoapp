package at.lukas.fotoapp.ui

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkInfo
import at.lukas.fotoapp.FotoAppKontext
import at.lukas.fotoapp.daten.ApiFehler
import at.lukas.fotoapp.sicherung.BildQuelle
import at.lukas.fotoapp.sicherung.Sicherung
import at.lukas.fotoapp.sicherung.SicherungsDb
import at.lukas.fotoapp.sicherung.SicherungsLogik
import at.lukas.fotoapp.sicherung.SicherungsWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SicherungStatus(
    val gesichert: Int = 0,
    val ausstehend: Int = 0,
    val zuletzt: Long? = null,
    val laeuft: Boolean = false,
    val fortschritt: String? = null,
)

class SicherungViewModel(app: Application) : AndroidViewModel(app) {
    private val k = FotoAppKontext.von(app)
    private val sicherung = Sicherung(app)
    private val db = SicherungsDb.von(app)
    private val quelle = BildQuelle(app)

    val aktiv: StateFlow<Boolean> = sicherung.aktiv.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val zaehler = MutableStateFlow(SicherungStatus())

    val status: StateFlow<SicherungStatus> = combine(zaehler, sicherung.lauf) { z, infos ->
        val info = infos.firstOrNull()
        val laeuft = info?.state == WorkInfo.State.RUNNING
        val fortschritt = if (laeuft) {
            val f = info!!.progress.getInt(SicherungsWorker.FERTIG, 0)
            val g = info.progress.getInt(SicherungsWorker.GESAMT, 0)
            if (g > 0) "Sichere $f von $g …" else "Sicherung läuft …"
        } else if (info?.state == WorkInfo.State.ENQUEUED) {
            "Wartet auf WLAN und Heimserver …"
        } else {
            null
        }
        z.copy(laeuft = laeuft, fortschritt = fortschritt)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, SicherungStatus())

    private val _manuell = MutableStateFlow<String?>(null)
    val manuell: StateFlow<String?> = _manuell

    init {
        viewModelScope.launch { sicherung.sicherstellen() }
        // Zähler neu berechnen, wenn ein Lauf endet
        viewModelScope.launch { sicherung.lauf.collect { zaehlen() } }
    }

    fun zaehlen() {
        viewModelScope.launch {
            val neu = withContext(Dispatchers.IO) {
                val gesichert = db.gesicherteIds()
                val offen = runCatching { SicherungsLogik.ausstehend(quelle.kamerabilder(), gesichert).size }
                    .getOrDefault(0) // ohne Berechtigung: 0
                SicherungStatus(gesichert = gesichert.size, ausstehend = offen, zuletzt = db.zuletzt())
            }
            zaehler.update { neu }
        }
    }

    fun setzen(an: Boolean) {
        viewModelScope.launch {
            sicherung.setzen(an)
            if (an) sicherung.jetzt()
        }
    }

    fun jetzt() = sicherung.jetzt()

    /** Vom Photo Picker gewählte Fotos sofort hochladen (auch ohne WLAN, weil bewusst ausgelöst). */
    fun hochladen(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            var neu = 0
            var schonDa = 0
            var fehler = 0
            uris.forEachIndexed { i, uri ->
                _manuell.value = "Lade ${i + 1} von ${uris.size} hoch …"
                try {
                    val (name, mime) = metadaten(uri)
                    if (mime !in SicherungsLogik.ERLAUBTE_TYPEN) { fehler++; return@forEachIndexed }
                    val hash = withContext(Dispatchers.IO) { quelle.oeffnen(uri).use { SicherungsLogik.sha256(it) } }
                    if (k.api.existiert(hash).exists) {
                        schonDa++
                    } else {
                        val r = k.api.hochladen(name, mime, null, quelle.inhalt(uri, mime))
                        if (r.duplicate) schonDa++ else neu++
                    }
                } catch (e: ApiFehler.NichtErreichbar) {
                    _manuell.value = "Heimserver nicht erreichbar. Ist Tailscale an?"
                    return@launch
                } catch (e: Exception) {
                    fehler++
                }
            }
            _manuell.value = buildString {
                append("$neu hochgeladen")
                if (schonDa > 0) append(", $schonDa waren schon da")
                if (fehler > 0) append(", $fehler übersprungen (nur JPG/PNG)")
                append(".")
            }
        }
    }

    private suspend fun metadaten(uri: Uri): Pair<String, String> = withContext(Dispatchers.IO) {
        val r = getApplication<Application>().contentResolver
        val mime = r.getType(uri) ?: "image/jpeg"
        val name = r.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        } ?: "foto.jpg"
        name to mime
    }
}
