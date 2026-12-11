package com.ohadsam.specialevents.ui.family

import android.content.Context
import android.content.Intent
import com.ohadsam.specialevents.R
import com.ohadsam.specialevents.backup.BackupFiles
import com.ohadsam.specialevents.domain.family.FamilyTreeSvg
import com.ohadsam.specialevents.domain.family.Gedcom
import com.ohadsam.specialevents.domain.print.PrintHtml
import com.ohadsam.specialevents.domain.print.PrintStyle
import com.ohadsam.specialevents.print.PdfShare
import java.time.LocalDate

/** Hands the tree over as files: a vector picture (SVG) and a GEDCOM file for family-tree programs. */
object FamilyExport {
    private const val ACCENT = "#4527A0"

    /** The SVG of what is on screen (the chosen scope), right-to-left in a right-to-left locale. */
    fun svg(context: Context, state: FamilyState, rtl: Boolean, title: String? = context.getString(R.string.family_title)): String =
        FamilyTreeSvg.build(
            layout = state.layout,
            lines = { FamilyText.lines(context, it, state.today, state.settings.calendarMode) },
            wedding = FamilyText::weddingShort,
            accent = ACCENT,
            rtl = rtl,
            title = title,
            highlight = state.matches,
        )

    fun shareSvg(context: Context, state: FamilyState) {
        val rtl = context.resources.configuration.layoutDirection == android.view.View.LAYOUT_DIRECTION_RTL
        send(context, "svg", "image/svg+xml", svg(context, state, rtl))
    }

    /** The tree on a landscape A4 page as a PDF file, no print dialog. */
    fun sharePdf(context: Context, state: FamilyState) {
        val rtl = context.resources.configuration.layoutDirection == android.view.View.LAYOUT_DIRECTION_RTL
        val title = context.getString(R.string.family_title)
        val style = PrintStyle(landscape = true)
        PdfShare.share(context, PrintHtml.tree(title, svg(context, state, rtl, title = null), style), style.paper, true, "presentsimple-family-tree", context.getString(R.string.family_export_chooser))
    }

    fun shareGedcom(context: Context, state: FamilyState) = send(context, "ged", "text/plain", Gedcom.build(state.graph, "PresentSimple", LocalDate.now()))

    private fun send(context: Context, extension: String, mime: String, content: String) {
        val file = BackupFiles.backupFile(context, BackupFiles.fileName("presentsimple-family-tree", extension, LocalDate.now()))
        file.writeText(content, Charsets.UTF_8)
        val intent = Intent(Intent.ACTION_SEND).setType(mime).putExtra(Intent.EXTRA_STREAM, BackupFiles.uriFor(context, file)).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(Intent.createChooser(intent, context.getString(R.string.family_export_chooser)))
    }
}
