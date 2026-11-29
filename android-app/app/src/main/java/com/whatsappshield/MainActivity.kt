
package com.whatsappshield

import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider
import com.whatsappshield.data.DashboardStats
import com.whatsappshield.data.DetectionHistoryDatabase
import com.whatsappshield.data.DetectionRecord
import com.whatsappshield.network.PredictionResponse
import com.whatsappshield.ui.theme.WhatsappShieldTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    private var notificationAccessEnabled by mutableStateOf(false)

    override fun onResume() {
        super.onResume()
        notificationAccessEnabled = isNotificationAccessEnabled(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val predictionViewModel =
            ViewModelProvider(this)[PredictionViewModel::class.java]

        val historyDatabase =
            DetectionHistoryDatabase(applicationContext)

        setContent {
            val preferences = remember {
                getSharedPreferences(
                    "whatsapp_shield_preferences",
                    MODE_PRIVATE
                )
            }

            var themeMode by remember {
                mutableStateOf(
                    preferences.getString("theme_mode", "SYSTEM") ?: "SYSTEM"
                )
            }

            var smsMonitoringEnabled by remember {
                mutableStateOf(
                    preferences.getBoolean("sms_monitoring_enabled", false)
                )
            }

            val darkTheme = when (themeMode) {
                "LIGHT" -> false
                "DARK" -> true
                else -> isSystemInDarkTheme()
            }

            var message by remember { mutableStateOf("") }
            var currentScreen by remember { mutableStateOf("Dashboard") }

            var selectedRecord by remember {
                mutableStateOf<DetectionRecord?>(null)
            }

            val predictionState by
            predictionViewModel.predictionState.collectAsState()

            var dashboardStats by remember {
                mutableStateOf(DashboardStats(0, 0, 0, 0.0))
            }

            val historyRecords = remember {
                mutableStateListOf<DetectionRecord>()
            }

            val recentRecords = remember {
                mutableStateListOf<DetectionRecord>()
            }

            val navigationItems = listOf(
                "Dashboard",
                "Scanner",
                "History",
                "Analytics",
                "Settings"
            )

            LaunchedEffect(currentScreen) {
                val records = withContext(Dispatchers.IO) {
                    historyDatabase.getAllDetections()
                }

                val stats = withContext(Dispatchers.IO) {
                    historyDatabase.getDashboardStats()
                }

                historyRecords.clear()
                historyRecords.addAll(records)

                recentRecords.clear()
                recentRecords.addAll(records.take(5))

                dashboardStats = stats
            }

            WhatsappShieldTheme(darkTheme = darkTheme) {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 6.dp
                        ) {
                            navigationItems.forEach { screen ->
                                NavigationBarItem(
                                    selected = currentScreen == screen,
                                    onClick = {
                                        currentScreen = screen
                                    },
                                    icon = {
                                        Text(
                                            text = when (screen) {
                                                "Dashboard" -> "⌂"
                                                "Scanner" -> "⌕"
                                                "History" -> "◷"
                                                "Analytics" -> "▥"
                                                "Settings" -> "⚙"
                                                else -> "•"
                                            },
                                            fontSize = 22.sp
                                        )
                                    },
                                    label = {
                                        Text(screen)
                                    },
                                    alwaysShowLabel = true,
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        when (currentScreen) {

                            "Dashboard" -> {
                                DashboardScreen(
                                    stats = dashboardStats,
                                    recentRecords = recentRecords,
                                    onOpenScanner = {
                                        currentScreen = "Scanner"
                                    },
                                    onOpenHistory = {
                                        currentScreen = "History"
                                    },
                                    onRecordClick = {
                                        selectedRecord = it
                                    }
                                )
                            }

                            "Scanner" -> {
                                ScannerScreen(
                                    message = message,
                                    onMessageChange = {
                                        message = it
                                        predictionViewModel.analyzeMessage(it)
                                    },
                                    predictionState = predictionState,
                                    onSaveDetection = {
                                        predictionViewModel.saveCurrentDetection()
                                    },
                                    onEnableNotifications = {
                                        startActivity(
                                            Intent(
                                                Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS
                                            )
                                        )
                                    },
                                    notificationAccessEnabled = notificationAccessEnabled
                                )
                            }

                            "History" -> {
                                HistoryScreen(
                                    records = historyRecords,
                                    onClearHistory = {
                                        historyDatabase.clearHistory()
                                        historyRecords.clear()
                                        recentRecords.clear()
                                        dashboardStats = DashboardStats(
                                            0, 0, 0, 0.0
                                        )
                                    }
                                )
                            }

                            "Analytics" -> {
                                AnalyticsScreen(
                                    records = historyRecords
                                )
                            }

                            "Settings" -> {
                                SettingsScreen(
                                    notificationAccessEnabled = notificationAccessEnabled,
                                    onOpenNotificationSettings = {
                                        startActivity(
                                            Intent(
                                                Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS
                                            )
                                        )
                                    },
                                    themeMode = themeMode,
                                    onThemeChange = { selectedMode ->
                                        themeMode = selectedMode
                                        preferences.edit()
                                            .putString("theme_mode", selectedMode)
                                            .apply()
                                    },
                                    smsMonitoringEnabled = smsMonitoringEnabled,
                                    onSmsMonitoringChange = { enabled ->
                                        smsMonitoringEnabled = enabled
                                        preferences.edit()
                                            .putBoolean("sms_monitoring_enabled", enabled)
                                            .apply()
                                    }
                                )
                            }
                        }

                        selectedRecord?.let { record ->
                            AlertDialog(
                                onDismissRequest = {
                                    selectedRecord = null
                                },
                                title = {
                                    Text(
                                        if (record.isScam) {
                                            "Potential Scam"
                                        } else {
                                            "Safe Message"
                                        }
                                    )
                                },
                                text = {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text("Sender: ${record.sender}")
                                        Text("Message: ${record.message}")
                                        Text("Classification: ${record.classification}")
                                        Text("Threat category: ${record.threatCategory}")
                                        Text("Decision score: ${record.decisionScore}")
                                        Text("Source: ${record.source}")
                                        Text(record.recommendation)
                                    }
                                },
                                confirmButton = {
                                    TextButton(
                                        onClick = {
                                            selectedRecord = null
                                        }
                                    ) {
                                        Text("Close")
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PredictionResult(response: PredictionResponse) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = if (response.isScam) {
                "Potential scam detected"
            } else {
                "No scam indicators detected"
            },
            color = if (response.isScam) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.primary
            },
            style = MaterialTheme.typography.titleMedium
        )

        Text("Classification: ${response.classification}")
        Text("Decision score: ${response.decisionScore}")
        Text(response.recommendation)
    }
}

fun isNotificationAccessEnabled(context: android.content.Context): Boolean {
    val enabledListeners = Settings.Secure.getString(
        context.contentResolver,
        "enabled_notification_listeners"
    ) ?: return false

    return enabledListeners.split(':').any {
        ComponentName.unflattenFromString(it)?.packageName == context.packageName
    }
}
