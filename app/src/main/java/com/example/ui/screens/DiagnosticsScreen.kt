package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.DeXLinkUiState
import com.example.ui.components.LatencySparkline
import com.example.ui.components.LtrMonoText
import com.example.ui.components.SectionHeader
import com.example.ui.components.SignalArcGauge
import com.example.ui.theme.AmberWave
import com.example.ui.theme.CockpitCard
import com.example.ui.theme.CockpitOutline
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.EmeraldSignal
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.ObsidianCanvas

@Composable
fun DiagnosticsScreen(
    state: DeXLinkUiState,
    onRefreshDiagnostics: () -> Unit,
    onRunLatencyTest: () -> Unit,
    onClearLogs: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val diag = state.diagnostics

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Live Signal Gauge Card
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
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SectionHeader(
                            title = "تشخيص الراديو والإشارة",
                            subtitle = diag.deviceModel.ifBlank { "قراءات فعلية من النظام" },
                            trailing = {
                                IconButton(
                                    onClick = onRefreshDiagnostics,
                                    modifier = Modifier.testTag("refresh_diagnostics_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "تحديث التشخيص",
                                        tint = CyanPulse,
                                    )
                                }
                            },
                        )
                        SignalArcGauge(
                            signalLevel = diag.signalLevel,
                            rssiDbm = diag.rssiDbm,
                            frequencyMhz = state.activeNetwork?.frequencyMhz?.takeIf { it > 0 }
                                ?: diag.linkFreqMhz,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            MetricMiniTile(
                                label = "سرعة الرابط",
                                value = if (diag.linkSpeedMbps > 0) "${diag.linkSpeedMbps} Mbps" else "—",
                                modifier = Modifier.weight(1f),
                            )
                            MetricMiniTile(
                                label = "IP المحلي",
                                value = state.activeNetwork?.hostIp?.ifBlank { diag.localIp }
                                    ?: diag.localIp.ifBlank { "—" },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            // Hardware Capability Matrix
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
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SectionHeader(
                            title = "قدرات الهاتف لـ Wireless DeX",
                            subtitle = diag.androidVersion,
                        )
                        Spacer(Modifier.height(2.dp))
                        CapabilityRow("دعم نطاق 5GHz فائق السرعة", diag.supports5Ghz)
                        HorizontalDivider(color = CockpitOutline)
                        CapabilityRow("دعم نطاق 6GHz (Wi-Fi 6E/7)", diag.supports6Ghz)
                        HorizontalDivider(color = CockpitOutline)
                        CapabilityRow("دعم Wi-Fi Direct (Miracast P2P)", diag.supportsP2p)
                        HorizontalDivider(color = CockpitOutline)
                        CapabilityRow("التزامن الذكي (STA + AP / Local)", diag.supportsStaApConcurrency)
                        HorizontalDivider(color = CockpitOutline)
                        CapabilityRow("خدمات الموقع (لـ Local AP والمسح)", diag.locationEnabled)
                    }
                }
            }

            // Real Latency Probe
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
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        val activePeerIp = state.activeNetwork?.peerIp.orEmpty()
                        val pingSubtitle = when {
                            diag.latencyTargetIp.isNotBlank() -> "الهدف الفعلي: ${diag.latencyTargetIp}"
                            activePeerIp.isNotBlank() -> "جاهز لقياس الشاشة: $activePeerIp"
                            diag.gatewayIp.isNotBlank() -> "جاهز لقياس بوابة الشبكة: ${diag.gatewayIp}"
                            else -> "يتطلب اتصال شاشة أو Wi-Fi لقياس التأخير الحقيقي"
                        }
                        SectionHeader(
                            title = "اختبار زمن الاستجابة (Ping)",
                            subtitle = pingSubtitle,
                            trailing = {
                                if (diag.lastLatencyMs != null) {
                                    LtrMonoText(
                                        text = "${diag.lastLatencyMs} ms",
                                        color = when {
                                            diag.lastLatencyMs <= 15 -> EmeraldSignal
                                            diag.lastLatencyMs <= 45 -> CyanPulse
                                            else -> AmberWave
                                        },
                                        fontSizeSp = 15f,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            },
                        )

                        if (diag.latencyHistory.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(ObsidianCanvas.copy(alpha = 0.7f))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                            ) {
                                LatencySparkline(samples = diag.latencyHistory)
                            }
                        }

                        Button(
                            onClick = onRunLatencyTest,
                            enabled = !diag.isTestingLatency,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyanPulse,
                                contentColor = ObsidianCanvas,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("run_latency_probe_button"),
                        ) {
                            if (diag.isTestingLatency) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = ObsidianCanvas,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Speed,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(if (diag.isTestingLatency) "جارٍ القياس..." else "اختبار الاستجابة الآن")
                        }
                    }
                }
            }

            // Live Event Log Console
            item {
                SectionHeader(
                    title = "سجل الأحداث المباشر",
                    subtitle = "يعرض استجابات Wi-Fi Direct و Local Hotspot الفعلية",
                    trailing = {
                        IconButton(
                            onClick = onClearLogs,
                            enabled = state.logs.isNotEmpty(),
                            modifier = Modifier.testTag("clear_logs_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = "مسح السجل",
                                tint = if (state.logs.isNotEmpty()) InkSecondary else InkMuted,
                            )
                        }
                    },
                )
            }

            if (state.logs.isEmpty()) {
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
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Terminal, contentDescription = null, tint = InkMuted)
                            Text(
                                text = "لا توجد أحداث حالياً",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary,
                            )
                        }
                    }
                }
            } else {
                items(state.logs.take(25), key = { it.id }) { entry ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (entry.isError) CoralAlert.copy(alpha = 0.08f) else CockpitCard,
                        border = BorderStroke(
                            1.dp,
                            if (entry.isError) CoralAlert.copy(alpha = 0.35f) else CockpitOutline,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                LtrMonoText(
                                    text = "[${entry.tag}]",
                                    color = if (entry.isError) CoralAlert else CyanPulse,
                                    fontSizeSp = 11f,
                                )
                                LtrMonoText(
                                    text = entry.timestamp,
                                    color = InkMuted,
                                    fontSizeSp = 10.5f,
                                )
                            }
                            Text(
                                text = entry.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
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
private fun MetricMiniTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = ObsidianCanvas.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, CockpitOutline),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = InkMuted,
            )
            LtrMonoText(
                text = value,
                color = MaterialTheme.colorScheme.onSurface,
                fontSizeSp = 13f,
            )
        }
    }
}

@Composable
private fun CapabilityRow(
    label: String,
    supported: Boolean,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = if (supported) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = if (supported) EmeraldSignal else InkMuted,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = if (supported) "مدعوم" else "غير متاح",
                style = MaterialTheme.typography.labelMedium,
                color = if (supported) EmeraldSignal else InkMuted,
            )
        }
    }
}
