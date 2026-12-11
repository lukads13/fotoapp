package at.lukas.fotoapp

import android.content.Context
import at.lukas.fotoapp.daten.FotoApi
import at.lukas.fotoapp.daten.Konto
import coil3.ImageLoader
import coil3.disk.DiskCache
import coil3.disk.directory
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient

/** Einfache Verdrahtung der App-weiten Objekte (ohne DI-Bibliothek). */
class FotoAppKontext private constructor(context: Context) {
    val konto = Konto(context)
    val api = FotoApi(BuildConfig.SERVER_URL, token = { konto.token() })

    /** HTTP-Client für Bilder: hängt das Token an jede Anfrage an den Heimserver. */
    private val bildClient = OkHttpClient.Builder()
        .addInterceptor { kette ->
            val anfrage = kette.request()
            val token = if (anfrage.url.toString().startsWith(BuildConfig.SERVER_URL)) {
                runBlocking { konto.token() }
            } else {
                null
            }
            kette.proceed(
                if (token == null) anfrage
                else anfrage.newBuilder().header("Authorization", "Bearer $token").build(),
            )
        }
        .build()

    /** Bildlader mit Platten-Cache, damit Vorschaubilder nicht jedes Mal neu geladen werden. */
    val bildLader: ImageLoader = ImageLoader.Builder(context)
        .components { add(OkHttpNetworkFetcherFactory(callFactory = { bildClient })) }
        .diskCache {
            DiskCache.Builder()
                .directory(context.cacheDir.resolve("bilder"))
                .maxSizeBytes(512L * 1024 * 1024)
                .build()
        }
        .build()

    companion object {
        @Volatile private var instanz: FotoAppKontext? = null

        fun von(context: Context): FotoAppKontext =
            instanz ?: synchronized(this) {
                instanz ?: FotoAppKontext(context.applicationContext).also { instanz = it }
            }
    }
}
