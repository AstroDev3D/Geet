import re

with open('app/src/main/java/com/example/ui/HomeScreen.kt', 'r') as f:
    content = f.read()

# Replace the top Column with LazyColumn
target_column = """        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 24.dp)
        ) {"""

new_lazycolumn = """        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 24.dp),
            contentPadding = PaddingValues(bottom = 80.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(modifier = Modifier.fillMaxWidth()) {"""
content = content.replace(target_column, new_lazycolumn)

target_lazycolumn = """        if (filteredTracks.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = if (searchQuery.isNotBlank()) "No tracks matching \\"$searchQuery\\"" else "No tracks found. Tap + to upload.",
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = 80.dp)
            ) {"""

new_lazycolumn_inner = """                } // Close item Column
            } // Close item block

            if (filteredTracks.isEmpty()) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = if (searchQuery.isNotBlank()) "No tracks matching \\"$searchQuery\\"" else "No tracks found. Tap + to upload.",
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                        )
                    }
                }
            } else {"""
content = content.replace(target_lazycolumn, new_lazycolumn_inner)

# We need to find the ending brackets for `when (currentGrouping) { ... }` which is inside the inner LazyColumn.
# Then the inner LazyColumn ends, then the else block ends, then the top Column ends, then the Scaffold ends.

# Let's just remove the extra two brackets at the end of the file.
content = content.rstrip()
if content.endswith("}"):
    content = content[:-1].rstrip()
if content.endswith("}"):
    content = content[:-1].rstrip()

with open('app/src/main/java/com/example/ui/HomeScreen.kt', 'w') as f:
    f.write(content + "\n}\n")
