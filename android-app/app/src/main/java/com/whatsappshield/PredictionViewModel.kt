
package com.whatsappshield

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.whatsappshield.data.DetectionHistoryDatabase
import com.whatsappshield.data.PredictionRepository
import com.whatsappshield.network.PredictionResponse
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed class PredictionState {
    object Idle : PredictionState()

    object Loading : PredictionState()

    data class Success(
        val response: PredictionResponse,
        val isSaved: Boolean = false
    ) : PredictionState()

    data class Error(
        val message: String
    ) : PredictionState()
}

class PredictionViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val repository = PredictionRepository()

    private val historyDatabase =
        DetectionHistoryDatabase(application)

    private val _predictionState =
        MutableStateFlow<PredictionState>(PredictionState.Idle)

    val predictionState: StateFlow<PredictionState> =
        _predictionState.asStateFlow()

    private var predictionJob: Job? = null
    private var latestText = ""

    fun analyzeMessage(text: String) {
        predictionJob?.cancel()
        latestText = text

        if (text.isBlank()) {
            _predictionState.value = PredictionState.Idle
            return
        }

        _predictionState.value = PredictionState.Loading

        predictionJob = viewModelScope.launch {
            try {
                delay(650)

                val result = repository.checkMessage(text)

                if (latestText != text) return@launch

                _predictionState.value =
                    PredictionState.Success(result)

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _predictionState.value = PredictionState.Error(
                    "Unable to analyse message. Check your connection and try again."
                )
            }
        }
    }

    fun saveCurrentDetection() {
        val currentState = _predictionState.value

        if (currentState !is PredictionState.Success ||
            currentState.isSaved ||
            latestText.isBlank()
        ) {
            return
        }

        val text = latestText
        val response = currentState.response

        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    historyDatabase.saveDetection(
                        sender = "Manual Check",
                        message = text,
                        classification = response.classification,
                        isScam = response.isScam,
                        decisionScore = response.decisionScore,
                        recommendation = response.recommendation,
                        timestamp = System.currentTimeMillis(),
                        source = "MANUAL",
                        sourceId = "manual:${System.currentTimeMillis()}",
                        threatCategory = response.threatCategory
                    )
                }

                _predictionState.value =
                    PredictionState.Success(response, true)

            } catch (e: Exception) {
                _predictionState.value = PredictionState.Error(
                    "Unable to save detection. Please try again."
                )
            }
        }
    }
}
