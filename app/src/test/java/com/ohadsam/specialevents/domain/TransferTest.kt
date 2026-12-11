package com.ohadsam.specialevents.domain

import com.ohadsam.specialevents.calendar.TzeitMethod
import com.ohadsam.specialevents.data.prefs.AppSettings
import com.ohadsam.specialevents.data.prefs.CalendarMode
import com.ohadsam.specialevents.data.prefs.ThemeMode
import com.ohadsam.specialevents.domain.backup.BackupCodec
import com.ohadsam.specialevents.domain.backup.BackupData
import com.ohadsam.specialevents.domain.backup.DecodeResult
import com.ohadsam.specialevents.domain.backup.TransferSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TransferTest {
    @Test
    fun settingsRoundTripThroughTheirTextForm() {
        val s = AppSettings(calendarMode = CalendarMode.HEBREW, themeMode = ThemeMode.DARK, selfPhone = "050", countryCode = "1", dailySummary = true, dailySummaryHour = 7, tzeit = TzeitMethod.DEGREES_8_5, inIsrael = false)
        assertEquals(s, TransferSettings.apply(AppSettings(), TransferSettings.toMap(s)))
    }

    @Test
    fun invalidSettingsKeepTheCurrentValues() {
        val base = AppSettings(calendarMode = CalendarMode.GREGORIAN, countryCode = "972", placeId = "jerusalem")
        val applied = TransferSettings.apply(base, mapOf("calendarMode" to "NOPE", "countryCode" to "abc", "placeId" to "atlantis", "dailySummaryHour" to "99", "inIsrael" to "maybe"))
        assertEquals(base, applied)
    }

    @Test
    fun deviceBoundSettingsAreNotCarried() {
        val keys = TransferSettings.toMap(AppSettings(appLockEnabled = true, hideContent = true, autoBackupFolder = "content://x")).keys
        assertFalse(keys.any { it.contains("Lock", ignoreCase = true) || it.contains("Folder", ignoreCase = true) || it.contains("hide", ignoreCase = true) })
    }

    @Test
    fun photosAndSettingsSurviveATransferFile() {
        val data = BackupData(
            events = emptyList(), rules = emptyList(), checklist = emptyList(), templates = emptyList(),
            eventPhotos = mapOf(3L to "QUJD"), personPhotos = mapOf(7L to "REVG"), settings = mapOf("calendarMode" to "HEBREW"),
        )
        val text = BackupCodec.encode(data, "2026-12-11", "test", BackupCodec.KIND_TRANSFER)
        val ok = BackupCodec.decode(text) as DecodeResult.Ok
        assertEquals(BackupCodec.KIND_TRANSFER, ok.kind)
        assertEquals(mapOf(3L to "QUJD"), ok.data.eventPhotos)
        assertEquals(mapOf(7L to "REVG"), ok.data.personPhotos)
        assertEquals(mapOf("calendarMode" to "HEBREW"), ok.data.settings)
        assertTrue(BackupCodec.decode(BackupCodec.encode(data.copy(eventPhotos = emptyMap(), personPhotos = emptyMap(), settings = emptyMap()), "d", "t")).let { (it as DecodeResult.Ok).data.settings.isEmpty() })
    }

    @Test
    fun greetingHistorySurvivesATransferFile() {
        val sent = listOf(com.ohadsam.specialevents.domain.backup.SentRecord(4L, 20_500L, "WHATSAPP", 1_700_000_000_000L, "מזל טוב"))
        val data = BackupData(events = emptyList(), rules = emptyList(), checklist = emptyList(), templates = emptyList(), sent = sent)
        val ok = BackupCodec.decode(BackupCodec.encode(data, "2026-12-11", "test", BackupCodec.KIND_TRANSFER)) as DecodeResult.Ok
        assertEquals(sent, ok.data.sent)
    }
}
