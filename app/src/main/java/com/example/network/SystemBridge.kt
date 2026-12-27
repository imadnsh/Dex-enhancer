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
     * Launches Samsung Smart View / Wireless DeX when available on One UI (e.g., Galaxy S25 Ultra),
     * otherwise cleanly falls back to standard Android Cast / Miracast settings.
     */
    fun openSmartViewOrDeX(context: Context): BridgeLaunchResult {
        val candidates = listOf(
            Intent().apply {
                component = ComponentName(
                    "com.samsung.android.smartmirroring",
                    "com.samsung.android.smartmirroring.casting.SmartMirroringActivity",
                )
            } to "Samsung Smart View",
            Intent().apply {
                component = ComponentName(
                    "com.sec.android.desktopmode.uiservice",
                    "com.sec.android.desktopmode.uiservice.activity.DesktopModeSettingsActivity",
                )
            } to "Wireless DeX",
            Intent("com.samsung.android.smartmirroring.action.START_CASTING") to "Smart View Casting",
            Intent(Settings.ACTION_CAST_SETTINGS) to "العرض اللاسلكي (Miracast)",
            Intent(Settings.ACTION_WIRELESS_SETTINGS) to "إعدادات الشبكة اللاسلكية",
        )
        return launchFirstAvailable(context, candidates)
    }

    fun openCastSettings(context: Context): BridgeLaunchResult {
        val candidates = listOf(
            Intent(Settings.ACTION_CAST_SETTINGS) to "شاشة العرض اللاسلكي (Cast)",
            Intent(Settings.ACTION_WIRELESS_SETTINGS) to "إعدادات الشبكة اللاسلكية",
        )
        return launchFirstAvailable(context, candidates)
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
