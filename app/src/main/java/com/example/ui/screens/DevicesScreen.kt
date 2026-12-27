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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ConnectionProfile
import com.example.model.DiscoveredPeer
import com.example.model.NetworkMode
import com.example.ui.DeXLinkUiState
import com.example.ui.components.LtrMonoText
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWave
import com.example.ui.theme.CockpitCard
import com.example.ui.theme.CockpitCardElevated
import com.example.ui.theme.CockpitOutline
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.EmeraldSignal
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.ObsidianCanvas

@Composable
fun DevicesScreen(
    state: DeXLinkUiState,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit,
    onConnectPeer: (DiscoveredPeer) -> Unit,
    onToggleFavorite: (DiscoveredPeer) -> Unit,
    onApplyProfile: (ConnectionProfile) -> Unit,
    onAddProfile: (String, String, NetworkMode) -> Unit,
    onDeleteProfile: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showAddDialog by rememberSaveable { mutableStateOf(false) }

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
            // Live Scanner Header Card
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = CockpitCard,
                    border = BorderStroke(
                        1.dp,
                        if (state.isScanning) CyanPulse.copy(alpha = 0.5f) else CockpitOutline,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Radar,
                                contentDescription = null,
                                tint = if (state.isScanning) CyanPulse else InkSecondary,
                                modifier = Modifier.size(28.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "ماسح شاشات Miracast",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = if (state.isScanning) {
                                        "جارٍ البحث الفعلي عبر Wi-Fi Direct..."
                                    } else {
                                        "شغّل وضع العرض اللاسلكي على الشاشة الصينية ثم ابدأ المسح"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary,
                                )
                            }
                            if (state.isScanning) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.5.dp,
                                    color = CyanPulse,
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = if (state.isScanning) onStopScan else onStartScan,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (state.isScanning) AmberWave else CyanPulse,
                                    contentColor = ObsidianCanvas,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("scan_peers_button"),
                            ) {
                                Icon(
                                    imageVector = if (state.isScanning) Icons.Rounded.Stop else Icons.Rounded.Refresh,
                                    contentDescription = stringResource(R.string.cd_refresh_scan),
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(if (state.isScanning) "إيقاف البحث" else "بحث عن الشاشات")
                            }
                            OutlinedButton(
                                onClick = { showAddDialog = true },
                                border = BorderStroke(1.dp, CockpitOutline),
                                modifier = Modifier.testTag("add_profile_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = CyanPulse,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("ملف جديد", color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
            }

            // Discovered Peers Section
            item {
                SectionHeader(
                    title = "الأجهزة المكتشفة (${state.discoveredPeers.size})",
                    subtitle = "بيانات حقيقية مباشرة من Wi-Fi Direct",
                )
            }

            if (state.discoveredPeers.isEmpty()) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = CockpitCard,
                        border = BorderStroke(1.dp, CockpitOutline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 26.dp, horizontal = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tv,
                                contentDescription = null,
                                tint = InkMuted,
                                modifier = Modifier.size(36.dp),
                            )
                            Text(
                                text = if (state.isScanning) "بانتظار استجابة الشاشة..." else "لم يتم اكتشاف شاشات بعد",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "افتح تطبيق Miracast / EasyConnect / Screen Mirroring في شاشة السيارة ثم اضغط بحث.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary,
                            )
                        }
                    }
                }
            } else {
                items(state.discoveredPeers, key = { it.deviceAddress }) { peer ->
                    val isFav = state.favoriteMacs.contains(peer.deviceAddress)
                    PeerDeviceCard(
                        peer = peer,
                        isFavorite = isFav,
                        onConnect = { onConnectPeer(peer) },
                        onToggleFavorite = { onToggleFavorite(peer) },
                    )
                }
            }

            // Saved Connection Profiles
            item {
                Spacer(Modifier.height(4.dp))
                SectionHeader(
                    title = "ملفات الاتصال المحفوظة",
                    subtitle = "اختر ملفاً لتطبيق الإعداد الأنسب للشاشة فوراً",
                )
            }

            items(state.allProfiles, key = { it.id }) { profile ->
                val isSelected = profile.id == state.selectedProfileId
                ProfileCard(
                    profile = profile,
                    isSelected = isSelected,
                    onSelect = { onApplyProfile(profile) },
                    onDelete = if (!profile.isBuiltIn) {
                        { onDeleteProfile(profile.id) }
                    } else {
                        null
                    },
                )
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    if (showAddDialog) {
        AddProfileDialog(
            onDismiss = { showAddDialog = false },
            onSave = { name, target, mode ->
                onAddProfile(name, target, mode)
                showAddDialog = false
            },
        )
    }
}

