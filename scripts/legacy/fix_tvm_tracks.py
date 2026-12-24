import re

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "r") as f:
    text = f.read()

# The error: "Cannot infer type for this parameter. Specify it explicitly."
# "Unresolved reference 'map'."
# Why? Because baseFlow is a `Flow<List<Track>>`. If `map` is unresolved, it means `kotlinx.coroutines.flow.map` is missing.

add_imports = "import kotlinx.coroutines.flow.map\n"
if add_imports not in text:
    text = text.replace("import kotlinx.coroutines.flow.first", add_imports + "import kotlinx.coroutines.flow.first")

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "w") as f:
    f.write(text)
