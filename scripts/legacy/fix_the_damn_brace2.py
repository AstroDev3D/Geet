with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "r") as f:
    text = f.read()

import re

# We know the classes are correct now at the end of the file. But somewhere inside `createPlaylistWithTracks` we are missing a brace.
# Let's just find `if (firstArtworkUri != null) {` and replace the whole block down to `class TrackViewModelFactory`
block = re.search(r'if \(firstArtworkUri != null\) \{.*class TrackViewModelFactory', text, flags=re.DOTALL)
if block:
    good_block = """if (firstArtworkUri != null) {
                repository.updatePlaylistArtwork(playlistId, firstArtworkUri)
            }
        }
    }
}

class TrackViewModelFactory"""
    text = text.replace(block.group(0), good_block)
else:
    print("Could not find block.")

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "w") as f:
    f.write(text)
