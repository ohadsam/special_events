package com.ohadsam.specialevents.ui.common

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * The PresentSimple UI icon set (24 x 24, rounded 2-unit strokes), generated from the brand pack's outline icons. They are plain
 * `ImageVector`s, so they drop in wherever a Material icon was used and take the usual tint. Directional ones mirror in right-to-left.
 */
object AppIcons {
    private fun icon(name: String, autoMirror: Boolean, block: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f, autoMirror = autoMirror).apply(block).build()

    private fun ImageVector.Builder.path(d: String, filled: Boolean = false, stroke: Float? = null, evenOdd: Boolean = false) {
        addPath(
            pathData = PathParser().parsePathString(d).toNodes(),
            pathFillType = if (evenOdd) PathFillType.EvenOdd else PathFillType.NonZero,
            fill = if (filled) SolidColor(Color.Black) else null,
            stroke = stroke?.let { SolidColor(Color.Black) },
            strokeLineWidth = stroke ?: 0f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        )
    }

    private fun ImageVector.Builder.group(x: Float, y: Float, scale: Float, block: ImageVector.Builder.() -> Unit) {
        addGroup(scaleX = scale, scaleY = scale, translationX = x, translationY = y)
        block()
        clearGroup()
    }

    val Back: ImageVector by lazy {
        icon("Back", autoMirror = true) {
        path("M20 12H4L11 5 M4 12L11 19", stroke = 2f)
        }
    }

    val Add: ImageVector by lazy {
        icon("Add", autoMirror = false) {
        path("M12 4V20 M4 12H20", stroke = 2f)
        }
    }

    val More: ImageVector by lazy {
        icon("More", autoMirror = false) {
        path("M5 12H5.1 M12 12H12.1 M19 12H19.1", stroke = 2f)
        }
    }

    val Close: ImageVector by lazy {
        icon("Close", autoMirror = false) {
        path("M5 5L19 19 M19 5L5 19", stroke = 2f)
        }
    }

    val ChevronEnd: ImageVector by lazy {
        icon("ChevronEnd", autoMirror = true) {
        path("M9 5L16 12 9 19", stroke = 2f)
        }
    }

    val ChevronStart: ImageVector by lazy {
        icon("ChevronStart", autoMirror = true) {
        path("M15 5L8 12 15 19", stroke = 2f)
        }
    }

    val ChevronDown: ImageVector by lazy {
        icon("ChevronDown", autoMirror = false) {
        path("M5 9L12 16 19 9", stroke = 2f)
        }
    }

    val ChevronUp: ImageVector by lazy {
        icon("ChevronUp", autoMirror = false) {
        path("M5 15L12 8 19 15", stroke = 2f)
        }
    }

    val ViewOptions: ImageVector by lazy {
        icon("ViewOptions", autoMirror = false) {
        path("M3 6H21 M3 12H21 M3 18H21 M8 3V9 M16 9V15 M10 15V21", stroke = 2f)
        }
    }

    val Success: ImageVector by lazy {
        icon("Success", autoMirror = false) {
        path("M12 3A9 9 0 1 0 12 21A9 9 0 1 0 12 3 M7 12L10 15 17 8", stroke = 2f)
        }
    }

    val Today: ImageVector by lazy {
        icon("Today", autoMirror = false) {
        path("M3 5H21V21H3Z M3 10H21 M7 3V7 M17 3V7 M12 14A2 2 0 1 0 12 18A2 2 0 1 0 12 14", stroke = 2f)
        }
    }

    val Sync: ImageVector by lazy {
        icon("Sync", autoMirror = false) {
        path("M4 10A8 8 0 0 1 19 6L21 9 M21 3V9H15 M20 14A8 8 0 0 1 5 18L3 15 M3 21V15H9", stroke = 2f)
        }
    }

    val MilestoneStar: ImageVector by lazy {
        icon("MilestoneStar", autoMirror = false) {
        path("M12 3L15 9 21 10 16 15 17 21 12 18 7 21 8 15 3 10 9 9Z", stroke = 2f)
        }
    }

