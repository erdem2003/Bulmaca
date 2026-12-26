package com.voyaword.app.domain.engine

import com.voyaword.app.TestLevels.sampleGrid
import com.voyaword.app.domain.engine.GameAction.Check
import com.voyaword.app.domain.engine.GameAction.Delete
import com.voyaword.app.domain.engine.GameAction.InputLetter
import com.voyaword.app.domain.engine.GameAction.RevealLetter
import com.voyaword.app.domain.engine.GameAction.SelectCell
import com.voyaword.app.domain.engine.GameAction.SelectClue
import com.voyaword.app.domain.model.BoardState
import com.voyaword.app.domain.model.CheckMode
import com.voyaword.app.domain.model.Position
import com.voyaword.app.domain.model.Selection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Uses the sample grid drawn in TestLevels. w01 = SUN down from (1,1), w05 = SAD right from (1,1). */
class GameEngineTest {

    private val start = GameEngine.start(sampleGrid)

    private fun BoardState.play(vararg actions: GameAction, mode: CheckMode = CheckMode.ON_COMPLETE) =
        actions.fold(this) { state, action -> GameEngine.reduce(state, action, mode) }

    private fun BoardState.type(text: String, mode: CheckMode = CheckMode.ON_COMPLETE) =
        play(*text.map { InputLetter(it) }.toTypedArray(), mode = mode)

    private val BoardState.active get() = selection.activePosition

    // --- selection ---

    @Test
    fun `board opens on the first word's first cell`() {
        assertEquals(Selection("w01", Position(1, 1)), start.selection)
        assertFalse(start.isCompleted)
    }

    @Test
    fun `saved board opens on the first empty cell`() {
        val state = GameEngine.start(sampleGrid, entries = mapOf(Position(1, 1) to 'S'))
        assertEquals(Position(2, 1), state.active)
    }

    @Test
    fun `clue tap selects the top or bottom clue`() {
        assertEquals("w05", start.play(SelectClue(Position(1, 0), 0)).selection.wordId)
        assertEquals("w06", start.play(SelectClue(Position(1, 0), 1)).selection.wordId)
        assertEquals("w07", start.play(SelectClue(Position(3, 2), 1)).selection.wordId)
    }

    @Test
    fun `second tap on an intersection switches the word`() {
        val switched = start.play(SelectCell(Position(1, 1)))
        assertEquals(Selection("w05", Position(1, 1)), switched.selection)
        assertEquals("w01", switched.play(SelectCell(Position(1, 1))).selection.wordId)
    }

    @Test
    fun `tap inside the selected word only moves the cursor`() =
        assertEquals(Selection("w01", Position(2, 1)), start.play(SelectCell(Position(2, 1))).selection)

    @Test
    fun `tap on another word prefers the current direction`() {
        // (1,3) belongs to SAD (right) and DAY (down); SUN (down) is selected.
        assertEquals("w02", start.play(SelectCell(Position(1, 3))).selection.wordId)
        val fromRight = start.play(SelectClue(Position(1, 0), 1), SelectCell(Position(1, 3)))
        assertEquals("w05", fromRight.selection.wordId)
    }

    @Test
    fun `empty, clue and outside cells cannot be selected as letters`() {
        assertEquals(start, start.play(SelectCell(Position(0, 0)), SelectCell(Position(0, 1)), SelectCell(Position(9, 9))))
        assertEquals(start, start.play(SelectClue(Position(0, 0)), SelectClue(Position(1, 1))))
    }

    // --- typing and deleting ---

    @Test
    fun `typing fills the word and stays on its last cell`() {
        val state = start.type("sun")
        assertEquals("SUN", state.selectedWord.cells.map { state.entries[it] }.joinToString(""))
        assertEquals(Position(3, 1), state.active)
        assertEquals("w01", state.selection.wordId)
    }

    @Test
    fun `cursor skips filled cells and wraps to the first gap`() {
        val state = start.play(SelectCell(Position(2, 1))).type("U")
        assertEquals(Position(3, 1), state.active)
        assertEquals(Position(1, 1), state.type("N").active)
    }

    @Test
    fun `only letters A to Z are accepted`() = assertEquals(start, start.type("1İç "))

