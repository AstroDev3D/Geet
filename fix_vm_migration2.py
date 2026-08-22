import re

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'r') as f:
    content = f.read()

content = content.replace("import kotlinx.coroutines.flow.asStateFlow", "import kotlinx.coroutines.flow.asStateFlow\nimport kotlinx.coroutines.flow.first")

content = content.replace("repository.allTracks.collect { tracksList ->", "val tracksList = repository.allTracks.first()\n            run {")

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'w') as f:
    f.write(content)

