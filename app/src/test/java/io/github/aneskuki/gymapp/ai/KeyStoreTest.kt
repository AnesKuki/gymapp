package io.github.aneskuki.gymapp.ai

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.aneskuki.gymapp.GymApplication
import io.github.aneskuki.gymapp.data.SavedProfile
import io.github.aneskuki.gymapp.sampleProfile
import java.io.File
import java.security.ProviderException
import java.util.zip.GZIPInputStream
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowLog

@RunWith(RobolectricTestRunner::class)
class KeyStoreTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val file = File(context.noBackupFilesDir, "google-key")

    private suspend fun KeyStore.ending() = lastFour.filterNotNull().first()

    @Test
    fun `a saved key is there after a restart, and only its end is shown`() = runBlocking {
        assertTrue(testKeyStore(file).save(TEST_KEY))
        val restarted = testKeyStore(file)
        assertEquals("wxyz", restarted.ending())
        assertEquals(TEST_KEY, restarted.read())
        restarted.delete()
        assertEquals("" to null, restarted.ending() to testKeyStore(file).read())
    }

    @Test
    fun `without a key or with a damaged file there is none`() = runBlocking {
        assertNull(testKeyStore(file).read())
        testKeyStore(file).save(TEST_KEY)
        val content = file.readBytes()
        listOf(byteArrayOf(), content.copyOf(5), content.copyOf(content.size - 1), content.copyOf().also { it[20]++ }).forEach {
            file.writeBytes(it)
            assertNull(testKeyStore(file).read())
            assertEquals("", testKeyStore(file).ending())
        }
    }

    @Test
    fun `if the phone cannot encrypt, the old key stays`() = runBlocking {
        testKeyStore(file).save(TEST_KEY)
        assertFalse(KeyStore(file) { throw ProviderException() }.save("another-key-that-is-not-saved"))
        assertEquals(TEST_KEY, testKeyStore(file).read())
    }

    @Test
    fun `the key is in no backup, no file and no log`() = runBlocking {
        val app = context as GymApplication
        app.googleKey = ::testKeyStore
        app.database.profileDao().save(SavedProfile(sampleProfile, openStep = null))
        app.keys.save(TEST_KEY)
        app.keys.read()

        val backup = app.backups.create()
        assertFalse(TEST_KEY in GZIPInputStream(backup.inputStream()).readBytes().decodeToString())
        val files = context.dataDir.walk().filter { it.isFile }.toList()
        assertTrue(file in files)
        files.forEach { assertFalse("$it", TEST_KEY in it.readBytes().toString(Charsets.ISO_8859_1)) }
        assertFalse(ShadowLog.getLogs().any { TEST_KEY in "${it.msg} ${it.throwable}" })
    }
}
