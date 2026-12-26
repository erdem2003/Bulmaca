package com.voyaword.app.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.voyaword.app.data.local.ProgressCodec
import com.voyaword.app.domain.model.MapProgress
import com.voyaword.app.domain.model.SavedBoard
import com.voyaword.app.domain.model.SavedGame
import com.voyaword.app.domain.model.Tour
import com.voyaword.app.domain.monetization.HintWallet
import com.voyaword.app.domain.repository.ProgressRepository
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
                tours = Tour.entries.associateWith { ProgressCodec.decodeStars(prefs[starsOf(it)], it.levelCount) },
                selected = Tour.entries.firstOrNull { it.name == prefs[SELECTED] } ?: Tour.A1,
                wallet = HintWallet(
                    hints = (prefs[HINTS] ?: HintWallet.STARTING_HINTS).coerceAtLeast(0),
                    adDay = prefs[AD_DAY] ?: 0,
                    adsOnDay = prefs[ADS_ON_DAY] ?: 0,
                ),
                board = ProgressCodec.decodeBoard(prefs[BOARD]),
            )
        }

    override suspend fun saveSelected(tour: Tour) {
        store.edit { it[SELECTED] = tour.name }
    }

    override suspend fun saveProgress(tour: Tour, progress: MapProgress) {
        store.edit { it[starsOf(tour)] = ProgressCodec.encodeStars(progress) }
    }

    override suspend fun saveWallet(wallet: HintWallet) {
        store.edit {
            it[HINTS] = wallet.hints
            it[AD_DAY] = wallet.adDay
            it[ADS_ON_DAY] = wallet.adsOnDay
        }
    }

    override suspend fun saveBoard(board: SavedBoard?) {
        store.edit { if (board == null) it.remove(BOARD) else it[BOARD] = ProgressCodec.encodeBoard(board) }
    }

    private companion object {
        val SELECTED = stringPreferencesKey("selected_tour")

        /** The first tour keeps the key from before there were tours, so no progress is lost. */
        fun starsOf(tour: Tour) =
            stringPreferencesKey(if (tour == Tour.A1) "level_stars" else "level_stars_${tour.name}")

        val HINTS = intPreferencesKey("hint_balance")
        val AD_DAY = longPreferencesKey("rewarded_day")
        val ADS_ON_DAY = intPreferencesKey("rewarded_on_day")
        val BOARD = stringPreferencesKey("unfinished_board")
    }
}
