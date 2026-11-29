
package com.whatsappshield

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.whatsappshield.ui.theme.*

@Composable
fun SettingsScreen(
    notificationAccessEnabled: Boolean,
    onOpenNotificationSettings: () -> Unit,
    themeMode: String,
    onThemeChange: (String) -> Unit,
    smsMonitoringEnabled: Boolean,
    onSmsMonitoringChange: (Boolean) -> Unit
) {
    val context = LocalContext.current

    val versionName = try {
        context.packageManager
            .getPackageInfo(context.packageName, 0)
            .versionName ?: "1.0"
    } catch (e: Exception) {
        "1.0"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Column {
            Text(
                text = "PREFERENCES",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(5.dp))

            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Personalise your experience and manage your security preferences.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        SettingsSectionTitle("Appearance")

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "App Theme",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    text = "Choose how WhatsApp Shield looks on your device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = themeMode == "SYSTEM",
                        onClick = { onThemeChange("SYSTEM") },
                        label = { Text("System") },
                        modifier = Modifier.weight(1f)
                    )

                    FilterChip(
                        selected = themeMode == "LIGHT",
                        onClick = { onThemeChange("LIGHT") },
                        label = { Text("Light") },
                        modifier = Modifier.weight(1f)
                    )

                    FilterChip(
                        selected = themeMode == "DARK",
                        onClick = { onThemeChange("DARK") },
                        label = { Text("Dark") },
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    text = when (themeMode) {
                        "LIGHT" -> "Light mode is currently active."
                        "DARK" -> "Dark mode is currently active."
                        else -> "Following your device's system appearance."
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        SettingsSectionTitle("App Information")

        SettingsInfoCard(
            title = "WhatsApp Shield",
            description = "AI-powered scam detection and protection for WhatsApp and SMS messages.",
            detail = "Version $versionName"
        )

        SettingsSectionTitle("AI Detection Engine")

        SettingsInfoCard(
            title = "Linear Support Vector Machine",
            description = "Uses combined word-level and character-level TF-IDF features to analyse message patterns.",
            detail = "Model: Linear SVM"
        )

        SettingsInfoCard(
            title = "Decision Score",
            description = "The model compares its decision score against a detection threshold to classify a message as potentially fraudulent or safe.",
            detail = "The score is not a probability or confidence percentage."
        )

        SettingsSectionTitle("Notification Access")

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "WhatsApp Monitoring",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    text = if (notificationAccessEnabled) {
                        "Notification access is enabled. WhatsApp Shield can analyse supported incoming WhatsApp notifications."
                    } else {
                        "Notification access is disabled. Enable it to allow WhatsApp Shield to analyse incoming WhatsApp notifications."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = if (notificationAccessEnabled) {
                        "Access enabled"
                    } else {
                        "Access not enabled"
                    },
                    color = if (notificationAccessEnabled) {
                        SafeGreen
                    } else {
                        WarningAmber
                    },
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelLarge
                )

                Button(
                    onClick = onOpenNotificationSettings,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(
                        if (notificationAccessEnabled) {
                            "Manage Notification Access"
                        } else {
                            "Enable Notification Access"
                        }
                    )
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = "SMS Monitoring",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )

                        Text(
                            text = if (smsMonitoringEnabled) {
                                "SMS monitoring is enabled."
                            } else {
                                "SMS monitoring is currently disabled."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Switch(
                        checked = smsMonitoringEnabled,
                        onCheckedChange = onSmsMonitoringChange
                    )
                }

                Text(
                    text = "When enabled, WhatsApp Shield analyses supported notifications from your device's current default SMS application. Message previews must be visible for analysis.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = if (smsMonitoringEnabled) {
                        "SMS protection enabled"
                    } else {
                        "SMS protection disabled"
                    },
                    color = if (smsMonitoringEnabled) {
                        SafeGreen
                    } else {
                        WarningAmber
                    },
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        SettingsSectionTitle("Privacy & Data")

        SettingsInfoCard(
            title = "Message Processing",
            description = "Supported WhatsApp and SMS notification messages are sent to the configured backend for AI analysis. The backend returns a classification and recommendation."
        )

        SettingsInfoCard(
            title = "Detection History",
            description = "Detection records are stored in the app's local SQLite database so you can review previous scam and safe message detections."
        )

        SettingsInfoCard(
            title = "Your Responsibility",
            description = "Avoid sharing sensitive personal information. A safe classification does not guarantee that a message or sender is trustworthy."
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "WHATSAPP SHIELD",
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "Stay alert. Stay protected.",
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SettingsSectionTitle(title: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "●",
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.titleMedium
        )

        Spacer(modifier = Modifier.padding(end = 4.dp))

        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun SettingsInfoCard(
    title: String,
    description: String,
    detail: String? = null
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
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (detail != null) {
                Text(
                    text = detail,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
