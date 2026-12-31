package io.github.aneskuki.gymapp

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.core.content.IntentCompat

/** Eine Seite, die Widgets, Mitteilungen und Dateien direkt öffnen. [file] gibt es nur bei [Page.PLAN_FILE]. */
data class AppLink(val page: Page, val file: Uri? = null) {
    enum class Page { TODAY, TRAINING, FOOD, STEPS, REPORTS, PLAN_FILE }

    /** Läuft die App schon, geht es in ihr weiter, statt sie ein zweites Mal zu öffnen. */
    fun intent(context: Context): Intent = Intent(context, MainActivity::class.java)
        .setAction("$ACTION.${page.name}")
        .putExtra(PAGE, page.name)
        .putExtra(FILE, file)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)

    companion object {
        private const val ACTION = "io.github.aneskuki.gymapp.OPEN"
        private const val PAGE = "page"
        private const val FILE = "file"

        /** `null`, wenn die App ganz normal geöffnet wurde. */
        fun of(intent: Intent): AppLink? = Page.entries.find { it.name == intent.getStringExtra(PAGE) }?.let { AppLink(it, IntentCompat.getParcelableExtra(intent, FILE, Uri::class.java)) }
    }
}

/** Nimmt eine angetippte Plandatei an und gibt sie der App weiter. Sonst liefe die App ein zweites Mal, mitten in der anderen. */
class OpenPlanActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Nur Inhalte, die eine andere App freigibt. Ein Pfad könnte auf unsere eigenen Dateien zeigen.
        intent.data?.takeIf { it.scheme == "content" }?.let { file ->
            startActivity(AppLink(AppLink.Page.PLAN_FILE, file).intent(this).setData(file).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
        }
        finish()
    }
}
