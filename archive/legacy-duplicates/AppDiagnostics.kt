package com.example.util

import android.util.Log

object AppDiagnostics {
    private const val TAG = "GeetDiagnostics"

    @Volatile var currentTrackName: String = "None"
    @Volatile var currentImportUri: String = "None"
    @Volatile var currentImportStage: String = "Idle"

    fun setupGlobalExceptionHandlers() {
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            Log.e(TAG, "FATAL CRASH on thread ${thread.name}")
            Log.e(TAG, "Diagnostics Context:")
            Log.e(TAG, " - Current Track: $currentTrackName")
            Log.e(TAG, " - Import Stage: $currentImportStage")
            Log.e(TAG, " - Last URI: $currentImportUri")
            Log.e(TAG, " - Exception: ${throwable.javaClass.simpleName}")
            
            // Allow the default handler to process (which usually crashes the app)
            defaultHandler?.uncaughtException(thread, throwable)
        }
    }
}
