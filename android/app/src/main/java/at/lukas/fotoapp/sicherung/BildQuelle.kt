package at.lukas.fotoapp.sicherung

import android.Manifest
import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody
import okio.BufferedSink
import okio.source
import java.io.InputStream

/** Liest Kamerabilder aus dem MediaStore. Nur die Bilder-Sammlung, Videos kommen hier nie vor. */
class BildQuelle(private val context: Context) {
    private val resolver: ContentResolver = context.contentResolver

    fun kamerabilder(): List<Bild> {
        val spalten = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.MIME_TYPE,
            MediaStore.Images.Media.RELATIVE_PATH,
            MediaStore.Images.Media.DATE_TAKEN,
        )
        val auswahl = "${MediaStore.Images.Media.RELATIVE_PATH} LIKE ? AND " +
            "${MediaStore.Images.Media.MIME_TYPE} IN (?, ?)"
        val werte = arrayOf("${SicherungsLogik.KAMERA_ORDNER}%", "image/jpeg", "image/png")
        val liste = mutableListOf<Bild>()
        resolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI, spalten, auswahl, werte,
            "${MediaStore.Images.Media.DATE_TAKEN} ASC",
        )?.use { c ->
            val id = c.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val name = c.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
            val mime = c.getColumnIndexOrThrow(MediaStore.Images.Media.MIME_TYPE)
            val pfad = c.getColumnIndexOrThrow(MediaStore.Images.Media.RELATIVE_PATH)
            val zeit = c.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_TAKEN)
            while (c.moveToNext()) {
                liste += Bild(
                    mediaId = c.getLong(id),
                    dateiname = c.getString(name) ?: "foto.jpg",
                    mime = c.getString(mime) ?: "",
                    relativerPfad = c.getString(pfad),
                    aufgenommen = if (c.isNull(zeit)) null else c.getLong(zeit),
                )
            }
        }
        return liste
    }

    /** Uri des Bildes; mit Standort-Freigabe die Originaldatei samt EXIF-Ortsdaten. */
    fun uri(bild: Bild): Uri {
        val uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, bild.mediaId)
        val ortErlaubt = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_MEDIA_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        return if (ortErlaubt) MediaStore.setRequireOriginal(uri) else uri
    }

    fun oeffnen(uri: Uri): InputStream =
        resolver.openInputStream(uri) ?: error("Bild nicht lesbar: $uri")

    /** Request-Body, der die Datei erst beim Senden liest. */
    fun inhalt(uri: Uri, mime: String): RequestBody = object : RequestBody() {
        override fun contentType(): MediaType? = mime.toMediaTypeOrNull()
        override fun writeTo(sink: BufferedSink) {
            oeffnen(uri).source().use { sink.writeAll(it) }
        }
    }
}
