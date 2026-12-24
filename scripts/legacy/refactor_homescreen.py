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
            contentPadding = PaddingValues(bottom = 80.dp)
        ) {
            item {
                Column(modifier = Modifier.fillMaxWidth()) {"""
content = content.replace(target_column, new_lazycolumn)

# Now we need to close the item block and handle the inner LazyColumn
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

# Now we need to find where the inner LazyColumn closes and remove it
# Let's use regex to find the end of `when (currentGrouping)` and close it properly.
# The inner LazyColumn closed just before:
target_end = """                }
            }
        }
    }"""
# Wait, the inner LazyColumn closure might be difficult to replace simply.
# Let's replace the whole tracks block.
