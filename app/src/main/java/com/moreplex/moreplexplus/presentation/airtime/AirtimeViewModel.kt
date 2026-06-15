package com.moreplex.moreplexplus.presentation.airtime

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.core.util.PaymentMethod
import com.moreplex.moreplexplus.core.util.PaymentMethods
import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import com.moreplex.moreplexplus.data.remote.api.MoreplexApiService
import com.moreplex.moreplexplus.data.remote.dto.payment.CryptoInvoiceRequest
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
    val deliveryError: String? = null,
    // Payment-method picker + crypto WebView
    val showMethodPicker: Boolean = false,
    val methods: List<PaymentMethod> = PaymentMethods.vtu,
    val cryptoInvoiceUrl: String? = null,
    val pendingAmount: Double = 0.0,
    val userCountry: String = ""
)

@HiltViewModel
class AirtimeViewModel @Inject constructor(
    private val api: MoreplexApiService,
    private val preferencesManager: PreferencesManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(AirtimeUiState())
    val uiState: StateFlow<AirtimeUiState> = _uiState.asStateFlow()

    private var pendingPaymentRef: String? = null
    private var pendingAmount = 0
    private var pendingNetwork = ""
    private var pendingUserId = ""
    private var pendingUserEmail = ""
    private var pendingUserPhone = ""
    private var userCountry = ""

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
                        pendingPaymentRef = paymentRef
                        pendingAmount = amount
                        pendingNetwork = network
                        pendingUserId = preferencesManager.userId.first()?.toString() ?: ""
                        pendingUserEmail = preferencesManager.userEmail.first() ?: ""
                        pendingUserPhone = preferencesManager.userPhoneNumber.first() ?: phoneNumber
                        userCountry = preferencesManager.userCountry.first() ?: ""
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                requestId = requestId,
                                showMethodPicker = true,
                                pendingAmount = amount.toDouble(),
                                userCountry = userCountry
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

    fun dismissMethodPicker() {
        _uiState.update { it.copy(showMethodPicker = false) }
    }

    /** Route the chosen payment method (the transaction is already created). */
    fun payWith(method: PaymentMethod) {
        _uiState.update { it.copy(showMethodPicker = false) }
        when (method) {
            PaymentMethod.CRYPTO -> payCrypto()
            else -> _uiState.update {
                it.copy(
                    oPayLaunchParams = OPayLaunchParams(
                        reference = pendingPaymentRef ?: return,
                        amountKobo = pendingAmount.toLong() * 100L,
                        productName = "Airtime - $pendingNetwork",
                        userId = pendingUserId,
                        userName = "",
                        userPhone = pendingUserPhone,
                        userEmail = pendingUserEmail
                    )
                )
            }
        }
    }

    private fun payCrypto() {
        val rid = _uiState.value.requestId ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val response = api.createCryptoInvoice(
                    locale = "en",
                    request = CryptoInvoiceRequest(
                        reference = rid,
                        amount = pendingAmount.toDouble(),
                        description = "Airtime - $pendingNetwork",
                        returnUrl = "moreplexplus://payment/success"
                    )
                )
                val url = response.body()?.data?.redirectUrl
                if (response.isSuccessful && !url.isNullOrBlank()) {
                    _uiState.update { it.copy(isLoading = false, cryptoInvoiceUrl = url) }
                } else {
                    _uiState.update { it.copy(isLoading = false, error = "Failed to create crypto invoice") }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.message ?: "An error occurred") }
            }
        }
    }

    fun clearCryptoInvoiceUrl() {
        _uiState.update { it.copy(cryptoInvoiceUrl = null) }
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
            repeat(30) {
                try {
                    val resp = api.verifyAirtime(rid)
                    if (resp.isSuccessful && resp.body()?.success == true) {
                        _uiState.update { it.copy(isDelivering = false, delivered = true) }
                        return@launch
                    }
                    // Check for vtpass_failed status - payment successful but delivery failed
                    if (resp.body()?.data?.status == "vtpass_failed") {
                        _uiState.update {
                            it.copy(
                                isDelivering = false,
                                delivered = false,
                                deliveryError = resp.body()?.message ?: "Payment successful but airtime delivery failed. Please contact support."
                            )
                        }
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
