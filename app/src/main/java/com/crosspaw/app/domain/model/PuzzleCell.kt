package com.crosspaw.app.domain.model

/** One cell of the built grid. */
sealed interface PuzzleCell {
    val position: Position

    /** A cell that is neither a clue nor a letter. */
    data class Empty(override val position: Position) : PuzzleCell

    /**
     * A clue cell holding one or two clues. With two, [wordIds] index 0 is the top half
     * (the word starting to the right) and index 1 the bottom half (the word starting below).
     */
    data class Clue(
        override val position: Position,
        val wordIds: List<String>,
    ) : PuzzleCell

    /**
     * A letter cell. At an intersection [wordIds] has two entries but the cell still has a
     * single [solution] letter.
     */
    data class Letter(
        override val position: Position,
        val solution: Char,
        val wordIds: List<String>,
    ) : PuzzleCell
}
