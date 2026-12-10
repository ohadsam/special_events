package com.ohadsam.specialevents.data

import com.ohadsam.specialevents.data.db.Migrations
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test

class MigrationSchemaV12Test {
    private fun createSql(version: Int, table: String): String? {
        val file = File("schemas/com.ohadsam.specialevents.data.db.AppDatabase/$version.json").takeIf { it.exists() } ?: return null
        val m = Regex("\"tableName\": \"$table\",\\s*\"createSql\": \"((?:[^\"\\\\]|\\\\.)*)\"").find(file.readText()) ?: return null
        return m.groupValues[1].replace("\\\"", "\"").replace("\\\\", "\\")
    }

    @Test
    fun eventsGainTheShowMitzvahColumnAtTheEnd() {
        val v11 = createSql(11, "events")
        val v12 = createSql(12, "events")
        assumeTrue("schemas/.../12.json not committed yet", v11 != null && v12 != null)
        assertEquals(v11!!.removeSuffix(")") + ", `showMitzvah` INTEGER NOT NULL DEFAULT 0)", v12!!)
        assertEquals("ALTER TABLE `events` ADD COLUMN `showMitzvah` INTEGER NOT NULL DEFAULT 0", Migrations.ADD_EVENT_SHOW_MITZVAH)
    }
}
