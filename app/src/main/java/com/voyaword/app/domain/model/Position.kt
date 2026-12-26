package com.voyaword.app.domain.model

/** A grid cell address, 0-based. [row] grows downward, [column] grows to the right. */
data class Position(val row: Int, val column: Int) {
    operator fun minus(other: Position): Position = Position(row - other.row, column - other.column)
}
