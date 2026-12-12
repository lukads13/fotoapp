package at.lukas.fotoapp.sicherung

import java.io.InputStream
import java.security.MessageDigest

/** Ein Bild aus dem MediaStore. */
data class Bild(
    val mediaId: Long,
    val dateiname: String,
    val mime: String,
    val relativerPfad: String?,
    val aufgenommen: Long?,
)

/** Reine Logik der Sicherung, ohne Android – darum gut testbar. */
object SicherungsLogik {
    /** Nur diese Typen kann der Server; Videos und HEIC bewusst nicht. */
    val ERLAUBTE_TYPEN = setOf("image/jpeg", "image/png")

    /** Kamera-Ordner der Pixel- und der meisten anderen Handys. */
    const val KAMERA_ORDNER = "DCIM/Camera/"

    fun istKamerabild(bild: Bild): Boolean =
        bild.mime.lowercase() in ERLAUBTE_TYPEN &&
            (bild.relativerPfad ?: "").startsWith(KAMERA_ORDNER, ignoreCase = true)

    /** Kamerabilder, die noch nicht gesichert sind, älteste zuerst. */
    fun ausstehend(alle: List<Bild>, gesichert: Set<Long>): List<Bild> =
        alle.filter { istKamerabild(it) && it.mediaId !in gesichert }
            .sortedBy { it.aufgenommen ?: Long.MAX_VALUE }

    fun sha256(ein: InputStream): String {
        val md = MessageDigest.getInstance("SHA-256")
        val puffer = ByteArray(64 * 1024)
        while (true) {
            val n = ein.read(puffer)
            if (n < 0) break
            md.update(puffer, 0, n)
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }
}
