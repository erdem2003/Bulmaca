package com.voyaword.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PuzzleWordTest {

    private fun word(
        answer: String = "SUN",
        direction: Direction,
        clue: Position,
        start: Position,
    ) = PuzzleWord(
        id = "w",
        clue = "x",
        clueType = ClueType.TRANSLATION,
        answer = answer,
        direction = direction,
        cluePosition = clue,
        startPosition = start,
    )

    @Test
    fun `cells run to the right along the row`() {
        val w = word(answer = "TUNA", direction = Direction.RIGHT, clue = Position(1, 0), start = Position(2, 0))
        assertEquals(
            listOf(Position(2, 0), Position(2, 1), Position(2, 2), Position(2, 3)),
            w.cells,
        )
    }

    @Test
    fun `cells run down along the column`() {
        val w = word(answer = "SUN", direction = Direction.DOWN, clue = Position(0, 1), start = Position(1, 1))
        assertEquals(listOf(Position(1, 1), Position(2, 1), Position(3, 1)), w.cells)
    }

    @Test
    fun `cell count equals answer length`() {
        val w = word(answer = "HELLO", direction = Direction.RIGHT, clue = Position(0, 0), start = Position(0, 1))
        assertEquals(5, w.cells.size)
    }

    @Test
    fun `arrow RIGHT when start is right of clue and word runs right`() {
        assertEquals(ArrowType.RIGHT, word(direction = Direction.RIGHT, clue = Position(3, 2), start = Position(3, 3)).arrowType)
    }

    @Test
    fun `arrow DOWN when start is below clue and word runs down`() {
        assertEquals(ArrowType.DOWN, word(direction = Direction.DOWN, clue = Position(0, 1), start = Position(1, 1)).arrowType)
    }

    @Test
    fun `arrow DOWN_THEN_RIGHT when start is below clue and word runs right`() {
        assertEquals(
            ArrowType.DOWN_THEN_RIGHT,
            word(direction = Direction.RIGHT, clue = Position(1, 0), start = Position(2, 0)).arrowType,
        )
    }

    @Test
    fun `arrow RIGHT_THEN_DOWN when start is right of clue and word runs down`() {
        assertEquals(
            ArrowType.RIGHT_THEN_DOWN,
            word(direction = Direction.DOWN, clue = Position(0, 0), start = Position(0, 1)).arrowType,
        )
    }

    @Test
    fun `arrow is null for any other offset`() {
        assertNull(word(direction = Direction.DOWN, clue = Position(0, 1), start = Position(2, 1)).arrowType)
        assertNull(word(direction = Direction.RIGHT, clue = Position(1, 1), start = Position(1, 0)).arrowType)
        assertNull(word(direction = Direction.RIGHT, clue = Position(0, 0), start = Position(1, 1)).arrowType)
        assertNull(word(direction = Direction.DOWN, clue = Position(1, 1), start = Position(1, 1)).arrowType)
    }
}