    val Settings: ImageVector by lazy {
        icon("Settings", autoMirror = false) {
        path("M9 3H15L16 6 19 7 21 12 19 17 16 18 15 21H9L8 18 5 17 3 12 5 7 8 6Z M12 9A3 3 0 1 0 12 15A3 3 0 1 0 12 9", stroke = 2f)
        }
    }

    val Search: ImageVector by lazy {
        icon("Search", autoMirror = false) {
        path("M15 15L21 21 M10 3A7 7 0 1 0 10 17A7 7 0 1 0 10 3", stroke = 2f)
        }
    }

    val Reset: ImageVector by lazy {
        icon("Reset", autoMirror = false) {
        path("M4 8A8 8 0 1 1 4 16 M4 3V9H10", stroke = 2f)
        }
    }

    val Refresh: ImageVector by lazy {
        icon("Refresh", autoMirror = false) {
        path("M20 8A8 8 0 1 0 20 16 M20 3V9H14", stroke = 2f)
        }
    }

    val Print: ImageVector by lazy {
        icon("Print", autoMirror = false) {
        path("M6 8V3H18V8 M6 17H3V9H21V17H18 M6 14H18V21H6Z M17 11H18", stroke = 2f)
        }
    }

    val Bell: ImageVector by lazy {
        icon("Bell", autoMirror = false) {
        path("M5 17H19L17 13V8A5 5 0 0 0 7 8V13Z M10 21H14", stroke = 2f)
        }
    }

    val UpdateAvailable: ImageVector by lazy {
        icon("UpdateAvailable", autoMirror = false) {
        path("M20 8A8 8 0 1 0 20 16 M20 3V9H14 M12 8V16 M8 12L12 8 16 12", stroke = 2f)
        }
    }

    val VoiceMessage: ImageVector by lazy {
        icon("VoiceMessage", autoMirror = false) {
        path("M9 4Q12 1 15 4V13Q12 17 9 13Z M5 11V13Q5 20 12 20Q19 20 19 13V11 M12 20V22", stroke = 2f)
        }
    }

    val ChatBubble: ImageVector by lazy {
        icon("ChatBubble", autoMirror = false) {
        path("M3 4H21V17H10L4 21V17H3Z M7 9H17 M7 13H14", stroke = 2f)
        }
    }

    val Lock: ImageVector by lazy {
        icon("Lock", autoMirror = false) {
        path("M5 11H19V21H5Z M8 11V7A4 4 0 0 1 16 7V11 M12 15V17", stroke = 2f)
        }
    }

    val Shield: ImageVector by lazy {
        icon("Shield", autoMirror = false) {
        path("M12 3L21 6V12Q20 18 12 21Q4 18 3 12V6Z M8 12L11 15 16 9", stroke = 2f)
        }
    }

    val Groups: ImageVector by lazy {
        icon("Groups", autoMirror = false) {
        path("M3 5H10L12 8H21V21H3Z M8 13H16 M8 17H14", stroke = 2f)
        }
    }

    val People: ImageVector by lazy {
        icon("People", autoMirror = false) {
        path("M8 8A4 4 0 1 0 16 8A4 4 0 1 0 8 8 M4 21C4 16.5 7.5 14 12 14C16.5 14 20 16.5 20 21", stroke = 2f)
        }
    }

    val FamilyTree: ImageVector by lazy {
        icon("FamilyTree", autoMirror = false) {
        path("M9 3H15V8H9Z M3 16H9V21H3Z M15 16H21V21H15Z M12 8V12 M6 16V12H18V16", stroke = 2f)
        }
    }

    val Upcoming: ImageVector by lazy {
        icon("Upcoming", autoMirror = false) {
        path("M3 6H21V21H3Z M7 3V8 M17 3V8 M3 11H21 M9 16L11 18 16 13", stroke = 2f)
        }
    }

    val Error: ImageVector by lazy {
        icon("Error", autoMirror = false) {
        path("M12 3A9 9 0 1 0 12 21A9 9 0 1 0 12 3 M8 8L16 16 M16 8L8 16", stroke = 2f)
        }
    }

