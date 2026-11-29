
package com.whatsappshield

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.whatsappshield.data.DetectionRecord
import com.whatsappshield.network.UrlCheckResult
import com.whatsappshield.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val UrlWarning = Color(0xFFE69A20)

private fun parseUrlChecks(json: String): List<UrlCheckResult> {
    return try {
        val type = object : TypeToken<List<UrlCheckResult>>() {}.type
        Gson().fromJson<List<UrlCheckResult>>(json, type) ?: emptyList()
    } catch (e: Exception) {
        emptyList()
    }
}

private fun urlStatusColor(verdict: String): Color {
    return when (verdict.uppercase()) {
        "MALICIOUS" -> ScamRed
        "NO_KNOWN_THREAT" -> UrlWarning
        "UNAVAILABLE" -> UrlWarning
        else -> MaterialThemeFallbackColor
    }
}

private val MaterialThemeFallbackColor = Color.Gray

private fun formatUrlVerdict(verdict: String): String {
    return when (verdict.uppercase()) {
        "MALICIOUS" -> "MALICIOUS URL DETECTED"
        "NO_KNOWN_THREAT" -> "NO KNOWN URL THREATS"
        "UNAVAILABLE" -> "URL VERIFICATION UNAVAILABLE"
        "NOT_CHECKED" -> "URL NOT CHECKED"
        else -> verdict.replace("_", " ")
    }
}

