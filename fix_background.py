import re

def fix_file(filepath):
    with open(filepath, 'r') as f:
        content = f.read()

    # for PlayerScreen
    content = content.replace(".clip(RoundedCornerShape(32.dp)),", ".clip(RoundedCornerShape(32.dp))\n                    .background(Color(0xFF2A2A2A)),")
    
    # for MiniPlayer
    content = content.replace(".size(48.dp)\n                    .clip(RoundedCornerShape(4.dp)),", ".size(48.dp)\n                    .clip(RoundedCornerShape(4.dp))\n                    .background(Color(0xFF2A2A2A)),")
    
    # for PlayerSheets (queue)
    content = content.replace(".size(48.dp).clip(RoundedCornerShape(8.dp)),", ".size(48.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF2A2A2A)),")

    with open(filepath, 'w') as f:
        f.write(content)

fix_file('app/src/main/java/com/example/ui/PlayerScreen.kt')
fix_file('app/src/main/java/com/example/ui/MiniPlayer.kt')
fix_file('app/src/main/java/com/example/ui/PlayerSheets.kt')
