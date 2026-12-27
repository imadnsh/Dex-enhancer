package com.example.network

import android.Manifest
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.SoftApConfiguration
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.net.wifi.WpsInfo
import android.net.wifi.p2p.WifiP2pConfig
import android.net.wifi.p2p.WifiP2pDevice
import android.net.wifi.p2p.WifiP2pGroup
import android.net.wifi.p2p.WifiP2pInfo
import android.net.wifi.p2p.WifiP2pManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.example.model.ActiveNetworkInfo
import com.example.model.AutoStepItem
import com.example.model.AutoStepState
import com.example.model.DiscoveredPeer
import com.example.model.EngineStatus
import com.example.model.NetworkMode
import com.example.model.RadioDiagnostics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket

interface WifiLinkListener {
    fun onStatusChanged(status: EngineStatus, message: String? = null)
    fun onActiveNetworkUpdated(info: ActiveNetworkInfo?)
    fun onPeersUpdated(peers: List<DiscoveredPeer>)
    fun onWifiStateChanged(enabled: Boolean)
    fun onLog(tag: String, message: String, isError: Boolean = false)
    fun onAutoStepsUpdated(steps: List<AutoStepItem>, chosenMode: NetworkMode?, canEscalate: Boolean)
}

class WifiLinkEngine(
    private val context: Context,
    private val listener: WifiLinkListener,
) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    private val wifiManager: WifiManager? =
        appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    private val connectivityManager: ConnectivityManager? =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private val p2pManager: WifiP2pManager? =
        appContext.getSystemService(Context.WIFI_P2P_SERVICE) as? WifiP2pManager

    private var p2pChannel: WifiP2pManager.Channel? = null
    private var localHotspotReservation: WifiManager.LocalOnlyHotspotReservation? = null
    private var isReceiverRegistered = false
    private var currentMode: NetworkMode = NetworkMode.P2P_5GHZ
    private var pendingAutoDiscover = false
    private var hasActiveP2pGroup = false
    private var lastP2pGroupCreatedAtMs = 0L
    private var isStartingSession = false
    private var isDiscoveringPeers = false
    private var sessionGeneration = 0L

    // Real Auto-Smart fallback queue state
    private var isAutoModeActive = false
    private var autoQueue: MutableList<NetworkMode> = mutableListOf()
    private var autoStepStates: MutableList<AutoStepItem> = mutableListOf()
    private var autoCurrentIndex = -1

    private val p2pReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION -> {
                    val state = intent.getIntExtra(
                        WifiP2pManager.EXTRA_WIFI_STATE,
                        WifiP2pManager.WIFI_P2P_STATE_DISABLED,
                    )
                    val enabled = state == WifiP2pManager.WIFI_P2P_STATE_ENABLED
                    listener.onWifiStateChanged(enabled)
                    listener.onLog(
                        "P2P",
                        if (enabled) "خدمة Wi-Fi Direct جاهزة" else "خدمة Wi-Fi Direct متوقفة — فعّل Wi-Fi",
                        isError = !enabled,
                    )
                }

                WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION -> {
                    requestPeersInternal()
                }

                WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION -> {
                    requestConnectionAndGroupInfo()
                }

                WifiP2pManager.WIFI_P2P_THIS_DEVICE_CHANGED_ACTION -> {
                    requestConnectionAndGroupInfo()
                }

                WifiManager.WIFI_STATE_CHANGED_ACTION -> {
                    val wifiState = intent.getIntExtra(
                        WifiManager.EXTRA_WIFI_STATE,
                        WifiManager.WIFI_STATE_UNKNOWN,
                    )
                    if (wifiState == WifiManager.WIFI_STATE_ENABLED) {
                        listener.onWifiStateChanged(true)
                    } else if (wifiState == WifiManager.WIFI_STATE_DISABLED) {
                        listener.onWifiStateChanged(false)
                        if (hasActiveP2pGroup) {
                            hasActiveP2pGroup = false
                            isDiscoveringPeers = false
                            listener.onActiveNetworkUpdated(null)
                            listener.onStatusChanged(EngineStatus.IDLE, "تم إيقاف Wi-Fi — الشبكة متوقفة")
                        }
                    }
                }
            }
        }
    }

    fun initialize() {
        if (p2pManager != null && p2pChannel == null) {
            p2pChannel = p2pManager.initialize(appContext, Looper.getMainLooper()) {
                listener.onLog("P2P", "تم فصل قناة Wi-Fi Direct، أعد التشغيل عند الحاجة", isError = true)
                p2pChannel = p2pManager.initialize(appContext, Looper.getMainLooper(), null)
            }
        }
        registerReceiversIfNeeded()
    }

    private fun registerReceiversIfNeeded() {
        if (isReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION)
            addAction(WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION)
            addAction(WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION)
            addAction(WifiP2pManager.WIFI_P2P_THIS_DEVICE_CHANGED_ACTION)
            addAction(WifiManager.WIFI_STATE_CHANGED_ACTION)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            appContext.registerReceiver(p2pReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            ContextCompat.registerReceiver(
                appContext,
                p2pReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
        }
        isReceiverRegistered = true
    }

    fun hasRequiredPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.NEARBY_WIFI_DEVICES,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.ACCESS_FINE_LOCATION,
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun requiredRuntimePermissions(): Array<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(Manifest.permission.NEARBY_WIFI_DEVICES)
        } else {
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
            )
        }
    }

    fun isWifiEnabled(): Boolean = wifiManager?.isWifiEnabled == true

    fun isLocationServiceEnabled(): Boolean {
        return try {
            val lm = appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            lm != null && LocationManagerCompat.isLocationEnabled(lm)
        } catch (_: Exception) {
            true
        }
    }

    fun startNetwork(
        mode: NetworkMode,
        autoDiscoverAfterStart: Boolean,
        preferredAutoFirst: NetworkMode? = null,
    ) {
        if (!hasRequiredPermission()) {
            listener.onStatusChanged(EngineStatus.ERROR, "يرجى منح إذن الأجهزة القريبة أولاً")
            listener.onLog("PERM", "لا يوجد إذن NEARBY_WIFI_DEVICES / Location", isError = true)
            return
        }

        if (mode == NetworkMode.AUTO_SMART) {
            startAutoSmartNetwork(autoDiscoverAfterStart, preferredAutoFirst)
            return
        }

        isAutoModeActive = false
        autoQueue.clear()
        autoStepStates.clear()
        autoCurrentIndex = -1
        listener.onAutoStepsUpdated(emptyList(), null, false)

        currentMode = mode
        pendingAutoDiscover = autoDiscoverAfterStart

        // Invalidate any delayed callbacks from earlier attempts
        val gen = ++sessionGeneration
        mainHandler.removeCallbacksAndMessages(null)
        isStartingSession = true
        listener.onStatusChanged(EngineStatus.STARTING, "جارٍ تجهيز ${mode.titleAr}...")

        // Chain teardown cleanly before creating the new group/hotspot to avoid WifiP2pManager.BUSY
        stopCurrentSessionInternal(silent = true) {
            if (gen != sessionGeneration) return@stopCurrentSessionInternal
            when (mode) {
                NetworkMode.P2P_5GHZ -> startP2pGroup(prefer5Ghz = true, gen = gen)
                NetworkMode.P2P_24GHZ -> startP2pGroup(prefer5Ghz = false, gen = gen)
                NetworkMode.LOCAL_HOTSPOT -> startLocalOnlyHotspot(gen = gen)
                NetworkMode.AUTO_SMART -> Unit
            }
        }
    }

    private fun startAutoSmartNetwork(
        autoDiscoverAfterStart: Boolean,
        preferredFirst: NetworkMode?,
    ) {
        val baseOrder = buildList {
            if (preferredFirst != null && preferredFirst != NetworkMode.AUTO_SMART) {
                add(preferredFirst)
            }
            listOf(
                NetworkMode.P2P_5GHZ,
                NetworkMode.P2P_24GHZ,
                NetworkMode.LOCAL_HOTSPOT,
            ).forEach { candidate ->
                if (!contains(candidate)) add(candidate)
            }
        }

        val supports5Ghz = wifiManager?.is5GHzBandSupported == true
        val supportsP2p = appContext.packageManager.hasSystemFeature(PackageManager.FEATURE_WIFI_DIRECT)
        val wifiOn = isWifiEnabled()

        autoStepStates = baseOrder.map { candidate ->
            val skipReason = when {
                candidate == NetworkMode.P2P_5GHZ && !supportsP2p -> "Wi-Fi Direct غير مدعوم"
                candidate == NetworkMode.P2P_5GHZ && !supports5Ghz -> "الهاتف لا يدعم 5GHz"
                candidate == NetworkMode.P2P_5GHZ && !wifiOn -> "Wi-Fi متوقف"
                candidate == NetworkMode.P2P_24GHZ && !supportsP2p -> "Wi-Fi Direct غير مدعوم"
                candidate == NetworkMode.P2P_24GHZ && !wifiOn -> "Wi-Fi متوقف"
                else -> null
            }
            if (skipReason != null) {
                AutoStepItem(candidate, AutoStepState.SKIPPED, skipReason)
            } else {
                AutoStepItem(candidate, AutoStepState.PENDING, "")
            }
        }.toMutableList()

        autoQueue = autoStepStates
            .filter { it.state != AutoStepState.SKIPPED }
            .map { it.mode }
            .toMutableList()

        if (autoQueue.isEmpty()) {
            listener.onAutoStepsUpdated(autoStepStates.toList(), null, false)
            listener.onStatusChanged(EngineStatus.ERROR, "شغّل Wi-Fi أولاً ليتمكن الوضع الذكي من اختيار الأنسب")
            listener.onLog("AUTO", "لا توجد أوضاع متاحة — فعّل Wi-Fi", isError = true)
            return
        }

        isAutoModeActive = true
        autoCurrentIndex = -1
        pendingAutoDiscover = autoDiscoverAfterStart
        listener.onLog(
            "AUTO",
            "بدء الفحص الذكي بالترتيب: ${autoQueue.joinToString(" ← ") { it.shortTitle }}",
        )
        runNextAutoStep(lastFailureNote = null)
    }

    fun tryNextAutoMode() {
        if (!isAutoModeActive) return
        if (autoCurrentIndex + 1 >= autoQueue.size) {
            listener.onLog("AUTO", "لا توجد بدائل أخرى في القائمة التلقائية", isError = true)
            return
        }
        val currentTried = autoQueue.getOrNull(autoCurrentIndex)
        if (currentTried != null) {
            updateAutoStep(currentTried, AutoStepState.FAILED, "تم التبديل للبديل التالي")
            listener.onLog("AUTO", "الشاشة لم تتصل على ${currentTried.shortTitle} — تجربة البديل التالي تلقائياً")
        }
        runNextAutoStep(lastFailureNote = null)
    }

    private fun runNextAutoStep(lastFailureNote: String?) {
        autoCurrentIndex++
        val nextMode = autoQueue.getOrNull(autoCurrentIndex)
        if (nextMode == null) {
            isStartingSession = false
            isAutoModeActive = false
            listener.onAutoStepsUpdated(autoStepStates.toList(), null, false)
            val suffix = if (!lastFailureNote.isNullOrBlank()) " ($lastFailureNote)" else ""
            listener.onStatusChanged(EngineStatus.ERROR, "تعذّر تشغيل جميع الأوضاع التلقائية$suffix")
            listener.onLog("AUTO", "انتهت جميع المحاولات التلقائية بدون نجاح$suffix", isError = true)
            return
        }

        currentMode = nextMode
        val gen = ++sessionGeneration
        mainHandler.removeCallbacksAndMessages(null)
        isStartingSession = true
        updateAutoStep(nextMode, AutoStepState.TRYING, "جارٍ الاختبار...")
        val hasMore = autoCurrentIndex + 1 < autoQueue.size
        listener.onAutoStepsUpdated(autoStepStates.toList(), nextMode, hasMore)
        listener.onStatusChanged(EngineStatus.STARTING, "الوضع الذكي: تجربة ${nextMode.shortTitle}...")

        stopCurrentSessionInternal(silent = true) {
            if (gen != sessionGeneration) return@stopCurrentSessionInternal
            when (nextMode) {
                NetworkMode.P2P_5GHZ -> startP2pGroup(prefer5Ghz = true, gen = gen)
                NetworkMode.P2P_24GHZ -> startP2pGroup(prefer5Ghz = false, gen = gen)
                NetworkMode.LOCAL_HOTSPOT -> startLocalOnlyHotspot(gen = gen)
                NetworkMode.AUTO_SMART -> Unit
            }
        }
    }

    private fun markAutoStepSuccess(mode: NetworkMode, note: String) {
        if (!isAutoModeActive) return
        updateAutoStep(mode, AutoStepState.ACTIVE, note)
        val hasMore = autoCurrentIndex + 1 < autoQueue.size
        listener.onAutoStepsUpdated(autoStepStates.toList(), mode, hasMore)
        listener.onLog("AUTO", "تم اختيار الأنسب تلقائياً: ${mode.shortTitle} ($note)")
    }

    private fun handleStepFailure(mode: NetworkMode, reason: String) {
        if (isAutoModeActive) {
            updateAutoStep(mode, AutoStepState.FAILED, reason)
            listener.onLog("AUTO", "فشل ${mode.shortTitle} ($reason) — الانتقال تلقائياً للبديل...", isError = true)
            listener.onAutoStepsUpdated(autoStepStates.toList(), null, autoCurrentIndex + 1 < autoQueue.size)
            runNextAutoStep(lastFailureNote = reason)
        } else {
            isStartingSession = false
            listener.onStatusChanged(EngineStatus.ERROR, reason)
            listener.onLog("ERR", reason, isError = true)
        }
    }

    private fun updateAutoStep(mode: NetworkMode, state: AutoStepState, note: String) {
        val idx = autoStepStates.indexOfFirst { it.mode == mode }
        if (idx >= 0) {
            autoStepStates[idx] = autoStepStates[idx].copy(state = state, note = note)
        }
    }

    fun stopNetwork() {
        sessionGeneration++
        pendingAutoDiscover = false
        isStartingSession = false
        isDiscoveringPeers = false
        hasActiveP2pGroup = false
        isAutoModeActive = false
        autoQueue.clear()
        autoStepStates.clear()
        autoCurrentIndex = -1
        mainHandler.removeCallbacksAndMessages(null)
        stopCurrentSessionInternal(silent = false, onComplete = null)
        listener.onAutoStepsUpdated(emptyList(), null, false)
        listener.onActiveNetworkUpdated(null)
        listener.onStatusChanged(EngineStatus.IDLE, "تم إيقاف الشبكة بنجاح")
    }

    private fun stopCurrentSessionInternal(
        silent: Boolean,
        onComplete: (() -> Unit)?,
    ) {
        localHotspotReservation?.let { reservation ->
            try {
                reservation.close()
                if (!silent) listener.onLog("HOTSPOT", "تم إغلاق الشبكة المحلية")
            } catch (e: Exception) {
                if (!silent) listener.onLog("HOTSPOT", "خطأ أثناء الإغلاق: ${e.localizedMessage}", true)
            }
        }
        localHotspotReservation = null

        val manager = p2pManager
        val channel = p2pChannel
        if (manager == null || channel == null || !hasRequiredPermission()) {
            onComplete?.invoke()
            return
        }

        val invokeOnce = object {
            var called = false
            fun done() {
                if (!called) {
                    called = true
                    onComplete?.invoke()
                }
            }
        }

        // Safety timeout so an unresponsive P2P service never stalls startNetwork
        if (onComplete != null) {
            mainHandler.postDelayed({ invokeOnce.done() }, 750L)
        }

        try {
            manager.stopPeerDiscovery(channel, null)
            manager.cancelConnect(channel, null)
            manager.removeGroup(
                channel,
                object : WifiP2pManager.ActionListener {
                    override fun onSuccess() {
                        hasActiveP2pGroup = false
                        if (!silent) listener.onLog("P2P", "تم إنهاء مجموعة Wi-Fi Direct")
                        // Small settle delay for chipset stability before recreating group
                        if (onComplete != null) {
                            mainHandler.postDelayed({ invokeOnce.done() }, 180L)
                        }
                    }

                    override fun onFailure(reason: Int) {
                        // Usually means no active group existed
                        hasActiveP2pGroup = false
                        invokeOnce.done()
                    }
                },
            )
        } catch (_: SecurityException) {
            invokeOnce.done()
        } catch (_: Exception) {
            invokeOnce.done()
        }
    }

    @SuppressLint("MissingPermission")
    private fun startP2pGroup(
        prefer5Ghz: Boolean,
        gen: Long,
        useFixedNonDfsChannel: Boolean = prefer5Ghz,
        busyRetryUsed: Boolean = false,
    ) {
        if (gen != sessionGeneration) return
        initialize()
        val manager = p2pManager
        val channel = p2pChannel
        val modeAttempt = if (prefer5Ghz) NetworkMode.P2P_5GHZ else NetworkMode.P2P_24GHZ
        if (manager == null || channel == null) {
            handleStepFailure(modeAttempt, "الجهاز لا يدعم Wi-Fi Direct")
            return
        }

        if (!isWifiEnabled()) {
            handleStepFailure(modeAttempt, "Wi-Fi متوقف حالياً")
            return
        }

        val bandText = when {
            prefer5Ghz && useFixedNonDfsChannel -> "5GHz (قناة 36 / 5180MHz)"
            prefer5Ghz -> "5GHz"
            else -> "2.4GHz"
        }
        listener.onLog("P2P", "بدء إنشاء مجموعة Wi-Fi Direct على نطاق $bandText")

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val builder = WifiP2pConfig.Builder()
                    .setNetworkName(if (prefer5Ghz) "DIRECT-DL-DeX5G" else "DIRECT-DL-DeX24")
                    .setPassphrase("DeXLink25")
                    .enablePersistentMode(false)

                // Note: setGroupOperatingFrequency and setGroupOperatingBand are mutually exclusive.
                // On 5GHz, prefer non-DFS Channel 36 (5180 MHz) first so Chinese Miracast displays can see it.
                if (prefer5Ghz && useFixedNonDfsChannel) {
                    builder.setGroupOperatingFrequency(5180)
                } else {
                    builder.setGroupOperatingBand(
                        if (prefer5Ghz) {
                            WifiP2pConfig.GROUP_OWNER_BAND_5GHZ
                        } else {
                            WifiP2pConfig.GROUP_OWNER_BAND_2GHZ
                        },
                    )
                }

                manager.createGroup(
                    channel,
                    builder.build(),
                    object : WifiP2pManager.ActionListener {
                        override fun onSuccess() {
                            if (gen != sessionGeneration) return
                            listener.onLog("P2P", "تم إنشاء مجموعة $bandText بنجاح")
                            onP2pGroupCreated(gen)
                        }

                        override fun onFailure(reason: Int) {
                            if (gen != sessionGeneration) return
                            // One UI occasionally returns BUSY immediately after removeGroup()
                            if (reason == WifiP2pManager.BUSY && !busyRetryUsed) {
                                listener.onLog("P2P", "الشريحة مشغولة مؤقتاً — إعادة المحاولة بعد لحظة...")
                                mainHandler.postDelayed({
                                    if (gen == sessionGeneration) {
                                        startP2pGroup(
                                            prefer5Ghz = prefer5Ghz,
                                            gen = gen,
                                            useFixedNonDfsChannel = useFixedNonDfsChannel,
                                            busyRetryUsed = true,
                                        )
                                    }
                                }, 400L)
                                return
                            }
                            // If fixed Channel 36 (5180 MHz) is rejected by region/driver, retry generic 5GHz band
                            if (prefer5Ghz && useFixedNonDfsChannel) {
                                listener.onLog("P2P", "تعذّرت قناة 36 (5180MHz) — تجربة نطاق 5GHz التلقائي...")
                                startP2pGroup(
                                    prefer5Ghz = true,
                                    gen = gen,
                                    useFixedNonDfsChannel = false,
                                    busyRetryUsed = busyRetryUsed,
                                )
                                return
                            }
                            val desc = p2pFailureText(reason)
                            if (isAutoModeActive) {
                                handleStepFailure(modeAttempt, desc)
                            } else {
                                listener.onLog(
                                    "P2P",
                                    "تعذّر النطاق المخصص ($desc) — تجربة الوضع الافتراضي...",
                                    isError = true,
                                )
                                createDefaultP2pGroup(manager, channel, gen)
                            }
                        }
                    },
                )
            } else {
                createDefaultP2pGroup(manager, channel, gen)
            }
        } catch (_: SecurityException) {
            handleStepFailure(modeAttempt, "صلاحيات Wi-Fi مطلوبة")
        } catch (e: Exception) {
            handleStepFailure(modeAttempt, "فشل بدء الشبكة: ${e.localizedMessage}")
        }
    }

    @SuppressLint("MissingPermission")
    private fun createDefaultP2pGroup(
        manager: WifiP2pManager,
        channel: WifiP2pManager.Channel,
        gen: Long,
    ) {
        if (gen != sessionGeneration) return
        try {
            manager.createGroup(
                channel,
                object : WifiP2pManager.ActionListener {
                    override fun onSuccess() {
                        if (gen != sessionGeneration) return
                        listener.onLog("P2P", "تم إنشاء مجموعة Wi-Fi Direct بالوضع القياسي")
                        onP2pGroupCreated(gen)
                    }

                    override fun onFailure(reason: Int) {
                        if (gen != sessionGeneration) return
                        val desc = p2pFailureText(reason)
                        handleStepFailure(currentMode, "تعذّر إنشاء الشبكة: $desc")
                    }
                },
            )
        } catch (e: Exception) {
            handleStepFailure(currentMode, "فشل إنشاء الشبكة: ${e.localizedMessage}")
        }
    }

    private fun onP2pGroupCreated(gen: Long) {
        if (gen != sessionGeneration) return
        isStartingSession = false
        hasActiveP2pGroup = true
        lastP2pGroupCreatedAtMs = SystemClock.elapsedRealtime()
        markAutoStepSuccess(currentMode, "جاهز عبر ${currentMode.bandLabel}")
        listener.onStatusChanged(
            EngineStatus.ACTIVE,
            if (isAutoModeActive) {
                "الوضع الذكي اختار: ${currentMode.shortTitle} — اتصل عبر Miracast / DeX"
            } else {
                "الشبكة جاهزة — اتصل الآن عبر Miracast / DeX"
            },
        )
        mainHandler.postDelayed({
            if (gen == sessionGeneration) requestConnectionAndGroupInfo()
        }, 450L)
        if (pendingAutoDiscover) {
            mainHandler.postDelayed({
                if (gen == sessionGeneration) startPeerDiscovery()
            }, 900L)
        }
    }

    @SuppressLint("MissingPermission")
    private fun startLocalOnlyHotspot(gen: Long) {
        if (gen != sessionGeneration) return
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            isStartingSession = false
            listener.onStatusChanged(EngineStatus.ERROR, "النقطة المحلية تتطلب Android 8 أو أحدث")
            return
        }
        val manager = wifiManager
        if (manager == null) {
            isStartingSession = false
            listener.onStatusChanged(EngineStatus.ERROR, "خدمة Wi-Fi غير متوفرة")
            return
        }

        var myReservation: WifiManager.LocalOnlyHotspotReservation? = null
        listener.onLog("HOTSPOT", "طلب تشغيل نقطة اتصال محلية (LocalOnlyHotspot)...")
        if (!isLocationServiceEnabled()) {
            listener.onLog("HOTSPOT", "تنبيه: خدمات الموقع (GPS) متوقفة — قد يرفض النظام تشغيل Local Hotspot", isError = true)
        }
        try {
            manager.startLocalOnlyHotspot(
                object : WifiManager.LocalOnlyHotspotCallback() {
                    override fun onStarted(reservation: WifiManager.LocalOnlyHotspotReservation?) {
                        super.onStarted(reservation)
                        if (gen != sessionGeneration) {
                            reservation?.close()
                            return
                        }
                        isStartingSession = false
                        if (reservation == null) {
                            listener.onStatusChanged(EngineStatus.ERROR, "تعذّر استلام إعدادات الشبكة المحلية")
                            return
                        }
                        myReservation = reservation
                        localHotspotReservation = reservation
                        val info = extractHotspotInfo(reservation)
                        markAutoStepSuccess(NetworkMode.LOCAL_HOTSPOT, info.bandLabel)
                        listener.onActiveNetworkUpdated(info)
                        listener.onStatusChanged(
                            EngineStatus.ACTIVE,
                            if (isAutoModeActive) {
                                "الوضع الذكي اختار: شبكة محلية (${info.bandLabel})"
                            } else {
                                "الشبكة المحلية جاهزة — ${info.bandLabel}"
                            },
                        )
                        listener.onLog(
                            "HOTSPOT",
                            "تعمل الشبكة: ${info.ssid} (${info.bandLabel})",
                        )
                    }

                    override fun onStopped() {
                        super.onStopped()
                        // Ignore stale onStopped() callbacks fired when switching from Hotspot to P2P
                        if (gen != sessionGeneration) return
                        if (myReservation != null && localHotspotReservation != null && localHotspotReservation !== myReservation) {
                            return
                        }
                        isStartingSession = false
                        localHotspotReservation = null
                        listener.onActiveNetworkUpdated(null)
                        listener.onStatusChanged(EngineStatus.IDLE, "تم إيقاف الشبكة المحلية")
                        listener.onLog("HOTSPOT", "توقفت نقطة الاتصال المحلية")
                    }

                    override fun onFailed(reason: Int) {
                        super.onFailed(reason)
                        if (gen != sessionGeneration) return
                        val baseDesc = hotspotFailureText(reason)
                        val desc = if (!isLocationServiceEnabled()) {
                            "$baseDesc — فعّل خدمة الموقع (Location/GPS) من الشريط العلوي"
                        } else {
                            baseDesc
                        }
                        handleStepFailure(NetworkMode.LOCAL_HOTSPOT, desc)
                    }
                },
                mainHandler,
            )
        } catch (se: SecurityException) {
            handleStepFailure(NetworkMode.LOCAL_HOTSPOT, "يرجى منح إذن الأجهزة القريبة")
        } catch (e: IllegalStateException) {
            handleStepFailure(
                NetworkMode.LOCAL_HOTSPOT,
                "يوجد طلب Hotspot نشط بالفعل أو تعارض مع نقطة اتصال النظام",
            )
        } catch (e: Exception) {
            handleStepFailure(NetworkMode.LOCAL_HOTSPOT, "خطأ: ${e.localizedMessage}")
        }
    }

    private fun extractHotspotInfo(
        reservation: WifiManager.LocalOnlyHotspotReservation,
    ): ActiveNetworkInfo {
        val localIp = findPreferredLocalIp(preferHotspot = true)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val cfg: SoftApConfiguration = reservation.softApConfiguration
            val bandLabel = when {
                wifiManager?.is6GHzBandSupported == true -> "5 / 6 GHz"
                wifiManager?.is5GHzBandSupported == true -> "5 GHz / Auto"
                else -> "2.4 GHz"
            }
            val safeSsid = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                cfg.wifiSsid?.toString()?.removeSurrounding("\"").orEmpty().ifBlank { "LocalHotspot" }
            } else {
                @Suppress("DEPRECATION")
                cfg.ssid?.ifBlank { "LocalHotspot" } ?: "LocalHotspot"
            }
            ActiveNetworkInfo(
                ssid = safeSsid,
                passphrase = cfg.passphrase.orEmpty(),
                bandLabel = bandLabel,
                frequencyMhz = 0,
                hostIp = localIp.ifBlank { "192.168.43.1" },
                isGroupOwner = true,
                clientCount = 0,
                mode = NetworkMode.LOCAL_HOTSPOT,
                bssid = cfg.bssid?.toString().orEmpty(),
            )
        } else {
            @Suppress("DEPRECATION")
            val wifiConfig = reservation.wifiConfiguration
            ActiveNetworkInfo(
                ssid = wifiConfig?.SSID?.removeSurrounding("\"").orEmpty().ifBlank { "LocalHotspot" },
                passphrase = wifiConfig?.preSharedKey?.removeSurrounding("\"").orEmpty(),
                bandLabel = "2.4 / 5 GHz",
                frequencyMhz = 0,
                hostIp = localIp.ifBlank { "192.168.43.1" },
                isGroupOwner = true,
                clientCount = 0,
                mode = NetworkMode.LOCAL_HOTSPOT,
            )
        }
    }

    @SuppressLint("MissingPermission")
    fun startPeerDiscovery() {
        if (!hasRequiredPermission()) {
            listener.onLog("SCAN", "صلاحية الأجهزة القريبة غير مفعلة", isError = true)
            return
        }
        initialize()
        val manager = p2pManager ?: return
        val channel = p2pChannel ?: return
        val gen = sessionGeneration

        listener.onLog("SCAN", "بدء البحث عن شاشات Miracast / Wi-Fi Direct...")
        try {
            manager.discoverPeers(
                channel,
                object : WifiP2pManager.ActionListener {
                    override fun onSuccess() {
                        if (gen != sessionGeneration) return
                        isDiscoveringPeers = true
                        listener.onStatusChanged(
                            if (localHotspotReservation != null || hasActiveP2pGroup) {
                                EngineStatus.ACTIVE
                            } else {
                                EngineStatus.DISCOVERING
                            },
                            if (hasActiveP2pGroup) {
                                "المجموعة نشطة والبحث عن الشاشات جارٍ..."
                            } else {
                                "جارٍ البحث عن الشاشات القريبة..."
                            },
                        )
                        listener.onLog("SCAN", "البحث نشط — شغّل Miracast على شاشة السيارة")
                        requestPeersInternal()
                    }

                    override fun onFailure(reason: Int) {
                        isDiscoveringPeers = false
                        val desc = p2pFailureText(reason)
                        listener.onLog("SCAN", "تعذّر البحث: $desc", isError = true)
                    }
                },
            )
        } catch (e: Exception) {
            isDiscoveringPeers = false
            listener.onLog("SCAN", "خطأ أثناء البحث: ${e.localizedMessage}", isError = true)
        }
    }

    @SuppressLint("MissingPermission")
    fun stopPeerDiscovery() {
        isDiscoveringPeers = false
        val manager = p2pManager ?: return
        val channel = p2pChannel ?: return
        try {
            manager.stopPeerDiscovery(channel, null)
            listener.onLog("SCAN", "تم إيقاف البحث عن الأجهزة")
        } catch (_: Exception) {
        }
    }

    @SuppressLint("MissingPermission")
    fun connectToPeer(peer: DiscoveredPeer) {
        if (!hasRequiredPermission()) {
            listener.onLog("CONN", "يرجى منح إذن الأجهزة القريبة أولاً", isError = true)
            return
        }
        initialize()
        val manager = p2pManager ?: return
        val channel = p2pChannel ?: return
        val gen = ++sessionGeneration

        val config = WifiP2pConfig().apply {
            deviceAddress = peer.deviceAddress
            wps.setup = WpsInfo.PBC
            groupOwnerIntent = 15 // Prefer S25 Ultra as fast Group Owner
        }

        isStartingSession = true
        listener.onStatusChanged(EngineStatus.STARTING, "جارٍ الربط مع ${peer.deviceName}...")
        listener.onLog("CONN", "إرسال طلب اتصال PBC إلى ${peer.deviceName} (${peer.deviceAddress})")

        try {
            // Stop active discovery first to reduce BUSY/timeout failures on Samsung One UI
            if (isDiscoveringPeers) {
                isDiscoveringPeers = false
                manager.stopPeerDiscovery(channel, null)
            }
            manager.connect(
                channel,
                config,
                object : WifiP2pManager.ActionListener {
                    override fun onSuccess() {
                        if (gen != sessionGeneration) return
                        isStartingSession = false
                        listener.onLog("CONN", "تم إرسال الدعوة — وافق على شاشة السيارة إن لزم")
                        mainHandler.postDelayed({
                            if (gen == sessionGeneration) requestConnectionAndGroupInfo()
                        }, 700L)
                    }

                    override fun onFailure(reason: Int) {
                        if (gen != sessionGeneration) return
                        isStartingSession = false
                        val desc = p2pFailureText(reason)
                        listener.onStatusChanged(EngineStatus.ERROR, "فشل الاتصال: $desc")
                        listener.onLog("CONN", "فشل الاتصال بـ ${peer.deviceName}: $desc", isError = true)
                    }
                },
            )
        } catch (e: Exception) {
            isStartingSession = false
            listener.onStatusChanged(EngineStatus.ERROR, "خطأ اتصال: ${e.localizedMessage}")
            listener.onLog("CONN", "Exception: ${e.localizedMessage}", isError = true)
        }
    }

    @SuppressLint("MissingPermission")
    private fun requestPeersInternal() {
        val manager = p2pManager ?: return
        val channel = p2pChannel ?: return
        if (!hasRequiredPermission()) return
        try {
            manager.requestPeers(channel) { peerList ->
                val mapped = peerList.deviceList.map { device: WifiP2pDevice ->
                    DiscoveredPeer(
                        deviceName = device.deviceName.ifBlank { "شاشة Miracast غير مسماة" },
                        deviceAddress = device.deviceAddress.orEmpty(),
                        primaryDeviceType = device.primaryDeviceType.orEmpty(),
                        statusCode = device.status,
                        isGroupOwner = device.isGroupOwner,
                    )
                }.sortedBy { it.statusCode }
                listener.onPeersUpdated(mapped)
            }
        } catch (_: Exception) {
        }
    }

    @SuppressLint("MissingPermission")
    fun requestConnectionAndGroupInfo() {
        if (localHotspotReservation != null) {
            return
        }
        val manager = p2pManager ?: return
        val channel = p2pChannel ?: return
        if (!hasRequiredPermission()) return

        try {
            manager.requestConnectionInfo(channel) { info: WifiP2pInfo? ->
                val ownerIp = info?.groupOwnerAddress?.hostAddress.orEmpty()
                val isGo = info?.isGroupOwner ?: true
                manager.requestGroupInfo(channel) { group: WifiP2pGroup? ->
                    if (group == null) {
                        if (info?.groupFormed == true) {
                            hasActiveP2pGroup = true
                            val realPeerIp = if (!isGo && ownerIp.isNotBlank()) ownerIp else ""
                            listener.onActiveNetworkUpdated(
                                ActiveNetworkInfo(
                                    ssid = "Wi-Fi Direct Group",
                                    bandLabel = currentMode.bandLabel,
                                    hostIp = if (isGo) ownerIp.ifBlank { "192.168.49.1" } else findPreferredLocalIp(false),
                                    peerIp = realPeerIp,
                                    isGroupOwner = isGo,
                                    mode = currentMode,
                                ),
                            )
                            listener.onStatusChanged(EngineStatus.CONNECTED, "تم الاتصال عبر Wi-Fi Direct")
                        } else if (hasActiveP2pGroup && !isStartingSession) {
                            val elapsed = SystemClock.elapsedRealtime() - lastP2pGroupCreatedAtMs
                            if (elapsed < 1800L) {
                                // Ignore transient null group broadcast right after createGroup()
                                return@requestGroupInfo
                            }
                            // Group was dropped externally or disconnected
                            hasActiveP2pGroup = false
                            listener.onActiveNetworkUpdated(null)
                            listener.onStatusChanged(
                                if (isDiscoveringPeers) EngineStatus.DISCOVERING else EngineStatus.IDLE,
                                "تم فصل مجموعة Wi-Fi Direct",
                            )
                        }
                        return@requestGroupInfo
                    }

                    hasActiveP2pGroup = true
                    val freq = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        group.frequency
                    } else {
                        0
                    }
                    val bandLabel = when {
                        freq in 5925..7125 -> "6 GHz"
                        freq in 4900..5924 -> "5 GHz"
                        freq in 2400..2500 -> "2.4 GHz"
                        else -> currentMode.bandLabel
                    }
                    val clients = group.clientList.orEmpty()
                    val clientNames = clients.mapNotNull { it.deviceName?.takeIf { n -> n.isNotBlank() } }
                    val localIp = findPreferredLocalIp(preferHotspot = false)
                    val realHostIp = if (isGo) {
                        ownerIp.ifBlank { localIp.ifBlank { "192.168.49.1" } }
                    } else {
                        localIp
                    }
                    val realPeerIp = if (!isGo && ownerIp.isNotBlank()) ownerIp else ""

                    val active = ActiveNetworkInfo(
                        ssid = group.networkName.orEmpty(),
                        passphrase = group.passphrase.orEmpty(),
                        bandLabel = bandLabel,
                        frequencyMhz = freq,
                        hostIp = realHostIp,
                        peerIp = realPeerIp,
                        isGroupOwner = isGo,
                        clientCount = clients.size,
                        clientNames = clientNames,
                        mode = currentMode,
                    )
                    listener.onActiveNetworkUpdated(active)
                    if (clients.isNotEmpty() || (!isGo && info.groupFormed)) {
                        val connectedName = clientNames.firstOrNull()
                        val msg = if (!connectedName.isNullOrBlank()) {
                            "متصل مع $connectedName — جاهز لـ Wireless DeX"
                        } else {
                            "متصل مع ${clients.size.coerceAtLeast(1)} جهاز — جاهز لـ Wireless DeX"
                        }
                        listener.onStatusChanged(EngineStatus.CONNECTED, msg)
                    } else {
                        listener.onStatusChanged(
                            EngineStatus.ACTIVE,
                            "المجموعة جاهزة على $bandLabel",
                        )
                    }
                }
            }
        } catch (_: Exception) {
        }
    }

    @SuppressLint("MissingPermission")
    fun readRadioDiagnostics(existing: RadioDiagnostics): RadioDiagnostics {
        val manager = wifiManager
        val wifiEnabled = manager?.isWifiEnabled == true
        val locationEnabled = isLocationServiceEnabled()
        val supports5Ghz = manager?.is5GHzBandSupported == true
        val supports6Ghz = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            manager?.is6GHzBandSupported == true
        } else {
            false
        }
        val supportsP2p = appContext.packageManager.hasSystemFeature(PackageManager.FEATURE_WIFI_DIRECT)
        val supportsConcurrency = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            manager?.isStaApConcurrencySupported == true ||
                manager?.isStaConcurrencyForLocalOnlyConnectionsSupported == true
        } else {
            false
        }

        val wifiInfo = getActiveWifiInfo()
        val rawSsid = wifiInfo?.ssid?.removeSurrounding("\"").orEmpty()
        val cleanSsid = if (rawSsid == "<unknown ssid>") "" else rawSsid
        val rssi = wifiInfo?.rssi ?: -127
        val signalLevel = if (rssi > -120) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && manager != null) {
                manager.calculateSignalLevel(rssi)
            } else {
                @Suppress("DEPRECATION")
                WifiManager.calculateSignalLevel(rssi, 5)
            }
        } else {
            0
        }

        val localIp = findPreferredLocalIp(preferHotspot = localHotspotReservation != null)
        val gatewayIp = findWifiGatewayIp()

        return existing.copy(
            wifiEnabled = wifiEnabled,
            locationEnabled = locationEnabled,
            supports5Ghz = supports5Ghz,
            supports6Ghz = supports6Ghz,
            supportsP2p = supportsP2p,
            supportsStaApConcurrency = supportsConcurrency,
            currentSsid = cleanSsid,
            linkSpeedMbps = wifiInfo?.linkSpeed ?: 0,
            linkFreqMhz = wifiInfo?.frequency ?: 0,
            rssiDbm = rssi,
            signalLevel = signalLevel,
            localIp = localIp,
            gatewayIp = gatewayIp,
            deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}",
            androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
        )
    }

    private fun getActiveWifiInfo(): WifiInfo? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val activeNet = connectivityManager?.activeNetwork
            val caps = activeNet?.let { connectivityManager.getNetworkCapabilities(it) }
            if (caps != null && caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                val info = caps.transportInfo as? WifiInfo
                if (info != null) return info
            }
        }
        return try {
            @Suppress("DEPRECATION")
            wifiManager?.connectionInfo
        } catch (_: SecurityException) {
            null
        }
    }

    private fun findWifiGatewayIp(): String {
        return try {
            val activeNet = connectivityManager?.activeNetwork ?: return ""
            val caps = connectivityManager.getNetworkCapabilities(activeNet) ?: return ""
            if (!caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) return ""
            val linkProps = connectivityManager.getLinkProperties(activeNet) ?: return ""
            val defaultRoute = linkProps.routes.firstOrNull { route ->
                route.isDefaultRoute && route.gateway is Inet4Address
            }
            defaultRoute?.gateway?.hostAddress.orEmpty()
        } catch (_: Exception) {
            ""
        }
    }

    suspend fun measureLatencyMs(targetIp: String): Long? = withContext(Dispatchers.IO) {
        if (targetIp.isBlank()) return@withContext null
        try {
            val address = InetAddress.getByName(targetIp)
            val start = System.nanoTime()
            val reachable = address.isReachable(1200)
            if (reachable) {
                return@withContext ((System.nanoTime() - start) / 1_000_000L).coerceAtLeast(1L)
            }
            // Fallback quick TCP probe (Miracast RTSP 7236, DNS 53, HTTP 80)
            for (port in listOf(7236, 53, 80)) {
                val tcpStart = System.nanoTime()
                try {
                    Socket().use { socket ->
                        socket.connect(InetSocketAddress(address, port), 800)
                        return@withContext ((System.nanoTime() - tcpStart) / 1_000_000L).coerceAtLeast(1L)
                    }
                } catch (_: java.net.ConnectException) {
                    // Host responded with TCP RST — proves real host reachability & RTT
                    return@withContext ((System.nanoTime() - tcpStart) / 1_000_000L).coerceAtLeast(1L)
                } catch (_: Exception) {
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    private fun findPreferredLocalIp(preferHotspot: Boolean): String {
        return try {
            val interfaces = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
            val candidates = interfaces
                .filter { it.isUp && !it.isLoopback }
                .flatMap { iface ->
                    iface.inetAddresses.toList()
                        .filterIsInstance<Inet4Address>()
                        .map { addr -> iface.name.lowercase() to addr.hostAddress.orEmpty() }
                }
                .filter { it.second.isNotBlank() }

            val priority = if (preferHotspot) {
                listOf("ap", "swlan", "wlan", "p2p")
            } else {
                listOf("p2p", "wlan", "ap", "swlan")
            }
            for (prefix in priority) {
                val hit = candidates.firstOrNull { it.first.startsWith(prefix) }
                if (hit != null) return hit.second
            }
            candidates.firstOrNull()?.second.orEmpty()
        } catch (_: Exception) {
            ""
        }
    }

    private fun p2pFailureText(reason: Int): String = when (reason) {
        WifiP2pManager.P2P_UNSUPPORTED -> "الجهاز لا يدعم Wi-Fi Direct"
        WifiP2pManager.BUSY -> "شريحة Wi-Fi مشغولة حالياً — انتظر ثوانٍ وأعد المحاولة"
        WifiP2pManager.ERROR -> "خطأ داخلي في خدمة Wi-Fi Direct"
        else -> "رمز الخطأ $reason"
    }

    private fun hotspotFailureText(reason: Int): String = when (reason) {
        WifiManager.LocalOnlyHotspotCallback.ERROR_NO_CHANNEL -> "لا توجد قناة Wi-Fi متاحة حالياً"
        WifiManager.LocalOnlyHotspotCallback.ERROR_GENERIC -> "تعذّر بدء الشبكة المحلية — أعد المحاولة"
        WifiManager.LocalOnlyHotspotCallback.ERROR_INCOMPATIBLE_MODE -> "وضع غير متوافق — أوقف نقطة الاتصال العادية أو Wi-Fi Direct أولاً"
        WifiManager.LocalOnlyHotspotCallback.ERROR_TETHERING_DISALLOWED -> "سياسة النظام تمنع نقطة الاتصال حالياً"
        else -> "رمز الخطأ $reason"
    }

    fun release() {
        sessionGeneration++
        isStartingSession = false
        isDiscoveringPeers = false
        hasActiveP2pGroup = false
        mainHandler.removeCallbacksAndMessages(null)
        stopCurrentSessionInternal(silent = true, onComplete = null)
        if (isReceiverRegistered) {
            try {
                appContext.unregisterReceiver(p2pReceiver)
            } catch (_: Exception) {
            }
            isReceiverRegistered = false
        }
    }
}
