package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.ConnectedDeviceItem
import com.example.model.DevicesScanState
import com.example.ui.LocalizedCopy
import com.example.ui.theme.Home2GoTokens
import com.example.ui.theme.MonoCaptionStyle
import com.example.ui.theme.MonoMetricStyle

@Composable
fun DevicesSection(
    isPaired: Boolean,
    gatewayIp: String?,
    localAgentIp: String?,
    scanState: DevicesScanState,
    copy: LocalizedCopy,
    onScanDevices: () -> Unit,
    onCopyAddress: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = Home2GoTokens.colors

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Summary Header & Scan Action Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("devices_summary_card"),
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
                    text = copy.devicesTitle.uppercase(),
                    style = MaterialTheme.typography.titleSmall,
                    color = tokens.cyan
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SummaryStatBox(
                        label = copy.lblSubnet,
                        value = scanState.subnet ?: copy.noData,
                        isMono = scanState.subnet != null,
                        highlight = scanState.subnet != null,
                        modifier = Modifier
                            .weight(1.4f)
                            .testTag("devices_subnet_stat")
                    )
                    SummaryStatBox(
                        label = copy.lblOnlineCount,
                        value = scanState.devices.size.toString(),
                        isMono = true,
                        highlight = scanState.devices.isNotEmpty(),
                        modifier = Modifier
                            .weight(0.8f)
                            .testTag("devices_online_stat")
                    )
                    SummaryStatBox(
                        label = copy.lblPairedCount,
                        value = if (isPaired) "1" else "0",
                        isMono = true,
                        highlight = isPaired,
                        modifier = Modifier
                            .weight(0.8f)
                            .testTag("devices_paired_stat")
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = onScanDevices,
                    enabled = !scanState.isScanning,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.orange,
                        contentColor = tokens.textPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("scan_devices_button")
                ) {
                    if (scanState.isScanning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = tokens.textPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = copy.scanningNetworkBtn, style = MaterialTheme.typography.labelLarge)
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Radar,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = copy.scanNetworkBtn, style = MaterialTheme.typography.labelLarge)
                    }
                }

                if (!scanState.errorDetail.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = String.format(copy.msgErrorPrefixTemplate, scanState.errorDetail),
                        style = MonoCaptionStyle,
                        color = tokens.orange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(tokens.deepWell)
                            .border(1.dp, tokens.orange, RoundedCornerShape(8.dp))
                            .padding(10.dp)
                            .testTag("devices_error_text")
                    )
                }
            }
        }

        // 2. Clean Device List Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("devices_list_card"),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, tokens.border)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                if (scanState.devices.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(tokens.deepWell)
                            .border(1.dp, tokens.border, RoundedCornerShape(8.dp))
                            .padding(horizontal = 14.dp, vertical = 22.dp)
                            .testTag("devices_empty_state"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = copy.noDevices,
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textSecondary
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        scanState.devices.forEachIndexed { index, device ->
                            val resolvedRole = resolveDeviceRole(
                                device = device,
                                gatewayIp = gatewayIp,
                                localAgentIp = localAgentIp,
                                copy = copy
                            )
                            DeviceRowCard(
                                device = device,
                                roleLabel = resolvedRole,
                                copy = copy,
                                onCopyAddress = onCopyAddress,
                                modifier = Modifier.testTag("device_row_$index")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryStatBox(
    label: String,
    value: String,
    isMono: Boolean,
    highlight: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = Home2GoTokens.colors

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(tokens.deepWell)
            .border(1.dp, tokens.border, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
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
            style = if (isMono) MonoMetricStyle else MaterialTheme.typography.labelSmall,
            color = if (highlight) tokens.cyan else tokens.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DeviceRowCard(
    device: ConnectedDeviceItem,
    roleLabel: String,
    copy: LocalizedCopy,
    onCopyAddress: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = Home2GoTokens.colors
    val isHighlightedRole = roleLabel == copy.roleRouter || roleLabel == copy.roleThisPc

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(tokens.deepWell)
            .border(1.dp, tokens.border, RoundedCornerShape(10.dp))
            .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = device.hostname,
                    style = MaterialTheme.typography.labelLarge,
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(
                            width = 1.dp,
                            color = if (isHighlightedRole) tokens.cyan else tokens.border,
                            shape = RoundedCornerShape(6.dp)
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = roleLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isHighlightedRole) tokens.cyan else tokens.textSecondary
                    )
                }
            }

            if (device.ipAddress.isNotBlank()) {
                Text(
                    text = device.ipAddress,
                    style = MonoCaptionStyle,
                    color = tokens.cyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "${copy.lblMac}: ${device.macAddress ?: copy.noData}",
                    style = MonoCaptionStyle,
                    color = tokens.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Text(
                    text = "${copy.lblPing}: ${device.pingMs ?: copy.notTested}",
                    style = MonoCaptionStyle,
                    color = if (device.pingMs != null) tokens.textPrimary else tokens.textSecondary,
                    maxLines = 1
                )
            }
        }

        if (device.ipAddress.isNotBlank()) {
            IconButton(
                onClick = { onCopyAddress(device.ipAddress) },
                modifier = Modifier.testTag("copy_device_${device.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = String.format(copy.copyIpCdTemplate, device.ipAddress),
                    tint = tokens.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

private fun resolveDeviceRole(
    device: ConnectedDeviceItem,
    gatewayIp: String?,
    localAgentIp: String?,
    copy: LocalizedCopy
): String {
    val raw = device.role?.trim().orEmpty()
    if (raw.isNotEmpty()) {
        val lower = raw.lowercase()
        return when {
            lower.contains("router") || lower.contains("gateway") -> copy.roleRouter
            lower.contains("this pc") || lower.contains("agent") || lower.contains("host") -> copy.roleThisPc
            lower.contains("lan") || lower.contains("device") || lower.contains("client") -> copy.roleLanDevice
            else -> raw
        }
    }
    return when {
        !gatewayIp.isNullOrBlank() && device.ipAddress == gatewayIp -> copy.roleRouter
        !localAgentIp.isNullOrBlank() && device.ipAddress == localAgentIp -> copy.roleThisPc
        else -> copy.roleLanDevice
    }
}
