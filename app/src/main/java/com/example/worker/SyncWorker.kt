package com.example.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.AppDatabase
import com.example.data.Track
import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File

class SyncWorker(appContext: Context, workerParams: WorkerParameters) :
    CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            val database = AppDatabase.getDatabase(applicationContext)
            val trackDao = database.trackDao()

            val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
            val listType = Types.newParameterizedType(List::class.java, Track::class.java)
            val jsonAdapter: JsonAdapter<List<Track>> = moshi.adapter(listType)

            val syncDir = File(applicationContext.getExternalFilesDir(null), "Sync")
            if (!syncDir.exists()) {
                syncDir.mkdirs()
            }
            val syncFile = File(syncDir, "library_sync.json")

            // 1. Read existing sync file (import from other devices)
            if (syncFile.exists()) {
                val json = syncFile.readText()
                if (json.isNotBlank()) {
                    val syncedTracks = jsonAdapter.fromJson(json)
                    syncedTracks?.forEach { syncedTrack ->
                        // Only import if it exists on local filesystem or if it's just a metadata update
                        val existingTrack = trackDao.getTrackById(syncedTrack.id.toLong())
                        if (existingTrack == null) {
                            try {
                                val file = File(syncedTrack.localFilePath)
                                if (file.exists() && file.length() > 0) {
                                    trackDao.insertTrack(syncedTrack)
                                }
                            } catch (e: Exception) {
                                // File not accessible
                            }
                        } else {
                            // Update favorites if changed
                            if (syncedTrack.isFavorite != existingTrack.isFavorite) {
                                trackDao.updateFavorite(syncedTrack.id, syncedTrack.isFavorite)
                            }
                            if (syncedTrack.lyrics != null && syncedTrack.lyrics != existingTrack.lyrics) {
                                trackDao.updateLyrics(syncedTrack.id, syncedTrack.lyrics)
                            }
                        }
                    }
                }
            }

            // 2. Export current library (export to other devices)
            val currentTracks = trackDao.searchTracks("").first()
            val outputJson = jsonAdapter.toJson(currentTracks)
            syncFile.writeText(outputJson)

            Result.success()
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure()
        }
    }
}
