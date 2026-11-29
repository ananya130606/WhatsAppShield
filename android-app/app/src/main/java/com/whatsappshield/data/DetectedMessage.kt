package com.whatsappshield.data

data class DetectedMessage(
    val sender: String,
    val messageText: String,
    val urls: List<String>,
    val packageName: String,
    val timestamp: Long,
    val isGroupNotification: Boolean
)
