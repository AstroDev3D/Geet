package com.example

import android.app.Application
import androidx.work.Configuration

class MyApplication : Application(), Configuration.Provider {
    override fun onCreate() {
        super.onCreate()
        com.example.util.GlobalExceptionHandler.initialize(this)
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setMinimumLoggingLevel(android.util.Log.INFO)
            .build()
}
