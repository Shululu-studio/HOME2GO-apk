package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.model.AppScreen
import com.example.model.Home2GoUiState
import com.example.ui.components.Home2GoNavRail
import com.example.ui.components.Home2GoPillBottomBar
import com.example.ui.components.Home2GoTopHeader
import com.example.ui.screens.DevicesSection
import com.example.ui.screens.OverviewSection
import com.example.ui.screens.PairingSection
import com.example.ui.screens.SettingsSection
import com.example.ui.screens.SpeedTestSection
import com.example.ui.theme.Home2GoTokens
import kotlinx.coroutines.launch

@Composable
fun Home2GoScreen(
    uiState: Home2GoUiState,
    onNavigate: (AppScreen) -> Unit,
    onNavigateBack: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onUrlChange: (String) -> Unit,
    onClearUrl: () -> Unit,
    onPairingCodeChange: (String) -> Unit,
    onImportQrPayload: (String) -> Unit,
    onPairAndConnect: () -> Unit,
    onClearPairing: () -> Unit,
    onRefreshStatus: () -> Unit,
    onRunSpeedTest: () -> Unit,
    onScanDevices: () -> Unit,
    onToggleAutoReconnect: (Boolean) -> Unit,
    onSyncTunnel: () -> Unit,
    onClearNotifications: () -> Unit,
    modifier: Modifier = Modifier
) {
    val copy = rememberLocalizedCopy(uiState.language)
    val tokens = Home2GoTokens.colors
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current

    BackHandler(enabled = uiState.currentScreen != AppScreen.OVERVIEW) {
        onNavigateBack()
    }

    val handleCopyAddress: (String) -> Unit = { address ->
        clipboardManager.setText(AnnotatedString(address))
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = String.format(copy.copiedMsgTemplate, address)
            )
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 720.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                Home2GoTopHeader(
                    isConnected = uiState.networkStatus.isConnected,
                    isRefreshing = uiState.isRefreshingStatus || uiState.isConnecting,
                    selectedLanguage = uiState.language,
                    copy = copy,
                    onRefresh = onRefreshStatus,
                    onSelectLanguage = onSelectLanguage
                )
            },
            bottomBar = {
                if (!isWideScreen) {
                    Home2GoPillBottomBar(
                        currentScreen = uiState.currentScreen,
                        copy = copy,
                        onSelectScreen = onNavigate
                    )
                }
            },
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        shape = RoundedCornerShape(10.dp),
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = tokens.textPrimary
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isWideScreen) {
                    Home2GoNavRail(
                        currentScreen = uiState.currentScreen,
                        copy = copy,
                        onSelectScreen = onNavigate
                    )
                    VerticalDivider(
                        color = tokens.border,
                        thickness = 1.dp,
                        modifier = Modifier.fillMaxHeight()
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .widthIn(max = 680.dp)
                            .fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        item(key = uiState.currentScreen.name) {
                            when (uiState.currentScreen) {
                                AppScreen.OVERVIEW -> OverviewSection(
                                    agentConfig = uiState.agentConfig,
                                    networkStatus = uiState.networkStatus,
                                    speedTest = uiState.speedTest,
                                    isRefreshing = uiState.isRefreshingStatus,
                                    feedback = uiState.feedback,
                                    copy = copy,
                                    onRefreshStatus = onRefreshStatus,
                                    onOpenPairing = { onNavigate(AppScreen.PAIRING) }
                                )

                                AppScreen.SPEED -> SpeedTestSection(
                                    speedTest = uiState.speedTest,
                                    isRunning = uiState.isRunningSpeedTest,
                                    copy = copy,
                                    onRunSpeedTest = onRunSpeedTest
                                )

                                AppScreen.DEVICES -> DevicesSection(
                                    isPaired = uiState.agentConfig.isPaired,
                                    gatewayIp = uiState.networkStatus.gateway,
                                    localAgentIp = uiState.networkStatus.localIp,
                                    scanState = uiState.devicesScan,
                                    copy = copy,
                                    onScanDevices = onScanDevices,
                                    onCopyAddress = handleCopyAddress
                                )

                                AppScreen.PAIRING -> PairingSection(
                                    urlInput = uiState.urlInput,
                                    pairingCodeInput = uiState.pairingCodeInput,
                                    agentConfig = uiState.agentConfig,
                                    isConnecting = uiState.isConnecting,
                                    feedback = uiState.feedback,
                                    copy = copy,
                                    onUrlChange = onUrlChange,
                                    onClearUrl = onClearUrl,
                                    onPairingCodeChange = onPairingCodeChange,
                                    onImportQrPayload = onImportQrPayload,
                                    onPairAndConnect = onPairAndConnect,
                                    onClearPairing = onClearPairing
                                )

                                AppScreen.SETTINGS -> SettingsSection(
                                    tunnel = uiState.remoteTunnel,
                                    isSyncingTunnel = uiState.isSyncingTunnel,
                                    notifications = uiState.notifications,
                                    copy = copy,
                                    onToggleAutoReconnect = onToggleAutoReconnect,
                                    onSyncTunnel = onSyncTunnel,
                                    onClearNotifications = onClearNotifications
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
