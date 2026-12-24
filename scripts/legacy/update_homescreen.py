import re

with open('app/src/main/java/com/example/ui/HomeScreen.kt', 'r') as f:
    content = f.read()

# Replace ActivityResultContracts.OpenDocument() with OpenMultipleDocuments()
content = content.replace('rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->', 'rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->')

# Replace the body of the lambda
old_lambda = """        uri?.let {
            try {
                context.contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (e: Exception) {}
            trackViewModel?.addTrackFromUri(context, it, isPodcastUpload)
        }"""
new_lambda = """        if (uris.isNotEmpty()) {
            for (uri in uris) {
                try {
                    context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                } catch (e: Exception) {}
            }
            trackViewModel?.addTracksFromUris(context, uris, isPodcastUpload)
        }"""
content = content.replace(old_lambda, new_lambda)

with open('app/src/main/java/com/example/ui/HomeScreen.kt', 'w') as f:
    f.write(content)
