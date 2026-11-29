
package com.whatsappshield

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.whatsappshield.ui.theme.*

private val ScannerScam = Color(0xFFE05260)
private val ScannerSafe = Color(0xFF249B72)
private val ScannerWarning = Color(0xFFD99A32)

@Composable
fun ScannerScreen(
    message: String,
    onMessageChange: (String) -> Unit,
    predictionState: PredictionState,
    onSaveDetection: () -> Unit,
    onEnableNotifications: () -> Unit,
    notificationAccessEnabled: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                "MESSAGE SCANNER",
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )

            Text(
                "Check before you trust.",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold
            )

            Text(
                "Paste a message and let our AI model analyse it for potential scam signals.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            border = BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant
            )
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Message to analyse",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            "${message.length} characters",
                            modifier = Modifier.padding(
                                horizontal = 9.dp,
                                vertical = 5.dp
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                OutlinedTextField(
                    value = message,
                    onValueChange = onMessageChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 175.dp),
                    placeholder = {
                        Text("Paste a suspicious WhatsApp message here...")
                    },
                    shape = RoundedCornerShape(15.dp),
                    minLines = 5,
                    maxLines = 9,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        cursorColor = MaterialTheme.colorScheme.primary
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Live analysis enabled",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )

                    if (message.isNotBlank()) {
                        TextButton(
                            onClick = { onMessageChange("") }
                        ) {
                            Text("Clear message")
                        }
                    }
                }
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    "Analysis Results",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    "Results from the machine learning detection engine",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant
                )
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    when (val state = predictionState) {
                        is PredictionState.Idle -> {
                            AnalysisPlaceholder(
                                title = "Ready to analyse",
                                description = "Enter a message above to see its detection result.",
                                symbol = "⌕"
                            )
                        }

                        is PredictionState.Loading -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(34.dp),
                                    strokeWidth = 3.dp
                                )

                                Column(
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        "Analysing message...",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )

                                    Text(
                                        "Checking for potential scam patterns and suspicious URLs",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        is PredictionState.Success -> {
                            val response = state.response
                            val resultColor = if (response.isScam) {
                                ScannerScam
                            } else {
                                ScannerSafe
                            }

                            val threatCategory = if (response.isScam) {
                                response.threatCategory
                                    .replace("_", " ")
                                    .replaceFirstChar { it.uppercase() }
                                    .ifBlank { "Other / Unclassified Threat" }
                            } else {
                                "No threat detected"
                            }

                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(17.dp),
                                color = resultColor.copy(alpha = 0.09f),
                                border = BorderStroke(
                                    1.dp,
                                    resultColor.copy(alpha = 0.35f)
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(17.dp),
                                    verticalArrangement = Arrangement.spacedBy(9.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(9.dp)
                                                .background(resultColor, CircleShape)
                                        )

                                        Text(
                                            if (response.isScam) {
                                                "POTENTIAL SCAM DETECTED"
                                            } else {
                                                "NO SCAM INDICATORS DETECTED"
                                            },
                                            color = resultColor,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    Text(
                                        if (response.isScam) {
                                            "Stay Alert"
                                        } else {
                                            "Looks Safe"
                                        },
                                        color = MaterialTheme.colorScheme.onSurface,
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.Bold
                                    )

                                    Text(
                                        response.classification,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }

                            ResultInformationCard(
                                title = "THREAT INTELLIGENCE",
                                value = threatCategory,
                                description = if (response.isScam) {
                                    "This category is identified through rule-based threat analysis alongside the machine learning detection result."
                                } else {
                                    "The machine learning model did not identify this message as a scam."
                                },
                                accent = resultColor
                            )

                            UrlSecurityCard(
                                verdict = response.urlVerdict,
                                checks = response.urlChecks
                            )

                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(
                                        alpha = 0.55f
                                    )
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Text(
                                        "MODEL DECISION SCORE",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )

                                    Text(
                                        String.format(
                                            java.util.Locale.getDefault(),
                                            "%.4f",
                                            response.decisionScore
                                        ),
                                        style = MaterialTheme.typography.headlineLarge,
                                        fontWeight = FontWeight.Bold
                                    )

                                    Text(
                                        "This is the SVM decision score, not a probability or confidence percentage.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    "Recommendation",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )

                                Text(
                                    response.recommendation,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant
                            )

                            if (state.isSaved) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(13.dp),
                                    color = ScannerSafe.copy(alpha = 0.12f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "✓  Saved to detection history",
                                            color = ScannerSafe,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            } else {
                                Button(
                                    onClick = onSaveDetection,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(13.dp)
                                ) {
                                    Text(
                                        "Save to History",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        is PredictionState.Error -> {
                            AnalysisPlaceholder(
                                title = "Analysis unavailable",
                                description = state.message,
                                color = MaterialTheme.colorScheme.error,
                                symbol = "!"
                            )
                        }
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            border = BorderStroke(
                1.dp,
                if (notificationAccessEnabled) {
                    ScannerSafe.copy(alpha = 0.35f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                }
            )
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(
                                if (notificationAccessEnabled) {
                                    ScannerSafe
                                } else {
                                    ScannerWarning
                                },
                                CircleShape
                            )
                    )

                    Text(
                        if (notificationAccessEnabled) {
                            "AUTOMATIC PROTECTION ACTIVE"
                        } else {
                            "AUTOMATIC PROTECTION DISABLED"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = if (notificationAccessEnabled) {
                            ScannerSafe
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    if (notificationAccessEnabled) {
                        "WhatsApp Shield has notification access and can analyse supported incoming WhatsApp notifications."
                    } else {
                        "Enable notification access to allow WhatsApp Shield to analyse supported incoming WhatsApp notifications automatically."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (!notificationAccessEnabled) {
                    Button(
                        onClick = onEnableNotifications,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(13.dp)
                    ) {
                        Text(
                            "Enable Notification Access",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UrlSecurityCard(
    verdict: String,
    checks: List<com.whatsappshield.network.UrlCheckResult>
) {
    val accent = when (verdict) {
        "MALICIOUS" -> ScannerScam
        "NO_KNOWN_THREAT" -> ScannerSafe
        "UNAVAILABLE" -> ScannerWarning
        else -> MaterialTheme.colorScheme.primary
    }

    val heading = when (verdict) {
        "MALICIOUS" -> "MALICIOUS URL DETECTED"
        "NO_KNOWN_THREAT" -> "NO KNOWN URL THREATS"
        "UNAVAILABLE" -> "URL VERIFICATION UNAVAILABLE"
        else -> "NO URL TO CHECK"
    }

    val description = when (verdict) {
        "MALICIOUS" -> "Google Safe Browsing identified at least one potentially dangerous URL. Avoid opening it."
        "NO_KNOWN_THREAT" -> "Google Safe Browsing did not find known threats in the checked URLs. This does not guarantee that they are safe."
        "UNAVAILABLE" -> "The URL could not be fully verified. Exercise caution before opening links."
        else -> "No URL was detected in this message."
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = accent.copy(alpha = 0.07f)
        ),
        border = BorderStroke(
            1.dp,
            accent.copy(alpha = 0.25f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .background(accent, CircleShape)
                )

                Text(
                    "GOOGLE SAFE BROWSING",
                    style = MaterialTheme.typography.labelLarge,
                    color = accent,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                heading,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = accent
            )

            Text(
                description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            checks.forEach { check ->
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        check.domain,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )

                    Text(
                        when (check.verdict) {
                            "MALICIOUS" -> "Threat detected"
                            "NO_KNOWN_THREAT" -> "No known threat found"
                            "UNAVAILABLE" -> "Unable to verify"
                            else -> check.verdict.replace("_", " ")
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = when (check.verdict) {
                            "MALICIOUS" -> ScannerScam
                            "NO_KNOWN_THREAT" -> ScannerSafe
                            else -> ScannerWarning
                        },
                        fontWeight = FontWeight.SemiBold
                    )

                    if (check.threatTypes.isNotEmpty()) {
                        Text(
                            "Threat type: ${check.threatTypes.joinToString(", ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Text(
                "URL reputation is checked separately from the machine learning message classification.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ResultInformationCard(
    title: String,
    value: String,
    description: String,
    accent: Color
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = accent.copy(alpha = 0.07f)
        ),
        border = BorderStroke(
            1.dp,
            accent.copy(alpha = 0.25f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                title,
                style = MaterialTheme.typography.labelLarge,
                color = accent,
                fontWeight = FontWeight.Bold
            )

            Text(
                value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AnalysisPlaceholder(
    title: String,
    description: String,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    symbol: String = "⌕"
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(54.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    symbol,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            color = color,
            fontWeight = FontWeight.SemiBold
        )

        Text(
            description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
