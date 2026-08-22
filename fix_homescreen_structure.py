import os

with open("app/src/main/java/com/example/ui/HomeScreen.kt", "r") as f:
    content = f.read()

# We need to close the `Column` and `item` before `if (filteredTracks.isEmpty())`
target_str = "        if (filteredTracks.isEmpty()) {"

replacement_str = """                }
            } // end of item { Column {

        if (filteredTracks.isEmpty()) {
            item {
"""

content = content.replace(target_str, replacement_str)

# Now fix the Box and else branch
target_str2 = """        if (filteredTracks.isEmpty()) {
            item {
            Box(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentAlignment = Alignment.Center
            ) {"""

replacement_str2 = """        if (filteredTracks.isEmpty()) {
            item {
            Box(
                modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp),
                contentAlignment = Alignment.Center
            ) {"""

content = content.replace(target_str2, replacement_str2)

# Fix the end of the Box and start of the else branch
target_str3 = """            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = 80.dp)
            ) {"""

replacement_str3 = """            }
            }
        } else {
"""

content = content.replace(target_str3, replacement_str3)

# Fix the closing brackets.
target_str4 = """                        }
                    }
                }
            }
        }
    }
}
}
}
}"""

replacement_str4 = """                        }
                    }
                }
        }
    }
}
}"""
content = content.replace(target_str4, replacement_str4)

with open("app/src/main/java/com/example/ui/HomeScreen.kt", "w") as f:
    f.write(content)
