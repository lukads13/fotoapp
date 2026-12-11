package at.lukas.fotoapp.daten

/** Fehler beim Zugriff auf den Foto-Dienst, so aufbereitet, dass die Oberfläche sie erklären kann. */
sealed class ApiFehler(meldung: String) : Exception(meldung) {
    /** Server nicht erreichbar, meist weil Tailscale aus ist. */
    class NichtErreichbar(ursache: Throwable? = null) :
        ApiFehler("Der Heimserver ist nicht erreichbar.") { init { ursache?.let(::initCause) } }

    /** 401: Token ungültig oder Gerät entfernt, neu koppeln. */
    class NichtGekoppelt : ApiFehler("Dieses Gerät ist nicht mehr gekoppelt.")

    /** 403 beim Koppeln. */
    class FalscherCode : ApiFehler("Der Kopplungscode stimmt nicht.")

    class Server(val status: Int, text: String) : ApiFehler("Fehler vom Server ($status): $text")

    companion object {
        /** Übersetzt einen HTTP-Status (kein Erfolg) in einen ApiFehler. */
        fun ausStatus(status: Int, text: String, beimKoppeln: Boolean = false): ApiFehler = when {
            status == 401 -> NichtGekoppelt()
            status == 403 && beimKoppeln -> FalscherCode()
            status == 502 || status == 503 || status == 504 -> NichtErreichbar()
            else -> Server(status, text)
        }
    }
}
