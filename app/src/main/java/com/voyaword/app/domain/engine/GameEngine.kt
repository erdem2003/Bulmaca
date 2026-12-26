package com.voyaword.app.domain.engine

import com.voyaword.app.domain.model.BoardState
import com.voyaword.app.domain.model.CheckMode
import com.voyaword.app.domain.model.Position
import com.voyaword.app.domain.model.PuzzleCell
import com.voyaword.app.domain.model.PuzzleGrid
import com.voyaword.app.domain.model.PuzzleWord
import com.voyaword.app.domain.model.Selection

/**
 * The rules of play (docs/GAMEPLAY.md §3-§6) as a pure function: the same state and action
 * always give the same result. Once the level is completed the board no longer changes.
 */
object GameEngine {

    /** Opens a board, optionally restoring saved progress. The first word is selected. */
    fun start(
        grid: PuzzleGrid,
        entries: Map<Position, Char> = emptyMap(),
        revealed: Set<Position> = emptySet(),
        hintsUsed: Int = 0,
    ): BoardState {
        val word = grid.puzzle.words.first()
        return BoardState(
            grid = grid,
            entries = entries,
            revealed = revealed,
            markedWrong = emptySet(),
            selection = Selection(word.id, firstOpenCell(word, entries)),
            hintsUsed = hintsUsed,
            isCompleted = AnswerChecker.isCompleted(grid, entries),
        )
    }

    fun reduce(state: BoardState, action: GameAction, mode: CheckMode = CheckMode.ON_COMPLETE): BoardState {
        if (state.isCompleted) return state
        return when (action) {
            GameAction.Restart -> start(state.grid, hintsUsed = state.hintsUsed)
            is GameAction.SelectClue -> selectClue(state, action.position, action.index)
            is GameAction.SelectCell -> selectCell(state, action.position)
            is GameAction.InputLetter -> inputLetter(state, action.letter.uppercaseChar(), mode)
            GameAction.Delete -> delete(state)
            GameAction.RevealLetter -> revealLetter(state)
            GameAction.Check -> state.copy(markedWrong = AnswerChecker.wrongPositions(state.grid, state.entries))
        }
    }

    /** True if a hint would open a letter in the selected word. */
    fun canReveal(state: BoardState): Boolean = !state.isCompleted && revealTarget(state) != null

    private fun selectClue(state: BoardState, position: Position, index: Int): BoardState {
        val cell = cellOrNull(state.grid, position) as? PuzzleCell.Clue ?: return state
        val wordId = cell.wordIds.getOrNull(index) ?: cell.wordIds.last()
        val word = state.grid.wordsById.getValue(wordId)
        return state.copy(selection = Selection(wordId, firstOpenCell(word, state.entries)))
    }

    private fun selectCell(state: BoardState, position: Position): BoardState {
        val cell = cellOrNull(state.grid, position) as? PuzzleCell.Letter ?: return state
        val current = state.selection
        val wordId = when {
            current.wordId in cell.wordIds ->
                if (position == current.activePosition) {
                    cell.wordIds.firstOrNull { it != current.wordId } ?: current.wordId
                } else {
                    current.wordId
                }
            else -> {
                val direction = state.selectedWord.direction
                cell.wordIds.firstOrNull { state.grid.wordsById.getValue(it).direction == direction }
                    ?: cell.wordIds.first()
            }
        }
        return state.copy(selection = Selection(wordId, position))
    }

    private fun inputLetter(state: BoardState, letter: Char, mode: CheckMode): BoardState {
        if (letter !in 'A'..'Z') return state
        val active = state.selection.activePosition
        if (active in state.revealed) {
            val cells = state.selectedWord.cells
            val next = cells.drop(cells.indexOf(active) + 1).firstOrNull { it !in state.revealed } ?: return state
            return state.moveTo(next)
        }
        val entries = state.entries + (active to letter)
        val isWrong = mode == CheckMode.INSTANT && !AnswerChecker.isCellCorrect(state.grid, entries, active)
        return state.copy(
            entries = entries,
            markedWrong = if (isWrong) state.markedWrong + active else state.markedWrong - active,
            isCompleted = AnswerChecker.isCompleted(state.grid, entries),
        ).advance()
    }

    private fun delete(state: BoardState): BoardState {
        val active = state.selection.activePosition
        val cells = state.selectedWord.cells
        val target = if (active in state.entries && active !in state.revealed) {
            active
        } else {
            cells.take(cells.indexOf(active)).lastOrNull { it !in state.revealed } ?: return state
        }
        return state.copy(
            entries = state.entries - target,
            markedWrong = state.markedWrong - target,
        ).moveTo(target)
    }

    private fun revealLetter(state: BoardState): BoardState {
        val target = revealTarget(state) ?: return state
        val solution = (state.grid.cellAt(target) as PuzzleCell.Letter).solution
        val entries = state.entries + (target to solution)
        return state.copy(
            entries = entries,
            revealed = state.revealed + target,
            markedWrong = state.markedWrong - target,
            hintsUsed = state.hintsUsed + 1,
            isCompleted = AnswerChecker.isCompleted(state.grid, entries),
        ).moveTo(target).advance()
    }

    /** The active cell if it is empty or wrong, else the first such cell of the selected word. */
    private fun revealTarget(state: BoardState): Position? {
        val needsHelp = { p: Position -> !AnswerChecker.isCellCorrect(state.grid, state.entries, p) }
        return state.selection.activePosition.takeIf(needsHelp) ?: state.selectedWord.cells.firstOrNull(needsHelp)
    }

    /**
     * Moves to the next empty cell of the word, searching from the word's start when there is none
     * ahead. In a full word it moves one cell, staying on the last one. Never leaves the word.
     */
    private fun BoardState.advance(): BoardState {
        val cells = selectedWord.cells
        val index = cells.indexOf(selection.activePosition)
        val next = (cells.drop(index + 1) + cells.take(index)).firstOrNull { it !in entries }
            ?: cells.getOrElse(index + 1) { cells.last() }
        return moveTo(next)
    }

    private fun BoardState.moveTo(position: Position) = copy(selection = selection.copy(activePosition = position))

    private fun firstOpenCell(word: PuzzleWord, entries: Map<Position, Char>): Position =
        word.cells.firstOrNull { it !in entries } ?: word.cells.first()

    private fun cellOrNull(grid: PuzzleGrid, position: Position): PuzzleCell? =
        if (grid.puzzle.contains(position)) grid.cellAt(position) else null
}
