package com.crosspaw.app.domain.model

/** A level left unfinished: the letters typed, the cells opened with hints and the hints spent. */
data class SavedBoard(
    val levelId: Int,
    val entries: Map<Position, Char>,
    val revealed: Set<Position>,
    val hintsUsed: Int,
)

/** Everything the player keeps between launches. */
data class SavedGame(
    val tours: Map<Tour, MapProgress> = Tour.entries.associateWith { MapProgress(levelCount = it.levelCount) },
    /** The tour the player looked at last. */
    val selected: Tour = Tour.A1,
    val hints: Int = STARTING_HINTS,
    val board: SavedBoard? = null,
) {
    companion object {
        /** Hints a new player starts with (docs/MONETIZATION.md §4). */
        const val STARTING_HINTS = 3
    }
}
