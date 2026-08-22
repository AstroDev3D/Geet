with open('app/src/main/java/com/example/MainActivity.kt', 'r') as f:
    content = f.read()

# Replace BottomSheetPlayer with full screen overlay
import_str = "import androidx.activity.compose.BackHandler\nimport androidx.compose.animation.AnimatedVisibility\nimport androidx.compose.animation.slideInVertically\nimport androidx.compose.animation.slideOutVertically\n"

old_overlay = """                        if (showBottomSheetPlayer && currentTrack != null) {
                            BottomSheetPlayer(
                                trackViewModel = trackViewModel,
                                onDismissRequest = { trackViewModel.dismissPlayerBottomSheet() }
                            )
                        }"""

new_overlay = """                        AnimatedVisibility(
                            visible = showBottomSheetPlayer && currentTrack != null,
                            enter = slideInVertically(initialOffsetY = { it }),
                            exit = slideOutVertically(targetOffsetY = { it }),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            BackHandler { trackViewModel.dismissPlayerBottomSheet() }
                            PlayerScreen(
                                onNavigateBack = { trackViewModel.dismissPlayerBottomSheet() },
                                trackViewModel = trackViewModel
                            )
                        }"""

content = content.replace(old_overlay, new_overlay)

if "import androidx.compose.animation.AnimatedVisibility" not in content:
    content = content.replace("import android.os.Bundle", "import android.os.Bundle\n" + import_str)

with open('app/src/main/java/com/example/MainActivity.kt', 'w') as f:
    f.write(content)

