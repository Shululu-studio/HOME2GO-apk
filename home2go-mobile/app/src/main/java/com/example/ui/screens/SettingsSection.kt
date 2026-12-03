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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.EventLevel
import com.example.model.EventNotificationItem
import com.example.model.RemoteTunnelState
import com.example.ui.LocalizedCopy
import com.example.ui.theme.Home2GoTokens
import com.example.ui.theme.MonoCaptionStyle

@Composable
fun SettingsSection(
    tunnel: RemoteTunnelState,
    isSyncingTunnel: Boolean,
    notifications: List<EventNotificationItem>,
    copy: LocalizedCopy,
    onToggleAutoReconnect: (Boolean) -> Unit,
    onSyncTunnel: () -> Unit,
    onClearNotifications: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = Home2GoTokens.colors

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Remote Access Tunnel Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_tunnel_card"),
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
                    text = copy.settingsTunnelTitle.uppercase(),
                    style = MaterialTheme.typography.titleSmall,
                    color = tokens.cyan
                )

                Spacer(modifier = Modifier.height(10.dp))

                KeyValueRow(
                    label = copy.lblTunnelStatus,
                    value = tunnel.status ?: copy.notConnected,
                    valueColor = if (tunnel.isSynced && tunnel.status != null) tokens.cyan else tokens.textSecondary,
                    modifier = Modifier.testTag("tunnel_status_value")
                )
                HorizontalDivider(color = tokens.border, thickness = 1.dp)

                KeyValueRow(
                    label = copy.lblRelayHost,
                    value = tunnel.relayHost ?: copy.noData,
                    useMono = tunnel.relayHost != null,
                    valueColor = if (tunnel.relayHost != null) tokens.textPrimary else tokens.textSecondary,
                    modifier = Modifier.testTag("tunnel_relay_host")
                )
                HorizontalDivider(color = tokens.border, thickness = 1.dp)

                KeyValueRow(
                    label = copy.lblTunnelPort,
                    value = tunnel.tunnelPort ?: copy.noData,
                    useMono = tunnel.tunnelPort != null,
                    valueColor = if (tunnel.tunnelPort != null) tokens.textPrimary else tokens.textSecondary,
                    modifier = Modifier.testTag("tunnel_port_value")
                )
                HorizontalDivider(color = tokens.border, thickness = 1.dp)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = copy.lblAutoReconnect,
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textPrimary
                    )
                    Switch(
                        checked = tunnel.autoReconnect,
                        onCheckedChange = onToggleAutoReconnect,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = tokens.textPrimary,
                            checkedTrackColor = tokens.cyan,
                            uncheckedThumbColor = tokens.textSecondary,
                            uncheckedTrackColor = tokens.deepWell,
                            uncheckedBorderColor = tokens.border
                        ),
                        modifier = Modifier.testTag("auto_reconnect_switch")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = onSyncTunnel,
                    enabled = !isSyncingTunnel,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.orange,
                        contentColor = tokens.textPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("sync_tunnel_button")
                ) {
                    if (isSyncingTunnel) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = tokens.textPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = copy.connectingBtn, style = MaterialTheme.typography.labelLarge)
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Sync,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = copy.syncTunnelBtn, style = MaterialTheme.typography.labelLarge)
                    }
                }

                if (!tunnel.errorDetail.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = String.format(copy.msgErrorPrefixTemplate, tunnel.errorDetail),
                        style = MonoCaptionStyle,
                        color = tokens.orange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(tokens.deepWell)
                            .border(1.dp, tokens.orange, RoundedCornerShape(8.dp))
                            .padding(10.dp)
                            .testTag("tunnel_error_text")
                    )
                }
            }
        }

        // 2. Real Session Event Log Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_event_log_card"),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, tokens.border)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = copy.settingsLogTitle.uppercase(),
                        style = MaterialTheme.typography.titleSmall,
                        color = tokens.cyan,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(tokens.deepWell)
                            .border(1.dp, tokens.border, RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                            .testTag("event_log_count")
                    ) {
                        Text(
                            text = notifications.size.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.cyan
                        )
                    }
                }

                if (notifications.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onClearNotifications,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, tokens.border),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = tokens.textSecondary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("clear_logs_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = copy.clearLogsBtn, style = MaterialTheme.typography.labelLarge)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (notifications.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(tokens.deepWell)
                            .border(1.dp, tokens.border, RoundedCornerShape(8.dp))
                            .padding(horizontal = 14.dp, vertical = 20.dp)
                            .testTag("event_log_empty_state"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = copy.noData,
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textSecondary
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        notifications.forEachIndexed { index, event ->
                            EventLogRow(
                                event = event,
                                modifier = Modifier.testTag("event_log_row_$index")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EventLogRow(
    event: EventNotificationItem,
    modifier: Modifier = Modifier
) {
    val tokens = Home2GoTokens.colors
    val dotColor = when (event.level) {
        EventLevel.SUCCESS -> tokens.cyan
        EventLevel.ERROR -> tokens.orange
        EventLevel.INFO -> tokens.textSecondary
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(tokens.deepWell)
            .border(1.dp, tokens.border, RoundedCornerShape(10.dp))
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.labelLarge,
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = event.timestamp,
                style = MaterialTheme.typography.labelSmall,
                color = tokens.textSecondary
            )
        }

        if (event.detail.isNotBlank()) {
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = event.detail,
                style = MonoCaptionStyle,
                color = tokens.textSecondary
            )
        }
    }
}
