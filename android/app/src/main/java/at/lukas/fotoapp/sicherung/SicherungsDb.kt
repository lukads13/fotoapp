package at.lukas.fotoapp.sicherung

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/** Merkt sich, welche MediaStore-Bilder schon gesichert sind (mit Inhalts-Hash und Server-ID). */
class SicherungsDb(context: Context) : SQLiteOpenHelper(context, "sicherung.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE gesichert (
                media_id INTEGER PRIMARY KEY,
                sha256 TEXT NOT NULL,
                photo_id INTEGER,
                gesichert_am INTEGER NOT NULL
            )""",
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, alt: Int, neu: Int) = Unit

    fun merken(mediaId: Long, sha256: String, photoId: Long?) {
        val werte = ContentValues().apply {
            put("media_id", mediaId)
            put("sha256", sha256)
            put("photo_id", photoId)
            put("gesichert_am", System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict("gesichert", null, werte, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun gesicherteIds(): Set<Long> =
        readableDatabase.rawQuery("SELECT media_id FROM gesichert", null).use { c ->
            buildSet { while (c.moveToNext()) add(c.getLong(0)) }
        }

    /** Zeitpunkt der letzten Sicherung oder null. */
    fun zuletzt(): Long? =
        readableDatabase.rawQuery("SELECT MAX(gesichert_am) FROM gesichert", null).use { c ->
            if (c.moveToFirst() && !c.isNull(0)) c.getLong(0) else null
        }

    companion object {
        @Volatile private var instanz: SicherungsDb? = null
        fun von(context: Context): SicherungsDb =
            instanz ?: synchronized(this) {
                instanz ?: SicherungsDb(context.applicationContext).also { instanz = it }
            }
    }
}
