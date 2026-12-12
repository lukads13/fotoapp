package at.lukas.fotoapp.sicherung

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import at.lukas.fotoapp.FotoAppKontext
import at.lukas.fotoapp.daten.ApiFehler

/**
 * Sichert alle noch nicht gesicherten Kamerabilder. Löscht nie etwas auf dem Server.
 * Läuft nur im WLAN (Bedingung beim Einplanen, siehe [Sicherung]).
 */
class SicherungsWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val k = FotoAppKontext.von(applicationContext)
        if (k.konto.token() == null) return Result.success() // nicht gekoppelt
        val db = SicherungsDb.von(applicationContext)
        val quelle = BildQuelle(applicationContext)

        try {
            k.api.gesundheit()
        } catch (e: ApiFehler.NichtErreichbar) {
            return Result.retry() // Tailscale aus: später erneut
        }

        val offen = SicherungsLogik.ausstehend(quelle.kamerabilder(), db.gesicherteIds())
        var fertig = 0
        for (bild in offen) {
            if (isStopped) break
            setProgress(workDataOf(FERTIG to fertig, GESAMT to offen.size))
            try {
                val uri = quelle.uri(bild)
                val hash = quelle.oeffnen(uri).use { SicherungsLogik.sha256(it) }
                val vorhanden = k.api.existiert(hash)
                val photoId = if (vorhanden.exists) {
                    vorhanden.photoId
                } else {
                    k.api.hochladen(bild.dateiname, bild.mime, bild.aufgenommen, quelle.inhalt(uri, bild.mime)).photo.id
                }
                db.merken(bild.mediaId, hash, photoId)
                fertig++
            } catch (e: ApiFehler.NichtGekoppelt) {
                return Result.failure()
            } catch (e: ApiFehler.NichtErreichbar) {
                return Result.retry()
            } catch (e: ApiFehler.Server) {
                // z. B. 415 bei einem kaputten Bild: überspringen, die anderen weiter sichern
                continue
            } catch (e: SecurityException) {
                return Result.failure() // Fotoberechtigung entzogen
            }
        }
        return Result.success(workDataOf(FERTIG to fertig, GESAMT to offen.size))
    }

    companion object {
        const val FERTIG = "fertig"
        const val GESAMT = "gesamt"
    }
}
