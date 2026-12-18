package com.wordala.app.domain.repository

import com.wordala.app.domain.model.MapProgress
import com.wordala.app.domain.model.SavedBoard
import com.wordala.app.domain.model.SavedGame
import kotlinx.coroutines.flow.Flow

/** Stores the player's progress on the device. Works offline. */
interface ProgressRepository {
    val game: Flow<SavedGame>

    suspend fun saveProgress(progress: MapProgress)

    suspend fun saveHints(hints: Int)

    /** Keeps one unfinished level; null removes it. */
    suspend fun saveBoard(board: SavedBoard?)
}
