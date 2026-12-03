package com.example.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.LanAgentClient
import com.example.data.PreferencesRepository
import com.example.model.AgentConfig
import com.example.model.AppLanguage
import com.example.model.AppScreen
import com.example.model.ConnectionFeedback
import com.example.model.DevicesScanState
import com.example.model.EventLevel
import com.example.model.EventNotificationItem
import com.example.model.Home2GoUiState
import com.example.model.NetworkStatusData
import com.example.model.RemoteTunnelState
import com.example.model.SpeedSamplePoint
import com.example.model.SpeedTestData
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class Home2GoViewModel(
    private val preferencesRepository: PreferencesRepository,
    private val lanAgentClient: LanAgentClient
) : ViewModel() {

    private val _uiState = MutableStateFlow(Home2GoUiState())
    val uiState: StateFlow<Home2GoUiState> = _uiState.asStateFlow()

    private var connectionJob: Job? = null
    private var speedJob: Job? = null
    private var scanJob: Job? = null
    private var tunnelJob: Job? = null

    init {
        viewModelScope.launch {
            val stored = preferencesRepository.preferencesFlow.first()
            _uiState.update { current ->
                current.copy(
                    language = stored.language,
                    agentConfig = stored.agentConfig,
                    urlInput = stored.agentConfig.baseUrl,
                    pairingCodeInput = stored.agentConfig.pairingCode,
                    remoteTunnel = current.remoteTunnel.copy(autoReconnect = stored.autoReconnect)
                )
            }
            if (stored.autoReconnect && stored.agentConfig.isPaired && stored.agentConfig.baseUrl.isNotBlank()) {
                refreshStatus()
            }
        }
    }

    fun navigateTo(screen: AppScreen) {
        _uiState.update { it.copy(currentScreen = screen) }
    }

    fun navigateToOverview() {
        _uiState.update { it.copy(currentScreen = AppScreen.OVERVIEW) }
    }

    fun selectLanguage(language: AppLanguage) {
        _uiState.update { it.copy(language = language) }
        viewModelScope.launch {
            preferencesRepository.saveLanguage(language)
        }
    }

    fun updateUrlInput(value: String) {
        _uiState.update { it.copy(urlInput = value) }
    }

    fun clearUrlInput() {
        _uiState.update { it.copy(urlInput = "") }
    }

    fun updatePairingCodeInput(value: String) {
        val digitsOnly = value.filter { it.isDigit() }.take(6)
        _uiState.update { it.copy(pairingCodeInput = digitsOnly) }
    }

    fun importQrSyncPayload(rawPayload: String) {
        val trimmed = rawPayload.trim()
        if (trimmed.isEmpty()) {
            _uiState.update { it.copy(feedback = ConnectionFeedback.InvalidQrPayload) }
            return
        }

        var extractedUrl: String? = null
        var extractedCode: String? = null

        if (trimmed.startsWith("{")) {
            runCatching {
                val obj = JSONObject(trimmed)
                extractedUrl = obj.optString("url").ifBlank {
                    obj.optString("baseUrl").ifBlank { obj.optString("endpoint") }
                }
                extractedCode = obj.optString("code").ifBlank { obj.optString("pairingCode") }
            }
        } else if (trimmed.startsWith("home2go://", ignoreCase = true) || trimmed.contains("?")) {
            runCatching {
                val uri = Uri.parse(trimmed)
                extractedUrl = uri.getQueryParameter("url")
                    ?: uri.getQueryParameter("host")
                    ?: uri.getQueryParameter("endpoint")
                extractedCode = uri.getQueryParameter("code")
                    ?: uri.getQueryParameter("pairingCode")
            }
        } else if (trimmed.contains("|")) {
            val parts = trimmed.split("|")
            if (parts.size >= 2) {
                extractedUrl = parts[0].trim()
                extractedCode = parts[1].trim()
            }
        }

        val cleanUrl = extractedUrl?.let { lanAgentClient.normalizeBaseUrl(it) }.orEmpty()
        val cleanCode = extractedCode?.filter { it.isDigit() }?.take(6).orEmpty()

        if (cleanUrl.isEmpty() && cleanCode.isEmpty()) {
            _uiState.update { it.copy(feedback = ConnectionFeedback.InvalidQrPayload) }
            return
        }

        _uiState.update { state ->
            state.copy(
                urlInput = cleanUrl.ifEmpty { state.urlInput },
                pairingCodeInput = cleanCode.ifEmpty { state.pairingCodeInput },
                feedback = ConnectionFeedback.QrPayloadImported,
                notifications = appendEvent(
                    state.notifications,
                    title = if (state.language == AppLanguage.SW) "Usawazishaji wa QR Umeingizwa" else "QR Sync Payload Imported",
                    detail = cleanUrl.ifEmpty { state.urlInput },
                    level = EventLevel.INFO
                )
            )
        }

        if (cleanUrl.isNotEmpty() && cleanCode.length == 6) {
            pairAndConnect()
        }
    }

    fun pairAndConnect() {
        val current = _uiState.value
        val cleanUrl = lanAgentClient.normalizeBaseUrl(current.urlInput)
        val code = current.pairingCodeInput.trim()

        if (cleanUrl.isEmpty()) {
            _uiState.update { it.copy(feedback = ConnectionFeedback.MissingUrl) }
            return
        }
        if (code.length != 6 || !code.all { it.isDigit() }) {
            _uiState.update { it.copy(feedback = ConnectionFeedback.InvalidPairingCode) }
            return
        }

        connectionJob?.cancel()
        connectionJob = viewModelScope.launch {
            val pendingConfig = AgentConfig(
                baseUrl = cleanUrl,
                pairingCode = code,
                isPaired = false,
                nodeId = current.agentConfig.nodeId
            )
            preferencesRepository.saveAgentConfig(pendingConfig)

            _uiState.update {
                it.copy(
                    urlInput = cleanUrl,
                    agentConfig = pendingConfig,
                    isConnecting = true,
                    feedback = ConnectionFeedback.Connecting(cleanUrl)
                )
            }

            val timestamp = currentTimestamp()
            val result = lanAgentClient.pairAndConnect(
                baseUrl = cleanUrl,
                pairingCode = code,
                syncTimestamp = timestamp,
                currentAutoReconnect = _uiState.value.remoteTunnel.autoReconnect
            )
            result.fold(
                onSuccess = { payload ->
                    val pairedConfig = pendingConfig.copy(
                        isPaired = true,
                        nodeId = payload.nodeId ?: pendingConfig.nodeId
                    )
                    preferencesRepository.saveAgentConfig(pairedConfig)
                    _uiState.update { state ->
                        val updatedSpeed = mergeSpeedMetrics(state.speedTest, payload.downloadMbps, payload.uploadMbps, payload.downloadLabel, payload.uploadLabel, payload.status.latencyMs, timestamp)
                        state.copy(
                            agentConfig = pairedConfig,
                            isConnecting = false,
                            networkStatus = payload.status,
                            speedTest = updatedSpeed,
                            devicesScan = if (payload.devices != null) {
                                state.devicesScan.copy(
                                    hasScanned = true,
                                    subnet = payload.status.subnet ?: state.devicesScan.subnet,
                                    devices = payload.devices,
                                    lastScannedAt = timestamp,
                                    errorDetail = null
                                )
                            } else {
                                state.devicesScan.copy(subnet = payload.status.subnet ?: state.devicesScan.subnet)
                            },
                            remoteTunnel = payload.tunnel ?: state.remoteTunnel,
                            feedback = ConnectionFeedback.Connected(cleanUrl),
                            notifications = appendEvent(
                                state.notifications,
                                title = if (state.language == AppLanguage.SW) "Imeoanishwa na Windows Agent" else "Paired with Windows Agent",
                                detail = "$cleanUrl (${payload.status.latencyMs ?: ""})".trim(),
                                level = EventLevel.SUCCESS
                            )
                        )
                    }
                },
                onFailure = { error ->
                    val detail = error.message?.takeIf { it.isNotBlank() } ?: error.javaClass.simpleName
                    _uiState.update { state ->
                        state.copy(
                            isConnecting = false,
                            networkStatus = state.networkStatus.copy(isConnected = false),
                            feedback = ConnectionFeedback.Error(detail),
                            notifications = appendEvent(
                                state.notifications,
                                title = if (state.language == AppLanguage.SW) "Kuoanisha Kumeshindikana" else "Pairing Failed",
                                detail = "$cleanUrl - $detail",
                                level = EventLevel.ERROR
                            )
                        )
                    }
                }
            )
        }
    }

    fun refreshStatus() {
        val activeUrl = resolveActiveBaseUrl()
        if (activeUrl.isEmpty()) {
            _uiState.update { it.copy(feedback = ConnectionFeedback.MissingUrl) }
            return
        }
        val code = _uiState.value.agentConfig.pairingCode.ifBlank { _uiState.value.pairingCodeInput }

        connectionJob?.cancel()
        connectionJob = viewModelScope.launch {
            _uiState.update { it.copy(isRefreshingStatus = true) }
            val timestamp = currentTimestamp()
            val result = lanAgentClient.fetchStatus(
                baseUrl = activeUrl,
                pairingCode = code,
                syncTimestamp = timestamp,
                currentAutoReconnect = _uiState.value.remoteTunnel.autoReconnect
            )
            result.fold(
                onSuccess = { payload ->
                    val updatedConfig = _uiState.value.agentConfig.copy(
                        nodeId = payload.nodeId ?: _uiState.value.agentConfig.nodeId
                    )
                    if (payload.nodeId != null) preferencesRepository.saveAgentConfig(updatedConfig)

                    _uiState.update { state ->
                        val updatedSpeed = mergeSpeedMetrics(state.speedTest, payload.downloadMbps, payload.uploadMbps, payload.downloadLabel, payload.uploadLabel, payload.status.latencyMs, timestamp)
                        state.copy(
                            agentConfig = updatedConfig,
                            isRefreshingStatus = false,
                            networkStatus = payload.status,
                            speedTest = updatedSpeed,
                            devicesScan = if (payload.devices != null) {
                                state.devicesScan.copy(
                                    hasScanned = true,
                                    subnet = payload.status.subnet ?: state.devicesScan.subnet,
                                    devices = payload.devices,
                                    lastScannedAt = timestamp,
                                    errorDetail = null
                                )
                            } else {
                                state.devicesScan.copy(subnet = payload.status.subnet ?: state.devicesScan.subnet)
                            },
                            remoteTunnel = payload.tunnel ?: state.remoteTunnel,
                            feedback = ConnectionFeedback.Connected(activeUrl),
                            notifications = appendEvent(
                                state.notifications,
                                title = if (state.language == AppLanguage.SW) "Hali Imesasishwa" else "Status Synced",
                                detail = "$activeUrl/status (${payload.status.latencyMs ?: ""})".trim(),
                                level = EventLevel.SUCCESS
                            )
                        )
                    }
                },
                onFailure = { error ->
                    val detail = error.message?.takeIf { it.isNotBlank() } ?: error.javaClass.simpleName
                    _uiState.update { state ->
                        state.copy(
                            isRefreshingStatus = false,
                            networkStatus = state.networkStatus.copy(isConnected = false),
                            feedback = ConnectionFeedback.Error(detail),
                            notifications = appendEvent(
                                state.notifications,
                                title = if (state.language == AppLanguage.SW) "Imeshindwa Kusasisha Hali" else "Status Sync Failed",
                                detail = "$activeUrl/status - $detail",
                                level = EventLevel.ERROR
                            )
                        )
                    }
                }
            )
        }
    }

    fun runSpeedTest() {
        val activeUrl = resolveActiveBaseUrl()
        if (activeUrl.isEmpty()) {
            _uiState.update { state ->
                val detail = if (state.language == AppLanguage.SW) {
                    "Anwani ya Windows Agent haijasanidiwa."
                } else {
                    "Windows Agent URL is not configured."
                }
                state.copy(
                    speedTest = state.speedTest.copy(errorDetail = detail),
                    notifications = appendEvent(
                        state.notifications,
                        title = if (state.language == AppLanguage.SW) "Kipimo cha Kasi" else "Speed Test",
                        detail = detail,
                        level = EventLevel.ERROR
                    )
                )
            }
            return
        }
        val code = _uiState.value.agentConfig.pairingCode.ifBlank { _uiState.value.pairingCodeInput }

        speedJob?.cancel()
        speedJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isRunningSpeedTest = true,
                    speedTest = it.speedTest.copy(errorDetail = null)
                )
            }
            val timestamp = currentTimestamp()
            val result = lanAgentClient.runSpeedTest(activeUrl, code, timestamp)
            result.fold(
                onSuccess = { speedData ->
                    _uiState.update { state ->
                        val nextHistory = if (speedData.downloadMbpsValue != null || speedData.uploadMbpsValue != null) {
                            (state.speedTest.history + SpeedSamplePoint(
                                timestamp = timestamp,
                                downloadMbps = speedData.downloadMbpsValue ?: 0f,
                                uploadMbps = speedData.uploadMbpsValue ?: 0f
                            )).takeLast(12)
                        } else {
                            state.speedTest.history
                        }

                        state.copy(
                            isRunningSpeedTest = false,
                            speedTest = speedData.copy(history = nextHistory),
                            networkStatus = state.networkStatus.copy(
                                isConnected = true,
                                latencyMs = speedData.latencyMs ?: state.networkStatus.latencyMs,
                                lastSyncTime = timestamp
                            ),
                            notifications = appendEvent(
                                state.notifications,
                                title = if (state.language == AppLanguage.SW) "Kipimo cha Kasi Kimekamilika" else "Speed Test Completed",
                                detail = "DL: ${speedData.downloadMbpsLabel ?: "--"} | UL: ${speedData.uploadMbpsLabel ?: "--"} | RTT: ${speedData.latencyMs ?: "--"}",
                                level = EventLevel.SUCCESS
                            )
                        )
                    }
                },
                onFailure = { error ->
                    val detail = error.message?.takeIf { it.isNotBlank() } ?: error.javaClass.simpleName
                    _uiState.update { state ->
                        state.copy(
                            isRunningSpeedTest = false,
                            speedTest = state.speedTest.copy(
                                hasRun = true,
                                lastTestedAt = timestamp,
                                errorDetail = detail
                            ),
                            notifications = appendEvent(
                                state.notifications,
                                title = if (state.language == AppLanguage.SW) "Kipimo cha Kasi Kimeshindikana" else "Speed Test Failed",
                                detail = "$activeUrl - $detail",
                                level = EventLevel.ERROR
                            )
                        )
                    }
                }
            )
        }
    }

    fun scanDevices() {
        val activeUrl = resolveActiveBaseUrl()
        if (activeUrl.isEmpty()) {
            _uiState.update { state ->
                val detail = if (state.language == AppLanguage.SW) {
                    "Anwani ya Windows Agent haijasanidiwa."
                } else {
                    "Windows Agent URL is not configured."
                }
                state.copy(
                    devicesScan = state.devicesScan.copy(isScanning = false, errorDetail = detail),
                    notifications = appendEvent(
                        state.notifications,
                        title = if (state.language == AppLanguage.SW) "Uchanganuzi wa Mtandao" else "Network Scan",
                        detail = detail,
                        level = EventLevel.ERROR
                    )
                )
            }
            return
        }
        val code = _uiState.value.agentConfig.pairingCode.ifBlank { _uiState.value.pairingCodeInput }

        scanJob?.cancel()
        scanJob = viewModelScope.launch {
            _uiState.update {
                it.copy(devicesScan = it.devicesScan.copy(isScanning = true, errorDetail = null))
            }
            val timestamp = currentTimestamp()
            val result = lanAgentClient.scanDevices(activeUrl, code)
            result.fold(
                onSuccess = { scanPayload ->
                    _uiState.update { state ->
                        state.copy(
                            networkStatus = state.networkStatus.copy(
                                isConnected = true,
                                subnet = scanPayload.subnet ?: state.networkStatus.subnet,
                                lastSyncTime = timestamp
                            ),
                            devicesScan = DevicesScanState(
                                hasScanned = true,
                                isScanning = false,
                                subnet = scanPayload.subnet ?: state.networkStatus.subnet ?: state.devicesScan.subnet,
                                devices = scanPayload.devices,
                                lastScannedAt = timestamp,
                                errorDetail = null
                            ),
                            notifications = appendEvent(
                                state.notifications,
                                title = if (state.language == AppLanguage.SW) "Uchanganuzi wa Mtandao Umekamilika" else "Network Scan Completed",
                                detail = if (state.language == AppLanguage.SW) {
                                    "Vifaa vilivyoripotiwa: ${scanPayload.devices.size}"
                                } else {
                                    "Devices reported: ${scanPayload.devices.size}"
                                },
                                level = EventLevel.SUCCESS
                            )
                        )
                    }
                },
                onFailure = { error ->
                    val detail = error.message?.takeIf { it.isNotBlank() } ?: error.javaClass.simpleName
                    _uiState.update { state ->
                        state.copy(
                            devicesScan = state.devicesScan.copy(
                                hasScanned = true,
                                isScanning = false,
                                devices = emptyList(),
                                lastScannedAt = timestamp,
                                errorDetail = detail
                            ),
                            notifications = appendEvent(
                                state.notifications,
                                title = if (state.language == AppLanguage.SW) "Uchanganuzi Umeshindikana" else "Network Scan Failed",
                                detail = "$activeUrl - $detail",
                                level = EventLevel.ERROR
                            )
                        )
                    }
                }
            )
        }
    }

    fun toggleAutoReconnect(enabled: Boolean) {
        _uiState.update { state ->
            state.copy(
                remoteTunnel = state.remoteTunnel.copy(autoReconnect = enabled),
                notifications = appendEvent(
                    state.notifications,
                    title = if (state.language == AppLanguage.SW) "Unganisha Upya Kiotomatiki" else "Auto-Reconnect",
                    detail = if (enabled) "ON" else "OFF",
                    level = EventLevel.INFO
                )
            )
        }
        viewModelScope.launch {
            preferencesRepository.saveAutoReconnect(enabled)
        }
    }

    fun syncTunnelStatus() {
        val activeUrl = resolveActiveBaseUrl()
        if (activeUrl.isEmpty()) {
            _uiState.update { state ->
                val detail = if (state.language == AppLanguage.SW) {
                    "Anwani ya Windows Agent haijasanidiwa."
                } else {
                    "Windows Agent URL is not configured."
                }
                state.copy(remoteTunnel = state.remoteTunnel.copy(errorDetail = detail))
            }
            return
        }
        val code = _uiState.value.agentConfig.pairingCode.ifBlank { _uiState.value.pairingCodeInput }

        tunnelJob?.cancel()
        tunnelJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSyncingTunnel = true,
                    remoteTunnel = it.remoteTunnel.copy(errorDetail = null)
                )
            }
            val timestamp = currentTimestamp()
            val result = lanAgentClient.fetchTunnelStatus(
                baseUrl = activeUrl,
                pairingCode = code,
                syncTimestamp = timestamp,
                currentAutoReconnect = _uiState.value.remoteTunnel.autoReconnect
            )
            result.fold(
                onSuccess = { tunnelState ->
                    _uiState.update { state ->
                        state.copy(
                            isSyncingTunnel = false,
                            remoteTunnel = tunnelState,
                            notifications = appendEvent(
                                state.notifications,
                                title = if (state.language == AppLanguage.SW) "Tunnel Imesawazishwa" else "Tunnel Synced",
                                detail = "${tunnelState.relayHost ?: "--"}:${tunnelState.tunnelPort ?: "--"}",
                                level = EventLevel.SUCCESS
                            )
                        )
                    }
                },
                onFailure = { err ->
                    val detail = err.message?.takeIf { it.isNotBlank() } ?: err.javaClass.simpleName
                    _uiState.update { state ->
                        state.copy(
                            isSyncingTunnel = false,
                            remoteTunnel = state.remoteTunnel.copy(errorDetail = detail),
                            notifications = appendEvent(
                                state.notifications,
                                title = if (state.language == AppLanguage.SW) "Usawazishaji wa Tunnel Umeshindikana" else "Tunnel Sync Failed",
                                detail = detail,
                                level = EventLevel.ERROR
                            )
                        )
                    }
                }
            )
        }
    }

    fun clearPairing() {
        connectionJob?.cancel()
        speedJob?.cancel()
        scanJob?.cancel()
        tunnelJob?.cancel()
        viewModelScope.launch {
            preferencesRepository.clearPairing()
            _uiState.update { state ->
                state.copy(
                    urlInput = "",
                    pairingCodeInput = "",
                    agentConfig = AgentConfig(),
                    isConnecting = false,
                    isRefreshingStatus = false,
                    isRunningSpeedTest = false,
                    isSyncingTunnel = false,
                    networkStatus = NetworkStatusData(),
                    speedTest = SpeedTestData(),
                    devicesScan = DevicesScanState(),
                    remoteTunnel = RemoteTunnelState(autoReconnect = state.remoteTunnel.autoReconnect),
                    feedback = ConnectionFeedback.PairingCleared,
                    notifications = appendEvent(
                        state.notifications,
                        title = if (state.language == AppLanguage.SW) "Kuoanisha Kumefutwa" else "Pairing Cleared",
                        detail = if (state.language == AppLanguage.SW) {
                            "Anwani na msimbo uliohifadhiwa vimeondolewa."
                        } else {
                            "Saved Windows Agent URL and pairing state cleared."
                        },
                        level = EventLevel.INFO
                    )
                )
            }
        }
    }

    fun clearNotifications() {
        _uiState.update { it.copy(notifications = emptyList()) }
    }

    private fun mergeSpeedMetrics(
        existing: SpeedTestData,
        dlVal: Float?,
        ulVal: Float?,
        dlLabel: String?,
        ulLabel: String?,
        latencyMs: String?,
        timestamp: String
    ): SpeedTestData {
        if (dlVal == null && ulVal == null && dlLabel == null && ulLabel == null) {
            return existing
        }
        val nextHistory = if (dlVal != null || ulVal != null) {
            (existing.history + SpeedSamplePoint(
                timestamp = timestamp,
                downloadMbps = dlVal ?: 0f,
                uploadMbps = ulVal ?: 0f
            )).takeLast(12)
        } else {
            existing.history
        }
        return existing.copy(
            hasRun = true,
            downloadMbpsValue = dlVal ?: existing.downloadMbpsValue,
            uploadMbpsValue = ulVal ?: existing.uploadMbpsValue,
            downloadMbpsLabel = dlLabel ?: existing.downloadMbpsLabel,
            uploadMbpsLabel = ulLabel ?: existing.uploadMbpsLabel,
            latencyMs = latencyMs ?: existing.latencyMs,
            lastTestedAt = timestamp,
            history = nextHistory
        )
    }

    private fun resolveActiveBaseUrl(): String {
        val candidate = _uiState.value.agentConfig.baseUrl.ifBlank { _uiState.value.urlInput }
        return lanAgentClient.normalizeBaseUrl(candidate)
    }

    private fun appendEvent(
        existing: List<EventNotificationItem>,
        title: String,
        detail: String,
        level: EventLevel
    ): List<EventNotificationItem> {
        val entry = EventNotificationItem(
            id = UUID.randomUUID().toString(),
            title = title,
            detail = detail,
            timestamp = currentTimestamp(),
            level = level
        )
        return (listOf(entry) + existing).take(40)
    }

    private fun currentTimestamp(): String =
        SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())

    companion object {
        fun factory(
            preferencesRepository: PreferencesRepository,
            lanAgentClient: LanAgentClient = LanAgentClient()
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return Home2GoViewModel(preferencesRepository, lanAgentClient) as T
            }
        }
    }
}
