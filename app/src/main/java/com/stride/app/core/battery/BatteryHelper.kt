package com.stride.app.core.battery

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import com.stride.app.R
import com.stride.app.core.oem.Oem
import com.stride.app.core.oem.OemDetector
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

// Reads battery state and opens the screens where the user can allow background work
@Singleton
class BatteryHelper @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun oem(): Oem = OemDetector.detect(Build.MANUFACTURER, Build.BRAND)

    // Readable name such as Xiaomi 23021RAA2Y
    fun deviceName(): String {
        val maker = Build.MANUFACTURER.orEmpty().replaceFirstChar { it.uppercase() }
        val model = Build.MODEL.orEmpty()
        return if (model.startsWith(maker, ignoreCase = true)) model else "$maker $model".trim()
    }

    fun isExempt(): Boolean {
        val manager = context.getSystemService(PowerManager::class.java) ?: return false
        return manager.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun notificationsEnabled(): Boolean = NotificationManagerCompat.from(context).areNotificationsEnabled()

    // Whole days since the app was installed
    fun daysSinceInstall(now: Long): Long {
        return try {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            ((now - info.firstInstallTime) / DAY_MILLIS).coerceAtLeast(0L)
        } catch (error: Exception) {
            0L
        }
    }

    // Shows the system dialog that asks to allow background work
    fun requestExemption(from: Context): Boolean {
        val direct = Intent(
            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
            Uri.parse("package:" + context.packageName)
        )
        return launch(from, direct) ||
            launch(from, Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) ||
            openAppInfo(from)
    }

    fun openBatterySettings(from: Context, oem: Oem): Boolean {
        return launchFirst(from, batteryIntents(oem)) ||
            launch(from, Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) ||
            openAppInfo(from)
    }

    fun hasAutostartScreen(oem: Oem): Boolean = autostartIntents(oem).isNotEmpty()

    fun openAutostart(from: Context, oem: Oem): Boolean {
        return launchFirst(from, autostartIntents(oem)) || openAppInfo(from)
    }

    fun openAppInfo(from: Context): Boolean {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)
        )
        return launch(from, intent)
    }

    private fun launchFirst(from: Context, intents: List<Intent>): Boolean = intents.any { launch(from, it) }

    // Opening by component can fail on any device so every failure is caught
    private fun launch(from: Context, intent: Intent): Boolean {
        return try {
            from.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (error: ActivityNotFoundException) {
            false
        } catch (error: SecurityException) {
            false
        } catch (error: RuntimeException) {
            false
        }
    }

    private fun component(pkg: String, cls: String): Intent =
        Intent().setComponent(ComponentName(pkg, cls))

    private fun batteryIntents(oem: Oem): List<Intent> = when (oem) {
        Oem.XIAOMI -> listOf(
            component("com.miui.powerkeeper", "com.miui.powerkeeper.ui.HiddenAppsConfigActivity")
                .putExtra("package_name", context.packageName)
                .putExtra("package_label", context.getString(R.string.app_name))
        )
        Oem.SAMSUNG -> listOf(
            component("com.samsung.android.lool", "com.samsung.android.sm.battery.ui.BatteryActivity"),
            component("com.samsung.android.lool", "com.samsung.android.sm.ui.battery.BatteryActivity"),
            component("com.samsung.android.sm", "com.samsung.android.sm.ui.battery.BatteryActivity")
        )
        Oem.ONEPLUS -> listOf(
            component("com.android.settings", "com.android.settings.Settings\$HighPowerApplicationsActivity")
        )
        else -> emptyList()
    }

    private fun autostartIntents(oem: Oem): List<Intent> = when (oem) {
        Oem.XIAOMI -> listOf(
            component("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity")
        )
        Oem.ONEPLUS -> listOf(
            component("com.oneplus.security", "com.oneplus.security.chainlaunch.view.ChainLaunchAppListActivity")
        )
        Oem.OPPO, Oem.REALME -> listOf(
            component("com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity"),
            component("com.coloros.safecenter", "com.coloros.safecenter.startupapp.StartupAppListActivity"),
            component("com.oppo.safe", "com.oppo.safe.permission.startup.StartupAppListActivity")
        )
        Oem.VIVO -> listOf(
            component("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"),
            component("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity"),
            component("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.BgStartUpManager")
        )
        Oem.HUAWEI -> listOf(
            component("com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"),
            component("com.huawei.systemmanager", "com.huawei.systemmanager.optimize.process.ProtectActivity")
        )
        Oem.HONOR -> listOf(
            component("com.hihonor.systemmanager", "com.hihonor.systemmanager.startupmgr.ui.StartupNormalAppListActivity"),
            component("com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity")
        )
        Oem.TRANSSION -> listOf(
            component("com.transsion.phonemaster", "com.cyin.himgr.autostart.AutoStartActivity"),
            component("com.itel.autobootmanager", "com.itel.autobootmanager.activity.AutoBootMgrActivity")
        )
        Oem.ASUS -> listOf(
            component("com.asus.mobilemanager", "com.asus.mobilemanager.autostart.AutoStartActivity")
        )
        else -> emptyList()
    }

    private companion object {
        const val DAY_MILLIS = 24L * 60L * 60L * 1000L
    }
}
