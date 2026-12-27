package com.example.model

enum class NetworkMode(
    val id: String,
    val titleAr: String,
    val shortTitle: String,
    val bandLabel: String,
    val descriptionAr: String,
) {
    AUTO_SMART(
        id = "auto_smart",
        titleAr = "الوضع الذكي التلقائي",
        shortTitle = "AUTO",
        bandLabel = "AUTO",
        descriptionAr = "يجرّب تلقائياً بالترتيب: 5GHz ثم 2.4GHz ثم Local AP ويحفظ الأنسب لشاشتك",
    ),
    P2P_5GHZ(
        id = "p2p_5ghz",
        titleAr = "Wi-Fi Direct 5GHz",
        shortTitle = "5GHz P2P",
        bandLabel = "5 GHz",
        descriptionAr = "الأسرع لـ Wireless DeX وشاشات Miracast الحديثة مع أقل تأخير ممكن",
    ),
    P2P_24GHZ(
        id = "p2p_24ghz",
        titleAr = "Wi-Fi Direct 2.4GHz",
        shortTitle = "2.4GHz P2P",
        bandLabel = "2.4 GHz",
        descriptionAr = "وضع التوافق للشاشات الصينية التي لا تدعم نطاق 5GHz في Wi-Fi Direct",
    ),
    LOCAL_HOTSPOT(
        id = "local_hotspot",
        titleAr = "شبكة محلية سريعة",
        shortTitle = "Local AP",
        bandLabel = "Local AP",
        descriptionAr = "نقطة اتصال محلية بدون تداخل بيانات الجوال عندما تطلب الشاشة الاتصال بـ Wi-Fi",
    );

    companion object {
        fun fromId(id: String?): NetworkMode = entries.firstOrNull { it.id == id } ?: AUTO_SMART
        fun concreteFromId(id: String?): NetworkMode? =
            entries.firstOrNull { it.id == id && it != AUTO_SMART }
    }
}

enum class AutoStepState {
    PENDING,
    TRYING,
    ACTIVE,
    FAILED,
    SKIPPED,
}

data class AutoStepItem(
    val mode: NetworkMode,
    val state: AutoStepState = AutoStepState.PENDING,
    val note: String = "",
)

enum class EngineStatus {
    IDLE,
    STARTING,
    ACTIVE,
    DISCOVERING,
    CONNECTED,
    ERROR,
}

data class ActiveNetworkInfo(
    val ssid: String = "",
    val passphrase: String = "",
    val bandLabel: String = "",
    val frequencyMhz: Int = 0,
    val hostIp: String = "",
    val peerIp: String = "",
    val isGroupOwner: Boolean = true,
    val clientCount: Int = 0,
    val clientNames: List<String> = emptyList(),
    val mode: NetworkMode = NetworkMode.P2P_5GHZ,
    val bssid: String = "",
)

data class DiscoveredPeer(
    val deviceName: String,
    val deviceAddress: String,
    val primaryDeviceType: String,
    val statusCode: Int,
    val isGroupOwner: Boolean,
) {
    val statusLabelAr: String
        get() = when (statusCode) {
            0 -> "متصل"
            1 -> "مدعو"
            2 -> "فشل"
            3 -> "متاح"
            else -> "غير متاح"
        }
}

data class ConnectionProfile(
    val id: String,
    val name: String,
    val subtitle: String,
    val mode: NetworkMode,
    val targetDeviceName: String = "",
    val targetMac: String = "",
    val isBuiltIn: Boolean = false,
)

data class RadioDiagnostics(
    val wifiEnabled: Boolean = false,
    val locationEnabled: Boolean = true,
    val supports5Ghz: Boolean = false,
    val supports6Ghz: Boolean = false,
    val supportsP2p: Boolean = false,
    val supportsStaApConcurrency: Boolean = false,
    val currentSsid: String = "",
    val linkSpeedMbps: Int = 0,
    val linkFreqMhz: Int = 0,
    val rssiDbm: Int = -127,
    val signalLevel: Int = 0,
    val localIp: String = "",
    val gatewayIp: String = "",
    val deviceModel: String = "",
    val androidVersion: String = "",
    val lastLatencyMs: Long? = null,
    val latencyTargetIp: String = "",
    val latencyHistory: List<Long> = emptyList(),
    val isTestingLatency: Boolean = false,
)

