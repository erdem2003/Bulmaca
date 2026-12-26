package com.voyaword.app

import android.app.Application
import com.voyaword.app.core.di.AppContainer

/** Holds the [AppContainer] for the whole process. */
class WordAlaApp : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}
