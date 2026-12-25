package com.crosspaw.app.domain.engine

import com.crosspaw.app.domain.model.Position
import com.crosspaw.app.domain.model.PuzzleCell
import com.crosspaw.app.domain.model.PuzzleGrid
import com.crosspaw.app.domain.model.PuzzleWord

/** Compares the player's letters with the solution. An empty cell is never correct. */
object AnswerChecker {

    fun isCellCorrect(grid: PuzzleGrid, entries: Map<Position, Char>, position: Position): Boolean {
        val cell = grid.cellAt(position) as? PuzzleCell.Letter ?: return false
        return entries[position] == cell.solution
    }

    fun isWordCorrect(grid: PuzzleGrid, entries: Map<Position, Char>, word: PuzzleWord): Boolean =
        word.cells.all { isCellCorrect(grid, entries, it) }

    /** Cells that are filled but wrong. */
    fun wrongPositions(grid: PuzzleGrid, entries: Map<Position, Char>): Set<Position> =
        entries.keys.filterNot { isCellCorrect(grid, entries, it) }.toSet()

    fun isAllFilled(grid: PuzzleGrid, entries: Map<Position, Char>): Boolean =
        entries.keys.containsAll(grid.letterPositions)

    fun isCompleted(grid: PuzzleGrid, entries: Map<Position, Char>): Boolean =
        grid.letterPositions.all { isCellCorrect(grid, entries, it) }
}
