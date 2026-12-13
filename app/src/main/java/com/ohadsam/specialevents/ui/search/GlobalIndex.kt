package com.ohadsam.specialevents.ui.search

import android.content.Context
import androidx.annotation.StringRes
import com.ohadsam.specialevents.R
import com.ohadsam.specialevents.domain.greetings.GreetingCatalog
import com.ohadsam.specialevents.domain.greetings.GreetingTemplate
import com.ohadsam.specialevents.domain.search.GlobalEntry
import com.ohadsam.specialevents.domain.search.GlobalKind
import com.ohadsam.specialevents.ui.help.HelpTopic

/** Builds what the general search can find (settings, screens, guide topics, templates) from the app's own strings. */
object GlobalIndex {
    private class Setting(@StringRes val title: Int, @StringRes val desc: Int?, val target: String)

    private val SETTINGS = listOf(
        Setting(R.string.settings_theme, null, "section:appearance"),
        Setting(R.string.settings_dynamic_color, R.string.settings_dynamic_color_desc, "section:appearance"),
        Setting(R.string.settings_calendar_mode, null, "section:calendar"),
        Setting(R.string.settings_in_israel, R.string.settings_in_israel_desc, "section:calendar"),
        Setting(R.string.settings_week_starts_sunday, null, "section:calendar"),
        Setting(R.string.settings_rule_adar, R.string.settings_rule_adar_desc, "section:date_rules"),
        Setting(R.string.settings_rule_thirtieth, R.string.settings_rule_thirtieth_desc, "section:date_rules"),
        Setting(R.string.settings_rule_leap_day, R.string.settings_rule_leap_day_desc, "section:date_rules"),
        Setting(R.string.settings_reminders_enabled, R.string.settings_reminders_enabled_desc, "section:reminders"),
        Setting(R.string.settings_place, R.string.settings_place_desc, "section:reminders"),
        Setting(R.string.settings_tzeit, null, "section:reminders"),
        Setting(R.string.settings_daily_summary, R.string.settings_daily_summary_desc, "section:reminders"),
        Setting(R.string.settings_reminder_health, R.string.settings_reminder_health_desc, "route:reminder_health"),
        Setting(R.string.settings_self_phone, R.string.settings_self_desc, "section:greetings"),
        Setting(R.string.settings_self_email, R.string.settings_self_desc, "section:greetings"),
        Setting(R.string.settings_country_code, R.string.settings_country_code_desc, "section:greetings"),
        Setting(R.string.settings_groups, R.string.settings_groups_desc, "route:groups"),
        Setting(R.string.settings_templates, R.string.settings_templates_desc, "route:templates"),
        Setting(R.string.settings_people, R.string.settings_people_desc, "route:people"),
        Setting(R.string.settings_family, R.string.settings_family_desc, "route:family"),
        Setting(R.string.settings_app_lock, R.string.settings_app_lock_desc, "section:security"),
        Setting(R.string.settings_hide_content, R.string.settings_hide_content_desc, "section:security"),
        Setting(R.string.settings_hide_widget_details, R.string.settings_hide_widget_details_desc, "section:security"),
        Setting(R.string.settings_print, R.string.settings_print_desc, "route:print"),
        Setting(R.string.settings_backup, R.string.settings_backup_desc, "route:backup"),
        Setting(R.string.settings_gcal_auto, R.string.settings_gcal_auto_desc, "route:calendar_sync"),
        Setting(R.string.settings_calsync, R.string.settings_calsync_desc, "route:calendar_sync"),
        Setting(R.string.settings_review, R.string.settings_review_desc, "route:year_review"),
        Setting(R.string.settings_section_updates, R.string.updates_hint, "section:updates"),
        Setting(R.string.update_auto, R.string.update_auto_desc, "section:updates"),
        Setting(R.string.settings_guide, R.string.settings_guide_desc, "route:guide"),
        Setting(R.string.settings_import_contacts, R.string.settings_import_contacts_desc, "route:import_contacts"),
        Setting(R.string.settings_logs, R.string.settings_logs_desc, "route:logs"),
        Setting(R.string.settings_reset_all, R.string.settings_reset_all_desc, "section:general"),
        // The section headers themselves, so "security" or "backup" finds the section even when no single row has that word.
        Setting(R.string.settings_section_appearance, null, "section:appearance"),
        Setting(R.string.settings_section_calendar, null, "section:calendar"),
        Setting(R.string.settings_section_date_rules, null, "section:date_rules"),
        Setting(R.string.settings_section_reminders, null, "section:reminders"),
        Setting(R.string.settings_section_greetings, null, "section:greetings"),
        Setting(R.string.settings_section_security, R.string.settings_privacy_note, "section:security"),
        Setting(R.string.settings_section_backup, null, "section:backup"),
        Setting(R.string.settings_section_general, null, "section:general"),
        Setting(R.string.update_check, R.string.updates_hint, "section:updates"),
        Setting(R.string.settings_times_places, R.string.settings_times_places_desc, "section:reminders"),
        Setting(R.string.settings_daily_summary_hour, null, "section:reminders"),
        Setting(R.string.settings_sender_name, R.string.settings_sender_name_desc, "section:greetings"),
        Setting(R.string.settings_app_lock_timeout, null, "section:security"),
        Setting(R.string.settings_whats_new, null, "section:general"),
        Setting(R.string.settings_about, null, "section:general"),
    )

    fun build(context: Context, customTemplates: List<GreetingTemplate>): List<GlobalEntry> {
        val settings = SETTINGS.map { s ->
            val desc = s.desc?.let(context::getString)
            GlobalEntry(GlobalKind.SETTING, context.getString(s.title), desc, desc.orEmpty(), s.target)
        }
        val guide = HelpTopic.entries.map { t ->
            val body = context.getString(t.body)
            GlobalEntry(GlobalKind.GUIDE, context.getString(t.title), body.lineSequence().firstOrNull()?.take(SNIPPET), body, "guide:${t.key}")
        }
        val templates = (customTemplates + GreetingCatalog.BUILT_IN).map { t ->
            GlobalEntry(GlobalKind.TEMPLATE, t.name, t.body.take(SNIPPET), t.body, "route:templates")
        }
        return settings + guide + templates
    }

    private const val SNIPPET = 80
}
