import re

with open("app/src/main/java/com/example/data/TrackRepository.kt", "r") as f:
    content = f.read()

old_delete = """    suspend fun deleteTrack(track: Track) {
        // Remove from database (we no longer delete the original file as it may be a SAF URI owned by the user)
        trackDao.deleteTrackById(track.id)
    }"""

new_delete = """    suspend fun deleteTrack(track: Track) {
        // Remove from database
        trackDao.deleteTrackById(track.id)
        // Also delete the app-private local file
        if (track.storageType == "APP_PRIVATE") {
            try {
                java.io.File(track.localFilePath).delete()
            } catch (e: Exception) {
                // Ignore
            }
        }
    }"""

content = content.replace(old_delete, new_delete)

with open("app/src/main/java/com/example/data/TrackRepository.kt", "w") as f:
    f.write(content)
