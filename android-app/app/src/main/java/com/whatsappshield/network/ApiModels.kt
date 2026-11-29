
package com.whatsappshield.network

import com.google.gson.annotations.SerializedName

data class MessageRequest(
    val text: String
)

data class UrlCheckResult(
    val url: String,
    val domain: String,
    val verdict: String,
    @SerializedName("google_safe_browsing")
    val googleSafeBrowsing: String,
    @SerializedName("threat_types")
    val threatTypes: List<String> = emptyList()
)

data class PredictionResponse(
    val classification: String,
    @SerializedName("is_scam")
    val isScam: Boolean,
    @SerializedName("decision_score")
    val decisionScore: Double,
    val recommendation: String,
    @SerializedName("threat_category")
    val threatCategory: String,
    @SerializedName("url_verdict")
    val urlVerdict: String = "NOT_CHECKED",
    @SerializedName("url_checks")
    val urlChecks: List<UrlCheckResult> = emptyList()
)
