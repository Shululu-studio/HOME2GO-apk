package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.LanAgentClient
import com.example.data.PreferencesRepository
import com.example.ui.Home2GoScreen
import com.example.ui.theme.Home2GoTheme
import com.example.viewmodel.Home2GoViewModel

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        setContent {
            val preferencesRepository = remember { PreferencesRepository(applicationContext) }
            val lanAgentClient = remember { LanAgentClient() }
            val viewModel: Home2GoViewModel = viewModel(
                factory = Home2GoViewModel.factory(
                    preferencesRepository = preferencesRepository,
                    lanAgentClient = lanAgentClient
                )
            )
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            Home2GoTheme {
                Home2GoScreen(
                    uiState = uiState,
                    onNavigate = viewModel::navigateTo,
                    onNavigateBack = viewModel::navigateToOverview,
                    onSelectLanguage = viewModel::selectLanguage,
                    onUrlChange = viewModel::updateUrlInput,
                    onClearUrl = viewModel::clearUrlInput,
                    onPairingCodeChange = viewModel::updatePairingCodeInput,
                    onImportQrPayload = viewModel::importQrSyncPayload,
                    onPairAndConnect = viewModel::pairAndConnect,
                    onClearPairing = viewModel::clearPairing,
                    onRefreshStatus = viewModel::refreshStatus,
                    onRunSpeedTest = viewModel::runSpeedTest,
                    onScanDevices = viewModel::scanDevices,
                    onToggleAutoReconnect = viewModel::toggleAutoReconnect,
                    onSyncTunnel = viewModel::syncTunnelStatus,
                    onClearNotifications = viewModel::clearNotifications
                )
            }
        }
    }
}
