package com.crosspaw.app.domain.model

/**
 * A built, validated grid. Created by PuzzleGridBuilder (phase 2); [cells] is indexed
 * as `cells[row][column]` and covers the whole puzzle.
 */
data class PuzzleGrid(
    val puzzle: Puzzle,
    val cells: List<List<PuzzleCell>>,
    val wordsById: Map<String, PuzzleWord>,
) {
    fun cellAt(position: Position): PuzzleCell = cells[position.row][position.column]

    fun wordsAt(position: Position): List<PuzzleWord> = when (val cell = cellAt(position)) {
        is PuzzleCell.Letter -> cell.wordIds.mapNotNull(wordsById::get)
        is PuzzleCell.Clue -> cell.wordIds.mapNotNull(wordsById::get)
        is PuzzleCell.Empty -> emptyList()
    }

    val letterPositions: Set<Position> by lazy {
        cells.flatten().filterIsInstance<PuzzleCell.Letter>().map { it.position }.toSet()
    }
}
