package com.whatsappshield.network

import retrofit2.http.Body
import retrofit2.http.POST

interface ApiService {

    @POST("predict")
    suspend fun predictMessage(
        @Body request: MessageRequest
    ): PredictionResponse
}
