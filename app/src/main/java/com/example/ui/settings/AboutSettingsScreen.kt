package com.example.ui.settings

import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R

/**
 * Dynamic About screen reading real package metadata (`versionName`, `versionCode`,
 * `BuildConfig.BUILD_TYPE`) with GEET's official logo and real open-source license attributions.
 */
@Composable
fun ExpandedAboutSettingsScreen(
    onNavigateBack: () -> Unit,
) {
    if (com.example.ui.theme.isMaterialAppearance) {
        com.example.ui.material.MaterialAboutScreen(onNavigateBack = onNavigateBack)
        return
    }
    val context = LocalContext.current
    val appName = stringResource(id = R.string.app_name)
    val packageInfo = remember(context) {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0) }.getOrNull()
    }
    val versionName = packageInfo?.versionName ?: BuildConfig.VERSION_NAME
    val versionCode = remember(packageInfo) {
        if (packageInfo != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                packageInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                packageInfo.versionCode.toLong()
            }
        } else {
            BuildConfig.VERSION_CODE.toLong()
        }
    }

    var showLicensesDialog by remember { mutableStateOf(false) }

    if (showLicensesDialog) {
        AlertDialog(
            onDismissRequest = { showLicensesDialog = false },
            title = { Text("Open-Source Licenses", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    LicenseBlock(
                        name = "BeatWave / Koda UI & Liquid Glass Patterns",
                        license = "GNU General Public License v3.0 (GPL-3.0)",
                        detail = "Liquid Glass backdrop pipeline, floating navigation chrome, morphing sheet geometry, and Material 3 Settings architecture adapted for GEET's offline music player.",
                    )
                    LicenseBlock(
                        name = "AndroidX, Jetpack Compose & Material 3",
                        license = "Apache License 2.0",
                        detail = "UI toolkit, Navigation Compose, Lifecycle, DataStore Preferences, and Room persistence library.",
                    )
                    LicenseBlock(
                        name = "AndroidX Media3 / ExoPlayer",
                        license = "Apache License 2.0",
                        detail = "Offline audio playback engine, MediaSession service, gapless queue, and skip-silence DSP.",
                    )
                    LicenseBlock(
                        name = "Coil Image Loading",
                        license = "Apache License 2.0",
                        detail = "Asynchronous album artwork decoding and memory/disk caching.",
                    )
                    LicenseBlock(
                        name = "Solar Icons (via icons-d2 / icons.d2studio.dev)",
                        license = "Creative Commons Attribution 4.0 (CC BY 4.0)",
                        detail = "Original icon artwork by 480 Design, used for GEET's Linear/Bold navigation, chrome, and playback vector icons.",
                    )
                    LicenseBlock(
                        name = "OpenUI (thesysdev/openui)",
                        license = "MIT License (Architecture Inspiration)",
                        detail = "OpenUI Lang compact schema and Compose component-renderer pattern powering GEET's Home Bento snapshot.",
                    )
                    LicenseBlock(
                        name = "Mornye UI, Motion & App Icon Architecture",
                        license = "UI & Motion Inspiration (github.com/mornyeapp/Mornye)",
                        detail = "Mornye (Beta) grouped surfaces, dual-stroke glass rims, velocity-carrying selection pills, morphing bottom bar, refractive pill-thumb sliders, animation pace scaling, and task-safe app icon alias switching adapted for Geet.",
                    )
                    LicenseBlock(
                        name = "60fps.design Motion Language Reference",
                        license = "Design Inspiration",
                        detail = "iOS spring physics, staggered reveal cadence, sound-wave indicators, and tactile press feedback inspired by curated iOS apps.",
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showLicensesDialog = false }) {
                    Text("Close")
                }
            },
        )
    }

    SettingsSubScreenScaffold(
        title = "About $appName",
        onNavigateBack = onNavigateBack,
    ) {
        // Brand Identity Card
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 28.dp, horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_app_logo),
                    contentDescription = "$appName logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(88.dp)
                        .clip(RoundedCornerShape(24.dp)),
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = appName,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Version $versionName (Build $versionCode)",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Offline-first Android music player crafted with Material 3 and Liquid Glass.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }

        Material3SettingsGroup(title = "Application Info") {
            PreferenceEntry(
                title = "Version",
                subtitle = "Dynamically read from Android package metadata",
                icon = Icons.Outlined.Info,
                trailingText = versionName,
                showChevron = false,
            )
            SettingsGroupDivider()
            PreferenceEntry(
                title = "Build & Package",
                subtitle = "${BuildConfig.APPLICATION_ID} · ${BuildConfig.BUILD_TYPE} · ${BuildConfig.BUILD_ORIGIN} (${BuildConfig.GIT_SHA})",
                icon = Icons.Outlined.Code,
                trailingText = "#$versionCode",
                showChevron = false,
            )
            SettingsGroupDivider()
            PreferenceEntry(
                title = "Developer",
                subtitle = "Designed & engineered for private offline listening",
                icon = Icons.Outlined.Person,
                trailingText = "Sayan Mondal",
                showChevron = false,
            )
        }

        Material3SettingsGroup(title = "GitHub Repository") {
            val repoUrl = "https://github.com/AstroDev3D/Geet"
            PreferenceEntry(
                title = "Geet on GitHub",
                subtitle = "github.com/AstroDev3D/Geet — Source code, releases & issues",
                icon = Icons.Outlined.Code,
                testTag = "about_github_repo_row",
                onClick = {
                    runCatching {
                        context.startActivity(
                            android.content.Intent(
                                android.content.Intent.ACTION_VIEW,
                                android.net.Uri.parse(repoUrl),
                            ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    }.onFailure {
                        android.widget.Toast.makeText(
                            context,
                            "Unable to open browser — $repoUrl",
                            android.widget.Toast.LENGTH_SHORT,
                        ).show()
                    }
                },
            )
            SettingsGroupDivider()
            PreferenceEntry(
                title = "Report an Issue",
                subtitle = "Share bugs or feature ideas on GitHub Issues",
                icon = Icons.Outlined.Info,
                testTag = "about_github_issues_row",
                onClick = {
                    val issueUrl = "$repoUrl/issues/new"
                    runCatching {
                        context.startActivity(
                            android.content.Intent(
                                android.content.Intent.ACTION_VIEW,
                                android.net.Uri.parse(issueUrl),
                            ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    }.onFailure {
                        android.widget.Toast.makeText(
                            context,
                            "Unable to open browser — $issueUrl",
                            android.widget.Toast.LENGTH_SHORT,
                        ).show()
                    }
                },
            )
            SettingsGroupDivider()
            PreferenceEntry(
                title = "Copy Repository Link",
                subtitle = repoUrl,
                icon = Icons.Outlined.ContentCopy,
                showChevron = false,
                testTag = "about_github_copy_row",
                onClick = {
                    val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                    cm?.setPrimaryClip(android.content.ClipData.newPlainText("Geet GitHub Repository", repoUrl))
                    android.widget.Toast.makeText(context, "Copied repository link", android.widget.Toast.LENGTH_SHORT).show()
                },
            )
        }

        Material3SettingsGroup(title = "Legal & Attribution") {
            PreferenceEntry(
                title = "Open-Source Licenses",
                subtitle = "GPL-3.0 BeatWave attribution, AndroidX, Media3, Coil, and Room",
                icon = Icons.Outlined.Gavel,
                testTag = "about_open_source_licenses_row",
                onClick = { showLicensesDialog = true },
            )
        }
    }
}

@Composable
private fun LicenseBlock(
    name: String,
    license: String,
    detail: String,
) {
    Column {
        Text(
            text = name,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = license,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = detail,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
