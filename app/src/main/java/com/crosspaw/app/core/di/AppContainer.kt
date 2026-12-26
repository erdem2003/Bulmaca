package com.crosspaw.app.core.di

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import com.crosspaw.app.data.repository.DataStoreProgressRepository
import com.crosspaw.app.data.repository.DataStoreSettingsRepository
import com.crosspaw.app.data.repository.LevelRepository
import com.crosspaw.app.domain.repository.ProgressRepository
import com.crosspaw.app.domain.repository.SettingsRepository

private val Context.progressStore by preferencesDataStore(name = "progress")
private val Context.settingsStore by preferencesDataStore(name = "settings")

/** Hand-made dependency container (no DI library, see CLAUDE.md). One per process. */
class AppContainer(context: Context) {
    private val app = context.applicationContext
    val levels: LevelRepository by lazy { LevelRepository(app.assets) }
    val progress: ProgressRepository by lazy { DataStoreProgressRepository(app.progressStore) }
    val settings: SettingsRepository by lazy { DataStoreSettingsRepository(app.settingsStore) }
}
