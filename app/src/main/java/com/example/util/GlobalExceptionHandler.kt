package com.example.util

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CoroutineExceptionHandler
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class GlobalExceptionHandler(
    private val context: Context,
    private val defaultHandler: Thread.UncaughtExceptionHandler?
) : Thread.UncaughtExceptionHandler {

    override fun uncaughtException(thread: Thread, throwable: Throwable) {
        val stackTraceStr = Log.getStackTraceString(throwable)
        val message = "FATAL CRASH on thread ${thread.name}\n" +
                "Diagnostics Context:\n" +
                " - Current Track: ${AppDiagnostics.currentTrackName}\n" +
                " - Import Stage: ${AppDiagnostics.currentImportStage}\n" +
                " - Last URI: ${AppDiagnostics.currentImportUri}\n" +
                " - Exception: ${throwable.javaClass.simpleName} - ${throwable.message}\n" +
                " - StackTrace:\n$stackTraceStr\n"
        
        Log.e("GeetDiagnostics", message, throwable)
        AppDiagnostics.saveLog(context, message)
        
        defaultHandler?.uncaughtException(thread, throwable)
    }

    companion object {
        fun initialize(context: Context) {
            val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
            if (defaultHandler !is GlobalExceptionHandler) {
                Thread.setDefaultUncaughtExceptionHandler(GlobalExceptionHandler(context.applicationContext, defaultHandler))
            }
        }
        
        fun getCoroutineExceptionHandler(context: Context): CoroutineExceptionHandler {
            return CoroutineExceptionHandler { _, throwable ->
                val message = "COROUTINE EXCEPTION\n" +
                        "Diagnostics Context:\n" +
                        " - Current Track: ${AppDiagnostics.currentTrackName}\n" +
                        " - Import Stage: ${AppDiagnostics.currentImportStage}\n" +
                        " - Last URI: ${AppDiagnostics.currentImportUri}\n" +
                        " - Exception: ${throwable.javaClass.simpleName} - ${throwable.message}\n"
                
                Log.e("GeetDiagnostics", message)
                AppDiagnostics.saveLog(context, message)
            }
        }
    }
}
