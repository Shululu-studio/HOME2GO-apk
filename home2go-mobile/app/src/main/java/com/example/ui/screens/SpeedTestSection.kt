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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.SpeedSamplePoint
import com.example.model.SpeedTestData
import com.example.ui.LocalizedCopy
import com.example.ui.theme.Home2GoTokens
import com.example.ui.theme.MonoCaptionStyle
import com.example.ui.theme.MonoMetricStyle
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

@Composable
fun SpeedTestSection(
    speedTest: SpeedTestData,
    isRunning: Boolean,
    copy: LocalizedCopy,
    onRunSpeedTest: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = Home2GoTokens.colors

    val downloadText = speedTest.downloadMbpsLabel ?: copy.notTested
    val uploadText = speedTest.uploadMbpsLabel ?: copy.notTested
    val latencyText = speedTest.latencyMs ?: copy.notTested
    val jitterText = speedTest.jitterMs ?: copy.notTested
    val ispText = speedTest.isp ?: copy.noData
    val serverText = speedTest.server ?: copy.noData

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Speedometer Dial & Run Action
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("speed_test_card"),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, tokens.border)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = copy.speedTitle.uppercase(),
                        style = MaterialTheme.typography.titleSmall,
                        color = tokens.cyan
                    )
                    Text(
                        text = speedTest.lastTestedAt ?: copy.notTested,
                        style = MonoCaptionStyle,
                        color = tokens.textSecondary
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                SpeedometerDial(
                    downloadMbps = speedTest.downloadMbpsValue ?: 0f,
                    uploadMbps = speedTest.uploadMbpsValue ?: 0f,
                    centerLabel = speedTest.downloadMbpsLabel ?: copy.notTested,
                    subLabel = if (speedTest.uploadMbpsLabel != null) {
                        "${copy.lblUpload}: ${speedTest.uploadMbpsLabel}"
                    } else {
                        copy.lblDownload
                    },
                    modifier = Modifier
                        .size(196.dp)
                        .testTag("speedometer_dial")
                )

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = onRunSpeedTest,
                    enabled = !isRunning,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.orange,
                        contentColor = tokens.textPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("run_speed_test_button")
                ) {
                    if (isRunning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = tokens.textPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = copy.testingSpeedBtn, style = MaterialTheme.typography.labelLarge)
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Speed,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = copy.runSpeedBtn, style = MaterialTheme.typography.labelLarge)
                    }
                }

                if (!speedTest.errorDetail.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = String.format(copy.msgErrorPrefixTemplate, speedTest.errorDetail),
                        style = MonoCaptionStyle,
                        color = tokens.orange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(tokens.deepWell)
                            .border(1.dp, tokens.orange, RoundedCornerShape(8.dp))
                            .padding(10.dp)
                            .testTag("speed_error_text")
                    )
                }
            }
        }

        // 2. Dual Live Charts (Download #38BDF8, Upload #F76806)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("speed_charts_card"),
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
                        text = copy.speedChartsTitle.uppercase(),
                        style = MaterialTheme.typography.titleSmall,
                        color = tokens.cyan
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ChartLegendDot(label = copy.lblDownload, color = tokens.cyan)
                        ChartLegendDot(label = copy.lblUpload, color = tokens.orange)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                DualSpeedChart(
                    samples = speedTest.history,
                    emptyText = copy.noData,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(132.dp)
                        .testTag("speed_dual_chart")
                )
            }
        }

        // 3. Detailed Speed Metrics Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, tokens.border)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                KeyValueRow(
                    label = copy.lblDownload,
                    value = downloadText,
                    useMono = speedTest.downloadMbpsLabel != null,
                    valueColor = if (speedTest.downloadMbpsLabel != null) tokens.cyan else tokens.textSecondary,
                    modifier = Modifier.testTag("speed_download_value")
                )
                HorizontalDivider(color = tokens.border, thickness = 1.dp)

                KeyValueRow(
                    label = copy.lblUpload,
                    value = uploadText,
                    useMono = speedTest.uploadMbpsLabel != null,
                    valueColor = if (speedTest.uploadMbpsLabel != null) tokens.orange else tokens.textSecondary,
                    modifier = Modifier.testTag("speed_upload_value")
                )
                HorizontalDivider(color = tokens.border, thickness = 1.dp)

                KeyValueRow(
                    label = copy.lblLatency,
                    value = latencyText,
                    useMono = speedTest.latencyMs != null,
                    valueColor = if (speedTest.latencyMs != null) tokens.textPrimary else tokens.textSecondary,
                    modifier = Modifier.testTag("speed_latency_value")
                )
                HorizontalDivider(color = tokens.border, thickness = 1.dp)

                KeyValueRow(
                    label = copy.lblJitter,
                    value = jitterText,
                    useMono = speedTest.jitterMs != null,
                    valueColor = if (speedTest.jitterMs != null) tokens.textPrimary else tokens.textSecondary,
                    modifier = Modifier.testTag("speed_jitter_value")
                )
                HorizontalDivider(color = tokens.border, thickness = 1.dp)

                KeyValueRow(
                    label = copy.lblIsp,
                    value = ispText,
                    valueColor = if (speedTest.isp != null) tokens.textPrimary else tokens.textSecondary,
                    modifier = Modifier.testTag("speed_isp_value")
                )
                HorizontalDivider(color = tokens.border, thickness = 1.dp)

                KeyValueRow(
                    label = copy.lblServer,
                    value = serverText,
                    valueColor = if (speedTest.server != null) tokens.textPrimary else tokens.textSecondary,
                    modifier = Modifier.testTag("speed_server_value")
                )
            }
        }
    }
}

