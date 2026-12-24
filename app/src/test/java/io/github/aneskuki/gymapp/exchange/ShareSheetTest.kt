package io.github.aneskuki.gymapp.exchange

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.media.ExifInterface
import android.net.Uri
import androidx.core.content.IntentCompat
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class ShareSheetTest {
    private val context: Context = RuntimeEnvironment.getApplication()

    // FileProvider und Fotos per Dateizugriff laufen unter Robolectric nicht auf Windows, deshalb hier Ersatz.
    private val sheet = ShareSheet(context, uriFor = Uri::fromFile)

    private fun File.asSource() = ImageDecoder.createSource(ByteBuffer.wrap(readBytes()))

    /** Was die gewählte App bekommt, also der Inhalt des Teilen-Menüs. */
    private fun Intent.shared(): Intent {
        assertEquals(Intent.ACTION_CHOOSER, action)
        return IntentCompat.getParcelableExtra(this, Intent.EXTRA_INTENT, Intent::class.java)!!
    }

    private fun Intent.stream(): Uri = IntentCompat.getParcelableExtra(this, Intent.EXTRA_STREAM, Uri::class.java)!!

    private fun photo(width: Int, height: Int): File = File(context.cacheDir, "original.jpg").apply {
        outputStream().use { Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.JPEG, 80, it) }
    }

    @Test
    fun `text is shared as it is`() {
        val shared = sheet.text("# Training\n80 kg").shared()

        assertEquals(Intent.ACTION_SEND, shared.action)
        assertEquals("text/plain", shared.type)
        assertEquals("# Training\n80 kg", shared.getStringExtra(Intent.EXTRA_TEXT))
    }

    @Test
    fun `a file arrives readable, with its name and type`() {
        val shared = sheet.textFile("gym.md", "text/markdown", "Größe: 80 kg").shared()

        assertEquals("text/markdown", shared.type)
        assertEquals("gym.md", File(shared.stream().path!!).name)
        assertEquals("Größe: 80 kg", context.contentResolver.openInputStream(shared.stream())!!.reader().use { it.readText() })
        assertNotEquals(0, shared.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION)
        assertNull(shared.getStringExtra(Intent.EXTRA_TEXT))
    }

    @Test
    fun `a photo is shrunk to a JPEG and can carry a question`() = runBlocking {
        val shared = sheet.photo(photo(4000, 3000).asSource(), "Wie viele Kalorien?").shared()

        assertEquals("image/jpeg", shared.type)
        assertEquals("Wie viele Kalorien?", shared.getStringExtra(Intent.EXTRA_TEXT))
        val bitmap = context.contentResolver.openInputStream(shared.stream()).use { BitmapFactory.decodeStream(it) }
        assertEquals(2000 to 1500, bitmap.width to bitmap.height)
    }

    @Test
    fun `a small photo keeps its size`() = runBlocking {
        val shared = sheet.photo(photo(300, 400).asSource(), question = null).shared()

        val bitmap = context.contentResolver.openInputStream(shared.stream()).use { BitmapFactory.decodeStream(it) }
        assertEquals(300 to 400, bitmap.width to bitmap.height)
        assertNull(shared.getStringExtra(Intent.EXTRA_TEXT))
    }

    @Test
    fun `the place where a photo was taken stays on the phone`() = runBlocking {
        val original = photo(300, 400)
        ExifInterface(original.path).apply {
            setAttribute(ExifInterface.TAG_GPS_LATITUDE, "10/1,0/1,0/1")
            setAttribute(ExifInterface.TAG_GPS_LATITUDE_REF, "N")
            saveAttributes()
        }
        assertEquals("N", ExifInterface(original.path).getAttribute(ExifInterface.TAG_GPS_LATITUDE_REF))

        val shared = sheet.photo(original.asSource(), question = null).shared()

        val exif = context.contentResolver.openInputStream(shared.stream())!!.use { ExifInterface(it) }
        assertNull(exif.getAttribute(ExifInterface.TAG_GPS_LATITUDE_REF))
    }

    @Test
    fun `something that is not a photo is reported`() {
        val file = File(context.cacheDir, "kaputt.jpg").apply { writeText("kein Bild") }

        assertThrows(IOException::class.java) { runBlocking { sheet.photo(file.asSource(), question = null) } }
    }
}
