package com.crosspaw.app.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.crosspaw.app.data.local.ProgressCodec
import com.crosspaw.app.domain.model.MapProgress
import com.crosspaw.app.domain.model.SavedBoard
import com.crosspaw.app.domain.model.SavedGame
import com.crosspaw.app.domain.repository.ProgressRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

/** [ProgressRepository] on Preferences DataStore. An unreadable file counts as a new player. */
class DataStoreProgressRepository(private val store: DataStore<Preferences>) : ProgressRepository {

    override val game: Flow<SavedGame> = store.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { prefs ->
            SavedGame(
                progress = ProgressCodec.decodeStars(prefs[STARS]),
                hints = (prefs[HINTS] ?: SavedGame.STARTING_HINTS).coerceAtLeast(0),
                board = ProgressCodec.decodeBoard(prefs[BOARD]),
            )
        }

    override suspend fun saveProgress(progress: MapProgress) {
        store.edit { it[STARS] = ProgressCodec.encodeStars(progress) }
    }

    override suspend fun saveHints(hints: Int) {
        store.edit { it[HINTS] = hints.coerceAtLeast(0) }
    }

    override suspend fun saveBoard(board: SavedBoard?) {
        store.edit { if (board == null) it.remove(BOARD) else it[BOARD] = ProgressCodec.encodeBoard(board) }
    }

    private companion object {
        val STARS = stringPreferencesKey("level_stars")
        val HINTS = intPreferencesKey("hint_balance")
        val BOARD = stringPreferencesKey("unfinished_board")
    }
}
