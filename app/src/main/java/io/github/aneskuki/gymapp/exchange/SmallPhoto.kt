package io.github.aneskuki.gymapp.exchange

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import java.io.ByteArrayOutputStream
import java.io.IOException
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Das Foto als neues JPEG, an der langen Seite höchstens [maxEdge] groß. So bleiben Aufnahmeort und Formate wie HEIC zurück. */
@Throws(IOException::class)
suspend fun smallPhoto(source: ImageDecoder.Source, maxEdge: Int): ByteArray = withContext(Dispatchers.IO) {
    val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
        val scale = maxEdge / maxOf(info.size.width, info.size.height).toFloat()
        if (scale < 1) {
            decoder.setTargetSize(
                (info.size.width * scale).roundToInt().coerceAtLeast(1),
                (info.size.height * scale).roundToInt().coerceAtLeast(1),
            )
        }
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
    }
    ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }.toByteArray()
}
