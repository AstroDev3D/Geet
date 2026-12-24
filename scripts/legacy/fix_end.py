with open("app/src/main/java/com/example/MainActivity.kt", "r") as f:
    text = f.read()

target = """                        }
                    }
                    val showPlayerBottomSheet by trackViewModel.showPlayerBottomSheet.collectAsStateWithLifecycle()"""

replacement = """                        }
                            }
                        }
                    }
                    val showPlayerBottomSheet by trackViewModel.showPlayerBottomSheet.collectAsStateWithLifecycle()"""

if target in text:
    with open("app/src/main/java/com/example/MainActivity.kt", "w") as f:
        f.write(text.replace(target, replacement))
    print("Fixed!")
else:
    print("Not found!")
