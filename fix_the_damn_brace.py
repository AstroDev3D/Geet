import re

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "r") as f:
    text = f.read()

# For whatever reason, it didn't write it correctly before, or `fix_missing_brace.py` regex match failed because of spacing differences.
# Let's brute force it string-wise very specifically:

bad_str = """            if (firstArtworkUri != null) {
                repository.updatePlaylistArtwork(playlistId, firstArtworkUri)
        }
    }
}
class TrackViewModelFactory"""

good_str = """            if (firstArtworkUri != null) {
                repository.updatePlaylistArtwork(playlistId, firstArtworkUri)
            }
        }
    }
}
class TrackViewModelFactory"""

if bad_str in text:
    text = text.replace(bad_str, good_str)
else:
    print("WARNING: bad_str not found! Here is what it actually looks like:")
    print(text[-300:])

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "w") as f:
    f.write(text)

