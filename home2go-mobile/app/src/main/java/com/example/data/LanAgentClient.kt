package com.example.data

import com.example.model.ConnectedDeviceItem
import com.example.model.NetworkStatusData
import com.example.model.RemoteTunnelState
import com.example.model.SpeedTestData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.Locale
import java.util.concurrent.TimeUnit

data class StatusResponsePayload(
    val status: NetworkStatusData,
    val nodeId: String?,
    val downloadMbps: Float?,
    val uploadMbps: Float?,
    val downloadLabel: String?,
    val uploadLabel: String?,
    val devices: List<ConnectedDeviceItem>?,
    val tunnel: RemoteTunnelState?
)

data class DeviceScanPayload(
    val subnet: String?,
    val devices: List<ConnectedDeviceItem>
)

class LanAgentClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(5, TimeUnit.SECONDS)
        .build(),
    private val speedTestClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(28, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()
) {

    fun normalizeBaseUrl(rawInput: String): String {
        val trimmed = rawInput.trim().trimEnd('/')
        if (trimmed.isEmpty()) return ""
        return if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "http://$trimmed"
        }
    }

    suspend fun pairAndConnect(
        baseUrl: String,
        pairingCode: String,
        syncTimestamp: String,
        currentAutoReconnect: Boolean
    ): Result<StatusResponsePayload> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBase = normalizeBaseUrl(baseUrl)
            if (cleanBase.isEmpty()) throw IOException("Missing Windows Agent URL")

            val pairPayload = JSONObject()
                .put("code", pairingCode)
                .put("pairingCode", pairingCode)
                .put("client", "HOME2GO Mobile Android")
                .toString()

            val pairRequest = Request.Builder()
                .url("$cleanBase/pair")
                .post(pairPayload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .header("Accept", "application/json")
                .header("X-Pairing-Code", pairingCode)
                .build()

            val pairStart = System.nanoTime()
            httpClient.newCall(pairRequest).execute().use { pairResp ->
                val pairElapsedMs = ((System.nanoTime() - pairStart) / 1_000_000L).coerceAtLeast(1L)
                when {
                    pairResp.isSuccessful -> {
                        val body = pairResp.body?.string()?.trim().orEmpty()
                        val pairNodeId = runCatching {
                            if (body.startsWith("{")) extractNodeId(JSONObject(body)) else null
                        }.getOrNull()

                        val statusAttempt = runCatching {
                            executeStatusGet(cleanBase, pairingCode, syncTimestamp, currentAutoReconnect)
                        }
                        statusAttempt.map { payload ->
                            if (payload.nodeId.isNullOrBlank() && !pairNodeId.isNullOrBlank()) {
                                payload.copy(nodeId = pairNodeId)
                            } else {
                                payload
                            }
                        }.getOrElse {
                            if (body.startsWith("{")) {
                                parseStatusJson(body, pairElapsedMs, syncTimestamp, currentAutoReconnect)
                            } else {
                                StatusResponsePayload(
                                    status = NetworkStatusData(
                                        isConnected = true,
                                        agentState = "Connected",
                                        latencyMs = "$pairElapsedMs ms",
                                        lastSyncTime = syncTimestamp
                                    ),
                                    nodeId = pairNodeId,
                                    downloadMbps = null,
                                    uploadMbps = null,
                                    downloadLabel = null,
                                    uploadLabel = null,
                                    devices = null,
                                    tunnel = null
                                )
                            }
                        }
                    }
                    pairResp.code == 404 || pairResp.code == 405 -> {
                        executeStatusGet(cleanBase, pairingCode, syncTimestamp, currentAutoReconnect)
                    }
                    else -> {
                        val errBody = pairResp.body?.string()?.trim().orEmpty()
                        val serverMsg = extractErrorMessage(errBody)
                        throw IOException(
                            if (serverMsg != null) "HTTP ${pairResp.code}: $serverMsg" else "HTTP ${pairResp.code}"
                        )
                    }
                }
            }
        }
    }

    suspend fun fetchStatus(
        baseUrl: String,
        pairingCode: String,
        syncTimestamp: String,
        currentAutoReconnect: Boolean
    ): Result<StatusResponsePayload> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBase = normalizeBaseUrl(baseUrl)
            if (cleanBase.isEmpty()) throw IOException("Missing Windows Agent URL")
            executeStatusGet(cleanBase, pairingCode, syncTimestamp, currentAutoReconnect)
        }
    }

    suspend fun runSpeedTest(
        baseUrl: String,
        pairingCode: String,
        timestamp: String
    ): Result<SpeedTestData> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBase = normalizeBaseUrl(baseUrl)
            if (cleanBase.isEmpty()) throw IOException("Missing Windows Agent URL")

            val postResult = trySpeedEndpoint("$cleanBase/speedtest", true, pairingCode, timestamp)
            if (postResult != null) return@runCatching postResult

            val getResult = trySpeedEndpoint("$cleanBase/speedtest", false, pairingCode, timestamp)
            if (getResult != null) return@runCatching getResult

            // Fallback to /status if /speedtest is not exposed on the agent; measure real RTT & jitter.
            val samples = mutableListOf<Long>()
            var lastJson: JSONObject? = null
            repeat(3) {
                val reqBuilder = Request.Builder()
                    .url("$cleanBase/status")
                    .get()
                    .header("Accept", "application/json")
                if (pairingCode.isNotBlank()) reqBuilder.header("X-Pairing-Code", pairingCode)

                val start = System.nanoTime()
                speedTestClient.newCall(reqBuilder.build()).execute().use { resp ->
                    val elapsed = ((System.nanoTime() - start) / 1_000_000L).coerceAtLeast(1L)
                    if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
                    val body = resp.body?.string()?.trim().orEmpty()
                    if (body.startsWith("{")) lastJson = runCatching { JSONObject(body) }.getOrNull()
                    samples.add(elapsed)
                }
            }

            val avgLatency = samples.average().toLong().coerceAtLeast(1L)
            val jitter = if (samples.size >= 2) {
                samples.zipWithNext { a, b -> kotlin.math.abs(a - b) }.average().toLong()
            } else null

            val dlVal = lastJson?.let { parseNumericField(it, listOf("downloadMbps", "download", "downMbps")) }
            val ulVal = lastJson?.let { parseNumericField(it, listOf("uploadMbps", "upload", "upMbps")) }

            SpeedTestData(
                hasRun = true,
                downloadMbpsValue = dlVal,
                uploadMbpsValue = ulVal,
                downloadMbpsLabel = dlVal?.let { formatMbps(it) }
                    ?: lastJson?.let { parseUnitField(it, listOf("downloadMbps", "download", "downMbps"), "Mbps") },
                uploadMbpsLabel = ulVal?.let { formatMbps(it) }
                    ?: lastJson?.let { parseUnitField(it, listOf("uploadMbps", "upload", "upMbps"), "Mbps") },
                latencyMs = "$avgLatency ms",
                jitterMs = lastJson?.let { parseUnitField(it, listOf("jitterMs", "jitter"), "ms") }
                    ?: jitter?.let { "$it ms" },
                isp = lastJson?.optStringNonBlank("isp"),
                server = lastJson?.optStringNonBlank("server") ?: lastJson?.optStringNonBlank("testServer"),
                lastTestedAt = timestamp,
                errorDetail = null
            )
        }
    }

    suspend fun scanDevices(
        baseUrl: String,
        pairingCode: String
    ): Result<DeviceScanPayload> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBase = normalizeBaseUrl(baseUrl)
            if (cleanBase.isEmpty()) throw IOException("Missing Windows Agent URL")

            val endpoints = listOf("$cleanBase/devices", "$cleanBase/scan", "$cleanBase/status")
            var lastHttpError: String? = null

            for (endpoint in endpoints) {
                val reqBuilder = Request.Builder()
                    .url(endpoint)
                    .get()
                    .header("Accept", "application/json")
                if (pairingCode.isNotBlank()) reqBuilder.header("X-Pairing-Code", pairingCode)

                httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                    when {
                        resp.isSuccessful -> {
                            val body = resp.body?.string()?.trim().orEmpty()
                            if (body.isEmpty()) return@runCatching DeviceScanPayload(null, emptyList())
                            return@runCatching parseDevicesPayload(body)
                        }
                        resp.code == 404 || resp.code == 405 -> {
                            lastHttpError = "HTTP ${resp.code}"
                        }
                        else -> throw IOException("HTTP ${resp.code}")
                    }
                }
            }
            throw IOException(lastHttpError ?: "No device scan endpoint available")
        }
    }

    suspend fun fetchTunnelStatus(
        baseUrl: String,
        pairingCode: String,
        syncTimestamp: String,
        currentAutoReconnect: Boolean
    ): Result<RemoteTunnelState> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBase = normalizeBaseUrl(baseUrl)
            if (cleanBase.isEmpty()) throw IOException("Missing Windows Agent URL")

            val endpoints = listOf("$cleanBase/tunnel", "$cleanBase/remote", "$cleanBase/status")
            var lastError: String? = null

            for (endpoint in endpoints) {
                val reqBuilder = Request.Builder()
                    .url(endpoint)
                    .get()
                    .header("Accept", "application/json")
                if (pairingCode.isNotBlank()) reqBuilder.header("X-Pairing-Code", pairingCode)

                httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                    when {
                        resp.isSuccessful -> {
                            val body = resp.body?.string()?.trim().orEmpty()
                            if (body.startsWith("{")) {
                                val json = JSONObject(body)
                                val parsed = parseTunnelFromJson(json, syncTimestamp, currentAutoReconnect)
                                if (parsed != null) return@runCatching parsed
                                return@runCatching RemoteTunnelState(
                                    isSynced = true,
                                    status = json.optStringNonBlank("tunnelStatus")
                                        ?: json.optStringNonBlank("status"),
                                    relayHost = json.optStringNonBlank("relayHost"),
                                    tunnelPort = json.optStringOrInt("tunnelPort"),
                                    autoReconnect = currentAutoReconnect,
                                    lastSyncedAt = syncTimestamp
                                )
                            }
                        }
                        resp.code == 404 || resp.code == 405 -> {
                            lastError = "HTTP ${resp.code}"
                        }
                        else -> throw IOException("HTTP ${resp.code}")
                    }
                }
            }
            throw IOException(lastError ?: "Tunnel endpoint unavailable")
        }
    }

    private fun trySpeedEndpoint(
        url: String,
        usePost: Boolean,
        pairingCode: String,
        timestamp: String
    ): SpeedTestData? {
        val builder = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
        if (pairingCode.isNotBlank()) builder.header("X-Pairing-Code", pairingCode)
        if (usePost) {
            builder.post("{}".toRequestBody("application/json; charset=utf-8".toMediaType()))
        } else {
            builder.get()
        }

        val start = System.nanoTime()
        speedTestClient.newCall(builder.build()).execute().use { resp ->
            val elapsedMs = ((System.nanoTime() - start) / 1_000_000L).coerceAtLeast(1L)
            if (resp.code == 404 || resp.code == 405) return null
            if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
            val body = resp.body?.string()?.trim().orEmpty()
            if (!body.startsWith("{")) {
                return SpeedTestData(
                    hasRun = true,
                    latencyMs = "$elapsedMs ms",
                    lastTestedAt = timestamp
                )
            }
            val json = JSONObject(body)
            val dlVal = parseNumericField(json, listOf("downloadMbps", "download", "downMbps"))
            val ulVal = parseNumericField(json, listOf("uploadMbps", "upload", "upMbps"))
            val dlLabel = dlVal?.let { formatMbps(it) }
                ?: parseUnitField(json, listOf("downloadMbps", "download", "downMbps"), "Mbps")
            val ulLabel = ulVal?.let { formatMbps(it) }
                ?: parseUnitField(json, listOf("uploadMbps", "upload", "upMbps"), "Mbps")
            val latency = parseUnitField(json, listOf("latencyMs", "latency", "pingMs", "ping"), "ms")
                ?: "$elapsedMs ms"
            val jitter = parseUnitField(json, listOf("jitterMs", "jitter"), "ms")
            val isp = json.optStringNonBlank("isp")
            val server = json.optStringNonBlank("server")
                ?: json.optStringNonBlank("testServer")
                ?: json.optStringNonBlank("serverName")

            return SpeedTestData(
                hasRun = true,
                downloadMbpsValue = dlVal,
                uploadMbpsValue = ulVal,
                downloadMbpsLabel = dlLabel,
                uploadMbpsLabel = ulLabel,
                latencyMs = latency,
                jitterMs = jitter,
                isp = isp,
                server = server,
                lastTestedAt = timestamp
            )
        }
    }

    private fun executeStatusGet(
        cleanBase: String,
        pairingCode: String,
        syncTimestamp: String,
        currentAutoReconnect: Boolean
    ): StatusResponsePayload {
        val url = if (pairingCode.isNotBlank()) "$cleanBase/status?code=$pairingCode" else "$cleanBase/status"
        val reqBuilder = Request.Builder()
            .url(url)
            .get()
            .header("Accept", "application/json")
        if (pairingCode.isNotBlank()) reqBuilder.header("X-Pairing-Code", pairingCode)

        val startNanos = System.nanoTime()
        httpClient.newCall(reqBuilder.build()).execute().use { response ->
            val elapsedMs = ((System.nanoTime() - startNanos) / 1_000_000L).coerceAtLeast(1L)
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            val bodyString = response.body?.string()?.trim()
            if (bodyString.isNullOrEmpty()) throw IOException("Empty response body")
            return parseStatusJson(bodyString, elapsedMs, syncTimestamp, currentAutoReconnect)
        }
    }

    private fun parseStatusJson(
        rawJson: String,
        measuredLatencyMs: Long,
        syncTimestamp: String,
        currentAutoReconnect: Boolean
    ): StatusResponsePayload {
        val json = JSONObject(rawJson)
        val state = json.optStringNonBlank("agentState")
            ?: json.optStringNonBlank("status")
            ?: json.optStringNonBlank("internetStatus")
            ?: "Online"
        val agentName = json.optStringNonBlank("agent")
            ?: json.optStringNonBlank("agentName")
            ?: json.optStringNonBlank("pcName")
            ?: json.optStringNonBlank("hostName")
        val localIp = json.optStringNonBlank("localIp")
            ?: json.optStringNonBlank("ip")
            ?: json.optStringNonBlank("lanIp")
        val gateway = json.optStringNonBlank("gateway")
        val dns = json.optStringNonBlank("dns")
            ?: json.optStringNonBlank("dnsServer")
            ?: json.optJSONArray("dnsServers")?.optString(0)?.takeIf { it.isNotBlank() }
        val subnet = json.optStringNonBlank("subnet") ?: json.optStringNonBlank("cidr")
        val wifiSignal = parseNumericField(json, listOf("wifiSignal", "wifiSignalPercent", "signalPercent", "signal"))
            ?.toInt()?.coerceIn(0, 100)
        val wifiBand = json.optStringNonBlank("wifiBand") ?: json.optStringNonBlank("band")
        val latency = parseUnitField(json, listOf("latencyMs", "latency", "pingMs"), "ms")
            ?: "$measuredLatencyMs ms"

        val dlVal = parseNumericField(json, listOf("downloadMbps", "download", "downMbps"))
        val ulVal = parseNumericField(json, listOf("uploadMbps", "upload", "upMbps"))
        val dlLabel = dlVal?.let { formatMbps(it) }
            ?: parseUnitField(json, listOf("downloadMbps", "download", "downMbps"), "Mbps")
        val ulLabel = ulVal?.let { formatMbps(it) }
            ?: parseUnitField(json, listOf("uploadMbps", "upload", "upMbps"), "Mbps")

        val devices = if (json.has("devices") && !json.isNull("devices")) {
            parseDevicesArray(json.optJSONArray("devices"))
        } else {
            null
        }
        val tunnel = parseTunnelFromJson(json, syncTimestamp, currentAutoReconnect)
        val nodeId = extractNodeId(json)

        return StatusResponsePayload(
            status = NetworkStatusData(
                isConnected = true,
                agentState = state,
                agentName = agentName,
                localIp = localIp,
                gateway = gateway,
                dns = dns,
                subnet = subnet,
                wifiSignalPercent = wifiSignal,
                wifiBand = wifiBand,
                latencyMs = latency,
                lastSyncTime = syncTimestamp
            ),
            nodeId = nodeId,
            downloadMbps = dlVal,
            uploadMbps = ulVal,
            downloadLabel = dlLabel,
            uploadLabel = ulLabel,
            devices = devices,
            tunnel = tunnel
        )
    }

    private fun parseTunnelFromJson(
        json: JSONObject,
        syncTimestamp: String,
        currentAutoReconnect: Boolean
    ): RemoteTunnelState? {
        val tunnelObj = json.optJSONObject("tunnel") ?: json.optJSONObject("remoteAccess")
        val source = tunnelObj ?: json
        val status = source.optStringNonBlank("tunnelStatus")
            ?: if (tunnelObj != null) source.optStringNonBlank("status") else null
        val relayHost = source.optStringNonBlank("relayHost")
            ?: source.optStringNonBlank("relay")
            ?: if (tunnelObj != null) source.optStringNonBlank("host") else null
        val tunnelPort = source.optStringOrInt("tunnelPort")
            ?: if (tunnelObj != null) source.optStringOrInt("port") else null

        if (status == null && relayHost == null && tunnelPort == null) return null

        val autoRec = if (source.has("autoReconnect") && !source.isNull("autoReconnect")) {
            source.optBoolean("autoReconnect", currentAutoReconnect)
        } else {
            currentAutoReconnect
        }

        return RemoteTunnelState(
            isSynced = true,
            status = status,
            relayHost = relayHost,
            tunnelPort = tunnelPort,
            autoReconnect = autoRec,
            lastSyncedAt = syncTimestamp,
            errorDetail = null
        )
    }

    private fun extractNodeId(json: JSONObject): String? {
        return json.optStringNonBlank("nodeId")
            ?: json.optStringNonBlank("agentNodeId")
            ?: json.optStringNonBlank("agentId")
            ?: json.optStringNonBlank("machineId")
    }

    private fun parseDevicesPayload(rawBody: String): DeviceScanPayload {
        return when {
            rawBody.startsWith("[") -> DeviceScanPayload(null, parseDevicesArray(JSONArray(rawBody)))
            rawBody.startsWith("{") -> {
                val obj = JSONObject(rawBody)
                val subnet = obj.optStringNonBlank("subnet") ?: obj.optStringNonBlank("cidr")
                val array = obj.optJSONArray("devices")
                    ?: obj.optJSONArray("clients")
                    ?: obj.optJSONArray("hosts")
                    ?: obj.optJSONArray("items")
                DeviceScanPayload(subnet, parseDevicesArray(array))
            }
            else -> DeviceScanPayload(null, emptyList())
        }
    }

    private fun parseDevicesArray(array: JSONArray?): List<ConnectedDeviceItem> {
        if (array == null) return emptyList()
        val result = ArrayList<ConnectedDeviceItem>(array.length())
        for (i in 0 until array.length()) {
            when (val item = array.opt(i)) {
                is JSONObject -> {
                    val ip = item.optStringNonBlank("ipAddress")
                        ?: item.optStringNonBlank("ip")
                        ?: item.optStringNonBlank("address")
                        ?: ""
                    val hostname = item.optStringNonBlank("hostname")
                        ?: item.optStringNonBlank("hostName")
                        ?: item.optStringNonBlank("name")
                        ?: ip
                    if (hostname.isBlank() && ip.isBlank()) continue
                    val id = item.optStringNonBlank("id") ?: "device_${i}_$ip"
                    val mac = item.optStringNonBlank("macAddress") ?: item.optStringNonBlank("mac")
                    val ping = parseUnitField(item, listOf("pingMs", "ping", "latencyMs", "latency"), "ms")
                    val role = item.optStringNonBlank("role") ?: item.optStringNonBlank("deviceRole")
                        ?: item.optStringNonBlank("type")
                    result.add(
                        ConnectedDeviceItem(
                            id = id,
                            hostname = hostname,
                            ipAddress = ip,
                            macAddress = mac,
                            pingMs = ping,
                            role = role
                        )
                    )
                }
                is String -> {
                    val trimmed = item.trim()
                    if (trimmed.isNotEmpty()) {
                        result.add(
                            ConnectedDeviceItem(
                                id = "device_${i}_$trimmed",
                                hostname = trimmed,
                                ipAddress = trimmed
                            )
                        )
                    }
                }
            }
        }
        return result
    }

    private fun parseNumericField(json: JSONObject, keys: List<String>): Float? {
        for (key in keys) {
            if (!json.has(key) || json.isNull(key)) continue
            when (val raw = json.opt(key)) {
                is Number -> return raw.toFloat()
                is String -> {
                    val cleaned = raw.trim().replace(Regex("[^0-9.]"), "")
                    cleaned.toFloatOrNull()?.let { return it }
                }
            }
        }
        return null
    }

    private fun parseUnitField(json: JSONObject, keys: List<String>, unit: String): String? {
        for (key in keys) {
            if (!json.has(key) || json.isNull(key)) continue
            val raw = json.opt(key) ?: continue
            val formatted = when (raw) {
                is Number -> {
                    val d = raw.toDouble()
                    if (d % 1.0 == 0.0) "${d.toLong()} $unit" else String.format(Locale.US, "%.1f %s", d, unit)
                }
                is String -> raw.trim().takeIf { it.isNotEmpty() }?.let { s ->
                    if (s.all { it.isDigit() || it == '.' }) "$s $unit" else s
                }
                else -> raw.toString().trim().takeIf { it.isNotEmpty() }
            }
            if (formatted != null) return formatted
        }
        return null
    }

    private fun formatMbps(value: Float): String =
        if (value % 1f == 0f) "${value.toInt()} Mbps" else String.format(Locale.US, "%.1f Mbps", value)

    private fun extractErrorMessage(body: String): String? {
        if (!body.startsWith("{")) return body.take(120).takeIf { it.isNotBlank() }
        return runCatching {
            val obj = JSONObject(body)
            obj.optStringNonBlank("error") ?: obj.optStringNonBlank("message")
        }.getOrNull()
    }

    private fun JSONObject.optStringNonBlank(key: String): String? {
        if (!has(key) || isNull(key)) return null
        return optString(key, "").trim().takeIf { it.isNotEmpty() }
    }

    private fun JSONObject.optStringOrInt(key: String): String? {
        if (!has(key) || isNull(key)) return null
        return when (val v = opt(key)) {
            is Number -> v.toInt().toString()
            is String -> v.trim().takeIf { it.isNotEmpty() }
            else -> null
        }
    }
}