    @Test
    fun `delete clears the active cell, then walks back`() {
        val full = start.type("SUN")
        val once = full.play(Delete)
        assertEquals(Position(3, 1), once.active)
        assertEquals(setOf(Position(1, 1), Position(2, 1)), once.entries.keys)
        val twice = once.play(Delete)
        assertEquals(Position(2, 1), twice.active)
        assertEquals(setOf(Position(1, 1)), twice.entries.keys)
    }

    @Test
    fun `delete at the start of an empty word does nothing`() = assertEquals(start, start.play(Delete))

    // --- hints ---

    @Test
    fun `hint opens and locks the active cell and moves on`() {
        val state = start.play(RevealLetter)
        assertEquals('S', state.entries[Position(1, 1)])
        assertEquals(setOf(Position(1, 1)), state.revealed)
        assertEquals(1, state.hintsUsed)
        assertEquals(Position(2, 1), state.active)
    }

    @Test
    fun `locked cell can be neither overwritten nor deleted`() {
        val state = start.play(RevealLetter, SelectCell(Position(1, 1)))
        assertEquals('S', state.type("X").entries[Position(1, 1)])
        assertEquals('S', state.play(Delete).entries[Position(1, 1)])
        assertEquals('S', state.type("UN").play(Delete, Delete, Delete, Delete).entries[Position(1, 1)])
    }

    @Test
    fun `hint fixes the first wrong letter when the active one is right`() {
        val state = start.type("SXN").play(RevealLetter)
        assertEquals('U', state.entries[Position(2, 1)])
        assertEquals(setOf(Position(2, 1)), state.revealed)
    }

    @Test
    fun `hint is not spent on a correct word`() {
        val solved = start.type("SUN")
        assertFalse(GameEngine.canReveal(solved))
        assertEquals(solved, solved.play(RevealLetter))
    }

    // --- checking ---

    @Test
    fun `nothing is marked while typing in ON_COMPLETE mode until check`() {
        val state = start.type("SAN")
        assertTrue(state.markedWrong.isEmpty())
        assertEquals(setOf(Position(2, 1)), state.play(Check).markedWrong)
    }

    @Test
    fun `INSTANT mode marks a wrong letter at once and clears it when retyped`() {
        val wrong = start.type("X", CheckMode.INSTANT)
        assertEquals(setOf(Position(1, 1)), wrong.markedWrong)
        val fixed = wrong.play(SelectCell(Position(1, 1))).type("S", CheckMode.INSTANT)
        assertTrue(fixed.markedWrong.isEmpty())
    }

    @Test
    fun `intersection letter counts for both words`() {
        val state = start.type("SUN").play(SelectClue(Position(1, 0), 0))
        assertEquals(Position(1, 2), state.active)
        val solved = state.type("AD")
        assertTrue(AnswerChecker.isWordCorrect(sampleGrid, solved.entries, sampleGrid.wordsById.getValue("w01")))
        assertTrue(AnswerChecker.isWordCorrect(sampleGrid, solved.entries, sampleGrid.wordsById.getValue("w05")))
        assertFalse(solved.isCompleted)
    }

    @Test
    fun `full board with a mistake is not completed`() {
        val entries = sampleGrid.letterPositions.associateWith { 'Q' }
        assertTrue(AnswerChecker.isAllFilled(sampleGrid, entries))
        assertFalse(AnswerChecker.isCompleted(sampleGrid, entries))
    }

    @Test
    fun `last correct letter completes the level and freezes the board`() {
        val done = sampleGrid.puzzle.words.fold(start) { state, word ->
            val index = sampleGrid.puzzle.words.filter { it.cluePosition == word.cluePosition }
                .sortedBy { it.startPosition.row }.indexOf(word)
            val selected = state.play(SelectClue(word.cluePosition, index))
            word.cells.zip(word.answer.toList()).filter { it.first !in state.entries }
                .fold(selected) { s, (_, letter) -> s.play(InputLetter(letter)) }
        }
        assertTrue(done.isCompleted)
        assertEquals(done, done.play(Delete, InputLetter('A'), RevealLetter, Check))
    }

    @Test
    fun `starting over empties the board but keeps the used hints`() {
        val played = start.copy(hintsUsed = 2, revealed = setOf(Position(1, 1))).type("SX")
        assertEquals(start.copy(hintsUsed = 2), played.play(GameAction.Restart))
    }
}
