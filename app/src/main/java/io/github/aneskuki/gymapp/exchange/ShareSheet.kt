package io.github.aneskuki.gymapp.exchange

import android.content.Context
import android.content.Intent
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.core.app.ShareCompat
import androidx.core.content.FileProvider
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Baut das Teilen-Menü von Android für Texte, Dateien und Fotos.
 * Dateien liegen dafür im Zwischenspeicher der App, die nächste mit demselben Namen ersetzt sie.
 */
class ShareSheet(
    private val context: Context,
    private val uriFor: (File) -> Uri = { FileProvider.getUriForFile(context, "${context.packageName}.share", it) },
) {
    fun text(text: String): Intent =
        ShareCompat.IntentBuilder(context).setType("text/plain").setText(text).createChooserIntent()

    fun textFile(name: String, type: String, content: String): Intent =
        menu(file(name).apply { writeText(content) }, type, message = null)

    /** Teilt das Foto verkleinert und ohne Aufnahmeort. */
    suspend fun photo(source: ImageDecoder.Source, question: String?): Intent = withContext(Dispatchers.IO) {
        val photo = smallPhoto(source, MAX_PHOTO_EDGE)
        val file = file("gym-photo.jpg")
        file.writeBytes(photo)
        menu(file, "image/jpeg", question)
    }

    private fun file(name: String) = File(context.cacheDir, "share").apply { mkdirs() }.resolve(name)

    private fun menu(file: File, type: String, message: String?): Intent =
        ShareCompat.IntentBuilder(context)
            .setType(type)
            .setStream(uriFor(file))
            .apply { if (message != null) setText(message) }
            .createChooserIntent()

    private companion object {
        const val MAX_PHOTO_EDGE = 2000
    }
}
