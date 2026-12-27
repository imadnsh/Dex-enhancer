package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.DeveloperMode
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SettingsInputAntenna
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.AutoStepItem
import com.example.model.AutoStepState
import com.example.model.EngineStatus
import com.example.model.NetworkMode
import com.example.ui.DeXLinkUiState
import com.example.ui.components.BridgeActionTile
import com.example.ui.components.CredentialCopyRow
import com.example.ui.components.LtrMonoText
import com.example.ui.components.RadarPowerOrb
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWave
import com.example.ui.theme.CockpitCard
import com.example.ui.theme.CockpitCardElevated
import com.example.ui.theme.CockpitOutline
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.EmeraldSignal
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.ObsidianCanvas

@Composable
fun HubScreen(
    state: DeXLinkUiState,
    onRequestPermission: () -> Unit,
    onSelectMode: (NetworkMode) -> Unit,
    onTogglePower: () -> Unit,
    onCopy: (String, String) -> Unit,
    onOpenSmartView: () -> Unit,
    onOpenWirelessDeX: () -> Unit,
    onOpenBluetooth: () -> Unit,
    onOpenCast: () -> Unit,
    onOpenHotspot: () -> Unit,
    onOpenDeveloperOptions: () -> Unit,
    onOpenWifiPanel: () -> Unit,
    onOpenLocationSettings: () -> Unit,
    onDismissReadyPrompt: () -> Unit,
    onEscalateAuto: () -> Unit,
    onResetLearnedMode: () -> Unit,
    onGoToScanner: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showPassword by rememberSaveable { mutableStateOf(false) }

    val statusAccent = when (state.status) {
        EngineStatus.CONNECTED -> EmeraldSignal
        EngineStatus.ACTIVE, EngineStatus.DISCOVERING -> CyanPulse
        EngineStatus.STARTING -> AmberWave
        EngineStatus.ERROR -> CoralAlert
        EngineStatus.IDLE -> InkSecondary
    }
    val statusBadgeLabel = when (state.status) {
        EngineStatus.IDLE -> "متوقف"
        EngineStatus.STARTING -> "جارٍ التهيئة"
        EngineStatus.ACTIVE -> "الشبكة نشطة"
        EngineStatus.DISCOVERING -> "يبحث عن شاشات"
        EngineStatus.CONNECTED -> "متصل بالشاشة"
        EngineStatus.ERROR -> "يحتاج إجراء"
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Cockpit Hero Banner
            item {
                val previewPainter = if (LocalInspectionMode.current) {
                    painterResource(R.drawable.img_cockpit_banner)
                } else {
                    null
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 7.8f)
                        .clip(MaterialTheme.shapes.large)
                        .background(CockpitCard),
                ) {
                    AsyncImage(
                        model = R.drawable.img_cockpit_banner,
                        contentDescription = stringResource(R.string.cd_cockpit_banner),
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        ObsidianCanvas.copy(alpha = 0.25f),
                                        ObsidianCanvas.copy(alpha = 0.88f),
                                    ),
                                ),
                            ),
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            StatusPill(text = statusBadgeLabel, accentColor = statusAccent)
                            if (state.diagnostics.supports6Ghz || state.diagnostics.supports5Ghz) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = ObsidianCanvas.copy(alpha = 0.65f),
                                    border = BorderStroke(1.dp, EmeraldSignal.copy(alpha = 0.4f)),
                                ) {
                                    LtrMonoText(
                                        text = if (state.diagnostics.supports6Ghz) "6GHz READY" else "5GHz READY",
                                        color = EmeraldSignal,
                                        fontSizeSp = 10.5f,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    )
                                }
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "ديكس لينك",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = "شبكة سريعة لـ Wireless DeX و Miracast بدون تعقيد",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Runtime Permission Card
            if (!state.hasPermission) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = CoralAlert.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, CoralAlert.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Security,
                                contentDescription = null,
                                tint = CoralAlert,
                                modifier = Modifier.size(26.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "مطلوب إذن الأجهزة القريبة",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "لإنشاء شبكة Wi-Fi Direct 5GHz أو Hotspot محلية واكتشاف شاشة السيارة",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary,
                                )
                            }
                            Button(
                                onClick = onRequestPermission,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CoralAlert,
                                    contentColor = ObsidianCanvas,
                                ),
                                modifier = Modifier.testTag("grant_permission_button"),
                            ) {
                                Text("سماح")
                            }
                        }
                    }
                }
            }

            // Wi-Fi Off Warning
            if (state.hasPermission && !state.diagnostics.wifiEnabled) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = AmberWave.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, AmberWave.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Wifi,
                                contentDescription = null,
                                tint = AmberWave,
                                modifier = Modifier.size(24.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Wi-Fi متوقف حالياً",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "شغّل الواي فاي لتعمل مجموعة Wi-Fi Direct السريعة",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary,
                                )
                            }
                            OutlinedButton(
                                onClick = onOpenWifiPanel,
                                border = BorderStroke(1.dp, AmberWave),
                                modifier = Modifier.testTag("enable_wifi_button"),
                            ) {
                                Text("تفعيل", color = AmberWave)
                            }
                        }
                    }
                }
            }

            // Location Services Off Warning (LocalOnlyHotspot / P2P on Android 13-15)
            if (state.hasPermission && !state.diagnostics.locationEnabled) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = AmberWave.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, AmberWave.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = AmberWave,
                                modifier = Modifier.size(24.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "خدمة الموقع (GPS) متوقفة",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "في بعض إصدارات Android 13–15 قد يرفض النظام تشغيل Local Hotspot أو البحث بدون تفعيل الموقع",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary,
                                )
                            }
                            OutlinedButton(
                                onClick = onOpenLocationSettings,
                                border = BorderStroke(1.dp, AmberWave),
                                modifier = Modifier.testTag("enable_location_button"),
                            ) {
                                Text("تفعيل", color = AmberWave)
                            }
                        }
                    }
                }
            }

            // Central Power Orb + Status
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = CockpitCard,
                    border = BorderStroke(1.dp, CockpitOutline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        // Prominent AUTO Smart Selector
                        val isAutoSelected = state.selectedMode == NetworkMode.AUTO_SMART
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .testTag("mode_pill_auto_smart")
                                .clickable { onSelectMode(NetworkMode.AUTO_SMART) },
                            shape = RoundedCornerShape(16.dp),
                            color = if (isAutoSelected) {
                                EmeraldSignal.copy(alpha = 0.14f)
                            } else {
                                CockpitCardElevated
                            },
                            border = BorderStroke(
                                width = if (isAutoSelected) 1.5.dp else 1.dp,
                                brush = if (isAutoSelected) {
                                    Brush.linearGradient(listOf(CyanPulse, EmeraldSignal))
                                } else {
                                    Brush.linearGradient(listOf(CockpitOutline, CockpitOutline))
                                },
                            ),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = if (isAutoSelected) EmeraldSignal else InkSecondary,
                                    modifier = Modifier.size(22.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "الوضع الذكي التلقائي (موصى به)",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (isAutoSelected) MaterialTheme.colorScheme.onSurface else InkSecondary,
                                    )
                                    Text(
                                        text = if (state.lastWinningMode != null) {
                                            "الأفضل المجرّب لشاشتك: ${state.lastWinningMode.shortTitle}"
                                        } else {
                                            "يجرّب 5GHz ← 2.4GHz ← Local AP تلقائياً"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (state.lastWinningMode != null && isAutoSelected) EmeraldSignal else InkMuted,
                                    )
                                }
                                if (state.lastWinningMode != null) {
                                    IconButton(
                                        onClick = onResetLearnedMode,
                                        modifier = Modifier.testTag("reset_learned_mode_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.RestartAlt,
                                            contentDescription = "إعادة ضبط الوضع المحفوظ",
                                            tint = InkSecondary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }

                        // Compact Manual Mode Selector Pills
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(
                                NetworkMode.P2P_5GHZ,
                                NetworkMode.P2P_24GHZ,
                                NetworkMode.LOCAL_HOTSPOT,
                            ).forEach { mode ->
                                val selected = state.selectedMode == mode
                                val pillColor = when (mode) {
                                    NetworkMode.P2P_5GHZ -> CyanPulse
                                    NetworkMode.P2P_24GHZ -> AmberWave
                                    NetworkMode.LOCAL_HOTSPOT -> EmeraldSignal
                                    NetworkMode.AUTO_SMART -> EmeraldSignal
                                }
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .testTag("mode_pill_${mode.id}")
                                        .clickable { onSelectMode(mode) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) pillColor.copy(alpha = 0.18f) else CockpitCardElevated,
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) pillColor else CockpitOutline,
                                    ),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 6.dp, vertical = 10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        LtrMonoText(
                                            text = mode.shortTitle,
                                            color = if (selected) pillColor else InkSecondary,
                                            fontSizeSp = 11f,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        )
                                    }
                                }
                            }
                        }

                        RadarPowerOrb(
                            status = state.status,
                            bandLabel = state.activeNetwork?.bandLabel?.ifBlank { state.selectedMode.bandLabel }
                                ?: state.autoChosenMode?.bandLabel
                                ?: state.selectedMode.bandLabel,
                            onClick = onTogglePower,
                        )

                        Text(
                            text = state.statusMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (state.status == EngineStatus.ERROR) CoralAlert else MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = state.selectedMode.descriptionAr,
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted,
                            textAlign = TextAlign.Center,
                        )

                        // Live Auto Cascade Tracker
                        AnimatedVisibility(visible = state.autoSteps.isNotEmpty()) {
                            AutoCascadePanel(
                                steps = state.autoSteps,
                                canEscalate = state.canEscalateAutoMode &&
                                    (state.status == EngineStatus.ACTIVE || state.status == EngineStatus.DISCOVERING),
                                onEscalate = onEscalateAuto,
                            )
                        }
                    }
                }
            }

            // Ready-to-Cast Prompt Banner
            item {
                AnimatedVisibility(
                    visible = state.showReadyCastPrompt,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = EmeraldSignal.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, EmeraldSignal.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DesktopWindows,
                                    contentDescription = null,
                                    tint = EmeraldSignal,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "الشبكة جاهزة الآن للربط",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = EmeraldSignal,
                                    )
                                    Text(
                                        text = "اضغط لفتح Wireless DeX / Smart View مباشرة واختيار شاشتك الصينية",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = onOpenSmartView,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = EmeraldSignal,
                                        contentColor = ObsidianCanvas,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("ready_launch_smart_view_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Cast,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text("Smart View", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                OutlinedButton(
                                    onClick = onOpenWirelessDeX,
                                    border = BorderStroke(1.dp, CyanPulse),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("ready_launch_dex_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = null,
                                        tint = CyanPulse,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text("DeX", color = CyanPulse, maxLines = 1)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                            ) {
                                TextButton(onClick = onDismissReadyPrompt) {
                                    Text("لاحقاً", color = InkSecondary)
                                }
                            }
                        }
                    }
                }
            }

            // Live Active Network Credentials Card
            item {
                AnimatedVisibility(visible = state.activeNetwork != null) {
                    state.activeNetwork?.let { net ->
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = CockpitCard,
                            border = BorderStroke(1.dp, CyanPulse.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                SectionHeader(
                                    title = "بيانات الشبكة النشطة",
                                    subtitle = "انسخ البيانات أو اربط شاشة السيارة مباشرة",
                                    trailing = {
                                        StatusPill(
                                            text = if (net.frequencyMhz > 0) "${net.frequencyMhz} MHz" else net.bandLabel,
                                            accentColor = EmeraldSignal,
                                        )
                                    },
                                )
                                Spacer(Modifier.height(4.dp))
                                CredentialCopyRow(
                                    label = "اسم الشبكة (SSID)",
                                    value = net.ssid,
                                    onCopy = { onCopy("اسم الشبكة", net.ssid) },
                                )
                                HorizontalDivider(color = CockpitOutline)
                                CredentialCopyRow(
                                    label = "كلمة المرور",
                                    value = if (showPassword || net.passphrase.isBlank()) net.passphrase else "••••••••••",
                                    onCopy = { onCopy("كلمة المرور", net.passphrase) },
                                    trailingExtra = {
                                        if (net.passphrase.isNotBlank()) {
                                            IconButton(
                                                onClick = { showPassword = !showPassword },
                                                modifier = Modifier.testTag("toggle_password_visibility"),
                                            ) {
                                                Icon(
                                                    imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                    contentDescription = stringResource(R.string.cd_toggle_password),
                                                    tint = InkSecondary,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                        }
                                    },
                                )
                                HorizontalDivider(color = CockpitOutline)
                                CredentialCopyRow(
                                    label = "عنوان الهاتف (Host IP)",
                                    value = net.hostIp,
                                    onCopy = { onCopy("عنوان IP", net.hostIp) },
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Key,
                                            contentDescription = null,
                                            tint = InkMuted,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        val clientSummary = when {
                                            net.mode == NetworkMode.LOCAL_HOTSPOT -> "جاهز لاستقبال اتصال الشاشة"
                                            net.clientNames.isNotEmpty() -> "متصل: ${net.clientNames.joinToString("، ")}"
                                            net.clientCount > 0 -> "الأجهزة المتصلة الآن: ${net.clientCount}"
                                            else -> "بانتظار اتصال شاشة Miracast"
                                        }
                                        Text(
                                            text = clientSummary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (net.clientCount > 0) EmeraldSignal else InkSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    TextButton(onClick = onGoToScanner) {
                                        Text("عرض الشاشات", color = CyanPulse)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Gaming Mode & Live PS5 DualSense Controller Card
            item {
                val psController = state.connectedControllers.firstOrNull { it.isPlayStation }
                    ?: state.connectedControllers.firstOrNull()
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = CockpitCard,
                    border = BorderStroke(
                        1.dp,
                        if (psController != null) EmeraldSignal.copy(alpha = 0.45f) else CyanPulse.copy(alpha = 0.25f),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SportsEsports,
                                contentDescription = null,
                                tint = if (psController != null) EmeraldSignal else CyanPulse,
                                modifier = Modifier.size(26.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "وضع الألعاب وقبضة PS4 / PS5",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = if (psController != null) {
                                        val genTag = if (psController.generationLabel.isNotBlank()) " (${psController.generationLabel})" else ""
                                        "متصلة الآن: ${psController.name}$genTag"
                                    } else {
                                        "للألعاب استخدم Smart View (وليس DeX) لملء الشاشة ولمس الهاتف مباشرة أو توصيل يد PS4 / PS5"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (psController != null) EmeraldSignal else InkSecondary,
                                )
                            }
                        }
                        if (psController == null) {
                            Text(
                                text = "لربط اليد بالبلوتوث (ستظهر باسم Wireless Controller): أطفئ اليد أولاً ثم اضغط معاً PS + SHARE (لـ PS4) أو PS + Create (لـ PS5) لمدة 3–5 ثوانٍ حتى تومض بسرعة (لا تضغط PS وحده حتى لا تتصل بالجهاز).",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkMuted,
                            )
                        } else if (state.activeNetwork?.bandLabel?.contains("2.4") == true) {
                            Text(
                                text = "تنبيه: أنت على 2.4GHz مع قبضة بلوتوث — قد يحدث تقطيع! بدّل إلى 5GHz (قناة 36) لأقل تأخير.",
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberWave,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = onOpenSmartView,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CyanPulse,
                                    contentColor = ObsidianCanvas,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("gaming_open_smart_view"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Cast,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Smart View", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = onOpenBluetooth,
                                border = BorderStroke(
                                    1.dp,
                                    if (psController != null) EmeraldSignal else CockpitOutline,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("gaming_open_bluetooth"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bluetooth,
                                    contentDescription = null,
                                    tint = if (psController != null) EmeraldSignal else CyanPulse,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (psController != null) "إدارة اليد" else "ربط اليد (BT)",
                                    color = if (psController != null) EmeraldSignal else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            // Quick Bridge Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = "اختصارات الربط السريع",
                        subtitle = "انتقل مباشرة لإعدادات العرض دون الدخول إلى Google Cast بالخطأ",
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        BridgeActionTile(
                            title = "Smart View",
                            subtitle = "نسخ الشاشة (الأفضل للألعاب)",
                            icon = Icons.Rounded.Cast,
                            accent = EmeraldSignal,
                            onClick = onOpenSmartView,
                            testTag = "bridge_smart_view",
                            modifier = Modifier.weight(1f),
                        )
                        BridgeActionTile(
                            title = "Wireless DeX",
                            subtitle = "وضع سطح المكتب والفارة",
                            icon = Icons.Rounded.DesktopWindows,
                            accent = CyanPulse,
                            onClick = onOpenWirelessDeX,
                            testTag = "bridge_wireless_dex",
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        BridgeActionTile(
                            title = "نقطة الاتصال",
                            subtitle = "حوّل إلى 5GHz و WPA2",
                            icon = Icons.Rounded.WifiTethering,
                            accent = AmberWave,
                            onClick = onOpenHotspot,
                            testTag = "bridge_hotspot_settings",
                            modifier = Modifier.weight(1f),
                        )
                        BridgeActionTile(
                            title = "خيارات المطور",
                            subtitle = "تسريع فحص Wi-Fi",
                            icon = Icons.Rounded.DeveloperMode,
                            accent = InkSecondary,
                            onClick = onOpenDeveloperOptions,
                            testTag = "bridge_dev_options",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // 6GHz / WPA3 Hotspot Compatibility Warning
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = AmberWave.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, AmberWave.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = AmberWave,
                            modifier = Modifier.size(22.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "تنبيه Hotspot لهاتف S25 Ultra (6GHz / WPA3)",
                                style = MaterialTheme.typography.titleSmall,
                                color = AmberWave,
                            )
                            Text(
                                text = "هاتفك يدعم 6GHz و WPA3 لكن أغلب الشاشات الصينية والتلفاز لا تتصل بهما — عند استخدام Hotspot اضبط Band على 5GHz و Security على WPA2-Personal.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary,
                            )
                        }
                    }
                }
            }

            // Quick status footnote
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = CockpitCard,
                    border = BorderStroke(1.dp, CockpitOutline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SettingsInputAntenna,
                            contentDescription = null,
                            tint = CyanPulse,
                            modifier = Modifier.size(22.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "لو فُتحت لك شاشة Google Cast سابقاً",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "أجهزة Samsung تقفل أحياناً فتح Smart View من التطبيقات الخارجية — اسحب الشريط العلوي واضغط Smart View مباشرة ثم اختر شاشتك (مع إبقاء Wi-Fi ON).",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary,
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun AutoCascadePanel(
    steps: List<AutoStepItem>,
    canEscalate: Boolean,
    onEscalate: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ObsidianCanvas.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, CockpitOutline),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "مسار الاختيار التلقائي الذكي",
                style = MaterialTheme.typography.labelLarge,
                color = CyanPulse,
            )
            steps.forEach { step ->
                val color = when (step.state) {
                    AutoStepState.ACTIVE -> EmeraldSignal
                    AutoStepState.TRYING -> CyanPulse
                    AutoStepState.FAILED -> AmberWave
                    AutoStepState.SKIPPED -> InkMuted
                    AutoStepState.PENDING -> InkSecondary
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    when (step.state) {
                        AutoStepState.TRYING -> CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = CyanPulse,
                        )
                        AutoStepState.ACTIVE -> Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = EmeraldSignal,
                            modifier = Modifier.size(18.dp),
                        )
                        AutoStepState.FAILED, AutoStepState.SKIPPED -> Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = color,
                            modifier = Modifier.size(18.dp),
                        )
                        AutoStepState.PENDING -> Icon(
                            imageVector = Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = InkMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    LtrMonoText(
                        text = step.mode.shortTitle,
                        color = color,
                        fontSizeSp = 12f,
                        fontWeight = if (step.state == AutoStepState.ACTIVE || step.state == AutoStepState.TRYING) {
                            FontWeight.Bold
                        } else {
                            FontWeight.Medium
                        },
                    )
                    Text(
                        text = step.note.ifBlank {
                            when (step.state) {
                                AutoStepState.PENDING -> "في الانتظار"
                                AutoStepState.TRYING -> "جارٍ الاختبار..."
                                AutoStepState.ACTIVE -> "تم الاختيار"
                                AutoStepState.FAILED -> "تعذّر"
                                AutoStepState.SKIPPED -> "تم التخطي"
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            if (canEscalate) {
                OutlinedButton(
                    onClick = onEscalate,
                    border = BorderStroke(1.dp, AmberWave.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auto_escalate_next_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SwapHoriz,
                        contentDescription = null,
                        tint = AmberWave,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("لم تظهر شاشتي؟ جرّب البديل التالي تلقائياً", color = AmberWave)
                }
            }
        }
    }
}

