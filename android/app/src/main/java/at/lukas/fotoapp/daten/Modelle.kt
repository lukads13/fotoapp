package at.lukas.fotoapp.daten

import kotlinx.serialization.Serializable

// Spiegel der Server-Modelle (Repo fotodienst, Models.kt). Unbekannte Felder werden ignoriert.

@Serializable
data class Profil(val id: String, val name: String)

@Serializable
data class Foto(
    val id: Long,
    val owner: String,
    val filename: String,
    val takenAt: Long,
    val width: Int? = null,
    val height: Int? = null,
    val mime: String = "image/jpeg",
)

@Serializable
data class FotoSeite(val items: List<Foto>, val total: Int, val offset: Int, val limit: Int)

@Serializable
data class KopplungAnfrage(val profile: String, val deviceName: String, val code: String)

@Serializable
data class KopplungAntwort(val token: String, val profile: Profil, val deviceId: Long)

@Serializable
data class Ich(val profile: Profil, val deviceId: Long, val deviceName: String)

@Serializable
data class Gesundheit(val status: String, val version: String, val photos: Int)

@Serializable
data class Existiert(val exists: Boolean, val photoId: Long? = null)

@Serializable
data class Hochgeladen(val photo: Foto, val duplicate: Boolean)

@Serializable
data class ServerFehler(val error: String)
