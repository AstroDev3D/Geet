package com.example.util

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import java.io.File
import java.io.IOException
import java.util.UUID

object AudioFileStorage {

    private const val TAG = "GeetImport"
    private const val MUSIC_DIRECTORY = "music"
    private const val MAX_FILE_NAME_BYTES = 200

    fun copyFromUri(
        context: Context,
        uri: Uri
    ): File? {
        val resolver = context.contentResolver
        val musicDir = File(context.filesDir, MUSIC_DIRECTORY)
        var temporary: File? = null
        var destination: File? = null

        try {
            if (!musicDir.exists() && !musicDir.mkdirs()) {
                Log.e(TAG, "Unable to create music directory")
                return null
            }

            val displayName = queryDisplayName(resolver, uri)
                ?.sanitizeFileName()
                ?.takeIf { it.isNotBlank() }
                ?: "unknown_audio"

            val prefix = "${UUID.randomUUID()}_"
            val boundedName = truncateUtf8FileName(displayName, MAX_FILE_NAME_BYTES - prefix.toByteArray(Charsets.UTF_8).size)
            val uniqueName = "$prefix$boundedName"

            val dest = File(musicDir, uniqueName)
            val tmp = File(musicDir, "$uniqueName.tmp")
            destination = dest
            temporary = tmp

            resolver.openInputStream(uri)?.use { input ->
                tmp.outputStream().use { output ->
                    input.copyTo(output, bufferSize = 64 * 1024)
                    output.flush()
                }
            } ?: run {
                Log.e(TAG, "Unable to open URI: $uri")
                tmp.delete()
                return null
            }

            if (!tmp.exists() || tmp.length() <= 0L) {
                tmp.delete()
                return null
            }

            if (!tmp.renameTo(dest)) {
                tmp.copyTo(dest, overwrite = true)
                tmp.delete()
            }

            if (!dest.exists() || dest.length() <= 0L) {
                dest.delete()
                return null
            }

            return dest
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException importing $uri", e)
        } catch (e: IOException) {
            Log.e(TAG, "IOException importing $uri", e)
        } catch (e: IllegalArgumentException) {
            Log.e(TAG, "Invalid URI: $uri", e)
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected import error: $uri", e)
        }

        runCatching { temporary?.delete() }
        runCatching {
            if (destination != null && destination.exists() && destination.length() <= 0L) {
                destination.delete()
            }
        }
        return null
    }

    private fun truncateUtf8FileName(name: String, maxBytes: Int): String {
        val safeMax = maxBytes.coerceAtLeast(32)
        if (name.toByteArray(Charsets.UTF_8).size <= safeMax) return name
        val dotIdx = name.lastIndexOf('.')
        val ext = if (dotIdx > 0 && name.length - dotIdx <= 12) name.substring(dotIdx) else ""
        val stem = if (ext.isNotEmpty()) name.substring(0, dotIdx) else name
        val extBytes = ext.toByteArray(Charsets.UTF_8).size
        val budget = (safeMax - extBytes).coerceAtLeast(8)
        val out = StringBuilder()
        var used = 0
        for (ch in stem) {
            val len = ch.toString().toByteArray(Charsets.UTF_8).size
            if (used + len > budget) break
            out.append(ch)
            used += len
        }
        return (out.toString().ifBlank { "audio" }) + ext
    }

    private fun queryDisplayName(
        resolver: android.content.ContentResolver,
        uri: Uri
    ): String? {
        return try {
            resolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (!cursor.moveToFirst()) return@use null
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) cursor.getString(index) else null
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to obtain display name for $uri", e)
            null
        }
    }

    private fun String.sanitizeFileName(): String {
        return replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), "_")
            .trim()
            .ifBlank { "unknown_audio" }
    }

    fun deleteImportedFile(path: String): Boolean {
        return try {
            val file = File(path)
            if (!file.exists()) true else file.delete()
        } catch (e: Exception) {
            Log.w(TAG, "Unable to delete $path", e)
            false
        }
    }

    fun fileExists(path: String): Boolean {
        return try {
            val file = File(path)
            file.isFile && file.canRead() && file.length() > 0L
        } catch (_: Exception) {
            false
        }
    }
}
