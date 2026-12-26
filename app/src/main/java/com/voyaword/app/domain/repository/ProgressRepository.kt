package com.voyaword.app.domain.repository

import com.voyaword.app.domain.model.MapProgress
import com.voyaword.app.domain.model.SavedBoard
import com.voyaword.app.domain.model.SavedGame
import com.voyaword.app.domain.model.Tour
import com.voyaword.app.domain.monetization.HintWallet
import kotlinx.coroutines.flow.Flow

/** Stores the player's progress on the device. Works offline. */
interface ProgressRepository {
    val game: Flow<SavedGame>

    suspend fun saveProgress(tour: Tour, progress: MapProgress)

    suspend fun saveSelected(tour: Tour)

    suspend fun saveWallet(wallet: HintWallet)

    /** Keeps one unfinished level; null removes it. */
    suspend fun saveBoard(board: SavedBoard?)
}
