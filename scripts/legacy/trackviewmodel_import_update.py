import re

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'r') as f:
    content = f.read()

target = "fun toggleCrossfade() {"
if target in content:
    print("Toggle Crossfade successfully added")
