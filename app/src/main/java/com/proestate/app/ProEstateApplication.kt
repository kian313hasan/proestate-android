package com.proestate.app

import android.app.Application
import com.proestate.app.core.di.AppContainer
import com.proestate.app.core.di.DefaultAppContainer

class ProEstateApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = DefaultAppContainer(this)
    }
}