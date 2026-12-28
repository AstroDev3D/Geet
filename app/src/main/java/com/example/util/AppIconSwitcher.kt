package com.example.util

import android.app.Activity
import android.app.ActivityManager
import android.app.KeyguardManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.PowerManager
import android.util.Log

/**
 * Safely switches Geet's launcher icon between the `<activity-alias>` entries in [AppIcons],
 * adapted directly from Mornye's `AppIconSwitcher.kt`:
 * - Supported on Android 8+ (API 26+) non-TV devices.
 * - Uses atomic `PackageManager.setComponentEnabledSettings` on Android 13+ (API 33+).
 * - Enables new alias before disabling old on API <33 so the icon never disappears.
 * - Defers disabling the active task's alias until the user leaves the app so Android never
 *   abruptly kills the foreground task.
 */
class AppIconSwitcher(private val context: Context) {
    private val packageManager = context.packageManager
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    val supported: Boolean
        get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !isTelevision()

    fun desired(): String =
        if (supported) AppIcons.normalize(prefs.getString(KEY_ICON, null)) else AppIcons.BRAND

    fun choose(id: String) {
        val normalized = AppIcons.normalize(id)
        prefs.edit().putString(KEY_ICON, normalized).apply()
    }

    fun enabledAliases(): Set<String> = AppIcons.aliases.values.filterTo(mutableSetOf()) { alias ->
        when (runCatching { packageManager.getComponentEnabledSetting(ComponentName(context.packageName, alias)) }.getOrNull()) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
            PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> AppIcons.enabledByDefault(alias)
            else -> false
        }
    }

    fun pending(): Boolean = supported && enabledAliases() != setOf(AppIcons.aliasOf(desired()))

    private fun taskBases(): Set<String> = try {
        val am = context.getSystemService(ActivityManager::class.java) ?: return AppIcons.aliases.values.toSet()
        am.appTasks.mapNotNullTo(mutableSetOf()) {
            runCatching { it.taskInfo?.baseIntent?.component?.className }.getOrNull()
        }
    } catch (_: Exception) {
        AppIcons.aliases.values.toSet()
    }

    fun reconcile(leavingApp: Boolean = false): AppIcons.Plan {
        if (!supported) return AppIcons.Plan(emptySet(), emptySet())
        val plan = AppIcons.planForTasks(enabledAliases(), desired(), ::taskBases, deferRemoval = leavingApp)
        if (plan.isEmpty) return plan
        try {
            apply(plan)
        } catch (error: Exception) {
            Log.w(TAG, "Could not switch app icon", error)
        }
        return plan
    }

    private fun apply(plan: AppIcons.Plan) {
        fun state(alias: String, enable: Boolean) = when {
            enable && AppIcons.enabledByDefault(alias) -> PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
            enable -> PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            AppIcons.enabledByDefault(alias) -> PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            else -> PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
        }
        val changes = plan.enable.map { it to state(it, true) } + plan.disable.map { it to state(it, false) }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.setComponentEnabledSettings(
                changes.map { (alias, targetState) ->
                    PackageManager.ComponentEnabledSetting(
                        ComponentName(context.packageName, alias),
                        targetState,
                        PackageManager.DONT_KILL_APP,
                    )
                },
            )
        } else {
            for ((alias, targetState) in changes) {
                packageManager.setComponentEnabledSetting(
                    ComponentName(context.packageName, alias),
                    targetState,
                    PackageManager.DONT_KILL_APP,
                )
            }
        }
    }

    private fun isTelevision(): Boolean =
        (context.resources.configuration.uiMode and Configuration.UI_MODE_TYPE_MASK) ==
            Configuration.UI_MODE_TYPE_TELEVISION ||
            packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK) ||
            @Suppress("DEPRECATION")
            packageManager.hasSystemFeature(PackageManager.FEATURE_TELEVISION)

    companion object {
        private const val TAG = "AppIconSwitcher"
        private const val PREFS = "app_icon"
        private const val KEY_ICON = "icon"

        fun repairOnStart(activity: Activity) {
            runCatching {
                AppIconSwitcher(activity.applicationContext).reconcile(leavingApp = false)
            }.onFailure {
                Log.w(TAG, "repairOnStart failed", it)
            }
        }

        fun applyAfterLeaving(activity: Activity) {
            if (activity.isChangingConfigurations) return
            runCatching {
                val switcher = AppIconSwitcher(activity.applicationContext)
                if (!switcher.pending() || !activity.hasLeftApp()) return
                switcher.reconcile(leavingApp = true)
            }.onFailure {
                Log.w(TAG, "applyAfterLeaving failed", it)
            }
        }

        private fun Activity.hasLeftApp(): Boolean {
            val power = getSystemService(PowerManager::class.java)
            val keyguard = getSystemService(KeyguardManager::class.java)
            if (power?.isInteractive != true || keyguard?.isKeyguardLocked != false) return false
            val am = getSystemService(ActivityManager::class.java) ?: return false
            val task = am.appTasks.mapNotNull { runCatching { it.taskInfo }.getOrNull() }
                .firstOrNull { info ->
                    val id = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) info.taskId
                    else @Suppress("DEPRECATION") info.persistentId
                    id == taskId
                } ?: return false
            return task.topActivity?.packageName == packageName
        }
    }
}
