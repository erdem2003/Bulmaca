package com.crosspaw.app.domain.model

/** The selected word and the cell the next letter goes to; the cell always belongs to the word. */
data class Selection(val wordId: String, val activePosition: Position)

/** When wrong letters are revealed to the player (docs/GAMEPLAY.md §5.1). */
enum class CheckMode {
    /** Nothing is marked while typing; the board is checked once every cell is filled. */
    ON_COMPLETE,

    /** Each letter is checked as it is typed. */
    INSTANT,
}

/**
 * Everything that changes while a level is played. Letters are stored per cell, so an
 * intersection holds one letter shared by both words.
 *
 * @property revealed cells opened with a hint; they are locked.
 * @property markedWrong cells currently shown as wrong.
 */
data class BoardState(
    val grid: PuzzleGrid,
    val entries: Map<Position, Char>,
    val revealed: Set<Position>,
    val markedWrong: Set<Position>,
    val selection: Selection,
    val hintsUsed: Int,
    val isCompleted: Boolean,
) {
    val selectedWord: PuzzleWord get() = grid.wordsById.getValue(selection.wordId)
}
