package com.moreplex.moreplexplus.presentation.airtime

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import com.moreplex.moreplexplus.data.remote.api.MoreplexApiService
import com.moreplex.moreplexplus.data.remote.dto.vtpass.AirtimePurchaseRequest
import com.moreplex.moreplexplus.presentation.selectplan.OPayLaunchParams
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AirtimeUiState(
    val isLoading: Boolean = false,
    val oPayLaunchParams: OPayLaunchParams? = null,
    val requestId: String? = null,
    val error: String? = null,
    // Post-payment delivery (polling the verify endpoint, which triggers the VTUGate top-up)
    val isDelivering: Boolean = false,
    val delivered: Boolean = false,
    val deliveryPending: Boolean = false,
    val deliveryError: String? = null
)

@HiltViewModel
class AirtimeViewModel @Inject constructor(
    private val api: MoreplexApiService,
    private val preferencesManager: PreferencesManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(AirtimeUiState())
    val uiState: StateFlow<AirtimeUiState> = _uiState.asStateFlow()

    fun purchase(network: String, phoneNumber: String, amount: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, oPayLaunchParams = null) }
            try {
                val response = api.purchaseAirtime(
                    AirtimePurchaseRequest(
                        network = network,
                        phoneNumber = phoneNumber,
                        amount = amount
                    )
                )
                val body = response.body()
                if (response.isSuccessful && body?.success == true) {
                    val requestId = body.data?.requestId
                    val paymentRef = body.data?.paymentRef
                    if (requestId != null && paymentRef != null) {
                        val userId = preferencesManager.userId.first()?.toString() ?: ""
                        val userEmail = preferencesManager.userEmail.first() ?: ""
                        val userPhone = preferencesManager.userPhoneNumber.first() ?: phoneNumber
                        val amountKobo = amount.toLong() * 100L
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                requestId = requestId,
                                oPayLaunchParams = OPayLaunchParams(
                                    reference = paymentRef,
                                    amountKobo = amountKobo,
                                    productName = "Airtime - $network",
                                    userId = userId,
                                    userName = "",
                                    userPhone = userPhone,
                                    userEmail = userEmail
                                )
                            )
                        }
                    } else {
                        _uiState.update { it.copy(isLoading = false, error = body.message ?: "Missing payment reference") }
                    }
                } else {
                    _uiState.update {
                        it.copy(isLoading = false, error = body?.message ?: "Failed to initiate payment")
                    }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.message ?: "An error occurred") }
            }
        }
    }

    /**
     * After OPay payment, poll the verify endpoint — this is what actually triggers the VTUGate
     * top-up server-side. Without this the airtime is never delivered (the OPay webhook alone is
     * not reliable). Reports delivered/pending so the UI can show the right state.
     */
    fun verifyAndDeliver() {
        val rid = _uiState.value.requestId ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isDelivering = true, delivered = false, deliveryError = null, deliveryPending = false) }
            repeat(20) {
                try {
                    val resp = api.verifyAirtime(rid)
                    if (resp.isSuccessful && resp.body()?.success == true) {
                        _uiState.update { it.copy(isDelivering = false, delivered = true) }
                        return@launch
                    }
                } catch (_: Exception) { /* keep polling */ }
                kotlinx.coroutines.delay(3000)
            }
            // Payment went through but delivery is still processing — the webhook will finalize it.
            _uiState.update { it.copy(isDelivering = false, delivered = true, deliveryPending = true) }
        }
    }

    fun clearOPayLaunchParams() {
        _uiState.update { it.copy(oPayLaunchParams = null) }
    }

    fun clearDelivery() {
        _uiState.update { it.copy(isDelivering = false, delivered = false, deliveryPending = false, deliveryError = null, requestId = null) }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }
}
