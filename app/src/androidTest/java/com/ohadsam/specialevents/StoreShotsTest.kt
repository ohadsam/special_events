package com.ohadsam.specialevents

import android.graphics.Bitmap
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.test.platform.app.InstrumentationRegistry
import com.ohadsam.specialevents.calendar.CalendarBasis
import com.ohadsam.specialevents.calendar.OriginDate
import com.ohadsam.specialevents.domain.EventType
import com.ohadsam.specialevents.domain.Gender
import com.ohadsam.specialevents.domain.SpecialEvent
import com.ohadsam.specialevents.domain.family.LinkKind
import com.ohadsam.specialevents.domain.family.PersonLink
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Not an assertion test: it fills the app with made-up people and saves real screenshots of the main screens for the store listing
 * (`store-shots.yml` runs it and pulls the files). Names are invented, nothing here is anyone's data.
 */
class StoreShotsTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val dir: File by lazy { File(rule.activity.getExternalFilesDir(null), "shots").apply { mkdirs() } }

    @Before
    fun setUp() {
        AppRobot.dismissWelcome(rule)
        val container = (rule.activity.application as SpecialEventsApp).container
        val today = LocalDate.now()
        runBlocking {
            DEMO.forEachIndexed { i, (name, type, yearsAgo) ->
                val day = today.plusDays(FIRST_OFFSET_DAYS + i * STEP_DAYS)
                container.events.save(
                    SpecialEvent(type = type, title = name, personName = name, origin = OriginDate(CalendarBasis.GREGORIAN, day.year - yearsAgo, day.monthValue, day.dayOfMonth)),
                )
            }
        }
        runBlocking {
            val ids = FAMILY.map { (name, year, gender) ->
                container.events.save(SpecialEvent(type = EventType.BIRTHDAY, title = name, personName = name, gender = gender, origin = OriginDate(CalendarBasis.GREGORIAN, year, 3, 14)))
            }
            fun parent(p: Int, c: Int) = PersonLink(ids[p], ids[c], LinkKind.PARENT)
            container.family.addAll(
                listOf(
                    PersonLink(ids[0], ids[1], LinkKind.SPOUSE), parent(0, 2), parent(1, 2), PersonLink(ids[2], ids[3], LinkKind.SPOUSE),
                    parent(2, 4), parent(3, 4), parent(2, 5), parent(3, 5), parent(2, 6), parent(3, 6),
                ),
            )
        }
        rule.waitUntil(LOAD_MS) { rule.onAllNodesWithText(DEMO.first().first).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun shot(name: String) {
        rule.waitForIdle()
        val bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot() ?: return
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, it) }
    }

    @Test
    fun takeShots() {
        // The first frame can still show the empty state although the data is there, so the list picture is taken after opening an event
        // and coming back, when the list has certainly been drawn with its items.
        AppRobot.click(rule, DEMO.first().first)
        shot("event")
        AppRobot.back(rule)
        Thread.sleep(SETTLE_MS)
        shot("upcoming")
        AppRobot.click(rule, AppRobot.text(rule, R.string.tab_calendar))
        shot("calendar")
        AppRobot.click(rule, AppRobot.text(rule, R.string.tab_settings))
        AppRobot.click(rule, AppRobot.text(rule, R.string.settings_section_greetings), scroll = true)
        AppRobot.click(rule, AppRobot.text(rule, R.string.settings_people), scroll = true)
        Thread.sleep(SETTLE_MS * 2)
        shot("people")
        AppRobot.back(rule)
        AppRobot.click(rule, AppRobot.text(rule, R.string.settings_family), scroll = true)
        Thread.sleep(SETTLE_MS * 2)
        shot("family")
        AppRobot.back(rule)
        AppRobot.click(rule, AppRobot.text(rule, R.string.tab_settings))
        AppRobot.click(rule, AppRobot.text(rule, R.string.settings_section_backup), scroll = true)
        AppRobot.click(rule, AppRobot.text(rule, R.string.settings_review), scroll = true)
        rule.onAllNodesWithText(AppRobot.text(rule, R.string.review_title)).onFirst()
        shot("review")
    }

    private companion object {
        const val LOAD_MS = 10_000L
        const val SETTLE_MS = 600L
        const val FIRST_OFFSET_DAYS = 3L
        const val STEP_DAYS = 9L
        const val PNG_QUALITY = 100
        val FAMILY = listOf(
            Triple("יוסף לוי", 1938, Gender.MALE),
            Triple("רחל לוי", 1941, Gender.FEMALE),
            Triple("אבי לוי", 1964, Gender.MALE),
            Triple("שרה לוי", 1966, Gender.FEMALE),
            Triple("נועה לוי", 1993, Gender.FEMALE),
            Triple("יונתן לוי", 1996, Gender.MALE),
            Triple("מאיה לוי", 2001, Gender.FEMALE),
        )
        val DEMO = listOf(
            Triple("דנה לוי", EventType.BIRTHDAY, 34),
            Triple("רון ומיכל", EventType.ANNIVERSARY, 12),
            Triple("סבא יוסף ז״ל", EventType.YAHRZEIT, 9),
            Triple("נועה כהן", EventType.BIRTHDAY, 8),
            Triple("אורי שמיר", EventType.BIRTHDAY, 41),
        )
    }
}
