package com.ohadsam.specialevents.data

import com.ohadsam.specialevents.data.db.Migrations
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

class MigrationSchemaV14Test {
    @Test
    fun peopleTableAndPersonIdColumnMatchTheGeneratedSchema() {
        val file = File("schemas/com.ohadsam.specialevents.data.db.AppDatabase/14.json").takeIf { it.exists() }
        assumeTrue("schemas/.../14.json not committed yet", file != null)
        val text = file!!.readText()
        val table = Regex("\"tableName\": \"people\",\\s*\"createSql\": \"((?:[^\"\\\\]|\\\\.)*)\"").find(text)?.groupValues?.get(1)?.replace("\\\"", "\"")?.replace("`\${TABLE_NAME}`", "`people`")
        assertEquals(Migrations.CREATE_PEOPLE, table)
        assertTrue(text.contains("`personId` INTEGER"))
        assertTrue(Migrations.ADD_EVENT_PERSON_ID.endsWith("`personId` INTEGER"))
    }
}
