package com.voyaword.app.domain.model

/**
 * One answer in a puzzle. [answer] is already normalized (upper-case A–Z) by the data layer.
 */
data class PuzzleWord(
    val id: String,
    val clue: String,
    val clueType: ClueType,
    val answer: String,
    val direction: Direction,
    val cluePosition: Position,
    val startPosition: Position,
    /** An emoji shown instead of the clue text; the text is still read out by screen readers. */
    val picture: String? = null,
) {
    /** The cell of each letter, in order. Size equals [answer] length. */
    val cells: List<Position> = List(answer.length) { index ->
        Position(
            row = startPosition.row + index * direction.rowStep,
            column = startPosition.column + index * direction.columnStep,
        )
    }

    /** The clue cell's arrow, or null if the clue/start placement is invalid (V-09). */
    val arrowType: ArrowType? = ArrowType.of(direction, startPosition - cluePosition)
}
