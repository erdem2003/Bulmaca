package com.voyaword.app.core.di

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import com.voyaword.app.core.ads.Ads
import com.voyaword.app.core.network.Internet
import com.voyaword.app.data.repository.DataStoreProgressRepository
import com.voyaword.app.data.repository.DataStoreSettingsRepository
import com.voyaword.app.data.repository.LevelRepository
import com.voyaword.app.data.repository.StoryRepository
import com.voyaword.app.domain.repository.ProgressRepository
import com.voyaword.app.domain.repository.SettingsRepository

private val Context.progressStore by preferencesDataStore(name = "progress")
private val Context.settingsStore by preferencesDataStore(name = "settings")

/** Hand-made dependency container (no DI library, see CLAUDE.md). One per process. */
class AppContainer(context: Context) {
    private val app = context.applicationContext
    val levels: LevelRepository by lazy { LevelRepository(app.assets) }
    val stories: StoryRepository by lazy { StoryRepository(app.assets) }
    val progress: ProgressRepository by lazy { DataStoreProgressRepository(app.progressStore) }
    val settings: SettingsRepository by lazy { DataStoreSettingsRepository(app.settingsStore) }
    val ads: Ads by lazy { Ads(app) }
    val internet: Internet by lazy { Internet(app) }
}
