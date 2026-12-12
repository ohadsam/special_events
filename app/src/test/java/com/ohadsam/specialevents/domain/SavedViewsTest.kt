package com.ohadsam.specialevents.domain

import com.ohadsam.specialevents.domain.views.DisplayMode
import com.ohadsam.specialevents.domain.views.GroupBy
import com.ohadsam.specialevents.domain.views.SavedView
import com.ohadsam.specialevents.domain.views.SavedViews
import com.ohadsam.specialevents.domain.views.SortBy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SavedViewsTest {
    private fun view(name: String, by: GroupBy = GroupBy.MONTH) =
        SavedView(name, by, SortBy.NAME, false, DisplayMode.COMPACT, true, setOf(EventType.BIRTHDAY), setOf("משפחה"), setOf(3L), true)

    @Test
    fun roundTrips() {
        val v = view("יומולדות")
        assertEquals(listOf(v), SavedViews.decode(SavedViews.encode(listOf(v))))
    }

    @Test
    fun sameNameReplacesIgnoringCase() {
        val all = SavedViews.upsert(SavedViews.upsert(emptyList(), view("Family")), view("family", GroupBy.TYPE))
        assertEquals(1, all.size)
        assertEquals(GroupBy.TYPE, all[0].groupBy)
    }

    @Test
    fun blankNameIsIgnoredAndDeleteWorks() {
        assertTrue(SavedViews.upsert(emptyList(), view("  ")).isEmpty())
        assertTrue(SavedViews.remove(listOf(view("a")), "A").isEmpty())
    }

    @Test
    fun garbageAndUnknownValuesAreTolerated() {
        assertTrue(SavedViews.decode("not json").isEmpty())
        assertTrue(SavedViews.decode("").isEmpty())
        val v = SavedViews.decode("""[{"name":"x","groupBy":"NOPE","types":["BIRTHDAY","???"]},{"nameless":1}]""")
        assertEquals(1, v.size)
        assertEquals(GroupBy.PROXIMITY, v[0].groupBy)
        assertEquals(setOf(EventType.BIRTHDAY), v[0].types)
    }

    @Test
    fun listIsCapped() {
        var all = emptyList<SavedView>()
        repeat(SavedViews.MAX_VIEWS + 5) { all = SavedViews.upsert(all, view("v$it")) }
        assertEquals(SavedViews.MAX_VIEWS, all.size)
        assertEquals("v${SavedViews.MAX_VIEWS + 4}", all.last().name)
    }
}
