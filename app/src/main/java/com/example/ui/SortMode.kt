package com.example.ui

import com.example.data.Track
import java.text.Collator
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class SortMode {
    DATE_NEWEST,
    DATE_OLDEST,
    NAME_AZ,
    NAME_ZA
}

fun List<Track>.sortedByMode(mode: SortMode, dateSelector: (Track) -> Long = { it.downloadedAt }): List<Track> {
    val collator = Collator.getInstance().apply { strength = Collator.PRIMARY }
    return when (mode) {
        SortMode.DATE_NEWEST -> this.sortedWith(
            compareByDescending<Track> { dateSelector(it) }
                .thenBy { it.title.trim() }
                .thenBy { it.id }
        )
        SortMode.DATE_OLDEST -> this.sortedWith(
            compareBy<Track> { dateSelector(it) }
                .thenBy { it.title.trim() }
                .thenBy { it.id }
        )
        SortMode.NAME_AZ -> this.sortedWith(
            Comparator<Track> { t1, t2 -> collator.compare(t1.title.trim(), t2.title.trim()) }
                .thenBy { it.artist.trim() }
                .thenBy { it.album.trim() }
                .thenBy { it.id }
        )
        SortMode.NAME_ZA -> this.sortedWith(
            Comparator<Track> { t1, t2 -> collator.compare(t2.title.trim(), t1.title.trim()) }
                .thenBy { it.artist.trim() }
                .thenBy { it.album.trim() }
                .thenBy { it.id }
        )
    }
}

@Composable
fun SortButton(
    currentSortMode: SortMode,
    onSortModeChange: (SortMode) -> Unit,
    primaryTextColor: Color = MaterialTheme.colorScheme.onBackground,
    controlBgColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    compact: Boolean = false,
) {
    var expanded by remember { mutableStateOf(false) }
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    Box {
        Box(
            modifier = Modifier
                .height(46.dp)
                .clip(com.example.ui.components.SquirclePillShape())
                .background(controlBgColor)
                .clickable {
                    focusManager.clearFocus(force = true)
                    keyboardController?.hide()
                    expanded = true
                }
                .padding(horizontal = if (compact) 12.dp else 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = "Sort", tint = primaryTextColor, modifier = Modifier.size(16.dp))
                if (!compact) {
                    Spacer(modifier = Modifier.width(6.dp))
                    val label = when (currentSortMode) {
                        SortMode.DATE_NEWEST -> "Newest"
                        SortMode.DATE_OLDEST -> "Oldest"
                        SortMode.NAME_AZ -> "A–Z"
                        SortMode.NAME_ZA -> "Z–A"
                    }
                    Text(
                        label,
                        color = primaryTextColor,
                        fontSize = 14.sp,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.width(2.dp))
                Icon(
                    imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = primaryTextColor,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            DropdownMenuItem(
                text = { Text("Date • Newest") },
                onClick = { onSortModeChange(SortMode.DATE_NEWEST); expanded = false }
            )
            DropdownMenuItem(
                text = { Text("Date • Oldest") },
                onClick = { onSortModeChange(SortMode.DATE_OLDEST); expanded = false }
            )
            DropdownMenuItem(
                text = { Text("Name • A–Z") },
                onClick = { onSortModeChange(SortMode.NAME_AZ); expanded = false }
            )
            DropdownMenuItem(
                text = { Text("Name • Z–A") },
                onClick = { onSortModeChange(SortMode.NAME_ZA); expanded = false }
            )
        }
    }
}
