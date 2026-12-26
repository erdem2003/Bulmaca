package com.voyaword.app

import android.app.Application
import com.voyaword.app.core.di.AppContainer
import com.voyaword.app.core.update.AppUpdate

/** Holds the [AppContainer] for the whole process. */
class VoyawordApp : Application() {
    val container: AppContainer by lazy { AppContainer(this) }

    /** Made before the first screen, because it counts the screens that are open. */
    lateinit var appUpdate: AppUpdate
        private set

    override fun onCreate() {
        super.onCreate()
        appUpdate = AppUpdate(this)
    }
}
