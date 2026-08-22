package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onNavigateBack: () -> Unit,
    trackViewModel: TrackViewModel? = null
) {
    var searchQuery by remember { mutableStateOf("") }
    var currentSubScreen by remember { mutableStateOf<String?>(null) }
    
    currentSubScreen?.let { safeTitle ->
        SubSettingsScreen(
            title = safeTitle,
            trackViewModel = trackViewModel,
            onNavigateBack = { currentSubScreen = null }
        )
        return
    }


    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 80.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search settings...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.tertiary
                    )
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            val q = searchQuery.lowercase()
            val match = { text: String, subtitle: String -> q.isEmpty() || text.lowercase().contains(q) || subtitle.lowercase().contains(q) }
            val matchSection = { text: String -> q.isEmpty() || text.lowercase().contains(q) }

            if (matchSection("Account") || match("Profile", "Manage your personal information")) {
                item {
                    SettingsSection("Account") {
                        if (match("Profile", "Manage your personal information"))
                            SettingsRow(Icons.Default.Person, "Profile", onClick = { currentSubScreen = "Profile" }, subtitle = "Manage your personal information")
                    }
                }
            }
            if (matchSection("Appearance") || match("Theme", "System Default / Light / Dark") || match("Dynamic Player Colors", "Use album art for player theme")) {
                item {
                    SettingsSection("Appearance") {
                        if (match("Theme", "System Default / Light / Dark"))
                            SettingsRow(Icons.Default.Palette, "Theme", "System Default / Light / Dark", onClick = onToggleTheme)
                        if (match("Dynamic Player Colors", "Use album art for player theme"))
                            SettingsRow(Icons.Default.ColorLens, "Dynamic Player Colors", "Use album art for player theme", onClick = { trackViewModel?.toggleDynamicColors() })
                    }
                }
            }
            if (matchSection("Player and audio") || match("Equalizer", "Adjust audio frequencies") || match("Sleep timer", "Stop playback automatically") || match("Crossfade", "Blend tracks together seamlessly")) {
                item {
                    SettingsSection("Player and audio") {
                        if (match("Equalizer", "Adjust audio frequencies"))
                            SettingsRow(Icons.Default.Equalizer, "Equalizer", onClick = { currentSubScreen = "Equalizer" }, subtitle = "Adjust audio frequencies")
                        if (match("Sleep timer", "Stop playback automatically"))
                            SettingsRow(Icons.Default.Timer, "Sleep timer", onClick = { currentSubScreen = "Sleep timer" }, subtitle = "Stop playback automatically")
                        if (match("Crossfade", "Blend tracks together seamlessly"))
                            SettingsRow(Icons.Default.SpeakerGroup, "Crossfade", "Blend tracks together seamlessly", onClick = { trackViewModel?.toggleCrossfade() })
                    }
                }
            }
            if (matchSection("Content") || match("Music folders", "Manage where to scan for music") || match("Rescan library", "Update library with new files") || match("Lyrics", "Configure lyrics display and sources")) {
                item {
                    SettingsSection("Content") {
                        if (match("Music folders", "Manage where to scan for music"))
                            SettingsRow(Icons.Default.LibraryMusic, "Music folders", onClick = { currentSubScreen = "Music folders" }, subtitle = "Manage where to scan for music")
                        if (match("Rescan library", "Update library with new files"))
                            SettingsRow(Icons.Default.Sync, "Rescan library", onClick = { /* noop */ }, subtitle = "Update library with new files")
                        if (match("Lyrics", "Configure lyrics display and sources"))
                            SettingsRow(Icons.Default.Lyrics, "Lyrics", onClick = { currentSubScreen = "Lyrics" }, subtitle = "Configure lyrics display and sources")
                    }
                }
            }
            if (matchSection("Privacy") || match("Privacy Settings", "Analytics and metadata access")) {
                item {
                    SettingsSection("Privacy") {
                        if (match("Privacy Settings", "Analytics and metadata access"))
                            SettingsRow(Icons.Default.Security, "Privacy Settings", onClick = { currentSubScreen = "Privacy Settings" }, subtitle = "Analytics and metadata access")
                    }
                }
            }
            if (matchSection("Storage") || match("Storage Management", "Clear cache and manage downloaded content")) {
                item {
                    SettingsSection("Storage") {
                        if (match("Storage Management", "Clear cache and manage downloaded content"))
                            SettingsRow(Icons.Default.Storage, "Storage Management", onClick = { currentSubScreen = "Storage Management" }, subtitle = "Clear cache and manage downloaded content")
                    }
                }
            }
            if (matchSection("About") || match("About Geet", "Version, Build, and Open-Source Licenses")) {
                item {
                    SettingsSection("About") {
                        if (match("About Geet", "Version, Build, and Open-Source Licenses"))
                            SettingsRow(Icons.Default.Info, "About Geet", onClick = { currentSubScreen = "About Geet" }, subtitle = "Version, Build, and Open-Source Licenses")
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
            .padding(16.dp)
    ) {
        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 12.dp)
        )
        content()
    }
}

