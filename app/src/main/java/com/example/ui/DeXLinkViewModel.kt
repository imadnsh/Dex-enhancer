package com.example.ui

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DeXLinkPreferences
import com.example.model.ActiveNetworkInfo
import com.example.model.AutoStepItem
import com.example.model.ConnectionProfile
import com.example.model.DefaultOptimizationTips
import com.example.model.DefaultProfiles
import com.example.model.DiscoveredPeer
import com.example.model.EngineStatus
import com.example.model.LogEntry
import com.example.model.NetworkMode
import com.example.model.OptimizationAction
import com.example.model.OptimizationTip
import com.example.model.RadioDiagnostics
import com.example.network.ConnectedControllerInfo
import com.example.network.GamepadMonitor
import com.example.network.SystemBridge
import com.example.network.WifiLinkEngine
import com.example.network.WifiLinkListener
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicLong

data class DeXLinkUiState(
    val hasPermission: Boolean = false,
    val selectedMode: NetworkMode = NetworkMode.AUTO_SMART,
    val selectedProfileId: String = DefaultProfiles.first().id,
    val status: EngineStatus = EngineStatus.IDLE,
    val statusMessage: String = "الوضع الذكي جاهز لاختيار أسرع اتصال تلقائياً",
    val activeNetwork: ActiveNetworkInfo? = null,
    val autoSteps: List<AutoStepItem> = emptyList(),
    val autoChosenMode: NetworkMode? = null,
    val canEscalateAutoMode: Boolean = false,
    val lastWinningMode: NetworkMode? = null,
    val lastWinningReason: String = "",
    val discoveredPeers: List<DiscoveredPeer> = emptyList(),
    val isScanning: Boolean = false,
    val customProfiles: List<ConnectionProfile> = emptyList(),
    val favoriteMacs: Set<String> = emptySet(),
    val checkedTipIds: Set<String> = emptySet(),
    val keepScreenOn: Boolean = true,
    val autoDiscoverOnStart: Boolean = true,
    val autoPromptCastWhenReady: Boolean = true,
    val diagnostics: RadioDiagnostics = RadioDiagnostics(),
    val connectedControllers: List<ConnectedControllerInfo> = emptyList(),
    val logs: List<LogEntry> = emptyList(),
    val showReadyCastPrompt: Boolean = false,
) {
    val allProfiles: List<ConnectionProfile>
        get() = DefaultProfiles + customProfiles

    val optimizationTips: List<OptimizationTip>
        get() = DefaultOptimizationTips
}

class DeXLinkViewModel(application: Application) : AndroidViewModel(application), WifiLinkListener {

