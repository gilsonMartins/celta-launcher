package com.celta.launcher

import android.app.Application
import com.celta.launcher.di.appModules
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class CeltaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@CeltaApplication)
            modules(appModules)
        }
    }
}
