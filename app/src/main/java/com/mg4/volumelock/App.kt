package com.mg4.volumelock

import android.app.Application
import com.mg4.volumelock.di.AppContainer

class App : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
