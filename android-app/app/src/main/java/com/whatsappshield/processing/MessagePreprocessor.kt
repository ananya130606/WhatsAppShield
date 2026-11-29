package com.whatsappshield.processing

import java.util.Locale

object MessagePreprocessor {

    private val urlPattern = Regex(
        """(?i)\b(?:https?://|www\.)[^\s<>"']+"""
    )

    fun normalizeText(text: String): String {
        return text
            .replace(Regex("\\s+"), " ")
            .trim()
            .lowercase(Locale.ROOT)
    }

    fun extractUrls(text: String): List<String> {
        return urlPattern.findAll(text)
            .map { it.value.trimEnd('.', ',', '!', '?', ')', ']') }
            .distinct()
            .toList()
    }
}