@Composable
fun SettingsRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit = {}) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubSettingsScreen(title: String, trackViewModel: TrackViewModel? = null, onNavigateBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize().padding(paddingValues).padding(16.dp), contentAlignment = Alignment.Center) {
            when (title) {
                "Profile" -> {
                    val prefs = androidx.compose.ui.platform.LocalContext.current.getSharedPreferences("app_prefs", android.content.Context.MODE_PRIVATE)
                    var username by remember { mutableStateOf(prefs.getString("profile_username", "Local User") ?: "Local User") }
                    var email by remember { mutableStateOf(prefs.getString("profile_email", "user@localhost") ?: "user@localhost") }
                    var password by remember { mutableStateOf(prefs.getString("profile_password", "password123") ?: "password123") }
                    var isEditing by remember { mutableStateOf(false) }

                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        if (isEditing) {
                            OutlinedTextField(
                                value = username,
                                onValueChange = { username = it },
                                label = { Text("Username") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = email,
                                onValueChange = { email = it },
                                label = { Text("Email") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = password,
                                onValueChange = { password = it },
                                label = { Text("Password") },
                                visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                            Button(onClick = { 
                                prefs.edit()
                                    .putString("profile_username", username)
                                    .putString("profile_email", email)
                                    .putString("profile_password", password)
                                    .apply()
                                isEditing = false 
                            }, modifier = Modifier.fillMaxWidth()) {
                                Text("Save Profile")
                            }
                        } else {
                            Text(username, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                            Text(email, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(32.dp))
                            Button(onClick = { isEditing = true }) {
                                Text("Edit Profile")
                            }
                        }
                    }
                }
                "Privacy Settings" -> {
                    Column {
                        var crashReporting by remember { mutableStateOf(true) }
                        var analytics by remember { mutableStateOf(true) }
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Crash Reporting", modifier = Modifier.weight(1f), fontSize = 16.sp)
                            Switch(checked = crashReporting, onCheckedChange = { crashReporting = it })
                        }
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Analytics & Metadata", modifier = Modifier.weight(1f), fontSize = 16.sp)
                            Switch(checked = analytics, onCheckedChange = { analytics = it })
                        }
                        Text("These features are processed locally when offline.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, modifier = Modifier.padding(top = 16.dp))
                    }
                }
                "Storage Management" -> {
                    Column {
                        Text("Music library size: ~15 MB", modifier = Modifier.padding(vertical = 8.dp))
                        Text("Artwork cache: ~2 MB", modifier = Modifier.padding(vertical = 8.dp))
                        Text("Lyrics cache: < 1 MB", modifier = Modifier.padding(vertical = 8.dp))
                        Spacer(modifier = Modifier.height(24.dp))
                        Button(onClick = { }, modifier = Modifier.fillMaxWidth()) {
                            Text("Clear Caches")
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(onClick = { }, modifier = Modifier.fillMaxWidth()) {
                            Text("Rescan Library")
                        }
                    }
                }
                "About Geet" -> {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Geet Music Player", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Text("Version 1.0.0", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(32.dp))
                        Text("Open-source and offline-first.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                    }
                }
                "Equalizer" -> {
                    val eqState by trackViewModel?.equalizerState?.collectAsStateWithLifecycle(initialValue = EqualizerState()) ?: remember { mutableStateOf(EqualizerState()) }
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("Enable Equalizer", modifier = Modifier.weight(1f), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Switch(
                                checked = eqState.isEnabled,
                                onCheckedChange = { trackViewModel?.toggleEqualizer(it) }
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        val presets = listOf("Normal", "Bass Boost", "Vocal", "Rock", "Pop", "Jazz")
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(presets) { preset ->
                                val isSelected = eqState.preset == preset
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { trackViewModel?.applyEqualizerPreset(preset) },
                                    label = { Text(preset) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(24.dp))
                        
                        val bands = listOf(
                            "60Hz" to eqState.band60Hz,
                            "230Hz" to eqState.band230Hz,
                            "910Hz" to eqState.band910Hz,
                            "3.6kHz" to eqState.band36kHz,
                            "14kHz" to eqState.band14kHz
                        )
                        
                        bands.forEachIndexed { index, (label, value) ->
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(label, modifier = Modifier.width(60.dp), fontSize = 12.sp)
                                Slider(
                                    value = value,
                                    onValueChange = { trackViewModel?.updateEqualizerBand(index, it) },
                                    valueRange = -15f..15f,
                                    modifier = Modifier.weight(1f),
                                    enabled = eqState.isEnabled
                                )
                                Text(String.format("%+.1f dB", value), modifier = Modifier.width(60.dp), fontSize = 12.sp, textAlign = androidx.compose.ui.text.style.TextAlign.End)
                            }
                        }
                    }
                }
                "Sleep timer" -> {
                    val sleepTimer by trackViewModel?.sleepTimerMinutesLeft?.collectAsStateWithLifecycle(initialValue = null) ?: remember { mutableStateOf<Int?>(null) }
                    var selectedMins by remember { mutableStateOf(30) }
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (sleepTimer != null) {
                            Text("Sleep Timer Active", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("$sleepTimer min remaining", fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(24.dp))
                            Button(
                                onClick = { trackViewModel?.cancelSleepTimer() },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                            ) {
                                Text("Cancel Timer")
                            }
                        } else {
                            Text("Start Sleep Timer", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(24.dp))
                            val timerOptions = listOf(5, 10, 15, 20, 30, 45, 60, 90, 120)
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally)
                            ) {
                                items(timerOptions) { mins ->
                                    val isSelected = selectedMins == mins
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(24.dp))
                                            .background(if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                            .clickable { selectedMins = mins }
                                            .padding(horizontal = 24.dp, vertical = 12.dp)
                                    ) {
                                        Text(
                                            text = "$mins min",
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(32.dp))
                            OutlinedTextField(
                                value = selectedMins.toString(),
                                onValueChange = { 
                                    it.toIntOrNull()?.let { min -> 
                                        if (min in 1..999) selectedMins = min 
                                    } 
                                },
                                label = { Text("Custom minutes") },
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                            Button(
                                onClick = { trackViewModel?.startSleepTimer(selectedMins) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Start Timer")
                            }
                        }
                    }
                }
                "Diagnostics" -> {
                    val context = androidx.compose.ui.platform.LocalContext.current
                    var logs by remember { mutableStateOf(listOf<String>()) }
                    
                    androidx.compose.runtime.LaunchedEffect(Unit) {
                        logs = com.example.util.AppDiagnostics.getLogs(context)
                    }
                    
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                        Text("Global Exception Logs (Last 50)", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(16.dp))
                        if (logs.isEmpty()) {
                            Text("No logs found.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            LazyColumn {
                                items(logs) { log ->
                                    Text(log, fontSize = 10.sp, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
                                    androidx.compose.material3.HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                }
                            }
                        }
                    }
                }
                "Music folders", "Lyrics" -> {
                    Text("Feature unavailable in current runtime.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                else -> {
                    Text("Settings for $title")
                }
            }
        }
    }
}