    private val prefs = DeXLinkPreferences(application)
    private val engine = WifiLinkEngine(application, this)
    private val gamepadMonitor = GamepadMonitor(application) { controllers ->
        _uiState.update { it.copy(connectedControllers = controllers) }
    }
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.US)
    private val logSequence = AtomicLong(0L)

    private val _uiState = MutableStateFlow(DeXLinkUiState())
    val uiState: StateFlow<DeXLinkUiState> = _uiState.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    init {
        engine.initialize()
        gamepadMonitor.start()
        refreshPermissionAndDiagnostics()
        addLog("SYS", "تم تشغيل محرك ديكس لينك بنجاح")

        viewModelScope.launch {
            prefs.preferencesFlow.collect { stored ->
                _uiState.update { state ->
                    val resortedPeers = state.discoveredPeers.sortedWith(
                        compareByDescending<DiscoveredPeer> { stored.favoriteMacs.contains(it.deviceAddress) }
                            .thenBy { it.statusCode },
                    )
                    state.copy(
                        selectedMode = stored.selectedMode,
                        selectedProfileId = stored.selectedProfileId,
                        customProfiles = stored.customProfiles,
                        favoriteMacs = stored.favoriteMacs,
                        discoveredPeers = resortedPeers,
                        checkedTipIds = stored.checkedTipIds,
                        keepScreenOn = stored.keepScreenOn,
                        autoDiscoverOnStart = stored.autoDiscoverOnStart,
                        autoPromptCastWhenReady = stored.autoPromptCastWhenReady,
                        lastWinningMode = stored.lastWinningMode,
                        lastWinningReason = stored.lastWinningReason,
                    )
                }
            }
        }

        // Periodic live radio telemetry poll (every 3s)
        viewModelScope.launch {
            while (isActive) {
                refreshDiagnosticsOnly()
                delay(3000L)
            }
        }
    }

    fun requiredPermissions(): Array<String> = engine.requiredRuntimePermissions()

    fun refreshPermissionAndDiagnostics() {
        val granted = engine.hasRequiredPermission()
        _uiState.update { state ->
            state.copy(
                hasPermission = granted,
                diagnostics = engine.readRadioDiagnostics(state.diagnostics),
            )
        }
    }

    private fun refreshDiagnosticsOnly() {
        _uiState.update { state ->
            state.copy(
                hasPermission = engine.hasRequiredPermission(),
                diagnostics = engine.readRadioDiagnostics(state.diagnostics),
            )
        }
    }

    fun onPermissionResult(granted: Boolean) {
        refreshPermissionAndDiagnostics()
        if (granted) {
            addLog("PERM", "تم منح إذن الأجهزة القريبة بنجاح")
            _toastMessage.tryEmit("تم منح الصلاحية — يمكنك الآن تشغيل الشبكة")
        } else {
            addLog("PERM", "تم رفض إذن الأجهزة القريبة", isError = true)
            _toastMessage.tryEmit("الصلاحية مطلوبة لإنشاء شبكة Wi-Fi Direct أو المحلية")
        }
    }

    fun selectMode(mode: NetworkMode) {
        viewModelScope.launch {
            prefs.setSelectedMode(mode)
        }
        _uiState.update { it.copy(selectedMode = mode) }
        addLog("MODE", "تم اختيار الوضع: ${mode.titleAr}")
    }

    fun applyProfile(profile: ConnectionProfile) {
        viewModelScope.launch {
            prefs.setSelectedProfile(profile.id, profile.mode)
        }
        _uiState.update {
            it.copy(
                selectedProfileId = profile.id,
                selectedMode = profile.mode,
            )
        }
        addLog("PROFILE", "تطبيق الملف: ${profile.name}")
        _toastMessage.tryEmit("تم اختيار: ${profile.name}")
    }

    fun addCustomProfile(name: String, targetName: String, mode: NetworkMode) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return
        val newProfile = ConnectionProfile(
            id = UUID.randomUUID().toString(),
            name = cleanName,
            subtitle = if (targetName.isNotBlank()) "شاشة مستهدفة: ${targetName.trim()}" else mode.descriptionAr,
            mode = mode,
            targetDeviceName = targetName.trim(),
            isBuiltIn = false,
        )
        val updated = _uiState.value.customProfiles + newProfile
        _uiState.update {
            it.copy(
                customProfiles = updated,
                selectedProfileId = newProfile.id,
                selectedMode = newProfile.mode,
            )
        }
        viewModelScope.launch {
            prefs.saveCustomProfiles(updated)
            prefs.setSelectedProfile(newProfile.id, newProfile.mode)
        }
        addLog("PROFILE", "تم حفظ شاشة جديدة: $cleanName")
        _toastMessage.tryEmit("تمت إضافة الملف بنجاح")
    }

    fun deleteCustomProfile(profileId: String) {
        val updated = _uiState.value.customProfiles.filterNot { it.id == profileId }
        viewModelScope.launch {
            prefs.saveCustomProfiles(updated)
        }
        _toastMessage.tryEmit("تم حذف الملف")
    }

    fun toggleFavoritePeer(peer: DiscoveredPeer) {
        if (peer.deviceAddress.isBlank()) return
        viewModelScope.launch {
            prefs.toggleFavoriteMac(peer.deviceAddress)
        }
    }

    fun togglePrimaryNetwork() {
        val current = _uiState.value
        when (current.status) {
            EngineStatus.STARTING,
            EngineStatus.ACTIVE,
            EngineStatus.DISCOVERING,
            EngineStatus.CONNECTED,
            -> {
                engine.stopNetwork()
                _uiState.update { it.copy(isScanning = false, showReadyCastPrompt = false) }
            }

            EngineStatus.IDLE,
            EngineStatus.ERROR,
            -> {
                engine.startNetwork(
                    mode = current.selectedMode,
                    autoDiscoverAfterStart = current.autoDiscoverOnStart && current.selectedMode != NetworkMode.LOCAL_HOTSPOT,
                    preferredAutoFirst = current.lastWinningMode,
                )
            }
        }
    }

    fun escalateToNextAutoMode() {
        engine.tryNextAutoMode()
    }

    fun resetLearnedBestMode() {
        viewModelScope.launch {
            prefs.clearLastWinningMode()
        }
        addLog("AUTO", "تم مسح الوضع المحفوظ — سيبدأ الفحص الذكي من 5GHz مجدداً")
        _toastMessage.tryEmit("تمت إعادة ضبط الذاكرة الذكية")
    }

    fun startDiscovery() {
        _uiState.update { it.copy(isScanning = true) }
        engine.startPeerDiscovery()
    }

    fun stopDiscovery() {
        _uiState.update { it.copy(isScanning = false) }
        engine.stopPeerDiscovery()
    }

    fun connectPeer(peer: DiscoveredPeer) {
        engine.connectToPeer(peer)
    }

    fun dismissReadyPrompt() {
        _uiState.update { it.copy(showReadyCastPrompt = false) }
    }

    fun runLatencyProbe() {
        val state = _uiState.value
        val remotePeerIp = state.activeNetwork?.peerIp?.takeIf { it.isNotBlank() }
        val gatewayIp = state.diagnostics.gatewayIp.takeIf { it.isNotBlank() }
        val targetIp = remotePeerIp ?: gatewayIp

        if (targetIp == null) {
            val msg = "لا توجد شاشة أو بوابة متصلة حالياً — صِل الشاشة أو Wi-Fi أولاً لقياس الاستجابة الفعلية"
            addLog("PING", msg, isError = true)
            _toastMessage.tryEmit("صِل الشاشة أو Wi-Fi أولاً لقياس التأخير الفعلي")
            return
        }

        if (state.diagnostics.isTestingLatency) return
        _uiState.update {
            it.copy(
                diagnostics = it.diagnostics.copy(
                    isTestingLatency = true,
                    latencyTargetIp = targetIp,
                ),
            )
        }
        val targetLabel = if (remotePeerIp != null) "شاشة Miracast" else "بوابة Wi-Fi"
        addLog("PING", "قياس زمن الاستجابة الفعلي إلى $targetLabel ($targetIp)...")

        viewModelScope.launch {
            val ms = engine.measureLatencyMs(targetIp)
            _uiState.update { current ->
                val history = if (ms != null) {
                    (current.diagnostics.latencyHistory + ms).takeLast(16)
                } else {
                    current.diagnostics.latencyHistory
                }
                current.copy(
                    diagnostics = current.diagnostics.copy(
                        isTestingLatency = false,
                        lastLatencyMs = ms,
                        latencyTargetIp = targetIp,
                        latencyHistory = history,
                    ),
                )
            }
            if (ms != null) {
                addLog("PING", "الاستجابة الفعلية من $targetIp: $ms ms")
            } else {
                addLog("PING", "لم يرد الهدف $targetIp — قد يمنع جدار الحماية طلبات ICMP/TCP", isError = true)
            }
        }
    }

    fun toggleTipChecked(tipId: String) {
        viewModelScope.launch {
            prefs.toggleTipChecked(tipId)
        }
    }

    fun setKeepScreenOn(enabled: Boolean) {
        viewModelScope.launch { prefs.setKeepScreenOn(enabled) }
    }

    fun setAutoDiscoverOnStart(enabled: Boolean) {
        viewModelScope.launch { prefs.setAutoDiscoverOnStart(enabled) }
    }

    fun setAutoPromptCastWhenReady(enabled: Boolean) {
        viewModelScope.launch { prefs.setAutoPromptCastWhenReady(enabled) }
    }

    fun openSmartViewOrDeX() {
        val result = SystemBridge.openSmartView(getApplication())
        addLog("BRIDGE", result.detail, isError = !result.success)
        if (!result.success) _toastMessage.tryEmit(result.detail)
        dismissReadyPrompt()
    }

    fun openWirelessDeX() {
        val result = SystemBridge.openWirelessDeX(getApplication())
        addLog("BRIDGE", result.detail, isError = !result.success)
        if (!result.success) _toastMessage.tryEmit(result.detail)
        dismissReadyPrompt()
    }

    fun openBluetoothSettings() {
        val result = SystemBridge.openBluetoothSettings(getApplication())
        addLog("BRIDGE", result.detail, isError = !result.success)
        if (!result.success) _toastMessage.tryEmit(result.detail)
    }

    fun openCastSettings() {
        val result = SystemBridge.openCastSettings(getApplication())
        addLog("BRIDGE", result.detail, isError = !result.success)
        if (!result.success) _toastMessage.tryEmit(result.detail)
    }

    fun openHotspotSettings() {
        val result = SystemBridge.openHotspotSettings(getApplication())
        addLog("BRIDGE", result.detail, isError = !result.success)
        if (!result.success) _toastMessage.tryEmit(result.detail)
    }

    fun openWifiPanel() {
        val result = SystemBridge.openWifiPanel(getApplication())
        addLog("BRIDGE", result.detail, isError = !result.success)
        if (!result.success) _toastMessage.tryEmit(result.detail)
    }

    fun openDeveloperOptions() {
        val result = SystemBridge.openDeveloperOptions(getApplication())
        addLog("BRIDGE", result.detail, isError = !result.success)
        if (!result.success) _toastMessage.tryEmit(result.detail)
    }

    fun openSamsungRoutines() {
        val result = SystemBridge.openSamsungRoutines(getApplication())
        addLog("BRIDGE", result.detail, isError = !result.success)
        if (!result.success) _toastMessage.tryEmit(result.detail)
    }

    fun openLocationSettings() {
        val result = SystemBridge.openLocationSettings(getApplication())
        addLog("BRIDGE", result.detail, isError = !result.success)
        if (!result.success) _toastMessage.tryEmit(result.detail)
    }

    fun openBatterySettings() {
        val result = SystemBridge.openBatteryOptimizationSettings(getApplication())
        addLog("BRIDGE", result.detail, isError = !result.success)
        if (!result.success) _toastMessage.tryEmit(result.detail)
    }

    fun openAppSettings() {
        val result = SystemBridge.openAppSettings(getApplication())
        addLog("BRIDGE", result.detail, isError = !result.success)
    }

    fun triggerOptimizationAction(action: OptimizationAction) {
        when (action) {
            OptimizationAction.DEVELOPER_OPTIONS -> openDeveloperOptions()
            OptimizationAction.CAST_SETTINGS -> openSmartViewOrDeX()
            OptimizationAction.HOTSPOT_SETTINGS -> openHotspotSettings()
            OptimizationAction.WIFI_PANEL -> openWifiPanel()
            OptimizationAction.SAMSUNG_ROUTINES -> openSamsungRoutines()
            OptimizationAction.BLUETOOTH_SETTINGS -> openBluetoothSettings()
            OptimizationAction.BATTERY_SETTINGS -> openBatterySettings()
            OptimizationAction.LOCATION_SETTINGS -> openLocationSettings()
            OptimizationAction.NONE -> Unit
        }
    }

    fun copyToClipboard(label: String, value: String) {
        if (value.isBlank()) return
        val cm = getApplication<Application>().getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText(label, value))
        _toastMessage.tryEmit("تم نسخ $label")
        addLog("COPY", "تم نسخ $label إلى الحافظة")
    }

    fun clearLogs() {
        _uiState.update { it.copy(logs = emptyList()) }
    }

    // WifiLinkListener callbacks
    override fun onStatusChanged(status: EngineStatus, message: String?) {
        val currentActive = _uiState.value.activeNetwork
        if (status == EngineStatus.CONNECTED && currentActive != null &&
            (currentActive.clientCount > 0 || currentActive.peerIp.isNotBlank() || !currentActive.isGroupOwner)
        ) {
            val winnerMode = currentActive.mode
            if (winnerMode != NetworkMode.AUTO_SMART) {
                val reason = if (currentActive.frequencyMhz > 0) {
                    "نجح الاتصال الفعلي على ${currentActive.frequencyMhz} MHz"
                } else {
                    "نجح الاتصال الفعلي عبر ${currentActive.bandLabel}"
                }
                viewModelScope.launch {
                    prefs.setLastWinningMode(winnerMode, reason)
                }
                addLog("AUTO", "تم حفظ ${winnerMode.shortTitle} كأفضل وضع مجرّب لشاشتك")
            }
        }
        _uiState.update { state ->
            val shouldPrompt = (status == EngineStatus.ACTIVE || status == EngineStatus.CONNECTED) &&
                state.status != EngineStatus.ACTIVE &&
                state.status != EngineStatus.CONNECTED &&
                state.autoPromptCastWhenReady
            state.copy(
                status = status,
                statusMessage = message ?: state.statusMessage,
                isScanning = status == EngineStatus.DISCOVERING,
                showReadyCastPrompt = if (shouldPrompt) true else if (status == EngineStatus.IDLE) false else state.showReadyCastPrompt,
            )
        }
    }

    override fun onAutoStepsUpdated(
        steps: List<AutoStepItem>,
        chosenMode: NetworkMode?,
        canEscalate: Boolean,
    ) {
        _uiState.update { state ->
            state.copy(
                autoSteps = steps,
                autoChosenMode = chosenMode,
                canEscalateAutoMode = canEscalate,
            )
        }
    }

    override fun onActiveNetworkUpdated(info: ActiveNetworkInfo?) {
        _uiState.update { it.copy(activeNetwork = info) }
        refreshDiagnosticsOnly()
    }

    override fun onPeersUpdated(peers: List<DiscoveredPeer>) {
        _uiState.update { state ->
            state.copy(
                discoveredPeers = peers.sortedWith(
                    compareByDescending<DiscoveredPeer> { state.favoriteMacs.contains(it.deviceAddress) }
                        .thenBy { it.statusCode },
                ),
            )
        }
    }

    override fun onWifiStateChanged(enabled: Boolean) {
        _uiState.update { it.copy(diagnostics = it.diagnostics.copy(wifiEnabled = enabled)) }
    }

    override fun onLog(tag: String, message: String, isError: Boolean) {
        addLog(tag, message, isError)
    }

    private fun addLog(tag: String, message: String, isError: Boolean = false) {
        val entry = LogEntry(
            id = logSequence.incrementAndGet(),
            timestamp = timeFormat.format(Date()),
            tag = tag,
            message = message,
            isError = isError,
        )
        _uiState.update { state ->
            state.copy(logs = (listOf(entry) + state.logs).take(60))
        }
    }

    override fun onCleared() {
        super.onCleared()
        gamepadMonitor.stop()
        engine.release()
    }
}