@Composable
private fun PeerDeviceCard(
    peer: DiscoveredPeer,
    isFavorite: Boolean,
    onConnect: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    val badgeColor = when (peer.statusCode) {
        0 -> EmeraldSignal
        1 -> AmberWave
        3 -> CyanPulse
        else -> InkSecondary
    }
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = CockpitCard,
        border = BorderStroke(
            1.dp,
            if (peer.statusCode == 0) EmeraldSignal.copy(alpha = 0.5f) else CockpitOutline,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Tv,
                contentDescription = null,
                tint = badgeColor,
                modifier = Modifier.size(26.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = peer.deviceName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                LtrMonoText(
                    text = peer.deviceAddress,
                    color = InkMuted,
                    fontSizeSp = 11.5f,
                )
                Spacer(Modifier.height(4.dp))
                StatusPill(text = peer.statusLabelAr, accentColor = badgeColor)
            }
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.testTag("fav_peer_${peer.deviceAddress}"),
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    contentDescription = stringResource(R.string.cd_favorite_device),
                    tint = if (isFavorite) AmberWave else InkSecondary,
                    modifier = Modifier.size(22.dp),
                )
            }
            Button(
                onClick = onConnect,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CyanPulse,
                    contentColor = ObsidianCanvas,
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Text("ربط")
            }
        }
    }
}

@Composable
private fun ProfileCard(
    profile: ConnectionProfile,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onDelete: (() -> Unit)?,
) {
    val modeColor = when (profile.mode) {
        NetworkMode.AUTO_SMART -> EmeraldSignal
        NetworkMode.P2P_5GHZ -> CyanPulse
        NetworkMode.P2P_24GHZ -> AmberWave
        NetworkMode.LOCAL_HOTSPOT -> EmeraldSignal
    }
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (isSelected) modeColor.copy(alpha = 0.08f) else CockpitCard,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) modeColor else CockpitOutline,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .testTag("profile_card_${profile.id}")
            .clickable(onClick = onSelect),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = if (isSelected) modeColor else InkMuted.copy(alpha = 0.45f),
                modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = profile.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = profile.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary,
                )
                Spacer(Modifier.height(6.dp))
                LtrMonoText(
                    text = profile.mode.shortTitle,
                    color = modeColor,
                    fontSizeSp = 11f,
                )
            }
            if (onDelete != null) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_profile_${profile.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete_profile),
                        tint = InkSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun AddProfileDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, NetworkMode) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var target by rememberSaveable { mutableStateOf("") }
    var selectedMode by rememberSaveable { mutableStateOf(NetworkMode.P2P_5GHZ) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CockpitCardElevated,
        title = {
            Text(
                text = "إضافة ملف شاشة جديد",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم الملف (مثال: شاشة سيارتي)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_name_input"),
                )
                OutlinedTextField(
                    value = target,
                    onValueChange = { target = it },
                    label = { Text("اسم الشاشة الصينية (اختياري)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = "نمط الشبكة المفضل:",
                    style = MaterialTheme.typography.labelMedium,
                    color = InkSecondary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(
                        NetworkMode.P2P_5GHZ,
                        NetworkMode.P2P_24GHZ,
                        NetworkMode.LOCAL_HOTSPOT,
                    ).forEach { mode ->
                        val active = selectedMode == mode
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedMode = mode },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) CyanPulse.copy(alpha = 0.2f) else CockpitCard,
                            border = BorderStroke(1.dp, if (active) CyanPulse else CockpitOutline),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp, horizontal = 4.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                LtrMonoText(
                                    text = mode.shortTitle,
                                    color = if (active) CyanPulse else InkSecondary,
                                    fontSizeSp = 10.5f,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, target, selectedMode) },
                enabled = name.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CyanPulse,
                    contentColor = ObsidianCanvas,
                ),
                modifier = Modifier.testTag("save_profile_confirm"),
            ) {
                Text("حفظ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء", color = InkSecondary)
            }
        },
    )
}
