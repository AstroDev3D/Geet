import re

with open('app/src/main/java/com/example/MainActivity.kt', 'r') as f:
    content = f.read()

replacement = """                    val application = application as android.app.Application
                    val db = com.example.data.AppDatabase.getDatabase(applicationContext)
                    val repository = com.example.data.TrackRepository(db.trackDao(), db.playlistDao())
                    val trackViewModel: TrackViewModel = viewModel(
                        factory = TrackViewModelFactory(application, repository)
                    )"""

content = content.replace("""                    val trackViewModel: TrackViewModel = viewModel(
                        factory = TrackViewModelFactory(applicationContext)
                    )""", replacement)

with open('app/src/main/java/com/example/MainActivity.kt', 'w') as f:
    f.write(content)
