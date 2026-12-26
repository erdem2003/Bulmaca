package com.voyaword.app.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import com.voyaword.app.domain.model.GameSettings
import com.voyaword.app.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

/** [SettingsRepository] on Preferences DataStore. An unreadable file gives the default settings. */
class DataStoreSettingsRepository(private val store: DataStore<Preferences>) : SettingsRepository {

    override val settings: Flow<GameSettings> = store.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { prefs ->
            val default = GameSettings()
            GameSettings(
                music = prefs[MUSIC] ?: default.music,
                effects = prefs[EFFECTS] ?: default.effects,
                glassKeyboard = prefs[GLASS_KEYBOARD] ?: default.glassKeyboard,
                coachDone = prefs[COACH_DONE] ?: default.coachDone,
            )
        }

    override suspend fun save(settings: GameSettings) {
        store.edit {
            it[MUSIC] = settings.music
            it[EFFECTS] = settings.effects
            it[GLASS_KEYBOARD] = settings.glassKeyboard
            it[COACH_DONE] = settings.coachDone
        }
    }

    private companion object {
        val MUSIC = booleanPreferencesKey("music")
        val EFFECTS = booleanPreferencesKey("effects")
        val GLASS_KEYBOARD = booleanPreferencesKey("glass_keyboard")
        val COACH_DONE = booleanPreferencesKey("coach_done")
    }
}
