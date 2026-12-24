import re

with open('app/src/main/java/com/example/ui/PlayerScreen.kt', 'r') as f:
    content = f.read()

target = """                            val timerOptions = listOf(5, 10, 15, 20, 30, 45, 60, 90, 120)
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
                                            color = if (isSelected) iconColorDark else primaryTextColor,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                }
                            }"""

new_target = """                            val timerOptions = listOf(5, 10, 15, 20, 30, 45, 60, 90, 120)
                            
                            val listState = rememberLazyListState(initialFirstVisibleItemIndex = timerOptions.indexOf(30).coerceAtLeast(0))
                            
                            // A simple snapping carousel implementation
                            LazyRow(
                                state = listState,
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                                contentPadding = PaddingValues(horizontal = 32.dp),
                                flingBehavior = androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior(lazyListState = listState)
                            ) {
                                items(timerOptions) { mins ->
                                    val isSelected = selectedMins == mins
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(24.dp))
                                            .background(if (isSelected) playPauseBtnColor else secondaryControlBg)
                                            .clickable { selectedMins = mins }
                                            .padding(horizontal = if (isSelected) 32.dp else 24.dp, vertical = if (isSelected) 16.dp else 12.dp)
                                    ) {
                                        Text(
                                            text = "$mins min",
                                            color = if (isSelected) iconColorDark else primaryTextColor,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            fontSize = if (isSelected) 18.sp else 14.sp
                                        )
                                    }
                                }
                            }
                            
                            LaunchedEffect(listState.isScrollInProgress) {
                                if (!listState.isScrollInProgress) {
                                    val visibleItems = listState.layoutInfo.visibleItemsInfo
                                    val center = listState.layoutInfo.viewportEndOffset / 2
                                    val closest = visibleItems.minByOrNull { kotlin.math.abs((it.offset + it.size / 2) - center) }
                                    if (closest != null) {
                                        val mins = timerOptions.getOrNull(closest.index)
                                        if (mins != null) {
                                            selectedMins = mins
                                        }
                                    }
                                }
                            }
                            """

content = content.replace(target, new_target)

with open('app/src/main/java/com/example/ui/PlayerScreen.kt', 'w') as f:
    f.write(content)
