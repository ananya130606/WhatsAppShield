
package com.whatsappshield.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Notification
import android.os.Build
import android.provider.Telephony
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import androidx.core.app.NotificationCompat
import com.google.gson.Gson
import com.whatsappshield.data.DetectedMessage
import com.whatsappshield.data.DetectionHistoryDatabase
import com.whatsappshield.network.MessageRequest
import com.whatsappshield.network.RetrofitClient
import com.whatsappshield.processing.MessagePreprocessor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class NotificationMonitorService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val channelId = "whatsapp_scam_alerts"

    private val historyDatabase by lazy {
        DetectionHistoryDatabase(applicationContext)
    }

    private val gson = Gson()

    override fun onListenerConnected() {
        super.onListenerConnected()
        createNotificationChannel()
        Log.d("WhatsAppShield", "Monitoring connected")
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        super.onNotificationPosted(sbn)

        val packageName = sbn.packageName

        val isWhatsApp = packageName == "com.whatsapp" ||
                packageName == "com.whatsapp.w4b"

        val preferences = getSharedPreferences(
            "whatsapp_shield_preferences",
            MODE_PRIVATE
        )

        val smsMonitoringEnabled = preferences.getBoolean(
            "sms_monitoring_enabled",
            false
        )

        val defaultSmsPackage = Telephony.Sms.getDefaultSmsPackage(this)

        val isSms = smsMonitoringEnabled &&
                !defaultSmsPackage.isNullOrBlank() &&
                packageName == defaultSmsPackage

        if (!isWhatsApp && !isSms) {
            return
        }

        val messageSource = if (isSms) "SMS" else "WHATSAPP"
        val sourceLabel = if (isSms) "SMS" else "WhatsApp"

        val extras = sbn.notification.extras

        val sender = extras
            .getCharSequence(Notification.EXTRA_TITLE)
            ?.toString()
            .orEmpty()

        val messages = mutableListOf<String>()

        val normalText = extras
            .getCharSequence(Notification.EXTRA_TEXT)
            ?.toString()

        val expandedText = extras
            .getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?.toString()

        if (!normalText.isNullOrBlank()) {
            messages.add(normalText)
        }

        if (!expandedText.isNullOrBlank() &&
            expandedText !in messages
        ) {
            messages.add(expandedText)
        }

        val messageText = messages.joinToString(" ").trim()

        if (messageText.isBlank()) {
            Log.d(
                "WhatsAppShield",
                "$sourceLabel notification received, but message text is unavailable"
            )
            return
        }

        val normalizedText =
            MessagePreprocessor.normalizeText(messageText)

        val urls =
            MessagePreprocessor.extractUrls(messageText)

        val detectedMessage = DetectedMessage(
            sender = sender,
            messageText = normalizedText,
            urls = urls,
            packageName = packageName,
            timestamp = sbn.postTime,
            isGroupNotification = sbn.isGroup
        )

        Log.d("WhatsAppShield", "$sourceLabel message extracted: $messageText")
        Log.d("WhatsAppShield", "Sender: ${detectedMessage.sender}")
        Log.d("WhatsAppShield", "URL count: ${detectedMessage.urls.size}")

        serviceScope.launch {
            try {
                val response = RetrofitClient.api.predictMessage(
                    MessageRequest(messageText)
                )

                Log.d(
                    "WhatsAppShield",
                    "$sourceLabel ML classification: ${response.classification}"
                )

                Log.d(
                    "WhatsAppShield",
                    "Decision score: ${response.decisionScore}"
                )

                Log.d(
                    "WhatsAppShield",
                    "Threat category: ${response.threatCategory}"
                )

                Log.d(
                    "WhatsAppShield",
                    "URL verdict: ${response.urlVerdict}"
                )

                Log.d(
                    "WhatsAppShield",
                    "URL checks: ${gson.toJson(response.urlChecks)}"
                )

                val urlChecksJson = gson.toJson(response.urlChecks)

                historyDatabase.saveDetection(
                    sender = sender,
                    message = messageText,
                    classification = response.classification,
                    isScam = response.isScam,
                    decisionScore = response.decisionScore,
                    recommendation = response.recommendation,
                    timestamp = sbn.postTime,
                    source = messageSource,
                    sourceId = "${messageSource.lowercase()}:${sbn.key}:${sbn.postTime}",
                    threatCategory = response.threatCategory,
                    urlVerdict = response.urlVerdict,
                    urlChecksJson = urlChecksJson
                )

                Log.d(
                    "WhatsAppShield",
                    "$sourceLabel detection and URL results saved to history"
                )

                if (response.isScam) {
                    showScamAlert(
                        sender = sender,
                        message = messageText,
                        recommendation = response.recommendation,
                        notificationKey = sbn.key,
                        sourceLabel = sourceLabel
                    )
                } else {
                    Log.d(
                        "WhatsAppShield",
                        "$sourceLabel: No scam indicators detected"
                    )
                }

                val maliciousUrls = response.urlChecks.filter {
                    it.verdict.equals("MALICIOUS", ignoreCase = true)
                }

                val hasMaliciousUrl =
                    response.urlVerdict.equals("MALICIOUS", ignoreCase = true) ||
                            maliciousUrls.isNotEmpty()

                if (hasMaliciousUrl && maliciousUrls.isNotEmpty()) {
                    showMaliciousUrlAlert(
                        sender = sender,
                        domains = maliciousUrls.map { it.domain }.distinct(),
                        notificationKey = sbn.key,
                        sourceLabel = sourceLabel
                    )
                } else if (hasMaliciousUrl) {
                    Log.w(
                        "WhatsAppShield",
                        "$sourceLabel URL verdict is MALICIOUS, but no malicious URL details were returned"
                    )
                } else {
                    Log.d(
                        "WhatsAppShield",
                        "$sourceLabel: No malicious URLs confirmed by backend"
                    )
                }

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(
                    "WhatsAppShield",
                    "$sourceLabel message analysis failed",
                    e
                )
            }
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Scam Protection Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts for potentially fraudulent messages and links"
            }

            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }
    }

    private fun showScamAlert(
        sender: String,
        message: String,
        recommendation: String,
        notificationKey: String,
        sourceLabel: String
    ) {
        val notification = NotificationCompat.Builder(
            this,
            channelId
        )
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("Potential $sourceLabel Scam Detected")
            .setContentText("Message from $sender")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("Message: $message\n\n$recommendation")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        try {
            val manager = getSystemService(NotificationManager::class.java)
            manager.notify(notificationKey, 1001, notification)

            Log.d("WhatsAppShield", "$sourceLabel scam alert displayed")
        } catch (e: SecurityException) {
            Log.e("WhatsAppShield", "Scam alert permission not granted", e)
        }
    }

    private fun showMaliciousUrlAlert(
        sender: String,
        domains: List<String>,
        notificationKey: String,
        sourceLabel: String
    ) {
        val domainText = domains.joinToString(", ")

        val notification = NotificationCompat.Builder(
            this,
            channelId
        )
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("Dangerous $sourceLabel Link Detected")
            .setContentText("A malicious link was found in a message from $sender")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(
                        "Google Safe Browsing identified a potentially dangerous link.\n\n" +
                                "Domain: $domainText\n\n" +
                                "Do not open the link or enter personal information."
                    )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        try {
            val manager = getSystemService(NotificationManager::class.java)
            manager.notify(notificationKey, 1002, notification)

            Log.d("WhatsAppShield", "$sourceLabel malicious URL alert displayed")
        } catch (e: SecurityException) {
            Log.e("WhatsAppShield", "URL alert permission not granted", e)
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        Log.d("WhatsAppShield", "Monitoring disconnected")
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}
