package at.lukas.fotoapp.daten

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Zugriff auf den Foto-Dienst auf dem Pi. [token] liefert das gespeicherte Token oder null. */
class FotoApi(
    private val basisUrl: String,
    private val token: suspend () -> String?,
    client: OkHttpClient = OkHttpClient(),
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val jsonTyp = "application/json".toMediaType()

    private val normal = client.newBuilder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    /** Großzügige Zeiten für Uploads großer Fotos über WLAN. */
    private val hochladen = client.newBuilder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(120, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .build()

    /** Kurzes Timeout für die Erreichbarkeitsprüfung. */
    private val schnell = client.newBuilder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(4, TimeUnit.SECONDS)
        .callTimeout(5, TimeUnit.SECONDS)
        .build()

    suspend fun gesundheit(): Gesundheit = holen(schnell, anfrage("/health", mitToken = false))

    suspend fun profile(): List<Profil> = holen(normal, anfrage("/profiles", mitToken = false))

    suspend fun koppeln(profil: String, geraetename: String, code: String): KopplungAntwort {
        val body = json.encodeToString(KopplungAnfrage(profil, geraetename, code)).toRequestBody(jsonTyp)
        val req = anfrage("/pair", mitToken = false).post(body)
        return holen(normal, req, beimKoppeln = true)
    }

    suspend fun ich(): Ich = holen(normal, anfrage("/me"))

    suspend fun fotos(offset: Int, limit: Int): FotoSeite =
        holen(normal, anfrage("/photos?offset=$offset&limit=$limit"))

    /** Für die Sicherung: liegt ein Foto mit diesem Inhalt schon auf dem Server? */
    suspend fun existiert(sha256: String): Existiert = holen(normal, anfrage("/photos/exists?sha256=$sha256"))

    /**
     * Lädt ein Foto hoch. [inhalt] wird beim Senden gelesen (nicht komplett im Speicher).
     * Antwort 201 = neu, 200 mit duplicate=true = war schon da.
     */
    suspend fun hochladen(dateiname: String, mime: String, takenAt: Long?, inhalt: RequestBody): Hochgeladen {
        val teile = MultipartBody.Builder().setType(MultipartBody.FORM)
            .addFormDataPart("file", dateiname, inhalt)
        if (takenAt != null && takenAt > 0) teile.addFormDataPart("takenAt", takenAt.toString())
        return holen(hochladen, anfrage("/photos").post(teile.build()))
    }

    /** URL eines Vorschaubilds (für den Bildlader, der das Token selbst anhängt). */
    fun vorschauUrl(id: Long, groesse: Int): String = "$basisUrl/photos/$id/thumb?size=$groesse"

    fun originalUrl(id: Long): String = "$basisUrl/photos/$id/original"

    private suspend fun anfrage(pfad: String, mitToken: Boolean = true): Request.Builder {
        val b = Request.Builder().url(basisUrl + pfad)
        if (mitToken) token()?.let { b.header("Authorization", "Bearer $it") }
        return b
    }

    private suspend inline fun <reified T> holen(
        client: OkHttpClient,
        anfrage: Request.Builder,
        beimKoppeln: Boolean = false,
    ): T = withContext(Dispatchers.IO) {
        val antwort: Response = try {
            client.newCall(anfrage.build()).execute()
        } catch (e: IOException) {
            throw ApiFehler.NichtErreichbar(e)
        }
        antwort.use {
            val text = it.body.string()
            if (!it.isSuccessful) {
                val meldung = runCatching { json.decodeFromString<ServerFehler>(text).error }.getOrDefault(text)
                throw ApiFehler.ausStatus(it.code, meldung, beimKoppeln)
            }
            json.decodeFromString<T>(text)
        }
    }
}
