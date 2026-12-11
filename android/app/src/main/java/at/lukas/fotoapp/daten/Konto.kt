package at.lukas.fotoapp.daten

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private val Context.kontoDaten by preferencesDataStore(name = "konto")
private val TOKEN = stringPreferencesKey("token_verschluesselt")
private val PROFIL_ID = stringPreferencesKey("profil_id")
private val PROFIL_NAME = stringPreferencesKey("profil_name")

/** Gekoppeltes Profil dieses Geräts. */
data class Kopplung(val profil: Profil, val token: String)

/**
 * Speichert die Kopplung. Das Token liegt mit einem Schlüssel aus dem Android Keystore
 * verschlüsselt (AES-GCM) im DataStore; der Schlüssel verlässt das Gerät nie.
 */
class Konto(private val context: Context) {

    val kopplung: Flow<Kopplung?> = context.kontoDaten.data.map { p ->
        val id = p[PROFIL_ID] ?: return@map null
        val verschluesselt = p[TOKEN] ?: return@map null
        val token = runCatching { entschluesseln(verschluesselt) }.getOrNull() ?: return@map null
        Kopplung(Profil(id, p[PROFIL_NAME] ?: id), token)
    }

    suspend fun token(): String? = kopplung.first()?.token

    suspend fun speichern(profil: Profil, token: String) {
        val verschluesselt = verschluesseln(token)
        context.kontoDaten.edit {
            it[PROFIL_ID] = profil.id
            it[PROFIL_NAME] = profil.name
            it[TOKEN] = verschluesselt
        }
    }

    suspend fun abmelden() {
        context.kontoDaten.edit { it.clear() }
    }

    private fun schluessel(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return gen.generateKey()
    }

    private fun verschluesseln(klartext: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, schluessel()) }
        val daten = cipher.iv + cipher.doFinal(klartext.toByteArray())
        return Base64.encodeToString(daten, Base64.NO_WRAP)
    }

    private fun entschluesseln(text: String): String {
        val daten = Base64.decode(text, Base64.NO_WRAP)
        val iv = daten.copyOfRange(0, IV_LAENGE)
        val cipher = Cipher.getInstance(TRANSFORMATION).apply {
            init(Cipher.DECRYPT_MODE, schluessel(), GCMParameterSpec(128, iv))
        }
        return String(cipher.doFinal(daten.copyOfRange(IV_LAENGE, daten.size)))
    }

    private companion object {
        const val ALIAS = "fotoapp_token"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_LAENGE = 12
    }
}
