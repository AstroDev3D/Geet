with open('app/src/main/java/com/example/ui/PlayerViews.kt', 'r') as f:
    text = f.read()

# I want to find the LAST occurrence of `fun NowPlayingView` and keep everything before it, plus `NowPlayingView` itself.
# Then append the lyrics stuff.

# Let's find where `NowPlayingView` ends.
# It's better to just use standard python parsing.

import re

# Split by `fun `
parts = text.split('\nfun ')

out_parts = []
for p in parts:
    if p.startswith('parseLrc') or p.startswith('SyncedLyricLineView') or p.startswith('LyricsView') or p.startswith('LrcLine'):
        continue
    if p.startswith('data class LrcLine'):
        continue
    out_parts.append(p)

text = '\nfun '.join(out_parts)

# Also need to remove `data class LyricWord` and `data class SyncedLyricLine` and `@OptIn` which might be outside `fun `
text = re.sub(r'data class LyricWord[\s\S]*?\}', '', text)
text = re.sub(r'data class SyncedLyricLine[\s\S]*?\}', '', text)
text = re.sub(r'@OptIn\(ExperimentalLayoutApi::class\)\s*@Composable\s*@Composable', '', text)
text = re.sub(r'@Composable\n@OptIn\(ExperimentalLayoutApi::class\)\n@Composable', '', text)
text = re.sub(r'@OptIn\(ExperimentalLayoutApi::class\)\s*@Composable', '', text)
text = re.sub(r'data class LrcLine.*?\)', '', text)
text = re.sub(r'@Composable\s*fun SyncedLyricLineView[\s\S]*?\}\n\}', '', text) # Try to remove leftovers

with open('app/src/main/java/com/example/ui/PlayerViews.kt', 'w') as f:
    f.write(text)

