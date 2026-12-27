package com.example.network

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings

data class BridgeLaunchResult(
    val success: Boolean,
    val label: String,
    val detail: String,
)

object SystemBridge {

    /**
     * Launches Samsung Smart View (Full Screen Mirroring — best for games & PS5 controller).
     * Intentionally does NOT fall back to Google Cast when One UI blocks direct launch.
     */
    fun openSmartView(context: Context): BridgeLaunchResult {
        val candidates = mutableListOf<Pair<Intent, String>>()

        // 1. Verified Samsung Smart View / Smart Mirroring activity candidates
        val smartMirroringComponents = listOf(
            "com.samsung.android.smartmirroring.casting.SmartMirroringActivity",
            "com.samsung.android.smartmirroring.casting.CastingActivity",
            "com.samsung.android.smartmirroring.player.ScreenSharingReady",
            "com.samsung.android.smartmirroring.MainActivity",
            "com.samsung.android.smartmirroring.SettingActivity",
        )
        smartMirroringComponents.forEach { cls ->
            candidates.add(
                Intent().apply {
                    component = ComponentName("com.samsung.android.smartmirroring", cls)
                } to "Samsung Smart View",
            )
        }

        // 2. Samsung-only implicit actions (do NOT fall back to WIFI_DISPLAY_SETTINGS / CAST_SETTINGS,
        //    which redirect to Google Cast on One UI!)
        candidates.add(Intent("com.samsung.android.smartmirroring.action.START_CASTING") to "Smart View")
        candidates.add(Intent("com.samsung.settings.SMART_VIEW_SETTINGS") to "إعدادات Smart View")

        // 3. Package launch intent if exposed
        context.packageManager.getLaunchIntentForPackage("com.samsung.android.smartmirroring")?.let {
            candidates.add(it to "Samsung Smart View")
        }

        val result = launchFirstAvailable(context, candidates)
        if (!result.success) {
            return BridgeLaunchResult(
                success = false,
                label = "Samsung Smart View",
                detail = "سامسونج تمنع فتح Smart View من خارج النظام على هذا الإصدار — اسحب الشريط العلوي واضغط أيقونة Smart View مباشرة (أفضل للألعاب من DeX)",
            )
        }
        return result
    }

    /**
     * Launches Samsung Wireless DeX settings/dashboard directly.
     * Intentionally does NOT fall back to Google Cast or WIFI_DISPLAY_SETTINGS!
     */
    fun openWirelessDeX(context: Context): BridgeLaunchResult {
        val candidates = mutableListOf<Pair<Intent, String>>()
        val dexComponents = listOf(
            "com.android.settings" to "com.android.settings.Settings\$DexModeActivity",
            "com.sec.android.desktopmode.uiservice" to "com.sec.android.desktopmode.uiservice.activity.DesktopModeSettingsActivity",
            "com.sec.android.desktopmode.uiservice" to "com.sec.android.desktopmode.uiservice.DesktopModeActivity",
            "com.sec.android.desktopmode.uiservice" to "com.sec.android.desktopmode.uiservice.activity.WirelessDexActivity",
            "com.sec.android.app.desktoplauncher" to "com.android.launcher3.Launcher",
        )
        dexComponents.forEach { (pkg, cls) ->
            candidates.add(
                Intent().apply { component = ComponentName(pkg, cls) } to "Wireless DeX",
            )
        }
        candidates.add(Intent("com.samsung.android.desktopmode.action.OPEN_DEX_SETTINGS") to "Wireless DeX")
        context.packageManager.getLaunchIntentForPackage("com.sec.android.desktopmode.uiservice")?.let {
            candidates.add(it to "Wireless DeX")
        }

        val result = launchFirstAvailable(context, candidates)
        if (!result.success) {
            return BridgeLaunchResult(
                success = false,
                label = "Wireless DeX",
                detail = "تعذّر فتح DeX تلقائياً على One UI الحديث — اسحب الشريط العلوي واضغط DeX أو Smart View مباشرة",
            )
        }
        return result
    }

    /**
     * Keeps backward compatibility for callers opening Smart View / Mirroring.
     */
    fun openSmartViewOrDeX(context: Context): BridgeLaunchResult = openSmartView(context)

