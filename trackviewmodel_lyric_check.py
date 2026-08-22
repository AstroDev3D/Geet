import re

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'r') as f:
    content = f.read()

# Make sure lyrics are being extracted
if "val lyrics = " in content:
    print("lyrics found")
else:
    print("lyrics not found")
