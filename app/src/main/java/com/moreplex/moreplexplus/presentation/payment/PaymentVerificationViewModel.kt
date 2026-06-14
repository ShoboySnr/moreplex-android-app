package com.moreplex.moreplexplus.presentation.payment

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import com.moreplex.moreplexplus.data.remote.api.MoreplexApiService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PaymentVerificationUiState(
    val isLoading: Boolean = false,
    val isSuccess: Boolean = false,
    val message: String = "",
    val error: String? = null,
    val paymentStatus: String? = null
)

@HiltViewModel
class PaymentVerificationViewModel @Inject constructor(
    private val apiService: MoreplexApiService,
    private val preferencesManager: PreferencesManager
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(PaymentVerificationUiState())
    val uiState: StateFlow<PaymentVerificationUiState> = _uiState.asStateFlow()
    
    fun verifyPayment(reference: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            val locale = preferencesManager.locale.first()
            // Poll up to 12 times at 5s intervals (60s total) to allow OPay webhook time to land
            repeat(12) { attempt ->
                try {
                    val response = apiService.verifyPayment(reference, locale)
                    if (response.isSuccessful && response.body() != null) {
                        val verifyResponse = response.body()!!
                        if (verifyResponse.status && verifyResponse.data != null) {
                            val paymentStatus = verifyResponse.data.status
                            val isPaid = paymentStatus.equals("Paid", ignoreCase = true)
                            if (isPaid) {
                                preferencesManager.clearPaymentReference()
                                _uiState.value = _uiState.value.copy(
                                    isLoading = false,
                                    isSuccess = true,
                                    message = "Thank you for your purchase! Your subscription is now active.",
                                    paymentStatus = paymentStatus
                                )
                                return@launch
                            }
                        }
                    }
                } catch (_: Exception) { /* retry */ }
                // Not confirmed yet — wait 5s before next attempt (skip delay on last attempt)
                if (attempt < 11) delay(5_000)
            }
            // All attempts exhausted
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                isSuccess = false,
                error = "Payment received but activation is taking longer than expected. Please tap Retry or restart the app."
            )
        }
    }
}
