with open("app/src/main/java/com/example/MainActivity.kt", "r") as f:
    text = f.read()

target = """                        CompositionLocalProvider(LocalBackgroundLayer provides backgroundLayer) {
                            Box(modifier = Modifier.fillMaxSize()) {"""

replacement = """                        CompositionLocalProvider(LocalBackgroundLayer provides backgroundLayer) {
                            val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
                            androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
                                val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
                                    if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                                        trackViewModel.syncPlayerState()
                                    }
                                }
                                lifecycleOwner.lifecycle.addObserver(observer)
                                onDispose {
                                    lifecycleOwner.lifecycle.removeObserver(observer)
                                }
                            }
                            Box(modifier = Modifier.fillMaxSize()) {"""

if target in text:
    with open("app/src/main/java/com/example/MainActivity.kt", "w") as f:
        f.write(text.replace(target, replacement))
    print("Fixed!")
else:
    print("Not found!")
