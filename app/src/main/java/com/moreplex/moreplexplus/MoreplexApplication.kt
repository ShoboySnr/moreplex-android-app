package com.moreplex.moreplexplus

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class MoreplexApplication : Application() {
    
    override fun onCreate() {
        super.onCreate()
        // Initialize any app-level dependencies here
    }
}