@Composable
fun HistoryScreen(
    records: List<DetectionRecord>,
    onClearHistory: () -> Unit
) {
    var selectedFilter by remember { mutableStateOf("ALL") }
    var selectedRecord by remember { mutableStateOf<DetectionRecord?>(null) }
    var showClearDialog by remember { mutableStateOf(false) }

    val filteredRecords = when (selectedFilter) {
        "SCAM" -> records.filter { it.isScam }
        "SAFE" -> records.filter { !it.isScam }
        else -> records
    }

    val scamCount = records.count { it.isScam }
    val safeCount = records.size - scamCount

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    "YOUR ACTIVITY",
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Detection History",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            TextButton(
                onClick = { showClearDialog = true },
                enabled = records.isNotEmpty()
            ) {
                Text("Clear All")
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HistoryStatCard(
                title = "Total",
                count = records.size,
                modifier = Modifier.weight(1f)
            )
            HistoryStatCard(
                title = "Scams",
                count = scamCount,
                modifier = Modifier.weight(1f),
                color = ScamRed
            )
            HistoryStatCard(
                title = "Safe",
                count = safeCount,
                modifier = Modifier.weight(1f),
                color = SafeGreen
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            "Detection Records",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("ALL", "SCAM", "SAFE").forEach { filter ->
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { selectedFilter = filter },
                    label = {
                        Text(
                            when (filter) {
                                "ALL" -> "All"
                                "SCAM" -> "Scams"
                                else -> "Safe"
                            }
                        )
                    },
                    shape = RoundedCornerShape(12.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            "${filteredRecords.size} records found",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (filteredRecords.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        if (records.isEmpty()) "No detections yet" else "No matching records",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        if (records.isEmpty()) {
                            "Messages analysed by WhatsApp Shield will appear here."
                        } else {
                            "Try selecting a different filter to view your records."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 20.dp)
            ) {
                items(
                    items = filteredRecords,
                    key = { it.id }
                ) { record ->
                    HistoryRecordCard(
                        record = record,
                        onClick = { selectedRecord = record }
                    )
                }
            }
        }
    }

    selectedRecord?.let { record ->
        val threatCategory = formatThreatCategory(record.threatCategory)
        val urlChecks = remember(record.id, record.urlChecksJson) {
            parseUrlChecks(record.urlChecksJson)
        }

        AlertDialog(
            onDismissRequest = { selectedRecord = null },
            title = {
                Text(
                    if (record.isScam) {
                        "Potential Scam Detected"
                    } else {
                        "No Scam Indicators"
                    }
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 500.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Sender: ${record.sender}")
                    Text("Message: ${record.message}")
                    Text("Classification: ${record.classification}")

                    Text(
                        "Threat category: ${
                            if (record.isScam) threatCategory else "No threat detected"
                        }"
                    )

                    Text("Decision score: ${record.decisionScore}")
                    Text("Source: ${record.source}")
                    Text("Date: ${formatTimestamp(record.timestamp)}")
                    Text("Recommendation: ${record.recommendation}")

                    if (urlChecks.isNotEmpty() ||
                        record.urlVerdict != "NOT_CHECKED"
                    ) {
                        HorizontalDivider()

                        Text(
                            "URL SECURITY ANALYSIS",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            formatUrlVerdict(record.urlVerdict),
                            color = urlStatusColor(record.urlVerdict),
                            fontWeight = FontWeight.Bold
                        )

                        urlChecks.forEachIndexed { index, check ->
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Text(
                                        "URL ${index + 1}",
                                        fontWeight = FontWeight.Bold
                                    )

                                    Text(
                                        "Domain: ${check.domain}",
                                        style = MaterialTheme.typography.bodyMedium
                                    )

                                    Text(
                                        "URL: ${check.url}",
                                        style = MaterialTheme.typography.bodySmall
                                    )

                                    Text(
                                        "Verdict: ${check.verdict}",
                                        color = urlStatusColor(check.verdict),
                                        fontWeight = FontWeight.Bold
                                    )

                                    Text(
                                        "Google Safe Browsing: ${check.googleSafeBrowsing}",
                                        style = MaterialTheme.typography.bodySmall
                                    )

                                    Text(
                                        "Threat types: ${
                                            if (check.threatTypes.isEmpty()) {
                                                "None reported"
                                            } else {
                                                check.threatTypes.joinToString(", ")
                                            }
                                        }",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }

                        if (urlChecks.isEmpty()) {
                            Text(
                                "No individual URL verification details were returned.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedRecord = null }) {
                    Text("Close")
                }
            }
        )
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear Detection History?") },
            text = {
                Text("This will permanently delete all saved detection records from this device.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearHistory()
                        showClearDialog = false
                    }
                ) {
                    Text(
                        "Clear History",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun HistoryStatCard(
    title: String,
    count: Int,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
        )
    ) {
        Column(
            modifier = Modifier.padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                count.toString(),
                style = MaterialTheme.typography.headlineSmall,
                color = color,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun HistoryRecordCard(
    record: DetectionRecord,
    onClick: () -> Unit
) {
    val resultColor = if (record.isScam) ScamRed else SafeGreen

    val urlChecks = remember(record.id, record.urlChecksJson) {
        parseUrlChecks(record.urlChecksJson)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = resultColor.copy(alpha = 0.12f)
                ) {
                    Text(
                        if (record.isScam) "POTENTIAL SCAM" else "SAFE MESSAGE",
                        modifier = Modifier.padding(
                            horizontal = 10.dp,
                            vertical = 6.dp
                        ),
                        color = resultColor,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    record.source,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                record.sender,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            Text(
                record.message,
                maxLines = 2,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (record.isScam) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ScamRed.copy(alpha = 0.08f)
                ) {
                    Row(
                        modifier = Modifier.padding(
                            horizontal = 10.dp,
                            vertical = 7.dp
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            "THREAT",
                            color = ScamRed,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            formatThreatCategory(record.threatCategory),
                            color = MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            if (urlChecks.isNotEmpty() ||
                record.urlVerdict != "NOT_CHECKED"
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = urlStatusColor(record.urlVerdict).copy(alpha = 0.10f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            "URL SECURITY",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            formatUrlVerdict(record.urlVerdict),
                            color = urlStatusColor(record.urlVerdict),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )

                        urlChecks.forEach { check ->
                            Text(
                                check.domain,
                                color = MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    formatTimestamp(record.timestamp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    "View details →",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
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

private fun formatTimestamp(timestamp: Long): String {
    return SimpleDateFormat(
        "dd MMM yyyy, hh:mm a",
        Locale.getDefault()
    ).format(Date(timestamp))
}
