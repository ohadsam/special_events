package com.ohadsam.specialevents.data.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * The SQL below must equal what Room generates for the new schema (`app/schemas/.../<version>.json`), or Room refuses to open the
 * database after the upgrade. `MigrationSchemaTest` compares them with the committed schema file.
 */
object Migrations {
    const val CREATE_REMINDER_RULES =
        "CREATE TABLE IF NOT EXISTS `reminder_rules` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `eventId` INTEGER NOT NULL, " +
            "`offsetValue` INTEGER NOT NULL, `offsetUnit` TEXT NOT NULL, `timeMinutes` INTEGER NOT NULL, `channel` TEXT NOT NULL, " +
            "`shabbatPolicy` TEXT NOT NULL, `profileKey` TEXT NOT NULL, `minTier` TEXT NOT NULL, `enabled` INTEGER NOT NULL, " +
            "`origin` TEXT NOT NULL, FOREIGN KEY(`eventId`) REFERENCES `events`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"

    const val CREATE_REMINDER_RULES_INDEX = "CREATE INDEX IF NOT EXISTS `index_reminder_rules_eventId` ON `reminder_rules` (`eventId`)"

    val V1_TO_V2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(CREATE_REMINDER_RULES)
            db.execSQL(CREATE_REMINDER_RULES_INDEX)
        }
    }

    const val ADD_CONTACT_PHONE = "ALTER TABLE `events` ADD COLUMN `contactPhone` TEXT"
    const val ADD_CONTACT_EMAIL = "ALTER TABLE `events` ADD COLUMN `contactEmail` TEXT"

    val V2_TO_V3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(ADD_CONTACT_PHONE)
            db.execSQL(ADD_CONTACT_EMAIL)
        }
    }

    const val CREATE_GREETING_TEMPLATES =
        "CREATE TABLE IF NOT EXISTS `greeting_templates` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, " +
            "`body` TEXT NOT NULL, `forType` TEXT, `createdAt` INTEGER NOT NULL)"

    const val CREATE_GREETINGS_SENT =
        "CREATE TABLE IF NOT EXISTS `greetings_sent` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `eventId` INTEGER NOT NULL, " +
            "`occurrenceDay` INTEGER NOT NULL, `channel` TEXT NOT NULL, `sentAt` INTEGER NOT NULL, `preview` TEXT NOT NULL, " +
            "FOREIGN KEY(`eventId`) REFERENCES `events`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"

    const val CREATE_GREETINGS_SENT_INDEX = "CREATE INDEX IF NOT EXISTS `index_greetings_sent_eventId` ON `greetings_sent` (`eventId`)"

    val V3_TO_V4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(CREATE_GREETING_TEMPLATES)
            db.execSQL(CREATE_GREETINGS_SENT)
            db.execSQL(CREATE_GREETINGS_SENT_INDEX)
        }
    }

    const val ADD_RULE_TIME_MODE = "ALTER TABLE `reminder_rules` ADD COLUMN `timeMode` TEXT NOT NULL DEFAULT 'FIXED'"

    val V4_TO_V5 = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(ADD_RULE_TIME_MODE)
        }
    }

    const val ADD_RULE_AUTO_SEND = "ALTER TABLE `reminder_rules` ADD COLUMN `autoSend` INTEGER NOT NULL DEFAULT 0"
    const val ADD_RULE_TEMPLATE_ID = "ALTER TABLE `reminder_rules` ADD COLUMN `templateId` INTEGER"

    val V5_TO_V6 = object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(ADD_RULE_AUTO_SEND)
            db.execSQL(ADD_RULE_TEMPLATE_ID)
        }
    }

    const val CREATE_CHECKLIST_ITEMS =
        "CREATE TABLE IF NOT EXISTS `checklist_items` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `eventId` INTEGER NOT NULL, " +
            "`kind` TEXT NOT NULL, `title` TEXT NOT NULL, `note` TEXT, `amount` INTEGER, `daysBefore` INTEGER, `done` INTEGER NOT NULL, " +
            "`sortOrder` INTEGER NOT NULL, FOREIGN KEY(`eventId`) REFERENCES `events`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"

    const val CREATE_CHECKLIST_ITEMS_INDEX = "CREATE INDEX IF NOT EXISTS `index_checklist_items_eventId` ON `checklist_items` (`eventId`)"

    val V6_TO_V7 = object : Migration(6, 7) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(CREATE_CHECKLIST_ITEMS)
            db.execSQL(CREATE_CHECKLIST_ITEMS_INDEX)
        }
    }

    const val CREATE_EVENT_GROUPS =
        "CREATE TABLE IF NOT EXISTS `event_groups` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `emoji` TEXT, " +
            "`colorArgb` INTEGER, `builtInKey` TEXT, `sortOrder` INTEGER NOT NULL, `tags` TEXT NOT NULL, `defaultChannel` TEXT, " +
            "`defaultTemplateId` INTEGER, `reminderRules` TEXT NOT NULL, `extraRecipients` TEXT NOT NULL)"

    const val CREATE_EVENT_GROUPS_INDEX = "CREATE UNIQUE INDEX IF NOT EXISTS `index_event_groups_builtInKey` ON `event_groups` (`builtInKey`)"

    const val CREATE_EVENT_GROUP_MEMBERS =
        "CREATE TABLE IF NOT EXISTS `event_group_members` (`eventId` INTEGER NOT NULL, `groupId` INTEGER NOT NULL, PRIMARY KEY(`eventId`, `groupId`), " +
            "FOREIGN KEY(`eventId`) REFERENCES `events`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , " +
            "FOREIGN KEY(`groupId`) REFERENCES `event_groups`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"

    const val CREATE_EVENT_GROUP_MEMBERS_INDEX = "CREATE INDEX IF NOT EXISTS `index_event_group_members_groupId` ON `event_group_members` (`groupId`)"

    val V7_TO_V8 = object : Migration(7, 8) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(CREATE_EVENT_GROUPS)
            db.execSQL(CREATE_EVENT_GROUPS_INDEX)
            db.execSQL(CREATE_EVENT_GROUP_MEMBERS)
            db.execSQL(CREATE_EVENT_GROUP_MEMBERS_INDEX)
        }
    }

    const val ADD_TEMPLATE_FOLDER = "ALTER TABLE `greeting_templates` ADD COLUMN `folder` TEXT"
    const val ADD_TEMPLATE_TAGS = "ALTER TABLE `greeting_templates` ADD COLUMN `tags` TEXT"
    const val ADD_TEMPLATE_GROUPS = "ALTER TABLE `greeting_templates` ADD COLUMN `groupIds` TEXT"

    val V8_TO_V9 = object : Migration(8, 9) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(ADD_TEMPLATE_FOLDER)
            db.execSQL(ADD_TEMPLATE_TAGS)
            db.execSQL(ADD_TEMPLATE_GROUPS)
        }
    }

    const val ADD_RULE_TO_PERSON = "ALTER TABLE `reminder_rules` ADD COLUMN `toPerson` INTEGER NOT NULL DEFAULT 1"
    const val ADD_RULE_TO_SELF = "ALTER TABLE `reminder_rules` ADD COLUMN `toSelf` INTEGER NOT NULL DEFAULT 0"
    const val ADD_RULE_TO_GROUPS = "ALTER TABLE `reminder_rules` ADD COLUMN `toGroupIds` TEXT"
    const val ADD_RULE_TO_EXTRA = "ALTER TABLE `reminder_rules` ADD COLUMN `toExtra` TEXT"
    const val ADD_SENT_RECIPIENT = "ALTER TABLE `greetings_sent` ADD COLUMN `recipient` TEXT"

    val V9_TO_V10 = object : Migration(9, 10) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(ADD_RULE_TO_PERSON)
            db.execSQL(ADD_RULE_TO_SELF)
            db.execSQL(ADD_RULE_TO_GROUPS)
            db.execSQL(ADD_RULE_TO_EXTRA)
            db.execSQL(ADD_SENT_RECIPIENT)
        }
    }

    const val ADD_EVENT_CALENDAR_SYNC = "ALTER TABLE `events` ADD COLUMN `calendarSync` TEXT NOT NULL DEFAULT 'FOLLOW'"

    val V10_TO_V11 = object : Migration(10, 11) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(ADD_EVENT_CALENDAR_SYNC)
        }
    }

    const val ADD_EVENT_SHOW_MITZVAH = "ALTER TABLE `events` ADD COLUMN `showMitzvah` INTEGER NOT NULL DEFAULT 0"

    val V11_TO_V12 = object : Migration(11, 12) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(ADD_EVENT_SHOW_MITZVAH)
        }
    }

    const val CREATE_PERSON_LINKS =
        "CREATE TABLE IF NOT EXISTS `person_links` (`fromId` INTEGER NOT NULL, `toId` INTEGER NOT NULL, `kind` TEXT NOT NULL, `viaId` INTEGER, " +
            "PRIMARY KEY(`fromId`, `toId`, `kind`), " +
            "FOREIGN KEY(`fromId`) REFERENCES `events`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , " +
            "FOREIGN KEY(`toId`) REFERENCES `events`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"

    const val CREATE_PERSON_LINKS_INDEX = "CREATE INDEX IF NOT EXISTS `index_person_links_toId` ON `person_links` (`toId`)"

    val V12_TO_V13 = object : Migration(12, 13) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(CREATE_PERSON_LINKS)
            db.execSQL(CREATE_PERSON_LINKS_INDEX)
        }
    }

    const val ADD_EVENT_PERSON_ID = "ALTER TABLE `events` ADD COLUMN `personId` INTEGER"

    const val CREATE_PEOPLE =
        "CREATE TABLE IF NOT EXISTS `people` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `gender` TEXT, `phone` TEXT, `email` TEXT, " +
            "`contactLookupUri` TEXT, `photoUri` TEXT, `relation` TEXT, `notes` TEXT, `createdAt` INTEGER NOT NULL)"

    val V13_TO_V14 = object : Migration(13, 14) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(ADD_EVENT_PERSON_ID)
            db.execSQL(CREATE_PEOPLE)
        }
    }

    val ALL: Array<Migration> = arrayOf(V1_TO_V2, V2_TO_V3, V3_TO_V4, V4_TO_V5, V5_TO_V6, V6_TO_V7, V7_TO_V8, V8_TO_V9, V9_TO_V10, V10_TO_V11, V11_TO_V12, V12_TO_V13, V13_TO_V14)
}