enum class OptimizationAction {
    NONE,
    DEVELOPER_OPTIONS,
    CAST_SETTINGS,
    HOTSPOT_SETTINGS,
    WIFI_PANEL,
    SAMSUNG_ROUTINES,
    BLUETOOTH_SETTINGS,
    BATTERY_SETTINGS,
    LOCATION_SETTINGS,
}

data class OptimizationTip(
    val id: String,
    val title: String,
    val explanation: String,
    val impactLabel: String,
    val actionType: OptimizationAction = OptimizationAction.NONE,
    val actionLabel: String = "",
)

data class LogEntry(
    val id: Long,
    val timestamp: String,
    val tag: String,
    val message: String,
    val isError: Boolean = false,
)

enum class AppDestination(
    val route: String,
    val labelAr: String,
) {
    HUB("hub", "الرئيسية"),
    DEVICES("devices", "الشاشات"),
    DIAGNOSTICS("diagnostics", "التشخيص"),
    OPTIMIZE("optimize", "التسريع"),
}

val DefaultProfiles = listOf(
    ConnectionProfile(
        id = "builtin_auto_smart",
        name = "الوضع الذكي التلقائي (AUTO)",
        subtitle = "يختار الأنسب تلقائياً بالترتيب: 5GHz ثم 2.4GHz ثم Local AP ويحفظ الفائز",
        mode = NetworkMode.AUTO_SMART,
        isBuiltIn = true,
    ),
    ConnectionProfile(
        id = "builtin_s25_5g",
        name = "S25 Ultra • 5GHz سريع",
        subtitle = "أفضل أداء لـ Wireless DeX وتقليل التقطيع",
        mode = NetworkMode.P2P_5GHZ,
        targetDeviceName = "Miracast Display",
        isBuiltIn = true,
    ),
    ConnectionProfile(
        id = "builtin_chinese_24g",
        name = "شاشة صينية • توافق 2.4GHz",
        subtitle = "مناسب للشاشات التي لا ترى شبكة 5GHz المباشرة",
        mode = NetworkMode.P2P_24GHZ,
        targetDeviceName = "Car Display",
        isBuiltIn = true,
    ),
    ConnectionProfile(
        id = "builtin_local_ap",
        name = "نقطة اتصال محلية • Local AP",
        subtitle = "تبث شبكة محلية ثابتة بدون استهلاك أو تداخل البيانات",
        mode = NetworkMode.LOCAL_HOTSPOT,
        isBuiltIn = true,
    ),
)

