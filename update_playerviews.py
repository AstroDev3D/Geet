import re

with open('app/src/main/java/com/example/ui/PlayerViews.kt', 'r') as f:
    text = f.read()

# Replace the control row
controls_pattern = r"Row\(modifier = Modifier\.fillMaxWidth\(\), horizontalArrangement = Arrangement\.SpaceBetween, verticalAlignment = Alignment\.CenterVertically\) \{\n\s*val isShuffle .*?\n\s*val repeatMode .*?\n.*?\n\s*HiconButton\(icon = Hicon\.Shuffle.*?\n\s*HiconButton\(icon = Hicon\.Previous.*?\n.*?\n\s*androidx\.compose\.material3\.FilledIconButton.*?\n\s*Icon.*?\n\s*\}.*?\n.*?\n\s*HiconButton\(icon = Hicon\.Next.*?\n.*?\n\s*IconButton\(onClick = \{ triggerHaptic\(\); trackViewModel\.cycleRepeatMode\(\) \}\) \{\n\s*val repeatIcon.*?\n\s*Icon.*?\n\s*\}\n\s*\}"

replacement = """Row(modifier = Modifier.fillMaxWidth().background(Color.Black).padding(vertical = 16.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = androidx.compose.material.ripple.rememberRipple(bounded = false, color = Color.White)
                    ) { 
                        triggerHaptic()
                        trackViewModel.playPrevious() 
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = com.example.R.drawable.ic_geet_previous),
                    contentDescription = "Previous",
                    modifier = Modifier.size(width = 75.dp, height = 57.5f.dp),
                    tint = Color(0xFFFAFAFA)
                )
            }
            
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = androidx.compose.material.ripple.rememberRipple(bounded = false, color = Color.White)
                    ) { 
                        triggerHaptic()
                        trackViewModel.togglePlayPause() 
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = if (isPlaying) com.example.R.drawable.ic_geet_pause else com.example.R.drawable.ic_geet_play),
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    modifier = Modifier.size(width = 54.dp, height = 65.dp),
                    tint = Color(0xFFFAFAFA)
                )
            }
            
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = androidx.compose.material.ripple.rememberRipple(bounded = false, color = Color.White)
                    ) { 
                        triggerHaptic()
                        trackViewModel.playNext() 
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = com.example.R.drawable.ic_geet_next),
                    contentDescription = "Next",
                    modifier = Modifier.size(width = 75.dp, height = 57.5f.dp),
                    tint = Color(0xFFFAFAFA)
                )
            }
        }"""

if re.search(controls_pattern, text, re.DOTALL):
    text = re.sub(controls_pattern, replacement, text, flags=re.DOTALL)
    with open('app/src/main/java/com/example/ui/PlayerViews.kt', 'w') as f:
        f.write(text)
    print("Replaced controls.")
else:
    print("Could not match controls.")
