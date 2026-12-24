import re
with open('app/src/main/java/com/example/ui/PlayerScreen.kt', 'r') as f:
    content = f.read()

import_stmts = "import androidx.compose.foundation.lazy.LazyRow\nimport androidx.compose.foundation.lazy.rememberLazyListState\nimport androidx.compose.foundation.lazy.items\n"
if "import androidx.compose.foundation.lazy.LazyRow" not in content:
    content = content.replace("package com.example.ui", "package com.example.ui\n" + import_stmts)

# we need to replace the AlertDialog with a ModalBottomSheet
old_timer = """            if (showTimerDialog) {
                AlertDialog(
                    onDismissRequest = { showTimerDialog = false },
                    title = { Text("Sleep Timer") },
                    text = { Text("Stop playback after how many minutes?") },
                    confirmButton = {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(15, 30, 60).forEach { mins ->
                                TextButton(onClick = { 
                                    trackViewModel?.startSleepTimer(mins)
                                    showTimerDialog = false
                                }) {
                                    Text("$mins m")
                                }
                            }
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showTimerDialog = false }) {
                            Text("Cancel")
                        }
                    }
                )
            }"""

new_timer = """            if (showTimerDialog) {
                @OptIn(ExperimentalMaterial3Api::class)
                ModalBottomSheet(
                    onDismissRequest = { showTimerDialog = false },
                    containerColor = bgColor
                ) {
                    var selectedMins by remember { mutableStateOf(30) }
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (sleepTimer != null) {
                            Text("Sleep Timer", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = primaryTextColor)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("$sleepTimer min remaining", fontSize = 16.sp, color = secondaryTextColor)
                            Spacer(modifier = Modifier.height(24.dp))
                            Button(
                                onClick = {
                                    trackViewModel?.cancelSleepTimer()
                                    showTimerDialog = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = secondaryControlBg)
                            ) {
                                Text("Cancel Timer", color = primaryTextColor)
                            }
                        } else {
                            Text("Sleep Timer", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = primaryTextColor)
                            Spacer(modifier = Modifier.height(24.dp))
                            
                            val timerOptions = listOf(5, 10, 15, 20, 30, 45, 60, 90, 120)
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                                contentPadding = PaddingValues(horizontal = 32.dp)
                            ) {
                                items(timerOptions) { mins ->
                                    val isSelected = selectedMins == mins
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(24.dp))
                                            .background(if (isSelected) playPauseBtnColor else secondaryControlBg)
                                            .clickable { selectedMins = mins }
                                            .padding(horizontal = 24.dp, vertical = 12.dp)
                                    ) {
                                        Text(
                                            text = "$mins min",
                                            color = if (isSelected) iconColorDark else secondaryTextColor,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            fontSize = if (isSelected) 18.sp else 16.sp
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(32.dp))
                            Button(
                                onClick = {
                                    trackViewModel?.startSleepTimer(selectedMins)
                                    showTimerDialog = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = playPauseBtnColor)
                            ) {
                                Text("Start Timer", color = iconColorDark, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }"""
            
content = content.replace(old_timer, new_timer)

# Ensure trackViewModel?.cancelSleepTimer() opens bottom sheet instead of cancelling directly if we want,
# but the prompt says: "When active: Sleep Timer 45 min remaining [ Cancel Timer ]"
# So let's make the top button always open the dialog:
old_timer_btn_click = """                onClick = { 
                    if (sleepTimer != null) {
                        trackViewModel?.cancelSleepTimer()
                    } else {
                        showTimerDialog = true
                    }
                },"""
new_timer_btn_click = """                onClick = { showTimerDialog = true },"""
content = content.replace(old_timer_btn_click, new_timer_btn_click)

with open('app/src/main/java/com/example/ui/PlayerScreen.kt', 'w') as f:
    f.write(content)
