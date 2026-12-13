package com.wordala.app.data

import com.wordala.app.data.local.LevelJson
import com.wordala.app.data.mapper.LevelMapper
import com.wordala.app.domain.model.ArrowType
import com.wordala.app.domain.model.ClueType
import com.wordala.app.domain.model.Direction
import com.wordala.app.domain.model.Position
import kotlinx.serialization.SerializationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LevelJsonParsingTest {

    private fun readLevel(name: String): String =
        File("src/main/assets/levels/$name").readText(Charsets.UTF_8)

    @Test
    fun `level_001 parses and maps to a Puzzle`() {
        val puzzle = LevelMapper.toDomain(LevelJson.decode(readLevel("level_001.json")))

        assertEquals(1, puzzle.id)
        assertEquals("İlk Adımlar", puzzle.title)
        assertEquals(4, puzzle.rows)
        assertEquals(6, puzzle.columns)
        assertEquals(listOf("SUN", "DAY", "ICE", "BUS", "SAD", "TUNA", "YES"), puzzle.words.map { it.answer })
        assertTrue(puzzle.words.all { it.clueType == ClueType.TR_MEANING })
    }

    @Test
    fun `level_001 has the expected arrows`() {
        val words = LevelMapper.toDomain(LevelJson.decode(readLevel("level_001.json"))).words.associateBy { it.id }

        assertEquals(ArrowType.DOWN, words.getValue("w01").arrowType)
        assertEquals(ArrowType.RIGHT, words.getValue("w05").arrowType)
        assertEquals(ArrowType.DOWN_THEN_RIGHT, words.getValue("w06").arrowType)
        assertEquals(ArrowType.RIGHT, words.getValue("w07").arrowType)
        assertTrue(words.values.all { it.arrowType != null })
    }

    @Test
    fun `level_001 double clue cell holds SAD and TUNA`() {
        val words = LevelMapper.toDomain(LevelJson.decode(readLevel("level_001.json"))).words
        val atDoubleClue = words.filter { it.cluePosition == Position(1, 0) }

        assertEquals(listOf("SAD", "TUNA"), atDoubleClue.map { it.answer })
        assertEquals(Direction.RIGHT, atDoubleClue[1].direction)
    }

    @Test
    fun `level_001 intersections agree on a single letter`() {
        val words = LevelMapper.toDomain(LevelJson.decode(readLevel("level_001.json"))).words
        val lettersByCell = mutableMapOf<Position, MutableSet<Char>>()
        words.forEach { w -> w.cells.forEachIndexed { i, p -> lettersByCell.getOrPut(p) { mutableSetOf() } += w.answer[i] } }

        assertTrue(lettersByCell.values.all { it.size == 1 })
        assertEquals('S', lettersByCell.getValue(Position(1, 1)).single())
        assertEquals('A', lettersByCell.getValue(Position(2, 3)).single())
    }

    @Test
    fun `unknown fields are ignored`() {
        val json = """
            {"schemaVersion":1,"id":9,"title":"T","difficulty":1,"rows":2,"columns":3,"futureField":true,
             "words":[{"id":"w1","clue":"c","answer":"ab","direction":"RIGHT","extra":1,
                       "cluePosition":{"row":0,"column":0},"startPosition":{"row":0,"column":1}}]}
        """.trimIndent()

        assertEquals("AB", LevelMapper.toDomain(LevelJson.decode(json)).words.single().answer)
    }

    @Test(expected = SerializationException::class)
    fun `missing required field fails`() {
        LevelJson.decode("""{"schemaVersion":1,"id":1,"title":"T","difficulty":1,"rows":2,"columns":3}""")
    }
}
