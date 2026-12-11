package com.ohadsam.specialevents.print

import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.ohadsam.specialevents.R
import com.ohadsam.specialevents.backup.BackupFiles
import com.ohadsam.specialevents.domain.print.Paper
import java.time.LocalDate

/** "Save as PDF" without the print dialog: builds the file in the app's cache and offers it to share/save. */
object PdfShare {
    /** [onFailed] runs when no PDF could be produced (some devices), e.g. to open the system print dialog instead. */
    fun share(context: Context, html: String, paper: Paper, landscape: Boolean, baseName: String, chooserTitle: String, onFailed: (() -> Unit)? = null) {
        val file = BackupFiles.backupFile(context, BackupFiles.fileName(baseName, "pdf", LocalDate.now()))
        PrintOutput.htmlToPdf(context, html, paper, landscape, baseName, file) { ok ->
            if (ok) {
                val intent = Intent(Intent.ACTION_SEND).setType("application/pdf")
                    .putExtra(Intent.EXTRA_STREAM, BackupFiles.uriFor(context, file))
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                context.startActivity(Intent.createChooser(intent, chooserTitle).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } else if (onFailed != null) {
                onFailed()
            } else {
                Toast.makeText(context, R.string.pdf_failed, Toast.LENGTH_LONG).show()
            }
        }
    }
}
