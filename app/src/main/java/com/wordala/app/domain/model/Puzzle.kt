package com.wordala.app.domain.model

/** A level as defined in JSON, after mapping to the domain. Not yet validated. */
data class Puzzle(
    val id: Int,
    val title: String,
    val difficulty: Int,
    val rows: Int,
    val columns: Int,
    val words: List<PuzzleWord>,
) {
    fun contains(position: Position): Boolean =
        position.row in 0 until rows && position.column in 0 until columns
}