val DefaultOptimizationTips = listOf(
    OptimizationTip(
        id = "tip_6ghz_wpa3_warning",
        title = "تنبيه Hotspot: غيّر 6 GHz و WPA3 إلى 5 GHz و WPA2",
        explanation = "هاتفك S25 Ultra يدعم 6GHz و WPA3، لكن الشاشات الصينية وأغلب أجهزة التلفاز لا تدعمهما! في إعدادات Hotspot اختر Band: 5 GHz و Security: WPA2-Personal لتظهر الشبكة فوراً.",
        impactLabel = "مهم جداً",
        actionType = OptimizationAction.HOTSPOT_SETTINGS,
        actionLabel = "إعدادات Hotspot",
    ),
    OptimizationTip(
        id = "tip_gaming_smart_view",
        title = "للألعاب وقبضة PS4 / PS5 استخدم Smart View وليس DeX",
        explanation = "وضع Wireless DeX يفتح اللعبة في نافذة صغيرة ويجعل الهاتف فارة فقط. استخدم Smart View (ملء الشاشة) واربط يد PS4 بالضغط معاً على PS + SHARE (أو يد PS5 بـ PS + Create) لمدة 3–5 ثوانٍ لتظهر باسم Wireless Controller.",
        impactLabel = "ممتاز للألعاب",
        actionType = OptimizationAction.BLUETOOTH_SETTINGS,
        actionLabel = "إعدادات البلوتوث",
    ),
    OptimizationTip(
        id = "tip_5ghz_bt",
        title = "استخدم نطاق 5GHz لمنع تداخل البلوتوث",
        explanation = "معظم الشاشات الصينية تسبب تقطيعاً عند تشغيل Bluetooth Audio مع Miracast على 2.4GHz. تفعيل مجموعة Wi-Fi Direct على 5GHz يفصل القناتين ويقلل التأخير بشكل كبير.",
        impactLabel = "تأثير عالٍ",
        actionType = OptimizationAction.HOTSPOT_SETTINGS,
        actionLabel = "إعدادات النطاق",
    ),
    OptimizationTip(
        id = "tip_scan_throttle",
        title = "إيقاف تقييد فحص Wi-Fi في خيارات المطور",
        explanation = "في Galaxy S25 Ultra، يساعد تفعيل Disable Wi-Fi scan throttling (أو إبقاء الشاشة ثابتة أثناء الربط) على تسريع اكتشاف شاشات Miracast وتقليل البطء الأولي.",
        impactLabel = "تأثير عالٍ",
        actionType = OptimizationAction.DEVELOPER_OPTIONS,
        actionLabel = "خيارات المطور",
    ),
    OptimizationTip(
        id = "tip_smart_view_reset",
        title = "افتح Smart View / Cast بعد جاهزية الشبكة مباشرة",
        explanation = "بدلاً من فتح Wireless DeX والانتظار بينما يتنافس الهاتف على اختيار القناة، شغّل المجموعة من ديكس لينك أولاً ثم اضغط زر العرض اللاسلكي.",
        impactLabel = "تسريع الاتصال",
        actionType = OptimizationAction.CAST_SETTINGS,
        actionLabel = "فتح العرض اللاسلكي",
    ),
    OptimizationTip(
        id = "tip_wifi_toggle",
        title = "تأكد من فصل الشبكات المنزلية الضعيفة",
        explanation = "عند ركوب السيارة يكون الهاتف أحياناً عالقاً بإشارة Wi-Fi منزلية ضعيفة مما يبطئ مصافحة Miracast لعدة ثوانٍ. افتح لوحة Wi-Fi وتأكد من جاهزية الواي فاي.",
        impactLabel = "استقرار أعلى",
        actionType = OptimizationAction.WIFI_PANEL,
        actionLabel = "لوحة Wi-Fi",
    ),
    OptimizationTip(
        id = "tip_battery_unrestricted",
        title = "منع One UI من إيقاف التطبيق في الخلفية",
        explanation = "في Galaxy S25 Ultra يوقف النظام شبكات Wi-Fi Direct في الخلفية أثناء الألعاب لتوفير الطاقة. اضبط ديكس لينك على «غير مقيّد / Unrestricted» أو أضفه إلى «تطبيقات لا توضع في وضع السكون أبداً».",
        impactLabel = "يمنع الفصل",
        actionType = OptimizationAction.BATTERY_SETTINGS,
        actionLabel = "إعدادات البطارية",
    ),
    OptimizationTip(
        id = "tip_smartview_dev_menu",
        title = "قائمة مطوّر Smart View المخفية (لنسبة العرض 16:9)",
        explanation = "إذا ظهرت اللعبة مقطوعة أو بأسطر سوداء على الشاشة الصينية: افتح Smart View ← الإعدادات ← اضغط على رقم الإصدار 10 مرات وأدخل الكود #00rtsp00 للوصول إلى خيارات عرض الشاشة الثانوية و RTSP المتقدمة.",
        impactLabel = "متقدم",
        actionType = OptimizationAction.CAST_SETTINGS,
        actionLabel = "فتح Smart View",
    ),
    OptimizationTip(
        id = "tip_routines",
        title = "أتمتة ركوب السيارة عبر Samsung Routines",
        explanation = "بما أنك لا تستخدم Android Auto، يمكنك إنشاء روتين في هاتف S25 Ultra: عند الاتصال ببلوتوث السيارة ← فتح تطبيق ديكس لينك + رفع السطوع + تشغيل عدم الإزعاج.",
        impactLabel = "بدون تعقيد",
        actionType = OptimizationAction.SAMSUNG_ROUTINES,
        actionLabel = "Samsung Routines",
    ),
)
