import re
with open("app/src/main/java/com/example/MainActivity.kt", "r") as f:
    text = f.read()

text = text.replace("""                                    }
                                )
                            composable("settings")""", """                                    }
                                )
                            }
                            composable("settings")""")

text = text.replace("""                                    trackViewModel = trackViewModel
                                )
                            composable("home")""", """                                    trackViewModel = trackViewModel
                                )
                            }
                            composable("home")""")

text = text.replace("""                                    bottomInset = bottomInset
                                )
                            composable("downloaded")""", """                                    bottomInset = bottomInset
                                )
                            }
                            composable("downloaded")""")

text = text.replace("""                                    bottomInset = bottomInset
                                )
                            composable("playlists")""", """                                    bottomInset = bottomInset
                                )
                            }
                            composable("playlists")""")

text = text.replace("""                                    bottomInset = bottomInset
                                )
                            composable("playlist/{playlistId}")""", """                                    bottomInset = bottomInset
                                )
                            }
                            composable("playlist/{playlistId}")""")

text = text.replace("""                                }
                            composable("player")""", """                                }
                            }
                            composable("player")""")

text = text.replace("""                                    trackViewModel = trackViewModel
                                )
                            composable("liked")""", """                                    trackViewModel = trackViewModel
                                )
                            }
                            composable("liked")""")

text = text.replace("""                                    bottomInset = bottomInset
                                )
                            composable("recent")""", """                                    bottomInset = bottomInset
                                )
                            }
                            composable("recent")""")

text = text.replace("""                                    bottomInset = bottomInset
                                )
                        }""", """                                    bottomInset = bottomInset
                                )
                            }
                        }""")

with open("app/src/main/java/com/example/MainActivity.kt", "w") as f:
    f.write(text)
