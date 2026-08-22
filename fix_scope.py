import re

with open('app/src/main/java/com/example/ui/PlayerScreen.kt', 'r') as f:
    content = f.read()

# Remove the inner declaration
content = content.replace("            var showTimerDialog by remember { mutableStateOf(false) }\n            val sleepTimer by trackViewModel?.sleepTimerMinutesLeft?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(null) }\n            \n            Box(modifier = Modifier.size(48.dp)) // Empty box for balancing spacing", "            Box(modifier = Modifier.size(48.dp)) // Empty box for balancing spacing")

# Add it just before the Row (which is after Spacer)
target_top = """        Spacer(modifier = Modifier.height(8.dp))
        
        // Top Bar
        Row("""
new_top = """        Spacer(modifier = Modifier.height(8.dp))
        
        var showTimerDialog by remember { mutableStateOf(false) }
        val sleepTimer by trackViewModel?.sleepTimerMinutesLeft?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(null) }
        
        // Top Bar
        Row("""
content = content.replace(target_top, new_top)

with open('app/src/main/java/com/example/ui/PlayerScreen.kt', 'w') as f:
    f.write(content)
