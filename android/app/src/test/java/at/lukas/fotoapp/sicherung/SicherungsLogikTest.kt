package at.lukas.fotoapp.sicherung

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SicherungsLogikTest {
    private fun bild(id: Long, mime: String = "image/jpeg", pfad: String? = "DCIM/Camera/", zeit: Long? = id) =
        Bild(id, "PXL_$id.jpg", mime, pfad, zeit)

    @Test
    fun nurJpgUndPngAusDemKameraOrdner() {
        assertTrue(SicherungsLogik.istKamerabild(bild(1)))
        assertTrue(SicherungsLogik.istKamerabild(bild(2, mime = "image/png")))
        assertFalse(SicherungsLogik.istKamerabild(bild(3, mime = "video/mp4")))
        assertFalse(SicherungsLogik.istKamerabild(bild(4, mime = "image/heic")))
        assertFalse(SicherungsLogik.istKamerabild(bild(5, pfad = "Pictures/Screenshots/")))
        assertFalse(SicherungsLogik.istKamerabild(bild(6, pfad = null)))
    }

    @Test
    fun ausstehendLaesstGesicherteWegUndSortiertAeltesteZuerst() {
        val alle = listOf(bild(3), bild(1), bild(2), bild(4, mime = "video/mp4"))
        val r = SicherungsLogik.ausstehend(alle, gesichert = setOf(2L))
        assertEquals(listOf(1L, 3L), r.map { it.mediaId })
    }

    @Test
    fun sha256WieErwartet() {
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            SicherungsLogik.sha256("abc".byteInputStream()),
        )
    }
}
