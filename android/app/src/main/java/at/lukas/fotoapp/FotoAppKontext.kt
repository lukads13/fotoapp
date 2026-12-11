package at.lukas.fotoapp

import android.content.Context
import at.lukas.fotoapp.daten.FotoApi
import at.lukas.fotoapp.daten.Konto

/** Einfache Verdrahtung der App-weiten Objekte (ohne DI-Bibliothek). */
class FotoAppKontext private constructor(context: Context) {
    val konto = Konto(context)
    val api = FotoApi(BuildConfig.SERVER_URL, token = { konto.token() })

    companion object {
        @Volatile private var instanz: FotoAppKontext? = null

        fun von(context: Context): FotoAppKontext =
            instanz ?: synchronized(this) {
                instanz ?: FotoAppKontext(context.applicationContext).also { instanz = it }
            }
    }
}
