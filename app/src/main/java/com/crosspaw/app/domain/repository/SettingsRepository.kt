package com.crosspaw.app.domain.repository

import com.crosspaw.app.domain.model.GameSettings
import kotlinx.coroutines.flow.Flow

/** Stores the player's settings on the device. */
interface SettingsRepository {
    val settings: Flow<GameSettings>

    suspend fun save(settings: GameSettings)
}
