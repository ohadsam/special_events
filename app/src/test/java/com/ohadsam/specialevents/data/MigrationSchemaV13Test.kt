package com.ohadsam.specialevents.data

import com.ohadsam.specialevents.data.db.Migrations
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test

class MigrationSchemaV13Test {
    @Test
    fun personLinksTableMatchesTheGeneratedSchema() {
        val file = File("schemas/com.ohadsam.specialevents.data.db.AppDatabase/13.json").takeIf { it.exists() }
        assumeTrue("schemas/.../13.json not committed yet", file != null)
        val text = file!!.readText()
        val table = Regex("\"tableName\": \"person_links\",\\s*\"createSql\": \"((?:[^\"\\\\]|\\\\.)*)\"").find(text)?.groupValues?.get(1)?.replace("\\\"", "\"")?.replace("`\${TABLE_NAME}`", "`person_links`")
        assertEquals(Migrations.CREATE_PERSON_LINKS, table)
        val index = Regex("\"name\": \"index_person_links_toId\",.*?\"createSql\": \"((?:[^\"\\\\]|\\\\.)*)\"", RegexOption.DOT_MATCHES_ALL).find(text)?.groupValues?.get(1)?.replace("\\\"", "\"")?.replace("`\${TABLE_NAME}`", "`person_links`")
        assertEquals(Migrations.CREATE_PERSON_LINKS_INDEX, index)
    }
}