    val ContactLink: ImageVector by lazy {
        icon("ContactLink", autoMirror = false) {
        path("M8 3A3 3 0 1 0 8 9A3 3 0 1 0 8 3 M3 21V15Q7 10 12 14 M13 16L17 12Q21 10 22 14L18 18 M11 18L7 21 M11 18L15 14", stroke = 2f)
        }
    }

    val Gift: ImageVector by lazy {
        icon("Gift", autoMirror = false) {
        path("M4 10H20V21H4Z M3 7H21V12H3Z M12 7V21 M12 7Q3 7 6 3Q9 1 12 7Q15 1 18 3Q21 7 12 7", stroke = 2f)
        }
    }

    val Calendar: ImageVector by lazy {
        icon("Calendar", autoMirror = false) {
        path("M3 6H21V21H3Z M7 3V8 M17 3V8 M3 11H21", stroke = 2f)
        }
    }

    val Logs: ImageVector by lazy {
        icon("Logs", autoMirror = false) {
        path("M4 3H20V21H4Z M7 7H17 M7 12H17 M7 17H14", stroke = 2f)
        }
    }

    val Backup: ImageVector by lazy {
        icon("Backup", autoMirror = false) {
        path("M5 17Q1 17 3 11Q4 8 8 8Q11 1 17 6Q20 7 20 11Q24 17 19 17 M12 21V10 M8 14L12 10 16 14", stroke = 2f)
        }
    }

    val Help: ImageVector by lazy {
        icon("Help", autoMirror = false) {
        path("M12 3A9 9 0 1 0 12 21A9 9 0 1 0 12 3 M9 9Q9 6 12 6Q16 6 15 10L12 13 M12 17H12.1", stroke = 2f)
        }
    }

    val DisplayCards: ImageVector by lazy {
        icon("DisplayCards", autoMirror = false) {
        path("M3 3H21V10H3Z M3 14H21V21H3Z M6 6H10 M6 17H10", stroke = 2f)
        }
    }

    val DisplayCompact: ImageVector by lazy {
        icon("DisplayCompact", autoMirror = false) {
        path("M3 5H5 M8 5H21 M3 12H5 M8 12H21 M3 19H5 M8 19H21", stroke = 2f)
        }
    }

    val DisplayTiles: ImageVector by lazy {
        icon("DisplayTiles", autoMirror = false) {
        path("M3 3H10V10H3Z M14 3H21V10H14Z M3 14H10V21H3Z M14 14H21V21H14Z", stroke = 2f)
        }
    }

    val Months: ImageVector by lazy {
        icon("Months", autoMirror = false) {
        path("M3 4H21V20H3Z M3 9H21 M9 9V20 M15 9V20 M3 14H21", stroke = 2f)
        }
    }

    val Weeks: ImageVector by lazy {
        icon("Weeks", autoMirror = false) {
        path("M3 4H21V20H3Z M3 9H21 M7 9V20 M12 9V20 M17 9V20", stroke = 2f)
        }
    }

    val ExpandAll: ImageVector by lazy {
        icon("ExpandAll", autoMirror = false) {
        path("M5 10L12 3 19 10 M5 14L12 21 19 14", stroke = 2f)
        }
    }

    val CollapseAll: ImageVector by lazy {
        icon("CollapseAll", autoMirror = false) {
        path("M5 3L12 10 19 3 M5 21L12 14 19 21", stroke = 2f)
        }
    }

    val Share: ImageVector by lazy {
        icon("Share", autoMirror = false) {
        path("M6 12L18 5 M6 12L18 19 M6 9A3 3 0 1 0 6 15A3 3 0 1 0 6 9 M18 2A3 3 0 1 0 18 8A3 3 0 1 0 18 2 M18 16A3 3 0 1 0 18 22A3 3 0 1 0 18 16", stroke = 2f)
        }
    }

    val Export: ImageVector by lazy {
        icon("Export", autoMirror = false) {
        path("M4 14V21H20V14 M12 16V3 M7 8L12 3 17 8", stroke = 2f)
        }
    }
}
