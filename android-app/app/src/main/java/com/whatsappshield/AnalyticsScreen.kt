
package com.whatsappshield

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.whatsappshield.data.DetectionRecord
import com.whatsappshield.ui.theme.*
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private data class DailyDetection(
    val date: LocalDate,
    val scamCount: Int,
    val safeCount: Int
) {
    val total: Int
        get() = scamCount + safeCount
}

private data class ThreatCategoryStat(
    val category: String,
    val count: Int
)

@Composable
fun AnalyticsScreen(records: List<DetectionRecord>) {
    val total = records.size
    val scams = records.count { it.isScam }
    val safe = total - scams
    val scamRate = if (total > 0) scams.toFloat() / total else 0f

    val whatsappCount = records.count { it.source == "WHATSAPP" }
    val manualCount = records.count { it.source == "MANUAL" }
    val otherCount = total - whatsappCount - manualCount

    val categoryBreakdown = records
        .filter { it.isScam }
        .groupingBy { formatThreatCategory(it.threatCategory) }
        .eachCount()
        .map { ThreatCategoryStat(it.key, it.value) }
        .sortedByDescending { it.count }

    val mostCommonCategory = categoryBreakdown.firstOrNull()?.category
        ?: "No scam categories yet"

    val today = LocalDate.now()
    val zone = ZoneId.systemDefault()

    val dailyData = (6 downTo 0).map { daysAgo ->
        val date = today.minusDays(daysAgo.toLong())

        val matchingRecords = records.filter { record ->
            try {
                Instant.ofEpochMilli(record.timestamp)
                    .atZone(zone)
                    .toLocalDate() == date
            } catch (e: Exception) {
                false
            }
        }

        DailyDetection(
            date = date,
            scamCount = matchingRecords.count { it.isScam },
            safeCount = matchingRecords.count { !it.isScam }
        )
    }

    val chartTrackColor = MaterialTheme.colorScheme.surfaceVariant

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 20.dp, bottom = 4.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                "INSIGHTS & REPORTS",
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                "Detection Analytics",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold
            )

            Text(
                "Understand your message security activity.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AnalyticsMetricCard(
                title = "Total Analysed",
                value = total.toString(),
                modifier = Modifier.weight(1f),
                valueColor = MaterialTheme.colorScheme.primary
            )

            AnalyticsMetricCard(
                title = "Scams Detected",
                value = scams.toString(),
                modifier = Modifier.weight(1f),
                valueColor = ScamRed
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AnalyticsMetricCard(
                title = "Safe Messages",
                value = safe.toString(),
                modifier = Modifier.weight(1f),
                valueColor = SafeGreen
            )

            AnalyticsMetricCard(
                title = "Scam Rate",
                value = "${(scamRate * 100).toInt()}%",
                modifier = Modifier.weight(1f),
                valueColor = WarningAmber
            )
        }

        AnalyticsCard(title = "Scam vs Safe Distribution") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Box(
                    modifier = Modifier.size(145.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeWidth = 22.dp.toPx()

                        drawArc(
                            color = chartTrackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = strokeWidth)
                        )

                        if (total > 0) {
                            drawArc(
                                color = SafeGreen,
                                startAngle = -90f,
                                sweepAngle = safe.toFloat() / total * 360f,
                                useCenter = false,
                                style = Stroke(width = strokeWidth)
                            )

                            if (scams > 0) {
                                drawArc(
                                    color = ScamRed,
                                    startAngle = -90f + safe.toFloat() / total * 360f,
                                    sweepAngle = scams.toFloat() / total * 360f,
                                    useCenter = false,
                                    style = Stroke(width = strokeWidth)
                                )
                            }
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            total.toString(),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            "Messages",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    AnalyticsLegendItem(SafeGreen, "Safe", safe)
                    AnalyticsLegendItem(ScamRed, "Scam", scams)
                }
            }
        }

        AnalyticsCard(title = "Last 7 Days") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Daily detection activity",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    "${dailyData.sumOf { it.total }} detections",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            val maxCount = (dailyData.maxOfOrNull { it.total } ?: 0)
                .coerceAtLeast(1)

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(125.dp)
            ) {
                val slotWidth = size.width / dailyData.size
                val barWidth = slotWidth * 0.48f
                val chartHeight = size.height - 4.dp.toPx()
                val corner = 5.dp.toPx()

                dailyData.forEachIndexed { index, day ->
                    val left = index * slotWidth + (slotWidth - barWidth) / 2f

                    val safeHeight =
                        day.safeCount.toFloat() / maxCount * chartHeight

                    val scamHeight =
                        day.scamCount.toFloat() / maxCount * chartHeight

                    if (safeHeight > 0f) {
                        drawRoundRect(
                            color = SafeGreen,
                            topLeft = Offset(left, chartHeight - safeHeight),
                            size = Size(barWidth, safeHeight),
                            cornerRadius = CornerRadius(corner)
                        )
                    }

                    if (scamHeight > 0f) {
                        drawRoundRect(
                            color = ScamRed,
                            topLeft = Offset(
                                left,
                                chartHeight - safeHeight - scamHeight
                            ),
                            size = Size(barWidth, scamHeight),
                            cornerRadius = CornerRadius(corner)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                dailyData.forEach { day ->
                    Text(
                        day.date.format(DateTimeFormatter.ofPattern("EEE")),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                AnalyticsLegendItem(SafeGreen, "Safe", null)
                AnalyticsLegendItem(ScamRed, "Scam", null)
            }
        }

        AnalyticsCard(title = "Detection Sources") {
            SourceProgressRow(
                label = "WhatsApp Notifications",
                count = whatsappCount,
                total = total,
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.height(16.dp))

            SourceProgressRow(
                label = "Manual Scanner",
                count = manualCount,
                total = total,
                color = WarningAmber
            )

            if (otherCount > 0) {
                Spacer(modifier = Modifier.height(16.dp))

                SourceProgressRow(
                    label = "Other",
                    count = otherCount,
                    total = total,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        AnalyticsCard(title = "Threat Category Breakdown") {
            Text(
                "Distribution of detected scam categories",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                "$scams scam detections across ${categoryBreakdown.size} categories",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )

            if (categoryBreakdown.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "No scam categories available yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = ScamRed.copy(alpha = 0.07f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            "MOST FREQUENT THREAT",
                            style = MaterialTheme.typography.labelSmall,
                            color = ScamRed,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            mostCommonCategory,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            "${categoryBreakdown.first().count} detections",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                categoryBreakdown.forEach { category ->
                    val progress =
                        category.count.toFloat() / scams.coerceAtLeast(1)

                    Column(
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                category.category,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )

                            Text(
                                "${category.count} (${(progress * 100).toInt()}%)",
                                style = MaterialTheme.typography.labelMedium,
                                color = ScamRed,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp),
                            color = ScamRed,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            strokeCap = StrokeCap.Round
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun AnalyticsMetricCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(17.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                value,
                style = MaterialTheme.typography.headlineMedium,
                color = valueColor,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun AnalyticsCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            content()
        }
    }
}

@Composable
private fun AnalyticsLegendItem(
    color: Color,
    label: String,
    count: Int?
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(color, RoundedCornerShape(3.dp))
        )

        Text(
            if (count != null) "$label ($count)" else label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SourceProgressRow(
    label: String,
    count: Int,
    total: Int,
    color: Color
) {
    val progress = if (total > 0) count.toFloat() / total else 0f

    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium
            )

            Text(
                "$count (${(progress * 100).toInt()}%)",
                style = MaterialTheme.typography.labelMedium,
                color = color,
                fontWeight = FontWeight.Bold
            )
        }

        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp),
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            strokeCap = StrokeCap.Round
        )
    }
}

private fun formatThreatCategory(category: String): String {
    if (category.isBlank() || category.equals("NONE", ignoreCase = true)) {
        return "Other / Unclassified Threat"
    }

    return category
        .replace("_", " ")
        .lowercase()
        .split(" ")
        .joinToString(" ") { word ->
            word.replaceFirstChar { it.uppercase() }
        }
}
