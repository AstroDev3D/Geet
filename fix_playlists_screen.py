path = "app/src/main/java/com/example/ui/PlaylistsScreen.kt"
with open(path, "r") as f:
    content = f.read()

content = content.replace("onCreatePlaylist = { name ->\n                trackViewModel.createPlaylist(name)", "onCreatePlaylist = { name, artworkUri ->\n                trackViewModel.createPlaylist(name, artworkUri)")

with open(path, "w") as f:
    f.write(content)
