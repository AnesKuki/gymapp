package io.github.aneskuki.gymapp.ai

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import java.io.File
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.ProviderException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.withContext

/**
 * Bewahrt den Google-Schlüssel verschlüsselt in [file] auf. Womit er verschlüsselt ist, gibt [secret], und das verlässt den Android Keystore nie.
 * Er steht mit Absicht nicht in der Datenbank, denn die geht ganz ins Backup.
 */
class KeyStore(file: File, private val secret: () -> SecretKey = ::keystoreSecret) {
    private val file = AtomicFile(file)
    private val ending = MutableStateFlow<String?>(null)

    /** Die letzten vier Zeichen, leer ohne Schlüssel und `null`, solange es noch lädt. Mehr zeigt die App nie. */
    val lastFour: Flow<String?> = ending.onStart { if (ending.value == null) read() }

    suspend fun read(): String? = withContext(Dispatchers.IO) {
        // Was sich nicht mehr entschlüsseln lässt, ist so gut wie nicht da. Dann gibt man ihn neu ein.
        val key = attempt {
            val content = file.readFully()
            val cipher = Cipher.getInstance(CIPHER)
            cipher.init(Cipher.DECRYPT_MODE, secret(), GCMParameterSpec(TAG_BITS, content, 0, IV_BYTES))
            cipher.doFinal(content, IV_BYTES, content.size - IV_BYTES).decodeToString()
        }
        ending.value = key.orEmpty().takeLast(4)
        key
    }

    /** `false`, wenn das Handy ihn nicht sicher speichern kann. Dann bleibt der alte. */
    suspend fun save(key: String): Boolean = withContext(Dispatchers.IO) {
        val isSaved = attempt {
            val cipher = Cipher.getInstance(CIPHER).apply { init(Cipher.ENCRYPT_MODE, secret()) }
            val content = cipher.iv + cipher.doFinal(key.encodeToByteArray())
            val output = file.startWrite()
            try {
                output.write(content)
                file.finishWrite(output)
            } catch (e: IOException) {
                file.failWrite(output)
                throw e
            }
        } != null
        if (isSaved) ending.value = key.takeLast(4)
        isSaved
    }

    suspend fun delete() = withContext(Dispatchers.IO) {
        file.delete()
        ending.value = ""
    }

    private fun <T : Any> attempt(action: () -> T): T? = try {
        action()
    } catch (_: IOException) {
        null
    } catch (_: GeneralSecurityException) {
        null
    } catch (_: ProviderException) {
        null
    } catch (_: IllegalArgumentException) {
        // Die Datei ist kürzer, als sie sein kann.
        null
    }
}

private const val CIPHER = "AES/GCM/NoPadding"
private const val TAG_BITS = 128
private const val IV_BYTES = 12
private const val ALIAS = "google-key"

private fun keystoreSecret(): SecretKey {
    val store = java.security.KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    (store.getKey(ALIAS, null) as SecretKey?)?.let { return it }
    val spec = KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
        .setKeySize(256)
        .build()
    return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply { init(spec) }.generateKey()
}
