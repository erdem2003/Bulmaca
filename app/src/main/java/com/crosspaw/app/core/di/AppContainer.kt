package com.crosspaw.app.core.di

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import com.crosspaw.app.data.repository.DataStoreProgressRepository
import com.crosspaw.app.data.repository.LevelRepository
import com.crosspaw.app.domain.repository.ProgressRepository

private val Context.progressStore by preferencesDataStore(name = "progress")

/** Hand-made dependency container (no DI library, see CLAUDE.md). One per process. */
class AppContainer(context: Context) {
    private val app = context.applicationContext
    val levels: LevelRepository by lazy { LevelRepository(app.assets) }
    val progress: ProgressRepository by lazy { DataStoreProgressRepository(app.progressStore) }
}