@Composable
private fun SpeedometerDial(
    downloadMbps: Float,
    uploadMbps: Float,
    centerLabel: String,
    subLabel: String,
    modifier: Modifier = Modifier
) {
    val tokens = Home2GoTokens.colors
    val maxScale = max(200f, max(downloadMbps, uploadMbps) * 1.25f)
    val dlFraction = (downloadMbps / maxScale).coerceIn(0f, 1f)
    val ulFraction = (uploadMbps / maxScale).coerceIn(0f, 1f)

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val outerStroke = 12.dp.toPx()
            val innerStroke = 7.dp.toPx()
            val outerInset = outerStroke / 2f + 4.dp.toPx()
            val outerSize = Size(size.width - outerInset * 2, size.height - outerInset * 2)

            // Track arcs
            drawArc(
                color = tokens.deepWell,
                startAngle = 140f,
                sweepAngle = 260f,
                useCenter = false,
                topLeft = Offset(outerInset, outerInset),
                size = outerSize,
                style = Stroke(width = outerStroke + 4.dp.toPx(), cap = StrokeCap.Round)
            )
            drawArc(
                color = tokens.border,
                startAngle = 140f,
                sweepAngle = 260f,
                useCenter = false,
                topLeft = Offset(outerInset, outerInset),
                size = outerSize,
                style = Stroke(width = outerStroke, cap = StrokeCap.Round)
            )
            if (dlFraction > 0f) {
                drawArc(
                    color = tokens.cyan,
                    startAngle = 140f,
                    sweepAngle = 260f * dlFraction,
                    useCenter = false,
                    topLeft = Offset(outerInset, outerInset),
                    size = outerSize,
                    style = Stroke(width = outerStroke, cap = StrokeCap.Round)
                )
            }

            // Inner upload arc
            val innerInset = outerInset + outerStroke + 8.dp.toPx()
            val innerSize = Size(size.width - innerInset * 2, size.height - innerInset * 2)
            drawArc(
                color = tokens.border,
                startAngle = 140f,
                sweepAngle = 260f,
                useCenter = false,
                topLeft = Offset(innerInset, innerInset),
                size = innerSize,
                style = Stroke(width = innerStroke, cap = StrokeCap.Round)
            )
            if (ulFraction > 0f) {
                drawArc(
                    color = tokens.orange,
                    startAngle = 140f,
                    sweepAngle = 260f * ulFraction,
                    useCenter = false,
                    topLeft = Offset(innerInset, innerInset),
                    size = innerSize,
                    style = Stroke(width = innerStroke, cap = StrokeCap.Round)
                )
            }

            // Subtle dial ticks around outer edge
            val radius = size.minDimension / 2f - 2.dp.toPx()
            val center = Offset(size.width / 2f, size.height / 2f)
            for (step in 0..8) {
                val angleDeg = 140.0 + (260.0 / 8.0) * step
                val rad = Math.toRadians(angleDeg)
                val p1 = Offset(
                    x = center.x + (radius * cos(rad)).toFloat(),
                    y = center.y + (radius * sin(rad)).toFloat()
                )
                val p2 = Offset(
                    x = center.x + ((radius - 4.dp.toPx()) * cos(rad)).toFloat(),
                    y = center.y + ((radius - 4.dp.toPx()) * sin(rad)).toFloat()
                )
                drawLine(color = tokens.textSecondary, start = p1, end = p2, strokeWidth = 1.5.dp.toPx())
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 24.dp)
        ) {
            Text(
                text = centerLabel,
                style = if (downloadMbps > 0f) MonoMetricStyle else MaterialTheme.typography.labelLarge,
                color = if (downloadMbps > 0f) tokens.cyan else tokens.textSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subLabel,
                style = MaterialTheme.typography.labelSmall,
                color = tokens.textSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun DualSpeedChart(
    samples: List<SpeedSamplePoint>,
    emptyText: String,
    modifier: Modifier = Modifier
) {
    val tokens = Home2GoTokens.colors

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(tokens.deepWell)
            .border(1.dp, tokens.border, RoundedCornerShape(10.dp))
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Horizontal baseline grid
            for (i in 0..3) {
                val y = size.height * (i / 3f)
                drawLine(
                    color = tokens.border,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            if (samples.isEmpty()) return@Canvas

            val maxVal = max(
                10f,
                samples.maxOf { max(it.downloadMbps, it.uploadMbps) } * 1.15f
            )
            val stepX = if (samples.size > 1) size.width / (samples.size - 1) else 0f

            fun drawSeries(values: List<Float>, color: Color) {
                if (values.size == 1) {
                    val y = size.height - (values[0] / maxVal).coerceIn(0f, 1f) * size.height
                    drawCircle(color = color, radius = 4.dp.toPx(), center = Offset(size.width / 2f, y))
                    return
                }
                val path = Path()
                values.forEachIndexed { idx, value ->
                    val x = idx * stepX
                    val y = size.height - (value / maxVal).coerceIn(0f, 1f) * size.height
                    if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(
                    path = path,
                    color = color,
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                )
                values.forEachIndexed { idx, value ->
                    val x = idx * stepX
                    val y = size.height - (value / maxVal).coerceIn(0f, 1f) * size.height
                    drawCircle(color = color, radius = 3.dp.toPx(), center = Offset(x, y))
                }
            }

            drawSeries(samples.map { it.downloadMbps }, tokens.cyan)
            drawSeries(samples.map { it.uploadMbps }, tokens.orange)
        }

        if (samples.isEmpty()) {
            Text(
                text = emptyText,
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary
            )
        }
    }
}

@Composable
private fun ChartLegendDot(
    label: String,
    color: Color
) {
    val tokens = Home2GoTokens.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tokens.textSecondary
        )
    }
}
