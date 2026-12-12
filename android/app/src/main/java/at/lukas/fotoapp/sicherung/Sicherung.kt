package at.lukas.fotoapp.sicherung

import android.content.Context
import android.provider.MediaStore
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.concurrent.TimeUnit

private val Context.sicherungsEinstellungen by preferencesDataStore(name = "sicherung")
private val AKTIV = booleanPreferencesKey("aktiv")

/** Ein- und Ausschalten der automatischen Sicherung und Einplanen der Läufe. */
class Sicherung(private val context: Context) {
    private val wm = WorkManager.getInstance(context)

    val aktiv: Flow<Boolean> = context.sicherungsEinstellungen.data.map { it[AKTIV] ?: false }

    /** Status des zuletzt laufenden oder gelaufenen Sicherungsauftrags. */
    val lauf: Flow<List<WorkInfo>> = wm.getWorkInfosForUniqueWorkFlow(JETZT)

    suspend fun setzen(an: Boolean) {
        context.sicherungsEinstellungen.edit { it[AKTIV] = an }
        if (an) einplanen() else {
            wm.cancelUniqueWork(PERIODISCH)
            wm.cancelUniqueWork(NEUE_FOTOS)
        }
    }

    /** Beim App-Start aufrufen: plant neu ein, falls eingeschaltet (z. B. nach einem Update). */
    suspend fun sicherstellen() {
        if (aktiv.first()) einplanen()
    }

    /** Sofort sichern (sobald WLAN da ist). */
    fun jetzt() {
        val auftrag = OneTimeWorkRequestBuilder<SicherungsWorker>()
            .setConstraints(nurWlan().build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.MINUTES)
            .build()
        wm.enqueueUniqueWork(JETZT, ExistingWorkPolicy.KEEP, auftrag)
    }

    private fun einplanen() {
        val periodisch = PeriodicWorkRequestBuilder<SicherungsWorker>(1, TimeUnit.HOURS)
            .setConstraints(nurWlan().build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.MINUTES)
            .build()
        wm.enqueueUniquePeriodicWork(PERIODISCH, ExistingPeriodicWorkPolicy.KEEP, periodisch)
        neueFotosBeobachten(ExistingWorkPolicy.KEEP)
    }

    /** Startet, sobald sich etwas in den Bildern ändert (neues Kamerafoto). Danach erneut einplanen. */
    fun neueFotosBeobachten(regel: ExistingWorkPolicy) {
        val auftrag = OneTimeWorkRequestBuilder<NeueFotosWorker>()
            .setConstraints(
                nurWlan()
                    .addContentUriTrigger(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, true)
                    .setTriggerContentUpdateDelay(30, TimeUnit.SECONDS)
                    .build(),
            )
            .build()
        wm.enqueueUniqueWork(NEUE_FOTOS, regel, auftrag)
    }

    private fun nurWlan() = Constraints.Builder().setRequiredNetworkType(NetworkType.UNMETERED)

    companion object {
        const val PERIODISCH = "sicherung-periodisch"
        const val NEUE_FOTOS = "sicherung-neue-fotos"
        const val JETZT = "sicherung-jetzt"
    }
}

/** Wird bei neuen Fotos ausgelöst: sichert und beobachtet dann weiter. */
class NeueFotosWorker(context: Context, params: androidx.work.WorkerParameters) :
    androidx.work.CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val s = Sicherung(applicationContext)
        if (!s.aktiv.first()) return Result.success()
        s.jetzt()
        // Läuft gerade selbst unter diesem Namen: anhängen, damit es nach diesem Lauf weiter beobachtet.
        s.neueFotosBeobachten(ExistingWorkPolicy.APPEND_OR_REPLACE)
        return Result.success()
    }
}
