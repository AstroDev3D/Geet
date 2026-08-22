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

    fun copyFromUri(
        context: Context,
        uri: Uri
    ): File? {

        val resolver = context.contentResolver
        val musicDir = File(context.filesDir, MUSIC_DIRECTORY)

        try {
            if (!musicDir.exists() && !musicDir.mkdirs()) {
                Log.e(TAG, "Unable to create music directory")
                return null
            }

            val displayName = queryDisplayName(resolver, uri)
                ?.sanitizeFileName()
                ?.takeIf { it.isNotBlank() }
                ?: "unknown_audio"

            val uniqueName = "${UUID.randomUUID()}_$displayName"

            val destination = File(musicDir, uniqueName)
            val temporary = File(musicDir, "$uniqueName.tmp")

            resolver.openInputStream(uri)?.use { input ->

                temporary.outputStream().use { output ->

                    input.copyTo(
                        output,
                        bufferSize = 64 * 1024
                    )

                    output.flush()
                }

            } ?: run {
                Log.e(TAG, "Unable to open URI: $uri")
                temporary.delete()
                return null
            }

            if (!temporary.exists()) {
                return null
            }

            if (temporary.length() <= 0L) {
                temporary.delete()
                return null
            }

            if (!temporary.renameTo(destination)) {
                temporary.copyTo(destination, overwrite = true)
                temporary.delete()
            }

            if (!destination.exists() || destination.length() <= 0L) {
                destination.delete()
                return null
            }

            return destination

        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException importing $uri", e)
        } catch (e: IOException) {
            Log.e(TAG, "IOException importing $uri", e)
        } catch (e: IllegalArgumentException) {
            Log.e(TAG, "Invalid URI: $uri", e)
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected import error: $uri", e)
        }

        return null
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

                if (!cursor.moveToFirst()) {
                    return@use null
                }

                val index =
                    cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)

                if (index >= 0) {
                    cursor.getString(index)
                } else {
                    null
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to obtain display name for $uri", e)
            null
        }
    }

    private fun String.sanitizeFileName(): String {
        return replace(
            Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"),
            "_"
        )
            .trim()
            .ifBlank { "unknown_audio" }
    }

    fun deleteImportedFile(path: String): Boolean {
        return try {
            val file = File(path)

            if (!file.exists()) {
                true
            } else {
                file.delete()
            }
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
