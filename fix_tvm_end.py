import re

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "r") as f:
    text = f.read()

# The error says "Syntax error: Expecting a top level declaration" at line 1001. 
# Look at the end of the file:
#                 repository.updatePlaylistArtwork(playlistId, firstArtworkUri)
#             }
#         }
#     }
# }
# }
# }
# class TrackViewModelFactory(
# There are too many closing braces because of the bad regex replace!
# Let's fix the class closure.
text = text.replace("}\n}\n}\nclass TrackViewModelFactory", "}\nclass TrackViewModelFactory")

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "w") as f:
    f.write(text)

