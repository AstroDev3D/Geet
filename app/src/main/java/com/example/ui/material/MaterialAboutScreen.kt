package com.example.ui.material

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.example.BuildConfig
import com.example.R
import com.example.ui.theme.MaterialTokens
import com.example.ui.theme.materialGroupColor

/**
 * Exact design copy of Mornye's `lib/screens/settings/about_page.dart`:
 * - Collapsing `SettingsPageFrame` (`MaterialCollapsingScaffold`)
 * - `_AppHeaderCard`: `20.dp` card using `settingsGroupColor`, circular `primary` disc (`72..88.dp`,
 *   `0.24` inset) with bare Geet emblem tinted `onPrimary`, bold centered `headlineSmall` name,
 *   `secondaryContainer` pill badge (`12.dp` radius) showing dynamic `v<versionName>`, centered description.
 * - Connected `SettingsGroup` (`2.dp` gap, `20.dp`/`4.dp` corners) for:
 *   - Contributors (`_ContributorItem` with `40.dp` rounded-square avatar `radius = size * 0.3`)
 *   - Built With & Credits (`_TranslatorsSection` `Wrap` card with pill chips + `CircleAvatar` initial)
 *   - Special Thanks (connected icon rows opening real upstream URLs)
 *   - Links (Source Code, Report an Issue, Request a Feature)
 *   - App (dynamic Version `v<name> (build <code>)`, Build & Package, Open-Source Licenses dialog)
 * - Centered footer: `© Geet · <GIT_SHA>`
 *
 * Strictly truthful to Geet (zero Mornye translator profiles or Telegram links).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MaterialAboutScreen(
    onNavigateBack: () -> Unit,
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val appName = stringResource(id = R.string.app_name)
    val packageInfo = remember(context) {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0) }.getOrNull()
    }
    val versionName = packageInfo?.versionName ?: BuildConfig.VERSION_NAME
    val versionCode = remember(packageInfo) {
        if (packageInfo != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) packageInfo.longVersionCode
            else @Suppress("DEPRECATION") packageInfo.versionCode.toLong()
        } else {
            BuildConfig.VERSION_CODE.toLong()
        }
    }

    var showLicensesDialog by remember { mutableStateOf(false) }
    val repoUrl = "https://github.com/AstroDev3D/Geet"
    val gitSha = BuildConfig.GIT_SHA.takeIf { it.isNotBlank() && it != "unknown" }.orEmpty()

    if (showLicensesDialog) {
        MaterialLicensesDialog(
            appName = appName,
            versionName = versionName,
            onDismiss = { showLicensesDialog = false },
        )
    }

    val config = LocalConfiguration.current
    val shortestSide = minOf(config.screenWidthDp, config.screenHeightDp).toFloat()
    val logoSize = (shortestSide * 0.22f).coerceIn(72f, 88f).dp
    val cardColor = materialGroupColor(scheme, onSheet = false)

    MaterialCollapsingScaffold(
        title = "About",
        onBack = onNavigateBack,
    ) {
        // 1. _AppHeaderCard — exact Mornye card geometry & disc badge
        item(key = "about-header") {
            Surface(
                shape = RoundedCornerShape(MaterialTokens.radiusCard),
                color = cardColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(top = 12.dp, bottom = 8.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(logoSize)
                            .clip(CircleShape)
                            .background(scheme.primary)
                            .padding(logoSize * 0.24f),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_launcher_foreground),
                            contentDescription = "$appName logo",
                            colorFilter = ColorFilter.tint(scheme.onPrimary),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = appName,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = scheme.onSurface,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = scheme.secondaryContainer,
                    ) {
                        Text(
                            text = "v$versionName",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = scheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "Offline-first Android music player crafted with Material 3 Expressive and Liquid Glass.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        // 2. Contributors (_ContributorItem layout)
        item(key = "about-contributors") {
            MaterialConnectedGroup(
                title = "Contributors",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                MaterialContributorRow(
                    name = "Sayan Mondal",
                    description = "Creator & Android Developer",
                    githubUsername = "AstroDev3D",
                    index = 0,
                    count = 1,
                    onClick = { launchExternalUrl(context, "https://github.com/AstroDev3D") },
                )
            }
        }

        // 3. Built With & Credits (_TranslatorsSection Wrap pill-chip card layout)
        item(key = "about-built-with") {
            val credits = listOf(
                "Jetpack Compose" to "https://developer.android.com/compose",
                "Material 3" to "https://m3.material.io",
                "Media3" to "https://developer.android.com/media/media3",
                "Room" to "https://developer.android.com/training/data-storage/room",
                "Coil" to "https://coil-kt.github.io/coil/",
                "DataStore" to "https://developer.android.com/topic/libraries/architecture/datastore",
                "Mornye UI" to "https://github.com/mornyeapp/Mornye",
                "Solar Icons" to "https://icons.d2studio.dev/icons",
                "OpenUI" to "https://github.com/thesysdev/openui",
                "60fps.design" to "https://60fps.design/apps",
            )
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Text(
                    text = "Built With & Credits",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = scheme.primary,
                    modifier = Modifier.padding(start = 14.dp, bottom = 8.dp),
                )
                Surface(
                    shape = RoundedCornerShape(MaterialTokens.radiusCard),
                    color = cardColor,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    FlowRow(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        credits.forEach { (name, url) ->
                            MaterialCreditChip(
                                name = name,
                                onClick = { launchExternalUrl(context, url) },
                            )
                        }
                    }
                }
            }
        }

        // 4. Special Thanks
        item(key = "about-thanks") {
            val thanks = listOf(
                Triple(Icons.Outlined.Palette, "Mornye", "Material 3 Expressive design system & motion inspiration") to "https://github.com/mornyeapp/Mornye",
                Triple(Icons.Outlined.LibraryMusic, "BeatWave / Koda", "GPL-3.0 Liquid Glass & settings architecture inspiration") to null,
                Triple(Icons.Outlined.SwapHoriz, "Solar Icons", "CC BY 4.0 vector icon artwork by 480 Design") to "https://icons.d2studio.dev/icons",
                Triple(Icons.Outlined.Speed, "60fps.design", "Fluid mobile interaction and spring choreography reference") to "https://60fps.design/apps",
                Triple(Icons.Outlined.Code, "OpenUI", "Component schema architecture inspiration") to "https://github.com/thesysdev/openui",
            )
            MaterialConnectedGroup(
                title = "Special Thanks",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                thanks.forEachIndexed { idx, (meta, url) ->
                    MaterialListActionRow(
                        title = meta.second,
                        subtitle = meta.third,
                        icon = meta.first,
                        showChevron = url != null,
                        index = idx,
                        count = thanks.size,
                        onClick = url?.let { target -> { launchExternalUrl(context, target) } },
                    )
                }
            }
        }

        // 5. GitHub Repository (dedicated section with open, issues, feature request, and copy link)
        item(key = "about-github-repo") {
            val links = listOf(
                Triple(Icons.Outlined.Code, "Geet on GitHub", "github.com/AstroDev3D/Geet — Source code, releases & issues") to {
                    launchExternalUrl(context, repoUrl)
                },
                Triple(Icons.Outlined.BugReport, "Report an Issue", "Found a bug? Open an issue on GitHub") to {
                    launchExternalUrl(context, "$repoUrl/issues/new")
                },
                Triple(Icons.Outlined.Lightbulb, "Request a Feature", "Suggest an idea for Geet") to {
                    launchExternalUrl(context, "$repoUrl/issues/new")
                },
                Triple(Icons.Outlined.PhoneAndroid, "Copy Repository Link", repoUrl) to {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                    cm?.setPrimaryClip(android.content.ClipData.newPlainText("Geet GitHub Repository", repoUrl))
                    Toast.makeText(context, "Copied repository link", Toast.LENGTH_SHORT).show()
                },
            )
            MaterialConnectedGroup(
                title = "GitHub Repository",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                links.forEachIndexed { idx, (meta, action) ->
                    MaterialListActionRow(
                        title = meta.second,
                        subtitle = meta.third,
                        icon = meta.first,
                        showChevron = idx < 3,
                        testTag = when (idx) {
                            0 -> "about_github_repo_row"
                            1 -> "about_github_issues_row"
                            3 -> "about_github_copy_row"
                            else -> null
                        },
                        index = idx,
                        count = links.size,
                        onClick = action,
                    )
                }
            }
        }

        // 6. App metadata & licenses
        item(key = "about-app") {
            MaterialConnectedGroup(
                title = "App",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                MaterialListActionRow(
                    title = "Version",
                    subtitle = "v$versionName (build $versionCode)",
                    icon = Icons.Outlined.Info,
                    showChevron = false,
                    index = 0,
                    count = 3,
                )
                MaterialListActionRow(
                    title = "Build & Package",
                    subtitle = "${BuildConfig.APPLICATION_ID} · ${BuildConfig.BUILD_TYPE} · ${BuildConfig.BUILD_ORIGIN}${if (gitSha.isNotEmpty()) " ($gitSha)" else ""}",
                    icon = Icons.Outlined.Code,
                    showChevron = false,
                    index = 1,
                    count = 3,
                )
                MaterialListActionRow(
                    title = "Open-Source Licenses",
                    subtitle = "GPL-3.0, Apache 2.0, MIT & CC BY 4.0 attributions",
                    icon = Icons.Outlined.Policy,
                    showChevron = true,
                    testTag = "about_open_source_licenses_row",
                    index = 2,
                    count = 3,
                    onClick = { showLicensesDialog = true },
                )
            }
        }

        // 7. Footer
        item(key = "about-footer") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (gitSha.isEmpty()) "© $appName" else "© $appName · $gitSha",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun MaterialContributorRow(
    name: String,
    description: String,
    githubUsername: String,
    index: Int,
    count: Int,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    MaterialListActionRow(
        title = name,
        subtitle = description,
        index = index,
        count = count,
        showChevron = true,
        leading = {
            SubcomposeAsyncImage(
                model = "https://github.com/$githubUsername.png",
                contentDescription = name,
                contentScale = ContentScale.Crop,
                loading = {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(scheme.surfaceContainerHighest),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Person, contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                    }
                },
                error = {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(scheme.surfaceContainerHighest),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Person, contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                    }
                },
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp)),
            )
        },
        onClick = onClick,
    )
}

@Composable
private fun MaterialCreditChip(
    name: String,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = scheme.secondaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(scheme.primary.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = name.firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = scheme.primary,
                )
            }
            Text(
                text = name,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                color = scheme.onSecondaryContainer,
            )
        }
    }
}

@Composable
private fun MaterialLicensesDialog(
    appName: String,
    versionName: String,
    onDismiss: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val licenses = listOf(
        Triple(
            "BeatWave / Koda UI & Liquid Glass Patterns",
            "GNU General Public License v3.0 (GPL-3.0)",
            "Liquid Glass backdrop pipeline, floating navigation chrome, morphing sheet geometry, and Material 3 Settings architecture adapted for GEET.",
        ),
        Triple(
            "Mornye UI & Motion Architecture",
            "Design & Motion Reference (github.com/mornyeapp/Mornye)",
            "Material 3 Expressive connected rows, floating navigation pill, wavy seek track, squish transport row, tinted player backdrop, and About page structure.",
        ),
        Triple(
            "AndroidX, Jetpack Compose & Material 3",
            "Apache License 2.0",
            "UI toolkit, Lifecycle, DataStore Preferences, Palette, and Room persistence library.",
        ),
        Triple(
            "AndroidX Media3 / ExoPlayer",
            "Apache License 2.0",
            "Offline audio playback engine, MediaSession service, gapless queue, and skip-silence DSP.",
        ),
        Triple(
            "Coil Image Loading",
            "Apache License 2.0",
            "Asynchronous album artwork decoding and memory/disk caching.",
        ),
        Triple(
            "Solar Icons (icons.d2studio.dev)",
            "Creative Commons Attribution 4.0 (CC BY 4.0)",
            "Original vector icon artwork by 480 Design used in Geet's Liquid Glass appearance.",
        ),
        Triple(
            "OpenUI (thesysdev/openui)",
            "MIT License (Architecture Inspiration)",
            "Component schema architecture reference.",
        ),
        Triple(
            "60fps.design",
            "Design Inspiration",
            "Spring physics and fluid choreography reference.",
        ),
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(MaterialTokens.radiusSheet),
        containerColor = scheme.surfaceContainerHigh,
        title = {
            Column {
                Text("Open-Source Licenses", fontWeight = FontWeight.Bold)
                Text("$appName v$versionName", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(MaterialTokens.connectedRowGap),
            ) {
                licenses.forEachIndexed { idx, (name, license, detail) ->
                    MaterialConnectedRow(index = idx, count = licenses.size, onSheet = true) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Text(name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = scheme.onSurface)
                            Text(license, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = scheme.primary)
                            Spacer(Modifier.height(2.dp))
                            Text(detail, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, shape = CircleShape) { Text("Close") }
        },
    )
}

private fun launchExternalUrl(context: Context, url: String) {
    val opened = runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }.isSuccess
    if (!opened) {
        Toast.makeText(context, "Unable to open link", Toast.LENGTH_SHORT).show()
    }
}
