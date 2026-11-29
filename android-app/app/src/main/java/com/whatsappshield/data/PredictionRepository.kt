
package com.whatsappshield.data

import com.whatsappshield.network.ApiService
import com.whatsappshield.network.MessageRequest
import com.whatsappshield.network.PredictionResponse
import com.whatsappshield.network.RetrofitClient

class PredictionRepository(
    private val api: ApiService = RetrofitClient.api
) {

    suspend fun checkMessage(text: String): PredictionResponse {
        return api.predictMessage(
            MessageRequest(text)
        )
    }
}
