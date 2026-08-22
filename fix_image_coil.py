import re
import glob

files = glob.glob('app/src/main/java/com/example/ui/**/*.kt', recursive=True)
for filepath in files:
    with open(filepath, 'r') as f:
        content = f.read()
    
    # We want to replace `model = track.coverUrl` with `model = if (track.coverUrl.isNotEmpty()) java.io.File(track.coverUrl) else null`
    # Or similarly for `currentTrack?.coverUrl`.
    # It's better to just use a helper function or adjust it inline where AsyncImage is used.

