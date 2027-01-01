package com.example.ui.settings

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Lyrics
import androidx.compose.material.icons.outlined.SdStorage
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CacheManager
import com.example.data.CacheStats
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Upgraded Storage & Cache screen preserving `"cache_prefs"` keys (`preserve_cache`,
 * `max_cache_size_mb`) while adding a clear breakdown of artwork, lyrics, temp cache,
 * and imported local audio storage plus safe confirmed cache clearing.
 */
@Composable
fun ExpandedStorageCacheSettingsScreen(
    onNavigateBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cacheManager = remember { CacheManager(context) }
    val prefs = remember { context.getSharedPreferences("cache_prefs", Context.MODE_PRIVATE) }

    var preserveCache by remember { mutableStateOf(prefs.getBoolean("preserve_cache", true)) }
    var maxCacheSizeMb by remember { mutableIntStateOf(prefs.getInt("max_cache_size_mb", 512)) }
    var stats by remember { mutableStateOf(CacheStats(0, 0, 0, 0)) }
    var importedAudioBytes by remember { mutableLongStateOf(0L) }
    var showClearDialog by remember { mutableStateOf(false) }

    suspend fun refreshStorage() {
        stats = cacheManager.getCacheStats()
        importedAudioBytes = withContext(Dispatchers.IO) {
            val audioDir = File(context.filesDir, "imported_audio")
            if (audioDir.exists()) {
                audioDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
            } else {
                0L
            }
        }
    }

    LaunchedEffect(Unit) {
        refreshStorage()
    }

    if (showClearDialog) {
        SettingsConfirmDialog(
            title = "Clear Cache?",
            message = "Deletes ${formatBytes(stats.totalBytes)} of cached artwork thumbnails, temporary files, and image caches. Your imported music, playlists, and settings will NOT be deleted.",
            confirmLabel = "Clear Cache",
            isDestructive = true,
            onConfirm = {
                showClearDialog = false
                scope.launch {
                    cacheManager.clearCache()
                    refreshStorage()
                    Toast.makeText(context, "Cache cleared safely", Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = { showClearDialog = false },
        )
    }

    val maxBytes = (maxCacheSizeMb.toLong() * 1024L * 1024L).coerceAtLeast(1L)
    val usageRatio = (stats.totalBytes.toFloat() / maxBytes.toFloat()).coerceIn(0f, 1f)

    SettingsSubScreenScaffold(
        title = "Storage & Cache",
        onNavigateBack = onNavigateBack,
    ) {
        // 1. Cache Usage Visual Breakdown
        Material3SettingsGroup(title = "Cache Overview") {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Used Cache",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${formatBytes(stats.totalBytes)} / ${formatMaxMb(maxCacheSizeMb)}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { usageRatio },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                )
            }
            SettingsGroupDivider()
            PreferenceEntry(
                title = "Artwork & Image Cache",
                subtitle = "Cached album covers and thumbnails",
                icon = Icons.Outlined.Image,
                trailingText = formatBytes(stats.artworkBytes),
                showChevron = false,
            )
            SettingsGroupDivider()
            PreferenceEntry(
                title = "Lyrics Cache",
                subtitle = "Locally cached synchronized lyrics files",
                icon = Icons.Outlined.Lyrics,
                trailingText = formatBytes(stats.lyricsBytes),
                showChevron = false,
            )
            SettingsGroupDivider()
            PreferenceEntry(
                title = "Temporary Files",
                subtitle = "Scratch files and transient buffers",
                icon = Icons.Outlined.Storage,
                trailingText = formatBytes(stats.temporaryBytes),
                showChevron = false,
            )
            SettingsGroupDivider()
            PreferenceEntry(
                title = "Imported Offline Audio (Protected)",
                subtitle = "Your private audio library — never cleared by Clear Cache",
                icon = Icons.Outlined.SdStorage,
                trailingText = formatBytes(importedAudioBytes),
                showChevron = false,
            )
        }

        // 2. Cache Policy Controls
        Material3SettingsGroup(title = "Cache Policy") {
            SwitchPreference(
                title = "Preserve Artwork & Lyrics Cache",
                subtitle = "Keep decoded artwork and lyrics cached locally for instant scrolling",
                icon = Icons.Outlined.Storage,
                checked = preserveCache,
                onCheckedChange = {
                    preserveCache = it
                    prefs.edit().putBoolean("preserve_cache", it).apply()
                },
                testTag = "storage_preserve_cache_toggle",
            )
            SettingsGroupDivider()
            SegmentedPreference(
                title = "Maximum Cache Size",
                subtitle = "Upper limit for local artwork and temporary caches",
                options = listOf(
                    256 to "256 MB",
                    512 to "512 MB",
                    1024 to "1 GB",
                    2048 to "2 GB",
                ),
                selected = maxCacheSizeMb,
                onSelect = { sizeMb ->
                    maxCacheSizeMb = sizeMb
                    prefs.edit().putInt("max_cache_size_mb", sizeMb).apply()
                },
                testTagPrefix = "storage_max_cache",
            )
        }

        // 3. Safe Cleanup
        Material3SettingsGroup(title = "Maintenance") {
            PreferenceEntry(
                title = "Clear Cache Now",
                subtitle = "Frees ${formatBytes(stats.totalBytes)} without touching your songs or playlists",
                icon = Icons.Outlined.DeleteSweep,
                isDestructive = true,
                showChevron = false,
                testTag = "storage_clear_cache_row",
                onClick = { showClearDialog = true },
            )
        }
    }
}

private fun formatMaxMb(mb: Int): String =
    if (mb >= 1024) "${mb / 1024} GB" else "$mb MB"

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 KB"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1.0 -> String.format(java.util.Locale.ROOT, "%.2f GB", gb)
        mb >= 1.0 -> String.format(java.util.Locale.ROOT, "%.1f MB", mb)
        else -> String.format(java.util.Locale.ROOT, "%.0f KB", kb.coerceAtLeast(1.0))
    }
}
