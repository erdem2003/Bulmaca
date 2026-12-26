package com.voyaword.app.data

import com.voyaword.app.data.local.ProgressCodec
import com.voyaword.app.domain.model.MapProgress
import com.voyaword.app.domain.model.Position
import com.voyaword.app.domain.model.SavedBoard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProgressCodecTest {

    @Test
    fun `stars survive a round trip`() {
        val progress = MapProgress(listOf(3, 1, 2))
        assertEquals(progress, ProgressCodec.decodeStars(ProgressCodec.encodeStars(progress)))
    }

    @Test
    fun `missing or damaged stars give a new player or the valid start`() {
        assertEquals(MapProgress(), ProgressCodec.decodeStars(null))
        assertEquals(MapProgress(), ProgressCodec.decodeStars(""))
        assertEquals(MapProgress(listOf(3, 2)), ProgressCodec.decodeStars("3,2,9,1"))
        assertEquals(MapProgress(listOf(1)), ProgressCodec.decodeStars("1,x,3"))
    }

    @Test
    fun `board survives a round trip`() {
        val board = SavedBoard(7, mapOf(Position(1, 2) to 'Q', Position(0, 3) to 'Z'), setOf(Position(1, 2)), 1)
        assertEquals(board, ProgressCodec.decodeBoard(ProgressCodec.encodeBoard(board)))
        val empty = SavedBoard(2, emptyMap(), emptySet(), 0)
        assertEquals(empty, ProgressCodec.decodeBoard(ProgressCodec.encodeBoard(empty)))
    }

    @Test
    fun `damaged board is dropped`() {
        assertNull(ProgressCodec.decodeBoard(null))
        assertNull(ProgressCodec.decodeBoard("garbage"))
        assertNull(ProgressCodec.decodeBoard("3|1,2,é||0"))
        assertNull(ProgressCodec.decodeBoard("3|1,x,A||0"))
    }
}
