package com.crosspaw.app.domain.model

/**
 * The arrow drawn in a clue cell. It is not stored in level JSON; it is derived from the
 * word's [Direction] and the offset from the clue cell to the first letter
 * (docs/LEVEL_DATA_FORMAT.md §3).
 */
enum class ArrowType {
    /** Start is right of the clue, word runs right. */
    RIGHT,

    /** Start is below the clue, word runs down. */
    DOWN,

    /** Start is below the clue, word runs right (bent arrow). */
    DOWN_THEN_RIGHT,

    /** Start is right of the clue, word runs down (bent arrow). */
    RIGHT_THEN_DOWN,
    ;

    companion object {
        private val RIGHT_OF_CLUE = Position(0, 1)
        private val BELOW_CLUE = Position(1, 0)

        /** Returns the arrow for this combination, or null if the combination is not allowed (V-09). */
        fun of(direction: Direction, startMinusClue: Position): ArrowType? = when {
            direction == Direction.RIGHT && startMinusClue == RIGHT_OF_CLUE -> RIGHT
            direction == Direction.DOWN && startMinusClue == BELOW_CLUE -> DOWN
            direction == Direction.RIGHT && startMinusClue == BELOW_CLUE -> DOWN_THEN_RIGHT
            direction == Direction.DOWN && startMinusClue == RIGHT_OF_CLUE -> RIGHT_THEN_DOWN
            else -> null
        }
    }
}
