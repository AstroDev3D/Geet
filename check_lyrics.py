with open('app/src/main/java/com/example/ui/PlayerScreen.kt', 'r') as f:
    content = f.read()
    
start = content.find("val lyricsText = currentTrack?.lyrics")
if start != -1:
    print(content[start:start+1500])
