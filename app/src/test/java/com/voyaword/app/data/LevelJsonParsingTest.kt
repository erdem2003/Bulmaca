package com.voyaword.app.data

import com.voyaword.app.TestLevels
import com.voyaword.app.data.local.LevelJson
import com.voyaword.app.data.mapper.LevelMapper
import com.voyaword.app.domain.model.ArrowType
import com.voyaword.app.domain.model.ClueType
import com.voyaword.app.domain.model.Direction
import com.voyaword.app.domain.model.Position
import kotlinx.serialization.SerializationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LevelJsonParsingTest {

    @Test
    fun `sample level parses and maps to a Puzzle`() {
        val puzzle = TestLevels.sample

        assertEquals(1, puzzle.id)
        assertEquals(4, puzzle.rows)
        assertEquals(6, puzzle.columns)
        assertEquals(listOf("SUN", "DAY", "ICE", "BUS", "SAD", "TUNA", "YES"), puzzle.words.map { it.answer })
        assertTrue(puzzle.words.all { it.clueType == ClueType.TRANSLATION })
    }

    @Test
    fun `sample level has the expected arrows`() {
        val words = TestLevels.sample.words.associateBy { it.id }

        assertEquals(ArrowType.DOWN, words.getValue("w01").arrowType)
        assertEquals(ArrowType.RIGHT, words.getValue("w05").arrowType)
        assertEquals(ArrowType.DOWN_THEN_RIGHT, words.getValue("w06").arrowType)
        assertEquals(ArrowType.RIGHT, words.getValue("w07").arrowType)
        assertTrue(words.values.all { it.arrowType != null })
    }

    @Test
    fun `sample level double clue cell holds SAD and TUNA`() {
        val words = TestLevels.sample.words
        val atDoubleClue = words.filter { it.cluePosition == Position(1, 0) }

        assertEquals(listOf("SAD", "TUNA"), atDoubleClue.map { it.answer })
        assertEquals(Direction.RIGHT, atDoubleClue[1].direction)
    }

    @Test
    fun `sample level intersections agree on a single letter`() {
        val words = TestLevels.sample.words
        val lettersByCell = mutableMapOf<Position, MutableSet<Char>>()
        words.forEach { w -> w.cells.forEachIndexed { i, p -> lettersByCell.getOrPut(p) { mutableSetOf() } += w.answer[i] } }

        assertTrue(lettersByCell.values.all { it.size == 1 })
        assertEquals('S', lettersByCell.getValue(Position(1, 1)).single())
        assertEquals('A', lettersByCell.getValue(Position(2, 3)).single())
    }

    @Test
    fun `unknown fields are ignored`() {
        val json = """
            {"schemaVersion":2,"id":9,"difficulty":1,"rows":2,"columns":3,"futureField":true,
             "words":[{"id":"w1","clues":{"en":"c"},"answer":"ab","direction":"RIGHT","extra":1,
                       "cluePosition":{"row":0,"column":0},"startPosition":{"row":0,"column":1}}]}
        """.trimIndent()

        assertEquals("AB", LevelMapper.toDomain(LevelJson.decode(json), "en").words.single().answer)
    }

    @Test(expected = SerializationException::class)
    fun `missing required field fails`() {
        LevelJson.decode("""{"schemaVersion":2,"id":1,"difficulty":1,"rows":2,"columns":3}""")
    }
}
