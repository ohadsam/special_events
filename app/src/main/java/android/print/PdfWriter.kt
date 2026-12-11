package android.print

import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import java.io.File

/**
 * Writes what a [PrintDocumentAdapter] lays out straight into a PDF file, with no print dialog.
 * It lives in the `android.print` package because the layout/write callbacks have package-private constructors;
 * this is the only way to drive an adapter without the system's print UI. [onDone] gets true when the file was written.
 */
object PdfWriter {
    fun write(adapter: PrintDocumentAdapter, media: PrintAttributes.MediaSize, out: File, onDone: (Boolean) -> Unit) {
        val attrs = PrintAttributes.Builder()
            .setMediaSize(media)
            .setResolution(PrintAttributes.Resolution("pdf", "pdf", RESOLUTION_DPI, RESOLUTION_DPI))
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
            .build()
        var finished = false
        fun finish(ok: Boolean) {
            if (finished) return
            finished = true
            runCatching { adapter.onFinish() }
            onDone(ok)
        }
        try {
            adapter.onStart()
            adapter.onLayout(
                null,
                attrs,
                CancellationSignal(),
                object : PrintDocumentAdapter.LayoutResultCallback() {
                    override fun onLayoutFinished(info: PrintDocumentInfo?, changed: Boolean) {
                        try {
                            val fd = ParcelFileDescriptor.open(out, ParcelFileDescriptor.MODE_READ_WRITE or ParcelFileDescriptor.MODE_CREATE or ParcelFileDescriptor.MODE_TRUNCATE)
                            adapter.onWrite(
                                arrayOf(PageRange.ALL_PAGES),
                                fd,
                                CancellationSignal(),
                                object : PrintDocumentAdapter.WriteResultCallback() {
                                    override fun onWriteFinished(pages: Array<out PageRange>?) {
                                        runCatching { fd.close() }
                                        finish(out.length() > 0)
                                    }

                                    override fun onWriteFailed(error: CharSequence?) {
                                        runCatching { fd.close() }
                                        finish(false)
                                    }

                                    override fun onWriteCancelled() {
                                        runCatching { fd.close() }
                                        finish(false)
                                    }
                                },
                            )
                        } catch (e: java.io.IOException) {
                            finish(false)
                        }
                    }

                    override fun onLayoutFailed(error: CharSequence?) = finish(false)

                    override fun onLayoutCancelled() = finish(false)
                },
                null,
            )
        } catch (e: IllegalStateException) {
            finish(false)
        } catch (e: SecurityException) {
            finish(false)
        }
    }

    private const val RESOLUTION_DPI = 300
}
