package com.ohadsam.specialevents.domain

import com.ohadsam.specialevents.domain.groups.GroupOrder
import org.junit.Assert.assertEquals
import org.junit.Test

class GroupOrderTest {
    private val ids = listOf(1L, 2L, 3L, 4L)

    @Test
    fun movesOnePlaceUpAndDown() {
        assertEquals(listOf(1L, 3L, 2L, 4L), GroupOrder.move(ids, 3L, -1))
        assertEquals(listOf(1L, 3L, 2L, 4L), GroupOrder.move(ids, 2L, 1))
    }

    @Test
    fun edgesAndUnknownIdsChangeNothing() {
        assertEquals(ids, GroupOrder.move(ids, 1L, -1))
        assertEquals(ids, GroupOrder.move(ids, 4L, 1))
        assertEquals(ids, GroupOrder.move(ids, 99L, 1))
    }
}
