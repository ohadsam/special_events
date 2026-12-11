package com.ohadsam.specialevents.domain.backup

import com.ohadsam.specialevents.calendar.AdarInLeapYear
import com.ohadsam.specialevents.calendar.DateRules
import com.ohadsam.specialevents.calendar.LeapDay
import com.ohadsam.specialevents.calendar.ShortMonthThirtieth
import com.ohadsam.specialevents.calendar.TzeitMethod
import com.ohadsam.specialevents.data.prefs.AppSettings
import com.ohadsam.specialevents.data.prefs.ThemeMode
import com.ohadsam.specialevents.domain.CalendarLevel
import com.ohadsam.specialevents.domain.views.DisplayMode
import com.ohadsam.specialevents.domain.views.GroupBy
import com.ohadsam.specialevents.domain.views.SortBy
import com.ohadsam.specialevents.location.Places

/**
 * The settings that make sense on another phone, as text. Left out on purpose: anything tied to this device or that could act on its
 * own (app lock, hide-content, automatic backup folder, calendar sync target and state, update-check bookkeeping).
 */
object TransferSettings {
    fun toMap(s: AppSettings): Map<String, String> = linkedMapOf(
        "calendarMode" to s.calendarMode.name,
        "inIsrael" to s.inIsrael.toString(),
        "adar" to s.dateRules.adar.name,
        "thirtieth" to s.dateRules.thirtiethOfShortMonth.name,
        "leapDay" to s.dateRules.leapDay.name,
        "themeMode" to s.themeMode.name,
        "dynamicColor" to s.dynamicColor.toString(),
        "weekStartsOnSunday" to s.weekStartsOnSunday.toString(),
        "remindersEnabled" to s.remindersEnabled.toString(),
        "placeId" to s.placeId,
        "tzeit" to s.tzeit.name,
        "timesPlaceIds" to s.timesPlaceIds.joinToString(","),
        "selfPhone" to s.selfPhone,
        "selfEmail" to s.selfEmail,
        "countryCode" to s.countryCode,
        "calendarLevel" to s.calendarLevel.name,
        "upcomingGroupBy" to s.upcomingGroupBy.name,
        "upcomingSortBy" to s.upcomingSortBy.name,
        "upcomingAscending" to s.upcomingAscending.toString(),
        "upcomingDisplay" to s.upcomingDisplay.name,
        "dailySummary" to s.dailySummary.toString(),
        "dailySummaryHour" to s.dailySummaryHour.toString(),
        "autoUpdateCheck" to s.autoUpdateCheck.toString(),
    )

    /** [m] comes from a file: unknown or invalid values keep what [base] has. */
    fun apply(base: AppSettings, m: Map<String, String>): AppSettings {
        fun bool(key: String, d: Boolean) = m[key]?.toBooleanStrictOrNull() ?: d
        return base.copy(
            calendarMode = enumOr(m["calendarMode"], base.calendarMode),
            inIsrael = bool("inIsrael", base.inIsrael),
            dateRules = DateRules(
                adar = enumOr<AdarInLeapYear>(m["adar"], base.dateRules.adar),
                thirtiethOfShortMonth = enumOr<ShortMonthThirtieth>(m["thirtieth"], base.dateRules.thirtiethOfShortMonth),
                leapDay = enumOr<LeapDay>(m["leapDay"], base.dateRules.leapDay),
            ),
            themeMode = enumOr<ThemeMode>(m["themeMode"], base.themeMode),
            dynamicColor = bool("dynamicColor", base.dynamicColor),
            weekStartsOnSunday = bool("weekStartsOnSunday", base.weekStartsOnSunday),
            remindersEnabled = bool("remindersEnabled", base.remindersEnabled),
            placeId = m["placeId"]?.takeIf { Places.byId(it) != null } ?: base.placeId,
            tzeit = enumOr<TzeitMethod>(m["tzeit"], base.tzeit),
            timesPlaceIds = m["timesPlaceIds"]?.split(",")?.filter { Places.byId(it) != null }?.take(MAX_TIMES_PLACES)?.takeIf { it.isNotEmpty() } ?: base.timesPlaceIds,
            selfPhone = m["selfPhone"]?.take(MAX_TEXT) ?: base.selfPhone,
            selfEmail = m["selfEmail"]?.take(MAX_TEXT) ?: base.selfEmail,
            countryCode = m["countryCode"]?.takeIf { c -> c.length in 1..4 && c.all { it.isDigit() } } ?: base.countryCode,
            calendarLevel = enumOr<CalendarLevel>(m["calendarLevel"], base.calendarLevel),
            upcomingGroupBy = enumOr<GroupBy>(m["upcomingGroupBy"], base.upcomingGroupBy),
            upcomingSortBy = enumOr<SortBy>(m["upcomingSortBy"], base.upcomingSortBy),
            upcomingAscending = bool("upcomingAscending", base.upcomingAscending),
            upcomingDisplay = enumOr<DisplayMode>(m["upcomingDisplay"], base.upcomingDisplay),
            dailySummary = bool("dailySummary", base.dailySummary),
            dailySummaryHour = m["dailySummaryHour"]?.toIntOrNull()?.takeIf { it in 0..23 } ?: base.dailySummaryHour,
            autoUpdateCheck = bool("autoUpdateCheck", base.autoUpdateCheck),
        )
    }

    private const val MAX_TEXT = 100
    private const val MAX_TIMES_PLACES = 12

    private inline fun <reified E : Enum<E>> enumOr(name: String?, default: E): E = enumValues<E>().firstOrNull { it.name == name } ?: default
}
