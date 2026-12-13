package com.ohadsam.specialevents.domain

import com.ohadsam.specialevents.domain.search.GlobalEntry
import com.ohadsam.specialevents.domain.search.GlobalKind
import com.ohadsam.specialevents.domain.search.GlobalSearch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GlobalSearchKindsTest {
    @Test
    fun manyGuideMatchesDoNotCrowdOutSettings() {
        val guide = (1..20).map { GlobalEntry(GlobalKind.GUIDE, "מדריך $it", null, "גיבוי ושחזור", "guide:$it") }
        val setting = GlobalEntry(GlobalKind.SETTING, "הגדרות גיבוי", null, "", "section:backup")
        val hits = GlobalSearch.search("גיבוי", guide + setting)
        assertTrue(hits.any { it.kind == GlobalKind.SETTING })
        assertEquals(GlobalKind.SETTING, hits.first().kind)
        assertEquals(4, hits.count { it.kind == GlobalKind.GUIDE })
    }
}
