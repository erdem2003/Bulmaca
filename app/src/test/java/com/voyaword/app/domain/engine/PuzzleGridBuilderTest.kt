package com.voyaword.app.domain.engine

import com.voyaword.app.TestLevels.sample
import com.voyaword.app.TestLevels.sampleGrid
import com.voyaword.app.TestLevels.sampleWith
import com.voyaword.app.domain.model.Position
import com.voyaword.app.domain.model.PuzzleCell
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PuzzleGridBuilderTest {

    @Test
    fun `grid covers the whole puzzle with the right cells`() {
        val drawn = sampleGrid.cells.joinToString("/") { row ->
            row.joinToString("") {
                when (it) {
                    is PuzzleCell.Clue -> "#"
                    is PuzzleCell.Empty -> "."
                    is PuzzleCell.Letter -> it.solution.toString()
                }
            }
        }
        assertEquals(".#.###/#SADIB/TUNACU/.N#YES", drawn)
        assertEquals(15, sampleGrid.letterPositions.size)
    }

    @Test
    fun `intersection is one cell shared by two words`() {
        assertEquals(PuzzleCell.Letter(Position(1, 1), 'S', listOf("w01", "w05")), sampleGrid.cellAt(Position(1, 1)))
        assertEquals(PuzzleCell.Letter(Position(1, 2), 'A', listOf("w05")), sampleGrid.cellAt(Position(1, 2)))
    }

    @Test
    fun `double clue puts the word starting to the right on top whatever the file order`() {
        val expected = PuzzleCell.Clue(Position(1, 0), listOf("w05", "w06"))
        assertEquals(expected, sampleGrid.cellAt(Position(1, 0)))
        val reversed = PuzzleGridBuilder.build(sample.copy(words = sample.words.reversed())).getOrThrow()
        assertEquals(expected, reversed.cellAt(Position(1, 0)))
    }

    @Test
    fun `invalid level is not built`() {
        val error = PuzzleGridBuilder.build(sampleWith("w05") { it.copy(answer = "SAT") }).exceptionOrNull()
        assertTrue(error is InvalidLevelException)
    }
}
