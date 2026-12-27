package com.jarvis.family

import android.app.Application
import com.jarvis.family.di.AppContainer

/** Initializes the local dependency container once per process. */
class JarvisApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AppContainer.get(this)
    }
}
