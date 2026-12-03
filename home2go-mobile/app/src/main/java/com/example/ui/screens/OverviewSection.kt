package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AgentConfig
import com.example.model.ConnectionFeedback
import com.example.model.NetworkStatusData
import com.example.model.SpeedTestData
import com.example.ui.LocalizedCopy
import com.example.ui.formatConnectionFeedback
import com.example.ui.theme.Home2GoTokens
import com.example.ui.theme.MonoCaptionStyle
import com.example.ui.theme.MonoMetricStyle

@Composable
fun OverviewSection(
    agentConfig: AgentConfig,
    networkStatus: NetworkStatusData,
    speedTest: SpeedTestData,
    isRefreshing: Boolean,
    feedback: ConnectionFeedback,
    copy: LocalizedCopy,
    onRefreshStatus: () -> Unit,
    onOpenPairing: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = Home2GoTokens.colors
    val hasConfiguredUrl = agentConfig.baseUrl.isNotBlank()

    val agentStateText = when {
        networkStatus.isConnected && !networkStatus.agentState.isNullOrBlank() -> networkStatus.agentState
        hasConfiguredUrl -> copy.waitingForAgent
        else -> copy.notConnected
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Central Connect / Status Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("overview_status_card"),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, tokens.border)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    text = copy.overviewStatusTitle.uppercase(),
                    style = MaterialTheme.typography.titleSmall,
                    color = tokens.cyan
                )

                Spacer(modifier = Modifier.height(10.dp))

                KeyValueRow(
                    label = copy.lblAgentState,
                    value = agentStateText,
                    valueColor = if (networkStatus.isConnected) tokens.cyan else tokens.textSecondary,
                    modifier = Modifier.testTag("overview_agent_state")
                )
                HorizontalDivider(color = tokens.border, thickness = 1.dp)

                KeyValueRow(
                    label = copy.lblLocalIp,
                    value = networkStatus.localIp ?: copy.noData,
                    useMono = networkStatus.localIp != null,
                    valueColor = if (networkStatus.localIp != null) tokens.textPrimary else tokens.textSecondary,
                    modifier = Modifier.testTag("overview_local_ip")
                )
                HorizontalDivider(color = tokens.border, thickness = 1.dp)

                KeyValueRow(
                    label = copy.lblGateway,
                    value = networkStatus.gateway ?: copy.noData,
                    useMono = networkStatus.gateway != null,
                    valueColor = if (networkStatus.gateway != null) tokens.textPrimary else tokens.textSecondary,
                    modifier = Modifier.testTag("overview_gateway")
                )
                HorizontalDivider(color = tokens.border, thickness = 1.dp)

                KeyValueRow(
                    label = copy.lblDns,
                    value = networkStatus.dns ?: copy.noData,
                    useMono = networkStatus.dns != null,
                    valueColor = if (networkStatus.dns != null) tokens.textPrimary else tokens.textSecondary,
                    modifier = Modifier.testTag("overview_dns")
                )
                HorizontalDivider(color = tokens.border, thickness = 1.dp)

                KeyValueRow(
                    label = copy.lblLastSync,
                    value = networkStatus.lastSyncTime ?: copy.notTested,
                    useMono = networkStatus.lastSyncTime != null,
                    valueColor = if (networkStatus.lastSyncTime != null) tokens.textPrimary else tokens.textSecondary,
                    modifier = Modifier.testTag("overview_last_sync")
                )

                Spacer(modifier = Modifier.height(14.dp))

                if (hasConfiguredUrl) {
                    Button(
                        onClick = onRefreshStatus,
                        enabled = !isRefreshing,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.orange,
                            contentColor = tokens.textPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("overview_refresh_button")
                    ) {
                        if (isRefreshing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = tokens.textPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = copy.connectingBtn, style = MaterialTheme.typography.labelLarge)
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = copy.refreshBtn, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = onOpenPairing,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, tokens.cyan),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = tokens.cyan),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("overview_open_pairing_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Link,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = copy.connectSetupBtn, style = MaterialTheme.typography.labelLarge)
                    }
                }

                val feedbackText = formatConnectionFeedback(feedback, copy)
                if (feedbackText != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = feedbackText,
                        style = MonoCaptionStyle,
                        color = tokens.textSecondary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(tokens.deepWell)
                            .border(1.dp, tokens.border, RoundedCornerShape(8.dp))
                            .padding(10.dp)
                    )
                }
            }
        }

        // 2. Dual Circular Gauges (Download #38BDF8, Upload #F76806)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("overview_gauges_card"),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, tokens.border)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    text = copy.overviewGaugesTitle.uppercase(),
                    style = MaterialTheme.typography.titleSmall,
                    color = tokens.cyan
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularSpeedGauge(
                        label = copy.lblDownload,
                        valueText = speedTest.downloadMbpsLabel ?: copy.notTested,
                        valueMbps = speedTest.downloadMbpsValue ?: 0f,
                        accentColor = tokens.cyan,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("overview_download_gauge")
                    )
                    CircularSpeedGauge(
                        label = copy.lblUpload,
                        valueText = speedTest.uploadMbpsLabel ?: copy.notTested,
                        valueMbps = speedTest.uploadMbpsValue ?: 0f,
                        accentColor = tokens.orange,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("overview_upload_gauge")
                    )
                }
            }
        }

        // 3. Link Telemetry Cards (Wi-Fi Signal %, Band, Latency ms)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("overview_telemetry_card"),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, tokens.border)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    text = copy.overviewTelemetryTitle.uppercase(),
                    style = MaterialTheme.typography.titleSmall,
                    color = tokens.cyan
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TelemetryMiniTile(
                        label = copy.lblWifiSignal,
                        value = networkStatus.wifiSignalPercent?.let { "$it%" } ?: copy.noData,
                        isHighlighted = networkStatus.wifiSignalPercent != null,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("telemetry_wifi_signal")
                    )
                    TelemetryMiniTile(
                        label = copy.lblBand,
                        value = networkStatus.wifiBand ?: copy.noData,
                        isHighlighted = networkStatus.wifiBand != null,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("telemetry_band")
                    )
                    TelemetryMiniTile(
                        label = copy.lblLatency,
                        value = networkStatus.latencyMs ?: copy.notTested,
                        isHighlighted = networkStatus.latencyMs != null,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("telemetry_latency")
                    )
                }
            }
        }
    }
}

