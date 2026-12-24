import re

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "r") as f:
    text = f.read()

# The enum class was injected right in the middle of imports. I will move it below the imports.
enum_class = """enum class SortOrder {
    TITLE_ASC, TITLE_DESC, ARTIST_ASC, ARTIST_DESC, DATE_ADDED_ASC, DATE_ADDED_DESC
}
"""

text = text.replace(enum_class, "")
text = text.replace("class TrackViewModel(", enum_class + "\nclass TrackViewModel(")

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "w") as f:
    f.write(text)
