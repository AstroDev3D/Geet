import re

path = "app/src/main/java/com/example/ui/HomeScreen.kt"
with open(path, "r") as f:
    content = f.read()

old_card = """                    Card(
                        modifier = Modifier
                            .aspectRatio(1f)
                            .clickable {
                                trackViewModel?.playPlaylist(playlist.id.toLong())
                            },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer
                        )
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(12.dp),
                                verticalArrangement = Arrangement.Bottom
                            ) {
                                Text(
                                    text = playlist.name,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }"""

new_card = """                    Card(
                        modifier = Modifier
                            .aspectRatio(1f)
                            .clickable {
                                trackViewModel?.playPlaylist(playlist.id.toLong())
                            },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer
                        )
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            if (!playlist.customArtworkUri.isNullOrEmpty()) {
                                coil.compose.AsyncImage(
                                    model = playlist.customArtworkUri,
                                    contentDescription = playlist.name,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            androidx.compose.ui.graphics.Brush.verticalGradient(
                                                colors = listOf(androidx.compose.ui.graphics.Color.Transparent, androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.7f)),
                                                startY = 100f
                                            )
                                        )
                                )
                            }
                            Column(
                                modifier = Modifier.fillMaxSize().padding(12.dp),
                                verticalArrangement = Arrangement.Bottom
                            ) {
                                Text(
                                    text = playlist.name,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = if (!playlist.customArtworkUri.isNullOrEmpty()) androidx.compose.ui.graphics.Color.White else MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }"""

content = content.replace(old_card, new_card)
with open(path, "w") as f:
    f.write(content)
