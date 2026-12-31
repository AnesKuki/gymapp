package io.github.aneskuki.gymapp.nutrition

import android.content.Context
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

class ScannerException(cause: Throwable) : Exception(cause)

fun interface BarcodeScanner {
    /** Was im Code steht oder `null`, wenn abgebrochen wurde. */
    @Throws(ScannerException::class)
    suspend fun scan(context: Context): String?
}

/** Der Scanner der Google-Play-Dienste. Er braucht keine Kamera-Erlaubnis, und die Bilder bleiben auf dem Handy. */
enum class GoogleScanner(format: Int, vararg more: Int) : BarcodeScanner {
    /** Was auf Lebensmitteln steht, nur Ziffern. */
    PRODUCTS(Barcode.FORMAT_EAN_13, Barcode.FORMAT_EAN_8, Barcode.FORMAT_UPC_A, Barcode.FORMAT_UPC_E),
    QR(Barcode.FORMAT_QR_CODE);

    private val options = GmsBarcodeScannerOptions.Builder().setBarcodeFormats(format, *more).enableAutoZoom().build()

    override suspend fun scan(context: Context): String? = suspendCancellableCoroutine { waiting ->
        GmsBarcodeScanning.getClient(context, options).startScan()
            .addOnSuccessListener { code -> waiting.resume(code.rawValue?.takeIf { text -> text.isNotEmpty() && (this == QR || text.all { it in '0'..'9' }) }) }
            .addOnCanceledListener { waiting.resume(null) }
            .addOnFailureListener { waiting.resumeWithException(ScannerException(it)) }
    }
}
