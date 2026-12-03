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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AgentConfig
import com.example.model.ConnectionFeedback
import com.example.ui.LocalizedCopy
import com.example.ui.formatConnectionFeedback
import com.example.ui.theme.Home2GoTokens
import com.example.ui.theme.MonoCaptionStyle
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.MonoMetricStyle

@Composable
fun PairingSection(
    urlInput: String,
    pairingCodeInput: String,
    agentConfig: AgentConfig,
    isConnecting: Boolean,
    feedback: ConnectionFeedback,
    copy: LocalizedCopy,
    onUrlChange: (String) -> Unit,
    onClearUrl: () -> Unit,
    onPairingCodeChange: (String) -> Unit,
    onImportQrPayload: (String) -> Unit,
    onPairAndConnect: () -> Unit,
    onClearPairing: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = Home2GoTokens.colors
    val keyboardController = LocalSoftwareKeyboardController.current
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Device Sync Card
        Card(
            modifier = Modifier.fillMaxWidth(),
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
                    text = copy.pairingTitle.uppercase(),
                    style = MaterialTheme.typography.titleSmall,
                    color = tokens.cyan
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = copy.urlLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )

                Spacer(modifier = Modifier.height(6.dp))

                OutlinedTextField(
                    value = urlInput,
                    onValueChange = onUrlChange,
                    placeholder = {
                        Text(
                            text = copy.urlPlaceholder,
                            style = MonoCodeStyle,
                            color = tokens.textSecondary.copy(alpha = 0.55f)
                        )
                    },
                    textStyle = MonoCodeStyle.copy(color = tokens.textPrimary),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Next
                    ),
                    trailingIcon = {
                        if (urlInput.isNotEmpty()) {
                            IconButton(
                                onClick = onClearUrl,
                                modifier = Modifier.testTag("clear_url_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = copy.clearUrlCd,
                                    tint = tokens.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = tokens.deepWell,
                        unfocusedContainerColor = tokens.deepWell,
                        focusedBorderColor = tokens.cyan,
                        unfocusedBorderColor = tokens.border,
                        cursorColor = tokens.cyan
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("agent_url_input")
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = copy.codeLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                    Text(
                        text = "${pairingCodeInput.length}/6",
                        style = MonoCaptionStyle,
                        color = if (pairingCodeInput.length == 6) tokens.cyan else tokens.textSecondary,
                        modifier = Modifier.testTag("pairing_code_counter")
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                OutlinedTextField(
                    value = pairingCodeInput,
                    onValueChange = onPairingCodeChange,
                    placeholder = {
                        Text(
                            text = copy.codePlaceholder,
                            style = MonoMetricStyle.copy(letterSpacing = 6.sp),
                            color = tokens.textSecondary.copy(alpha = 0.5f)
                        )
                    },
                    textStyle = MonoMetricStyle.copy(
                        color = tokens.textPrimary,
                        fontSize = 18.sp,
                        letterSpacing = 6.sp
                    ),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.NumberPassword,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            keyboardController?.hide()
                            onPairAndConnect()
                        }
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = tokens.deepWell,
                        unfocusedContainerColor = tokens.deepWell,
                        focusedBorderColor = tokens.cyan,
                        unfocusedBorderColor = tokens.border,
                        cursorColor = tokens.cyan
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pairing_code_input")
                )

                Spacer(modifier = Modifier.height(14.dp))

                // QR Scan / Sync Container
                QrSyncContainer(
                    seedPayload = if (urlInput.isNotBlank() && pairingCodeInput.length == 6) {
                        "home2go://pair?url=$urlInput&code=$pairingCodeInput"
                    } else {
                        null
                    },
                    copy = copy,
                    onPastePayload = {
                        val pasted = clipboardManager.getText()?.text.orEmpty()
                        onImportQrPayload(pasted)
                    }
                )

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = {
                        keyboardController?.hide()
                        onPairAndConnect()
                    },
                    enabled = !isConnecting,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.orange,
                        contentColor = tokens.textPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("pair_connect_button")
                ) {
                    if (isConnecting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = tokens.textPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = copy.connectingBtn, style = MaterialTheme.typography.labelLarge)
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Link,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = copy.pairConnectBtn, style = MaterialTheme.typography.labelLarge)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = {
                        keyboardController?.hide()
                        onClearPairing()
                    },
                    enabled = !isConnecting,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, tokens.border),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 11.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = tokens.textSecondary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("clear_pairing_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = copy.clearPairingBtn, style = MaterialTheme.typography.labelLarge)
                }

                val feedbackText = formatConnectionFeedback(feedback, copy)
                if (feedbackText != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    val borderAccent = when (feedback) {
                        is ConnectionFeedback.Connected,
                        ConnectionFeedback.QrPayloadImported -> tokens.cyan
                        is ConnectionFeedback.Error,
                        ConnectionFeedback.MissingUrl,
                        ConnectionFeedback.InvalidPairingCode,
                        ConnectionFeedback.InvalidQrPayload -> tokens.orange
                        else -> tokens.border
                    }
                    Text(
                        text = feedbackText,
                        style = MonoCaptionStyle,
                        color = tokens.textPrimary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(tokens.deepWell)
                            .border(1.dp, borderAccent, RoundedCornerShape(8.dp))
                            .padding(12.dp)
                            .testTag("pairing_feedback_text")
                    )
                }
            }
        }

        // 2. Agent Node Status Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pairing_node_card"),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, tokens.border)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(
                    text = copy.pairingNodeTitle.uppercase(),
                    style = MaterialTheme.typography.titleSmall,
                    color = tokens.cyan
                )
                Spacer(modifier = Modifier.height(6.dp))

                KeyValueRow(
                    label = copy.lblNodeId,
                    value = agentConfig.nodeId ?: copy.noData,
                    useMono = agentConfig.nodeId != null,
                    valueColor = if (agentConfig.nodeId != null) tokens.textPrimary else tokens.textSecondary,
                    modifier = Modifier.testTag("pairing_node_id")
                )
                HorizontalDivider(color = tokens.border, thickness = 1.dp)

                KeyValueRow(
                    label = copy.lblPairingStatus,
                    value = if (agentConfig.isPaired) copy.pairedLabel else copy.unpairedLabel,
                    valueColor = if (agentConfig.isPaired) tokens.cyan else tokens.textSecondary,
                    modifier = Modifier.testTag("pairing_status_value")
                )
                HorizontalDivider(color = tokens.border, thickness = 1.dp)

                KeyValueRow(
                    label = copy.lblEndpoint,
                    value = agentConfig.baseUrl.ifBlank { copy.notConnected },
                    useMono = agentConfig.baseUrl.isNotBlank(),
                    valueColor = if (agentConfig.baseUrl.isNotBlank()) tokens.textPrimary else tokens.textSecondary
                )
            }
        }
    }
}

