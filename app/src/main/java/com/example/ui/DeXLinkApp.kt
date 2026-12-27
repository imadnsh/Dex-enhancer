package com.example.ui

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.AppDestination
import com.example.ui.screens.DevicesScreen
import com.example.ui.screens.DiagnosticsScreen
import com.example.ui.screens.HubScreen
import com.example.ui.screens.OptimizationScreen
import com.example.ui.theme.CockpitSurface
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.InkMuted
import com.example.ui.theme.ObsidianCanvas

@Composable
fun DeXLinkApp(
    viewModel: DeXLinkViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var currentDestination by rememberSaveable { mutableStateOf(AppDestination.HUB) }
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { resultMap ->
        val allGranted = resultMap.values.isNotEmpty() && resultMap.values.all { it }
        viewModel.onPermissionResult(allGranted)
    }

    // Refresh permission & radio state whenever user returns from Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissionAndDiagnostics()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Keep screen on while enabled
    LaunchedEffect(state.keepScreenOn) {
        val window = (context as? Activity)?.window ?: return@LaunchedEffect
        if (state.keepScreenOn) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Snackbar feedback stream
    LaunchedEffect(Unit) {
        viewModel.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Handle Back gesture cleanly when on secondary tabs
    BackHandler(enabled = currentDestination != AppDestination.HUB) {
        currentDestination = AppDestination.HUB
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianCanvas),
        ) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = ObsidianCanvas,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = CockpitSurface,
                            tonalElevation = 0.dp,
                        ) {
                            AppDestination.entries.forEach { dest ->
                                val selected = currentDestination == dest
                                val icon = when (dest) {
                                    AppDestination.HUB -> if (selected) Icons.Rounded.Home else Icons.Outlined.Home
                                    AppDestination.DEVICES -> if (selected) Icons.Rounded.Devices else Icons.Outlined.Devices
                                    AppDestination.DIAGNOSTICS -> if (selected) Icons.Rounded.Speed else Icons.Outlined.Speed
                                    AppDestination.OPTIMIZE -> if (selected) Icons.Rounded.Tune else Icons.Outlined.Tune
                                }
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentDestination = dest },
                                    modifier = Modifier.testTag("nav_${dest.route}"),
                                    icon = { Icon(imageVector = icon, contentDescription = dest.labelAr) },
                                    label = {
                                        Text(
                                            text = dest.labelAr,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = CyanPulse,
                                        selectedTextColor = CyanPulse,
                                        indicatorColor = CyanContainer,
                                        unselectedIconColor = InkMuted,
                                        unselectedTextColor = InkMuted,
                                    ),
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = CockpitSurface,
                        ) {
                            AppDestination.entries.forEach { dest ->
                                val selected = currentDestination == dest
                                val icon = when (dest) {
                                    AppDestination.HUB -> if (selected) Icons.Rounded.Home else Icons.Outlined.Home
                                    AppDestination.DEVICES -> if (selected) Icons.Rounded.Devices else Icons.Outlined.Devices
                                    AppDestination.DIAGNOSTICS -> if (selected) Icons.Rounded.Speed else Icons.Outlined.Speed
                                    AppDestination.OPTIMIZE -> if (selected) Icons.Rounded.Tune else Icons.Outlined.Tune
                                }
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentDestination = dest },
                                    modifier = Modifier.testTag("nav_${dest.route}"),
                                    icon = { Icon(imageVector = icon, contentDescription = dest.labelAr) },
                                    label = {
                                        Text(
                                            text = dest.labelAr,
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = CyanPulse,
                                        selectedTextColor = CyanPulse,
                                        indicatorColor = CyanContainer,
                                        unselectedIconColor = InkMuted,
                                        unselectedTextColor = InkMuted,
                                    ),
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        when (currentDestination) {
                            AppDestination.HUB -> HubScreen(
                                state = state,
                                onRequestPermission = {
                                    permissionLauncher.launch(viewModel.requiredPermissions())
                                },
                                onSelectMode = viewModel::selectMode,
                                onTogglePower = {
                                    if (!state.hasPermission) {
                                        permissionLauncher.launch(viewModel.requiredPermissions())
                                    } else {
                                        viewModel.togglePrimaryNetwork()
                                    }
                                },
                                onCopy = viewModel::copyToClipboard,
                                onOpenSmartView = viewModel::openSmartViewOrDeX,
                                onOpenWirelessDeX = viewModel::openWirelessDeX,
                                onOpenBluetooth = viewModel::openBluetoothSettings,
                                onOpenCast = viewModel::openCastSettings,
                                onOpenHotspot = viewModel::openHotspotSettings,
                                onOpenDeveloperOptions = viewModel::openDeveloperOptions,
                                onOpenWifiPanel = viewModel::openWifiPanel,
                                onOpenLocationSettings = viewModel::openLocationSettings,
                                onDismissReadyPrompt = viewModel::dismissReadyPrompt,
                                onEscalateAuto = viewModel::escalateToNextAutoMode,
                                onResetLearnedMode = viewModel::resetLearnedBestMode,
                                onGoToScanner = { currentDestination = AppDestination.DEVICES },
                            )

                            AppDestination.DEVICES -> DevicesScreen(
                                state = state,
                                onStartScan = {
                                    if (!state.hasPermission) {
                                        permissionLauncher.launch(viewModel.requiredPermissions())
                                    } else {
                                        viewModel.startDiscovery()
                                    }
                                },
                                onStopScan = viewModel::stopDiscovery,
                                onConnectPeer = viewModel::connectPeer,
                                onToggleFavorite = viewModel::toggleFavoritePeer,
                                onApplyProfile = { profile ->
                                    viewModel.applyProfile(profile)
                                    currentDestination = AppDestination.HUB
                                },
                                onAddProfile = viewModel::addCustomProfile,
                                onDeleteProfile = viewModel::deleteCustomProfile,
                            )

                            AppDestination.DIAGNOSTICS -> DiagnosticsScreen(
                                state = state,
                                onRefreshDiagnostics = viewModel::refreshPermissionAndDiagnostics,
                                onRunLatencyTest = viewModel::runLatencyProbe,
                                onClearLogs = viewModel::clearLogs,
                            )

                            AppDestination.OPTIMIZE -> OptimizationScreen(
                                state = state,
                                onToggleTip = viewModel::toggleTipChecked,
                                onTriggerAction = viewModel::triggerOptimizationAction,
                                onSetKeepScreenOn = viewModel::setKeepScreenOn,
                                onSetAutoDiscover = viewModel::setAutoDiscoverOnStart,
                                onSetAutoPromptCast = viewModel::setAutoPromptCastWhenReady,
                                onOpenRoutines = viewModel::openSamsungRoutines,
                                onOpenAppSettings = viewModel::openAppSettings,
                            )
                        }
                    }
                }
            }
        }
    }
}
