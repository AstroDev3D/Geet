import re

with open("app/src/main/java/com/example/worker/SyncWorker.kt", "r") as f:
    content = f.read()

old_sync = """                            try {
                                val uri = android.net.Uri.parse(syncedTrack.localFilePath)
                                applicationContext.contentResolver.openFileDescriptor(uri, "r")?.close()
                                trackDao.insertTrack(syncedTrack)
                            } catch (e: Exception) {
                                // File not accessible via URI
                            }"""

new_sync = """                            try {
                                val file = File(syncedTrack.localFilePath)
                                if (file.exists() && file.length() > 0) {
                                    trackDao.insertTrack(syncedTrack)
                                }
                            } catch (e: Exception) {
                                // File not accessible
                            }"""

content = content.replace(old_sync, new_sync)

with open("app/src/main/java/com/example/worker/SyncWorker.kt", "w") as f:
    f.write(content)