    fun openCastSettings(context: Context): BridgeLaunchResult {
        val candidates = listOf(
            Intent(Settings.ACTION_CAST_SETTINGS) to "Google Cast",
            Intent(Settings.ACTION_WIRELESS_SETTINGS) to "إعدادات الشبكة اللاسلكية",
        )
        return launchFirstAvailable(context, candidates)
    }

    fun openBluetoothSettings(context: Context): BridgeLaunchResult {
        return launchFirstAvailable(
            context,
            listOf(Intent(Settings.ACTION_BLUETOOTH_SETTINGS) to "إعدادات البلوتوث (يد PS5)"),
        )
    }

    fun openLocationSettings(context: Context): BridgeLaunchResult {
        return launchFirstAvailable(
            context,
            listOf(
                Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS) to "إعدادات الموقع (GPS)",
                Intent(Settings.ACTION_SETTINGS) to "الإعدادات",
            ),
        )
    }

    fun openBatteryOptimizationSettings(context: Context): BridgeLaunchResult {
        return launchFirstAvailable(
            context,
            listOf(
                Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS) to "إعدادات بطارية التطبيقات",
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", context.packageName, null),
                ) to "معلومات التطبيق",
            ),
        )
    }

    fun openHotspotSettings(context: Context): BridgeLaunchResult {
        val candidates = listOf(
            Intent().apply {
                component = ComponentName(
                    "com.android.settings",
                    "com.android.settings.TetherSettings",
                )
            } to "إعدادات نقطة الاتصال",
            Intent("android.settings.TETHER_SETTINGS") to "إعدادات نقطة الاتصال",
            Intent(Settings.ACTION_WIRELESS_SETTINGS) to "إعدادات الشبكة اللاسلكية",
        )
        return launchFirstAvailable(context, candidates)
    }

    fun openWifiPanel(context: Context): BridgeLaunchResult {
        val candidates = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(Intent(Settings.Panel.ACTION_WIFI) to "لوحة Wi-Fi السريعة")
            }
            add(Intent(Settings.ACTION_WIFI_SETTINGS) to "إعدادات Wi-Fi")
        }
        return launchFirstAvailable(context, candidates)
    }

    fun openDeveloperOptions(context: Context): BridgeLaunchResult {
        val candidates = listOf(
            Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS) to "خيارات المطور",
            Intent(Settings.ACTION_DEVICE_INFO_SETTINGS) to "حول الهاتف",
            Intent(Settings.ACTION_SETTINGS) to "الإعدادات",
        )
        return launchFirstAvailable(context, candidates)
    }

    fun openSamsungRoutines(context: Context): BridgeLaunchResult {
        val routinesIntent = context.packageManager.getLaunchIntentForPackage(
            "com.samsung.android.app.routines",
        )
        if (routinesIntent != null) {
            return try {
                routinesIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(routinesIntent)
                BridgeLaunchResult(true, "Samsung Routines", "تم فتح أوضاع وروتينات Samsung")
            } catch (e: Exception) {
                BridgeLaunchResult(false, "Samsung Routines", e.localizedMessage ?: "تعذّر الفتح")
            }
        }
        return BridgeLaunchResult(
            success = false,
            label = "Samsung Routines",
            detail = "تطبيق الأوضاع والروتينات غير متاح على هذا الجهاز — افتح تطبيق Modes & Routines على S25 Ultra",
        )
    }

    fun openAppSettings(context: Context): BridgeLaunchResult {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null),
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            BridgeLaunchResult(true, "أذونات التطبيق", "تم فتح صفحة أذونات ديكس لينك")
        } catch (e: Exception) {
            BridgeLaunchResult(false, "أذونات التطبيق", e.localizedMessage ?: "تعذّر الفتح")
        }
    }

    private fun launchFirstAvailable(
        context: Context,
        candidates: List<Pair<Intent, String>>,
    ): BridgeLaunchResult {
        for ((intent, label) in candidates) {
            try {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                return BridgeLaunchResult(true, label, "تم فتح $label")
            } catch (_: ActivityNotFoundException) {
                continue
            } catch (_: SecurityException) {
                continue
            } catch (_: Exception) {
                continue
            }
        }
        return BridgeLaunchResult(false, "إعدادات النظام", "تعذّر فتح الإعداد المطلوب على هذا الجهاز")
    }
}
