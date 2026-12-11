package at.lukas.fotoapp.daten

import org.junit.Assert.assertTrue
import org.junit.Test

class ApiFehlerTest {
    @Test
    fun status401HeisstNeuKoppeln() {
        assertTrue(ApiFehler.ausStatus(401, "x") is ApiFehler.NichtGekoppelt)
    }

    @Test
    fun status403BeimKoppelnHeisstFalscherCode() {
        assertTrue(ApiFehler.ausStatus(403, "x", beimKoppeln = true) is ApiFehler.FalscherCode)
        assertTrue(ApiFehler.ausStatus(403, "x") is ApiFehler.Server)
    }

    @Test
    fun gatewayFehlerHeisstNichtErreichbar() {
        assertTrue(ApiFehler.ausStatus(502, "x") is ApiFehler.NichtErreichbar)
    }
}
