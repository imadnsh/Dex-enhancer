package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.OptimizationAction
import com.example.model.OptimizationTip
import com.example.ui.DeXLinkUiState
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWave
import com.example.ui.theme.CockpitCard
import com.example.ui.theme.CockpitOutline
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.EmeraldSignal
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.ObsidianCanvas

@Composable
fun OptimizationScreen(
    state: DeXLinkUiState,
    onToggleTip: (String) -> Unit,
    onTriggerAction: (OptimizationAction) -> Unit,
    onSetKeepScreenOn: (Boolean) -> Unit,
    onSetAutoDiscover: (Boolean) -> Unit,
    onSetAutoPromptCast: (Boolean) -> Unit,
    onOpenRoutines: () -> Unit,
    onOpenAppSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tips = state.optimizationTips
    val completedCount = tips.count { state.checkedTipIds.contains(it.id) }
    val progress = if (tips.isNotEmpty()) completedCount.toFloat() / tips.size.toFloat() else 0f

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
            // Progress Hero Card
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
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SectionHeader(
                            title = "خطة تسريع S25 Ultra + Miracast",
                            subtitle = "نفّذ هذه الخطوات مرة واحدة للتخلص من البطء والتقطيع",
                            trailing = {
                                StatusPill(
                                    text = "$completedCount / ${tips.size}",
                                    accentColor = if (completedCount == tips.size) EmeraldSignal else CyanPulse,
                                )
                            },
                        )
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50)),
                            color = if (completedCount == tips.size) EmeraldSignal else CyanPulse,
                            trackColor = CockpitOutline,
                        )
                    }
                }
            }

            // Checklist Items
            items(tips, key = { it.id }) { tip ->
                val isChecked = state.checkedTipIds.contains(tip.id)
                OptimizationTipCard(
                    tip = tip,
                    isChecked = isChecked,
                    onToggle = { onToggleTip(tip.id) },
                    onAction = { onTriggerAction(tip.actionType) },
                )
            }

            // Samsung Routines Quick Automation Banner
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = CyanPulse.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, CyanPulse.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = CyanPulse,
                            )
                            Text(
                                text = "اتصال تلقائي عند ركوب السيارة (بدون Android Auto)",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Text(
                            text = "في Samsung Modes & Routines:\n• الشرط: اتصال Bluetooth بشاشة السيارة\n• الإجراء: فتح تطبيق ديكس لينك تلقائياً وتفعيل عدم الإزعاج",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary,
                        )
                        OutlinedButton(
                            onClick = onOpenRoutines,
                            border = BorderStroke(1.dp, CyanPulse),
                            modifier = Modifier.testTag("open_routines_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = null,
                                tint = CyanPulse,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("فتح Samsung Routines", color = CyanPulse)
                        }
                    }
                }
            }

            // App Preferences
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
                            title = "إعدادات سلوك التطبيق",
                            subtitle = "تحكم سريع في التشغيل الذكي",
                        )
                        PreferenceSwitchRow(
                            title = "إبقاء الشاشة مضاءة أثناء البث",
                            subtitle = "يمنع انطفاء شاشة الهاتف أثناء ربط Miracast",
                            checked = state.keepScreenOn,
                            onCheckedChange = onSetKeepScreenOn,
                            testTag = "switch_keep_screen_on",
                        )
                        HorizontalDivider(color = CockpitOutline)
                        PreferenceSwitchRow(
                            title = "البحث التلقائي عن الشاشات",
                            subtitle = "يبدأ مسح Wi-Fi Direct تلقائياً فور إنشاء مجموعة 5GHz أو 2.4GHz",
                            checked = state.autoDiscoverOnStart,
                            onCheckedChange = onSetAutoDiscover,
                            testTag = "switch_auto_discover",
                        )
                        HorizontalDivider(color = CockpitOutline)
                        PreferenceSwitchRow(
                            title = "عرض اختصار DeX فور الجاهزية",
                            subtitle = "يظهر زر مباشر لفتح Smart View بمجرد تشغيل الشبكة",
                            checked = state.autoPromptCastWhenReady,
                            onCheckedChange = onSetAutoPromptCast,
                            testTag = "switch_auto_prompt_cast",
                        )
                        HorizontalDivider(color = CockpitOutline)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onOpenAppSettings)
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "إدارة أذونات التطبيق في النظام",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "راجع إذن الأجهزة القريبة في أي وقت",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary,
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = null,
                                tint = InkSecondary,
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
private fun OptimizationTipCard(
    tip: OptimizationTip,
    isChecked: Boolean,
    onToggle: () -> Unit,
    onAction: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (isChecked) EmeraldSignal.copy(alpha = 0.06f) else CockpitCard,
        border = BorderStroke(
            1.dp,
            if (isChecked) EmeraldSignal.copy(alpha = 0.4f) else CockpitOutline,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .testTag("tip_card_${tip.id}")
            .clickable(onClick = onToggle),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = if (isChecked) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (isChecked) EmeraldSignal else InkMuted,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(22.dp),
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = tip.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(6.dp))
                        StatusPill(
                            text = tip.impactLabel,
                            accentColor = if (isChecked) EmeraldSignal else AmberWave,
                        )
                    }
                    Text(
                        text = tip.explanation,
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary,
                    )
                }
            }
            if (tip.actionType != OptimizationAction.NONE && tip.actionLabel.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    OutlinedButton(
                        onClick = onAction,
                        border = BorderStroke(1.dp, CockpitOutline),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = CyanPulse,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(tip.actionLabel, color = CyanPulse)
                    }
                }
            }
        }
    }
}

@Composable
private fun PreferenceSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary,
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianCanvas,
                checkedTrackColor = CyanPulse,
                uncheckedThumbColor = InkSecondary,
                uncheckedTrackColor = CockpitOutline,
            ),
        )
    }
}
