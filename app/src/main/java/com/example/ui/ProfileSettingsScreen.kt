package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.LocalProfile

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProfileSettingsScreen(profileViewModel: ProfileViewModel, onBack: () -> Unit) {
    val profiles by profileViewModel.profiles.collectAsStateWithLifecycle()
    val activeProfileId by profileViewModel.activeProfileId.collectAsStateWithLifecycle()
    val activeProfile = profiles.firstOrNull { it.id == activeProfileId }

    var showAddDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf<LocalProfile?>(null) }
    var showDeleteConfirm by remember { mutableStateOf<LocalProfile?>(null) }
    var showProfilesSheet by remember { mutableStateOf(false) }

    if (showAddDialog) {
        AddProfileDialog(
            onConfirm = { name -> 
                profileViewModel.addProfile(name)
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false }
        )
    }
    
    if (showRenameDialog != null) {
        var renameText by remember { mutableStateOf(showRenameDialog!!.name) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = null },
            title = { Text("Rename profile") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    label = { Text("Name") },
                    shape = RoundedCornerShape(16.dp)
                )
            },
            confirmButton = {
                TextButton(enabled = renameText.isNotBlank(), onClick = {
                    profileViewModel.rename(showRenameDialog!!.id, renameText)
                    showRenameDialog = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = null }) { Text("Cancel") }
            },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
    }
    
    if (showDeleteConfirm != null) {
        val profile = showDeleteConfirm!!
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = null },
            title = { Text("Remove ${profile.name}?") },
            text = { Text("This removes this local profile and its profile-specific data.") },
            confirmButton = {
                TextButton(onClick = {
                    profileViewModel.remove(profile.id)
                    showDeleteConfirm = null
                }, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) { Text("Remove") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = null }) { Text("Cancel") }
            },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
    }

    if (showProfilesSheet) {
        ModalBottomSheet(onDismissRequest = { showProfilesSheet = false }) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Profiles", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(8.dp))
                Text("Your music preferences and local history can be separated between profiles.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(16.dp))
                
                profiles.forEach { profile ->
                    val isActive = profile.id == activeProfileId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isActive) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable { profileViewModel.setActive(profile.id) }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ProfileAvatar(profile, 40)
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(profile.name, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                            Text("On this device", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (isActive) {
                            Icon(Icons.Rounded.Check, contentDescription = "Active", tint = MaterialTheme.colorScheme.primary)
                        } else if (profiles.size > 1) {
                            IconButton(onClick = { showDeleteConfirm = profile }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Remove", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    SettingsDetailScaffold(title = "Profile", onBack = onBack) {
        item {
            SettingsSection(title = "Current profile") {
                SettingsCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ProfileAvatar(activeProfile, 64)
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(activeProfile?.name ?: "Unknown", fontSize = 20.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                            Text("On this device", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.Rounded.Check, contentDescription = "Active", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
        
        item {
            SettingsSection(title = "Actions") {
                SettingsCard {
                    SettingsRow(
                        icon = Icons.Rounded.SwapHoriz,
                        title = "Switch profile",
                        subtitle = "Change active profile",
                        onClick = { showProfilesSheet = true }
                    )
                    SettingsDivider()
                    SettingsRow(
                        icon = Icons.Rounded.PersonAdd,
                        title = "Add profile on this device",
                        subtitle = "Create a new local profile",
                        onClick = { showAddDialog = true }
                    )
                    if (activeProfile != null) {
                        SettingsDivider()
                        SettingsRow(
                            icon = Icons.Rounded.Edit,
                            title = "Rename profile",
                            subtitle = "Change profile name",
                            onClick = { showRenameDialog = activeProfile }
                        )
                    }
                    if (profiles.size > 1) {
                        SettingsDivider()
                        SettingsRow(
                            icon = Icons.Rounded.Delete,
                            title = "Remove profile",
                            subtitle = "Delete this profile entirely",
                            tint = SettingsRowDefaults.destructiveTint,
                            onClick = { showDeleteConfirm = activeProfile }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileAvatar(profile: LocalProfile?, size: Int) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center
    ) {
        if (profile != null && !profile.avatarUri.isNullOrBlank()) {
            AsyncImage(
                model = profile.avatarUri,
                contentDescription = "Profile picture",
                modifier = Modifier.fillMaxSize().clip(CircleShape),
                contentScale = ContentScale.Crop
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.PersonOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size((size * .5f).dp)
            )
        }
    }
}

@Composable
fun AddProfileDialog(onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(32.dp),
        title = { Text("New profile on this device") },
        text = {
            Column {
                Text(
                    "Create a separate local profile. No account or network connection is required.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    label = { Text("Name") },
                    shape = RoundedCornerShape(16.dp)
                )
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank(), onClick = { onConfirm(name.trim()) }) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
