package com.example.util

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object AppDiagnostics {
    private const val TAG = "GeetDiagnostics"
    private const val MAX_LOG_ENTRIES = 12
    private const val MAX_LINES_PER_ENTRY = 24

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
            // Keep the top header lines of each entry (exception class, message, context, top frames).
            val entryLines = message.lineSequence()
                .filter { it.isNotBlank() }
                .take(MAX_LINES_PER_ENTRY)
                .toList()
            val entry = "[$timestamp] " + entryLines.joinToString("\n")
            val existingText = if (logFile.exists()) logFile.readText() else ""
            val entries = existingText
                .split("\n---\n")
                .filter { it.isNotBlank() }
                .plus(entry)
                .takeLast(MAX_LOG_ENTRIES)
            val tmp = File(context.filesDir, "diagnostics_log.txt.tmp")
            tmp.writeText(entries.joinToString("\n---\n") + "\n")
            if (!tmp.renameTo(logFile)) {
                tmp.copyTo(logFile, overwrite = true)
                tmp.delete()
            }
        } catch (_: Throwable) {
            runCatching { android.util.Log.e(TAG, "Failed to write diagnostic log") }
        }
    }

    @Synchronized
    fun getLogs(context: Context): List<String> {
        return try {
            val logFile = File(context.filesDir, "diagnostics_log.txt")
            if (logFile.exists()) logFile.readLines() else emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }
}