@Composable
private fun QrSyncContainer(
    seedPayload: String?,
    copy: LocalizedCopy,
    onPastePayload: () -> Unit
) {
    val tokens = Home2GoTokens.colors

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(tokens.deepWell)
            .border(1.dp, tokens.border, RoundedCornerShape(10.dp))
            .padding(12.dp)
            .testTag("qr_sync_container"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, tokens.border, RoundedCornerShape(8.dp))
                .padding(8.dp),
            contentAlignment = Alignment.Center
        ) {
            if (seedPayload == null) {
                Icon(
                    imageVector = Icons.Rounded.QrCode2,
                    contentDescription = copy.qrSyncTitle,
                    tint = tokens.textSecondary,
                    modifier = Modifier.size(36.dp)
                )
            } else {
                DeterministicSyncMatrix(
                    seed = seedPayload,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = copy.qrSyncTitle,
                style = MaterialTheme.typography.labelLarge,
                color = tokens.textPrimary
            )
            Text(
                text = copy.qrSyncHint,
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary
            )
            OutlinedButton(
                onClick = onPastePayload,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, tokens.cyan),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = tokens.cyan),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("paste_qr_payload_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentPaste,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = copy.qrPasteBtn, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun DeterministicSyncMatrix(
    seed: String,
    modifier: Modifier = Modifier
) {
    val tokens = Home2GoTokens.colors
    Canvas(modifier = modifier) {
        val grid = 9
        val cellW = size.width / grid
        val cellH = size.height / grid
        val hash = seed.hashCode()

        for (r in 0 until grid) {
            for (c in 0 until grid) {
                val isCornerFinder = (r < 3 && c < 3) || (r < 3 && c >= grid - 3) || (r >= grid - 3 && c < 3)
                val bit = ((hash ushr ((r * grid + c) % 31)) xor (r * 7 + c * 13)) and 1 == 1
                if (isCornerFinder || bit) {
                    drawRect(
                        color = if (isCornerFinder) tokens.cyan else tokens.textPrimary,
                        topLeft = Offset(c * cellW + 0.5f, r * cellH + 0.5f),
                        size = Size(cellW - 1f, cellH - 1f)
                    )
                }
            }
        }
    }
}
