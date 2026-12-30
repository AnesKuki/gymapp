package io.github.aneskuki.gymapp.ai

import androidx.test.core.app.ApplicationProvider
import io.github.aneskuki.gymapp.GymApplication
import java.io.File
import javax.crypto.spec.SecretKeySpec
import kotlinx.coroutines.runBlocking
import org.junit.rules.ExternalResource

/** Sieht nur aus wie ein Schlüssel. */
const val TEST_KEY = "test-key-only-for-tests-0000-wxyz"

/** Den Android Keystore gibt es in diesen Tests nicht, verschlüsselt wird trotzdem. */
fun testKeyStore(file: File) = KeyStore(file) { SecretKeySpec(ByteArray(32) { it.toByte() }, "AES") }

/** Gehört vor den Start der App. */
class TestKeyStore(private val key: String? = null) : ExternalResource() {
    override fun before() {
        val app = ApplicationProvider.getApplicationContext<GymApplication>()
        app.googleKey = ::testKeyStore
        if (key != null) runBlocking { app.keys.save(key) }
    }
}