@Composable
private fun CircularSpeedGauge(
    label: String,
    valueText: String,
    valueMbps: Float,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val tokens = Home2GoTokens.colors
    val progress = (valueMbps / 200f).coerceIn(0f, 1f)

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(tokens.deepWell)
            .border(1.dp, tokens.border, RoundedCornerShape(10.dp))
            .padding(vertical = 14.dp, horizontal = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(104.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokePx = 9.dp.toPx()
                val inset = strokePx / 2f
                val arcSize = Size(size.width - strokePx, size.height - strokePx)
                drawArc(
                    color = tokens.border,
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
                if (progress > 0f) {
                    drawArc(
                        color = accentColor,
                        startAngle = 135f,
                        sweepAngle = 270f * progress,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }
            }
            Text(
                text = valueText,
                style = if (valueMbps > 0f) MonoMetricStyle else MaterialTheme.typography.labelSmall,
                color = if (valueMbps > 0f) accentColor else tokens.textSecondary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 10.dp)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = tokens.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TelemetryMiniTile(
    label: String,
    value: String,
    isHighlighted: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = Home2GoTokens.colors

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(tokens.deepWell)
            .border(1.dp, tokens.border, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tokens.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = if (isHighlighted) MonoMetricStyle else MaterialTheme.typography.labelSmall,
            color = if (isHighlighted) tokens.cyan else tokens.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
internal fun KeyValueRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    useMono: Boolean = false,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = if (useMono) MonoMetricStyle else MaterialTheme.typography.labelLarge,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
