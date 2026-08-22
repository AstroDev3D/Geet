package com.example.util

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object AppDiagnostics {
    private const val TAG = "GeetDiagnostics"

    @Volatile var currentTrackName: String = "None"
    @Volatile var currentImportUri: String = "None"
    @Volatile var currentImportStage: String = "Idle"

    fun setupGlobalExceptionHandlers() {
        // Obsolete: replaced by GlobalExceptionHandler.initialize()
    }

    @Synchronized
    fun saveLog(context: Context, message: String) {
        try {
            val logFile = File(context.filesDir, "diagnostics_log.txt")
            val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
            val logEntry = "[$timestamp] $message\n"
            
            val existingLogs = if (logFile.exists()) logFile.readLines() else emptyList()
            val newLogs = (existingLogs + logEntry.split("\n").filter { it.isNotBlank() })
                .takeLast(50)
                
            logFile.writeText(newLogs.joinToString("\n") + "\n")
        } catch (e: Exception) {
            android.util.Log.e(TAG, "Failed to write diagnostic log", e)
        }
    }

    fun getLogs(context: Context): List<String> {
        return try {
            val logFile = File(context.filesDir, "diagnostics_log.txt")
            if (logFile.exists()) logFile.readLines() else emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }
}
