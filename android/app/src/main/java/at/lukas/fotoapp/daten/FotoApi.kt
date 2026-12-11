package at.lukas.fotoapp.daten

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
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
