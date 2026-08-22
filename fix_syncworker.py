import re

with open("app/src/main/java/com/example/worker/SyncWorker.kt", "r") as f:
    content = f.read()

old_code = """                        if (existingTrack == null) {
                            val localFile = File(syncedTrack.localFilePath)
                            if (localFile.exists()) {
                                trackDao.insertTrack(syncedTrack)
                            }
                        }"""

new_code = """                        if (existingTrack == null) {
                            try {
                                val uri = android.net.Uri.parse(syncedTrack.localFilePath)
                                applicationContext.contentResolver.openFileDescriptor(uri, "r")?.close()
                                trackDao.insertTrack(syncedTrack)
                            } catch (e: Exception) {
                                // File not accessible via URI
                            }
                        }"""

content = content.replace(old_code, new_code)

with open("app/src/main/java/com/example/worker/SyncWorker.kt", "w") as f:
    f.write(content)
