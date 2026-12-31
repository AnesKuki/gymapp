package io.github.aneskuki.gymapp.exchange

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.app.ShareCompat
import androidx.core.content.FileProvider
import java.io.File

/**
 * Baut das Teilen-Menü von Android für Dateien.
 * Sie liegen dafür im Zwischenspeicher der App, die nächste mit demselben Namen ersetzt sie.
 */
class ShareSheet(
    private val context: Context,
    private val uriFor: (File) -> Uri = { FileProvider.getUriForFile(context, "${context.packageName}.share", it) },
) {
    fun textFile(name: String, type: String, content: String): Intent {
        val file = File(context.cacheDir, "share").apply { mkdirs() }.resolve(name)
        file.writeText(content)
        return ShareCompat.IntentBuilder(context).setType(type).setStream(uriFor(file)).createChooserIntent()
    }
}
