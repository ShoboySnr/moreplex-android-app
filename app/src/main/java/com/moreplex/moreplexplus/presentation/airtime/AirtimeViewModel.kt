package com.moreplex.moreplexplus.presentation.airtime

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.core.util.MobileMoneyProvider
import com.moreplex.moreplexplus.core.util.PawaPay
import com.moreplex.moreplexplus.core.util.PaymentMethod
import com.moreplex.moreplexplus.core.util.PaymentMethods
import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import com.moreplex.moreplexplus.data.remote.api.MoreplexApiService
import com.moreplex.moreplexplus.data.remote.dto.payment.CryptoInvoiceRequest
import com.moreplex.moreplexplus.data.remote.dto.vtu.AirtimePurchaseRequest
import com.moreplex.moreplexplus.data.remote.dto.vtu.VtuPawaPayRequest
import com.moreplex.moreplexplus.data.remote.dto.vtu.VtuPayPalRequest
import com.moreplex.moreplexplus.presentation.payment.MobileMoneyStatus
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
    val showMethodPicker: Boolean = false,
    val methods: List<PaymentMethod> = PaymentMethods.vtu,
    val cryptoInvoiceUrl: String? = null,
    val pendingAmount: Double = 0.0,
    val userCountry: String = "",
    val showMobileMoneyModal: Boolean = false,
    val mobileMoneyProviders: List<MobileMoneyProvider> = emptyList(),
    val mobileMoneyStatus: MobileMoneyStatus = MobileMoneyStatus.IDLE,
    val mobileMoneyMessage: String? = null,
    val detailTransaction: com.moreplex.moreplexplus.data.remote.dto.transaction.TransactionDto? = null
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
                                userCountry = userCountry,
                                methods = PaymentMethods.forVtu(userCountry)
                            )
                        }
                    } else {
                        _uiState.update { it.copy(isLoading = false, error = body.message ?: "missing_payment_reference") }
                    }
                } else {
                    _uiState.update {
                        it.copy(isLoading = false, error = body?.message ?: "payment_init_failed")
                    }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.message ?: "an_error_occurred") }
            }
        }
    }

    fun dismissMethodPicker() {
        _uiState.update { it.copy(showMethodPicker = false) }
    }

    fun payWith(method: PaymentMethod) {
        _uiState.update { it.copy(showMethodPicker = false) }
        when (method) {
            PaymentMethod.CRYPTO -> payCrypto()
            PaymentMethod.MOBILE_MONEY -> openMobileMoney()
            else -> {
                val isNigeria = _uiState.value.userCountry.trim().lowercase() in listOf("nigeria", "ng")
                if (isNigeria) payWithOPay() else payWithPayPal()
            }
        }
    }

    private fun payWithOPay() {
        _uiState.update {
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

    private fun payWithPayPal() {
        val rid = _uiState.value.requestId ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val response = api.createPayPalVtuPayment(
                    VtuPayPalRequest(
                        reference = rid,
                        amount = pendingAmount.toDouble(),
                        description = "Airtime - $pendingNetwork",
                        returnUrl = "moreplexplus://payment/success",
                        cancelUrl = "moreplexplus://payment/cancel"
                    )
                )
                val url = response.body()?.data?.approvalUrl
                if (response.isSuccessful && !url.isNullOrBlank()) {
                    _uiState.update { it.copy(isLoading = false, cryptoInvoiceUrl = url) }
                } else {
                    _uiState.update { it.copy(isLoading = false, error = "paypal_create_failed") }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.message ?: "an_error_occurred") }
            }
        }
    }

    private fun openMobileMoney() {
        _uiState.update {
            it.copy(
                showMobileMoneyModal = true,
                mobileMoneyProviders = PawaPay.providersFor(it.userCountry),
                mobileMoneyStatus = MobileMoneyStatus.IDLE,
                mobileMoneyMessage = null
            )
        }
    }

    fun dismissMobileMoney() {
        _uiState.update { it.copy(showMobileMoneyModal = false, mobileMoneyStatus = MobileMoneyStatus.IDLE, mobileMoneyMessage = null) }
    }

    fun submitMobileMoney(phoneNumber: String, provider: String) {
        val rid = _uiState.value.requestId ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(mobileMoneyStatus = MobileMoneyStatus.SUBMITTING) }
            try {
                val response = api.createPawaPayVtuDeposit(
                    VtuPawaPayRequest(
                        reference = rid,
                        amount = pendingAmount.toDouble(),
                        phoneNumber = phoneNumber,
                        provider = provider,
                        country = _uiState.value.userCountry,
                        description = "Airtime - $pendingNetwork"
                    )
                )
                val depositId = response.body()?.data?.depositId
                if (response.isSuccessful && !depositId.isNullOrBlank()) {
                    _uiState.update { it.copy(mobileMoneyStatus = MobileMoneyStatus.WAITING) }
                    pollMobileMoney(rid)
                } else {
                    _uiState.update { it.copy(mobileMoneyStatus = MobileMoneyStatus.FAILED, mobileMoneyMessage = "payment_create_failed") }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(mobileMoneyStatus = MobileMoneyStatus.FAILED, mobileMoneyMessage = e.message ?: "an_error_occurred") }
            }
        }
    }

    private suspend fun pollMobileMoney(rid: String) {
        repeat(30) {
            try {
                val resp = api.verifyAirtime(rid)
                if (resp.isSuccessful && resp.body()?.success == true) {
                    _uiState.update { it.copy(showMobileMoneyModal = false, mobileMoneyStatus = MobileMoneyStatus.SUCCESS, delivered = true) }
                    fetchDetail(rid)
                    return
                }
            } catch (_: Exception) { }
            kotlinx.coroutines.delay(3000)
        }
        _uiState.update { it.copy(showMobileMoneyModal = false, mobileMoneyStatus = MobileMoneyStatus.TIMEOUT, delivered = true, deliveryPending = true) }
        fetchDetail(rid)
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
                    _uiState.update { it.copy(isLoading = false, error = "crypto_invoice_failed") }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.message ?: "an_error_occurred") }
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
                        fetchDetail(rid)
                        return@launch
                    }
                    // Check for vtpass_failed status - payment successful but delivery failed
                    if (resp.body()?.data?.status == "vtpass_failed") {
                        _uiState.update {
                            it.copy(
                                isDelivering = false,
                                delivered = false,
                                deliveryError = resp.body()?.message ?: "delivery_failed_contact_support"
                            )
                        }
                        return@launch
                    }
                } catch (_: Exception) { /* keep polling */ }
                kotlinx.coroutines.delay(3000)
            }
            // Payment went through but delivery is still processing — the webhook will finalize it.
            _uiState.update { it.copy(isDelivering = false, delivered = true, deliveryPending = true) }
            fetchDetail(rid)
        }
    }

    private fun fetchDetail(requestId: String) {
        viewModelScope.launch {
            try {
                val r = api.getTransaction(requestId)
                if (r.isSuccessful) {
                    r.body()?.data?.let { tx -> _uiState.update { it.copy(detailTransaction = tx) } }
                }
            } catch (_: Exception) { }
        }
    }

    fun clearOPayLaunchParams() {
        _uiState.update { it.copy(oPayLaunchParams = null) }
    }

    fun clearDelivery() {
        _uiState.update { it.copy(isDelivering = false, delivered = false, deliveryPending = false, deliveryError = null, requestId = null, detailTransaction = null) }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }
}
