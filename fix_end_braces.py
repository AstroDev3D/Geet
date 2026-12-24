import re

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "r") as f:
    text = f.read()

# I am just going to split by `class TrackViewModelFactory` and cleanly place the right amount.
parts = text.split("class TrackViewModelFactory")
if len(parts) == 2:
    # Strip any trailing whitespace and braces from part0
    part0 = parts[0].rstrip()
    while part0.endswith("}"):
        part0 = part0[:-1].rstrip()
    
    # We are inside createPlaylistWithTracks, which is inside TrackViewModel.
    # The last thing we see is:
    #             if (firstArtworkUri != null) {
    #                 repository.updatePlaylistArtwork(playlistId, firstArtworkUri)
    #             }
    # So we need to close the `if (firstArtworkUri != null)` - WAIT, that's already closed!
    # No, look at the output from earlier:
    #             if (firstArtworkUri != null) {
    #                 repository.updatePlaylistArtwork(playlistId, firstArtworkUri)
    #             }
    #         }
    #     }
    # }
    
    # Let's count them safely.
    # The block ends with:
    #         if (firstArtworkUri != null) {
    #             repository.updatePlaylistArtwork(playlistId, firstArtworkUri)
    #         }
    #     } // end viewModelScope.launch
    # } // end createPlaylistWithTracks
    # } // end TrackViewModel class
    
    part0 += "\n        }\n    }\n}\n\n"
    
    text = part0 + "class TrackViewModelFactory" + parts[1]

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "w") as f:
    f.write(text)

