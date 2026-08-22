import re

with open('app/src/main/java/com/example/ui/PlayerSheets.kt', 'r') as f:
    content = f.read()

replacement = """
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Playing Next", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
                TextButton(onClick = { trackViewModel.clearQueue() }) {
                    Text("Clear", color = Color(0xFFB39DDB))
                }
            }
            
            LazyColumn(modifier = Modifier.fillMaxSize()) {
"""

content = content.replace("""        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            Text("Playing Next", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(bottom = 16.dp))
            
            LazyColumn(modifier = Modifier.fillMaxSize()) {""", replacement.lstrip())

with open('app/src/main/java/com/example/ui/PlayerSheets.kt', 'w') as f:
    f.write(content)
