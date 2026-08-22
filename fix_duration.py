import re

with open('app/src/main/java/com/example/ui/HomeScreen.kt', 'r') as f:
    content = f.read()

content = content.replace("""                    // Stats
                    val totalDurationMs = filteredTracks.sumOf { it.durationMs }
                    val hours = totalDurationMs / 3600000
                    val minutes = (totalDurationMs % 3600000) / 60000
                    val durationText = if (hours > 0) "$hours:$minutes:00" else "$minutes:00"
                    
                    Text(
                        text = "${filteredTracks.size} songs • $durationText",
                        color = secondaryTextColor,
                        fontSize = 14.sp
                    )
                }""", """                    // Stats
                    val totalDurationMs = filteredTracks.sumOf { it.durationMs }
                    val hours = totalDurationMs / 3600000
                    val minutes = (totalDurationMs % 3600000) / 60000
                    val durationText = if (hours > 0) "$hours:$minutes:00" else "$minutes:00"
                    
                    Text(
                        text = "${filteredTracks.size} songs • $durationText",
                        color = secondaryTextColor,
                        fontSize = 14.sp
                    )
                }
                
                val totalDurationMsForAbout = filteredTracks.sumOf { it.durationMs }
                val hoursForAbout = totalDurationMsForAbout / 3600000
                val minutesForAbout = (totalDurationMsForAbout % 3600000) / 60000
                val durationText = if (hoursForAbout > 0) "$hoursForAbout:$minutesForAbout:00" else "$minutesForAbout:00"
""")

with open('app/src/main/java/com/example/ui/HomeScreen.kt', 'w') as f:
    f.write(content)

