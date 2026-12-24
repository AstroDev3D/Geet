with open('app/src/main/java/com/example/ui/PlayerViews.kt', 'r') as f:
    text = f.read()

idx = text.find('@Composable\nfun LyricsView')
if idx == -1:
    idx = text.find('fun LyricsView')

if idx != -1:
    text = text[:idx]

imports = """import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
"""
if 'import androidx.compose.foundation.layout.ExperimentalLayoutApi' not in text:
    text = text.replace('import androidx.compose.foundation.layout.*', 'import androidx.compose.foundation.layout.*\n' + imports)

new_code = """
data class LyricWord(val text: String, val startTimeMs: Long, val endTimeMs: Long?)

data class SyncedLyricLine(
    val startTimeMs: Long,
    val endTimeMs: Long?,
    val words: List<LyricWord>,
    val text: String
)

fun parseLrc(lrcContent: String): List<SyncedLyricLine> {
    val lines = lrcContent.lines()
    val parsedLines = mutableListOf<SyncedLyricLine>()
    val lineRegex = Regex("\\[(\\d{2,}):(\\d{2})\\.(\\d{2,3})\\](.*)")
    val wordRegex = Regex("<(\\d{2,}):(\\d{2})\\.(\\d{2,3})>([^<]*)")

    for (line in lines) {
        val lineMatch = lineRegex.matchEntire(line.trim())
        if (lineMatch != null) {
            val (minStr, secStr, msStr, rest) = lineMatch.destructured
            val min = minStr.toLong()
            val sec = secStr.toLong()
            val ms = if (msStr.length == 2) msStr.toLong() * 10 else msStr.toLong()
            val lineStartTimeMs = min * 60000 + sec * 1000 + ms
            
            val words = mutableListOf<LyricWord>()
            val wordMatches = wordRegex.findAll(rest).toList()
            
            if (wordMatches.isNotEmpty()) {
                for (i in wordMatches.indices) {
                    val wMatch = wordMatches[i]
                    val wMin = wMatch.groupValues[1].toLong()
                    val wSec = wMatch.groupValues[2].toLong()
                    val wMsStr = wMatch.groupValues[3]
                    val wMs = if (wMsStr.length == 2) wMsStr.toLong() * 10 else wMsStr.toLong()
                    val wTimeMs = wMin * 60000 + wSec * 1000 + wMs
                    val wText = wMatch.groupValues[4]
                    
                    val endTimeMs = if (i + 1 < wordMatches.size) {
                        val nextWMatch = wordMatches[i+1]
                        val nwMin = nextWMatch.groupValues[1].toLong()
                        val nwSec = nextWMatch.groupValues[2].toLong()
                        val nwMsStr = nextWMatch.groupValues[3]
                        val nwMs = if (nwMsStr.length == 2) nwMsStr.toLong() * 10 else nwMsStr.toLong()
                        nwMin * 60000 + nwSec * 1000 + nwMs
                    } else {
                        null
                    }
                    words.add(LyricWord(wText, wTimeMs, endTimeMs))
                }
                val plainText = rest.replace(Regex("<[^>]*>"), "").trim()
                parsedLines.add(SyncedLyricLine(lineStartTimeMs, null, words, plainText))
            } else {
                parsedLines.add(SyncedLyricLine(lineStartTimeMs, null, emptyList(), rest.trim()))
            }
        }
    }
    
    for (i in 0 until parsedLines.size - 1) {
        val currentLine = parsedLines[i]
        val nextLine = parsedLines[i + 1]
        parsedLines[i] = currentLine.copy(endTimeMs = nextLine.startTimeMs)
        if (currentLine.words.isNotEmpty() && currentLine.words.last().endTimeMs == null) {
            val updatedWords = currentLine.words.toMutableList()
            updatedWords[updatedWords.lastIndex] = updatedWords.last().copy(endTimeMs = nextLine.startTimeMs)
            parsedLines[i] = parsedLines[i].copy(words = updatedWords)
        }
    }
    
    return parsedLines
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SyncedLyricLineView(
    line: SyncedLyricLine,
    isCurrentLine: Boolean,
    positionMs: Long,
    onClick: () -> Unit
) {
    val activeColor = androidx.compose.material3.MaterialTheme.colorScheme.onSurface
    val inactiveColor = activeColor.copy(alpha = 0.5f)

    if (line.words.isNotEmpty()) {
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onClick() }
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            line.words.forEach { word ->
                val progress = if (positionMs >= word.startTimeMs) {
                    if (word.endTimeMs != null && word.endTimeMs > word.startTimeMs) {
                        if (positionMs >= word.endTimeMs) 1f
                        else ((positionMs - word.startTimeMs).toFloat() / (word.endTimeMs - word.startTimeMs).toFloat()).coerceIn(0f, 1f)
                    } else {
                        1f
                    }
                } else {
                    0f
                }
                
                val targetColor = if (isCurrentLine) activeColor else inactiveColor
                val baseColor = inactiveColor
                val color = androidx.compose.ui.graphics.lerp(baseColor, targetColor, progress)
                
                val fontSize = if (isCurrentLine) 24.sp else 18.sp
                val fontWeight = if (isCurrentLine) FontWeight.ExtraBold else FontWeight.Normal
                
                Text(
                    text = word.text,
                    color = color,
                    fontSize = fontSize,
                    fontWeight = fontWeight
                )
            }
        }
    } else {
        Text(
            text = line.text,
            color = if (isCurrentLine) activeColor else inactiveColor,
            fontSize = if (isCurrentLine) 24.sp else 18.sp,
            fontWeight = if (isCurrentLine) FontWeight.ExtraBold else FontWeight.Normal,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp)
                .clickable { onClick() }
        )
    }
}

@Composable
fun LyricsView(lyricsListState: LazyListState, trackViewModel: TrackViewModel, currentTrack: Track?, positionMs: Long) {
    val rawLyrics = currentTrack?.lyrics
    if (rawLyrics.isNullOrBlank()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No lyrics available", color = Color.Gray)
        }
    } else {
        val parsedLrc = remember(rawLyrics) { parseLrc(rawLyrics) }
        if (parsedLrc.isNotEmpty()) {
            var followCurrentLyric by remember { mutableStateOf(true) }
            
            // Recompute active line robustly
            val currentLineIndex = remember(parsedLrc, positionMs) {
                val index = parsedLrc.indexOfLast { it.startTimeMs <= positionMs }
                if (index != -1) index else 0
            }
            
            // Detect user scrolling to suspend follow mode
            LaunchedEffect(lyricsListState.isScrollInProgress) {
                if (lyricsListState.isScrollInProgress) {
                    followCurrentLyric = false
                }
            }

            // Auto-scroll when active line changes and follow mode is enabled
            LaunchedEffect(currentLineIndex, followCurrentLyric) {
                if (followCurrentLyric && parsedLrc.isNotEmpty()) {
                    val index = currentLineIndex.coerceIn(0, parsedLrc.size - 1)
                    val viewportHeight = lyricsListState.layoutInfo.viewportEndOffset - lyricsListState.layoutInfo.viewportStartOffset
                    if (viewportHeight > 0) {
                        lyricsListState.animateScrollToItem(index, scrollOffset = -viewportHeight / 2)
                    } else {
                        lyricsListState.animateScrollToItem(maxOf(0, index - 2))
                    }
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    state = lyricsListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, top = 64.dp, end = 16.dp, bottom = 128.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    itemsIndexed(parsedLrc, key = { index, _ -> "lyric_$index" }) { index, line ->
                        val isCurrent = index == currentLineIndex
                        SyncedLyricLineView(
                            line = line,
                            isCurrentLine = isCurrent,
                            positionMs = positionMs,
                            onClick = {
                                followCurrentLyric = true
                                val targetP = line.startTimeMs.toFloat() / (currentTrack?.durationMs ?: 1L).toFloat()
                                trackViewModel.updateProgress(targetP)
                            }
                        )
                    }
                }
                
                // Floating "Jump to current" button
                AnimatedVisibility(
                    visible = !followCurrentLyric,
                    enter = fadeIn() + slideInVertically { it },
                    exit = fadeOut() + slideOutVertically { it },
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 32.dp)
                ) {
                    ExtendedFloatingActionButton(
                        onClick = { followCurrentLyric = true },
                        containerColor = Color(0xFFB39DDB),
                        contentColor = Color.Black,
                        icon = { Icon(Icons.Default.MyLocation, "Jump to current lyric") },
                        text = { Text("Current lyric", fontWeight = FontWeight.Bold) }
                    )
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Lyrics format not supported", color = Color.Gray)
            }
        }
    }
}
"""

with open('app/src/main/java/com/example/ui/PlayerViews.kt', 'w') as f:
    f.write(text + new_code)
