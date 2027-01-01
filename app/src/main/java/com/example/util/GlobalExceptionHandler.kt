package com.example.util

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CoroutineExceptionHandler
import java.util.concurrent.Executors

class GlobalExceptionHandler(
    private val context: Context,
    private val defaultHandler: Thread.UncaughtExceptionHandler?
) : Thread.UncaughtExceptionHandler {

    override fun uncaughtException(thread: Thread, throwable: Throwable) {
        try {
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
        } catch (_: Throwable) {
            // Never mask the original uncaught crash.
        } finally {
            defaultHandler?.uncaughtException(thread, throwable)
        }
    }

    companion object {
        private val ioExecutor = Executors.newSingleThreadExecutor { r ->
            Thread(r, "GeetDiagnosticsIO").apply { isDaemon = true }
        }

        fun initialize(context: Context) {
            val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
            if (defaultHandler !is GlobalExceptionHandler) {
                Thread.setDefaultUncaughtExceptionHandler(
                    GlobalExceptionHandler(context.applicationContext ?: context, defaultHandler)
                )
            }
        }

        fun getCoroutineExceptionHandler(context: Context): CoroutineExceptionHandler {
            val appContext = context.applicationContext ?: context
            return CoroutineExceptionHandler { _, throwable ->
                val stackTraceStr = Log.getStackTraceString(throwable)
                val message = "COROUTINE EXCEPTION\n" +
                    "Diagnostics Context:\n" +
                    " - Current Track: ${AppDiagnostics.currentTrackName}\n" +
                    " - Import Stage: ${AppDiagnostics.currentImportStage}\n" +
                    " - Last URI: ${AppDiagnostics.currentImportUri}\n" +
                    " - Exception: ${throwable.javaClass.simpleName} - ${throwable.message}\n" +
                    " - StackTrace:\n$stackTraceStr\n"

                Log.e("GeetDiagnostics", message, throwable)
                ioExecutor.execute {
                    AppDiagnostics.saveLog(appContext, message)
                }
            }
        }
    }
}
