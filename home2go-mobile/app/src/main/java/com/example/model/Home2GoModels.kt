package com.example.model

enum class AppLanguage(val code: String) {
    SW("sw"),
    EN("en");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: SW
    }
}

enum class AppScreen {
    OVERVIEW,
    SPEED,
    DEVICES,
    PAIRING,
    SETTINGS
}

data class AgentConfig(
    val baseUrl: String = "",
    val pairingCode: String = "",
    val isPaired: Boolean = false,
    val nodeId: String? = null
)

data class NetworkStatusData(
    val isConnected: Boolean = false,
    val agentState: String? = null,
    val agentName: String? = null,
    val localIp: String? = null,
    val gateway: String? = null,
    val dns: String? = null,
    val subnet: String? = null,
    val wifiSignalPercent: Int? = null,
    val wifiBand: String? = null,
    val latencyMs: String? = null,
    val lastSyncTime: String? = null
)

data class SpeedSamplePoint(
    val timestamp: String,
    val downloadMbps: Float,
    val uploadMbps: Float
)

data class SpeedTestData(
    val hasRun: Boolean = false,
    val downloadMbpsValue: Float? = null,
    val uploadMbpsValue: Float? = null,
    val downloadMbpsLabel: String? = null,
    val uploadMbpsLabel: String? = null,
    val latencyMs: String? = null,
    val jitterMs: String? = null,
    val isp: String? = null,
    val server: String? = null,
    val lastTestedAt: String? = null,
    val history: List<SpeedSamplePoint> = emptyList(),
    val errorDetail: String? = null
)

data class ConnectedDeviceItem(
    val id: String,
    val hostname: String,
    val ipAddress: String,
    val macAddress: String? = null,
    val pingMs: String? = null,
    val role: String? = null
)

data class DevicesScanState(
    val hasScanned: Boolean = false,
    val isScanning: Boolean = false,
    val subnet: String? = null,
    val devices: List<ConnectedDeviceItem> = emptyList(),
    val lastScannedAt: String? = null,
    val errorDetail: String? = null
)

data class RemoteTunnelState(
    val isSynced: Boolean = false,
    val status: String? = null,
    val relayHost: String? = null,
    val tunnelPort: String? = null,
    val autoReconnect: Boolean = true,
    val lastSyncedAt: String? = null,
    val errorDetail: String? = null
)

enum class EventLevel {
    INFO,
    SUCCESS,
    ERROR
}

data class EventNotificationItem(
    val id: String,
    val title: String,
    val detail: String,
    val timestamp: String,
    val level: EventLevel = EventLevel.INFO
)

sealed interface ConnectionFeedback {
    data object Idle : ConnectionFeedback
    data object MissingUrl : ConnectionFeedback
    data object InvalidPairingCode : ConnectionFeedback
    data object InvalidQrPayload : ConnectionFeedback
    data class Connecting(val targetUrl: String) : ConnectionFeedback
    data class Connected(val endpoint: String) : ConnectionFeedback
    data class Error(val detail: String) : ConnectionFeedback
    data object PairingCleared : ConnectionFeedback
    data object QrPayloadImported : ConnectionFeedback
}

data class Home2GoUiState(
    val currentScreen: AppScreen = AppScreen.OVERVIEW,
    val language: AppLanguage = AppLanguage.SW,
    val urlInput: String = "",
    val pairingCodeInput: String = "",
    val agentConfig: AgentConfig = AgentConfig(),
    val isConnecting: Boolean = false,
    val isRefreshingStatus: Boolean = false,
    val isRunningSpeedTest: Boolean = false,
    val isSyncingTunnel: Boolean = false,
    val networkStatus: NetworkStatusData = NetworkStatusData(),
    val speedTest: SpeedTestData = SpeedTestData(),
    val devicesScan: DevicesScanState = DevicesScanState(),
    val remoteTunnel: RemoteTunnelState = RemoteTunnelState(),
    val notifications: List<EventNotificationItem> = emptyList(),
    val feedback: ConnectionFeedback = ConnectionFeedback.Idle
)
