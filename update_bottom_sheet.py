import re

with open('app/src/main/java/com/example/ui/BottomSheetPlayer.kt', 'r') as f:
    content = f.read()

start_idx = content.find('@OptIn(ExperimentalMaterial3Api::class)\n@Composable\nfun BottomSheetPlayer')

new_bottom_sheet = """@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BottomSheetPlayer(
    trackViewModel: TrackViewModel,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        dragHandle = { BottomSheetDefaults.DragHandle() },
        containerColor = Color(0xFF5A3E2B), // Warm dark ochre/brown from previous design
        modifier = modifier.fillMaxHeight(0.95f) // Make it take up most of the screen
    ) {
        // Embed the PlayerScreen content directly here
        PlayerScreen(onNavigateBack = onDismissRequest, trackViewModel = trackViewModel)
    }
}
"""

with open('app/src/main/java/com/example/ui/BottomSheetPlayer.kt', 'w') as f:
    f.write(content[:start_idx] + new_bottom_sheet)
