package com.ohadsam.specialevents.domain

import com.ohadsam.specialevents.domain.stickers.StickerCategory
import com.ohadsam.specialevents.domain.stickers.Stickers
import com.ohadsam.specialevents.ui.stickers.STICKER_ART
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StickersTest {
    @Test
    fun catalogIsCompleteAndUnique() {
        assertEquals(144, Stickers.all.size)
        assertEquals(Stickers.all.size, Stickers.all.map { it.id }.toSet().size)
        StickerCategory.entries.forEach { assertEquals(it.name, 24, Stickers.inCategory(it).size) }
        assertTrue(Stickers.all.all { it.emoji.isNotEmpty() })
    }

    @Test
    fun everyStickerHasPictureAndName() {
        Stickers.all.forEach { assertNotNull(it.id, STICKER_ART[it.id]) }
        assertEquals(Stickers.all.map { it.id }.toSet(), STICKER_ART.keys)
    }

    @Test
    fun keyRoundTripsAndEmojiIsNotASticker() {
        val first = Stickers.all.first()
        assertEquals(first, Stickers.find(Stickers.key(first.id)))
        assertTrue(Stickers.isKey(Stickers.key(first.id)))
        assertFalse(Stickers.isKey("🎂"))
        assertNull(Stickers.find("🎂"))
        assertNull(Stickers.find(null))
    }

    @Test
    fun textStandInsAreSafe() {
        assertEquals("🎂", Stickers.iconText("🎂", "x"))
        assertEquals("x", Stickers.iconText(null, "x"))
        assertEquals("x", Stickers.iconText("", "x"))
        // An id from a newer app version (or a damaged file) must never show as raw "s:..." text.
        assertEquals("x", Stickers.iconText("s:from_the_future", "x"))
        val memorial = Stickers.all.first { it.id == "occasions_memorial_candle" }
        assertEquals(memorial.emoji, Stickers.iconText(Stickers.key(memorial.id), "x"))
    }
}
