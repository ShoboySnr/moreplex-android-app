package com.moreplex.moreplexplus.presentation.electricity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.core.util.MobileMoneyProvider
import com.moreplex.moreplexplus.core.util.PawaPay
import com.moreplex.moreplexplus.core.util.PaymentMethod
import com.moreplex.moreplexplus.core.util.PaymentMethods
import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import com.moreplex.moreplexplus.data.remote.api.MoreplexApiService
import com.moreplex.moreplexplus.data.remote.dto.payment.CryptoInvoiceRequest
import com.moreplex.moreplexplus.data.remote.dto.vtu.ElectricityDisco
import com.moreplex.moreplexplus.data.remote.dto.vtu.ElectricityPurchaseRequest
import com.moreplex.moreplexplus.data.remote.dto.vtu.ElectricityVerifyRequest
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

data class ElectricityUiState(
    val discos: List<ElectricityDisco> = emptyList(),
    val isVerifying: Boolean = false,
    val meterName: String? = null,     // verified customer name
    val verifyError: String? = null,
    val isPurchasing: Boolean = false,
    val oPayLaunchParams: OPayLaunchParams? = null,
    val requestId: String? = null,
    val purchaseError: String? = null,
    val isDelivering: Boolean = false,
    val delivered: Boolean = false,
    val deliveryPending: Boolean = false,
    val deliveryError: String? = null,
    val detailTransaction: com.moreplex.moreplexplus.data.remote.dto.transaction.TransactionDto? = null,
    val showMethodPicker: Boolean = false,
    val methods: List<PaymentMethod> = PaymentMethods.vtu,
    val cryptoInvoiceUrl: String? = null,
    val pendingAmount: Double = 0.0,
    val userCountry: String = "",
    val showMobileMoneyModal: Boolean = false,
    val mobileMoneyProviders: List<MobileMoneyProvider> = emptyList(),
    val mobileMoneyStatus: MobileMoneyStatus = MobileMoneyStatus.IDLE,
    val mobileMoneyMessage: String? = null
)

@HiltViewModel
class ElectricityViewModel @Inject constructor(
    private val api: MoreplexApiService,
    private val preferencesManager: PreferencesManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(ElectricityUiState())
    val uiState: StateFlow<ElectricityUiState> = _uiState.asStateFlow()

    private var pendingPaymentRef: String? = null
    private var pendingAmount = 0
    private var pendingDisco = ""
    private var pendingUserId = ""
    private var pendingUserEmail = ""
    private var pendingUserPhone = ""

    init { loadDiscos() }

    fun loadDiscos() {
        viewModelScope.launch {
            try {
                val r = api.getElectricityDiscos()
                if (r.isSuccessful) r.body()?.data?.let { list -> _uiState.update { it.copy(discos = list) } }
            } catch (_: Exception) {}
        }
    }

    fun clearVerification() {
        _uiState.update { it.copy(meterName = null, verifyError = null) }
    }

    fun verifyMeter(serviceId: Int, disco: String, meterNo: String) {
        if (serviceId == 0 || disco.isBlank() || meterNo.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isVerifying = true, verifyError = null, meterName = null) }
            try {
                val r = api.verifyElectricity(ElectricityVerifyRequest(serviceId, meterNo, disco))
                val body = r.body()
                if (r.isSuccessful && body?.success == true) {
                    _uiState.update { it.copy(isVerifying = false, meterName = body.meterName) }
                } else {
                    _uiState.update { it.copy(isVerifying = false, verifyError = body?.message ?: "meter_verify_failed") }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isVerifying = false, verifyError = e.message ?: "verification_failed") }
            }
        }
    }

    fun purchase(serviceId: Int, disco: String, meterNo: String, amount: Int, phone: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isPurchasing = true, purchaseError = null, oPayLaunchParams = null) }
            try {
                val r = api.purchaseElectricity(
                    ElectricityPurchaseRequest(
                        serviceId = serviceId,
                        disco = disco,
                        meterNo = meterNo,
                        amount = amount,
                        phoneNumber = phone,
                        customerName = _uiState.value.meterName
                    )
                )
                val body = r.body()
                if (r.isSuccessful && body?.success == true) {
                    val requestId = body.data?.requestId
                    val paymentRef = body.data?.paymentRef
                    if (requestId != null && paymentRef != null) {
                        pendingPaymentRef = paymentRef
                        pendingAmount = amount
                        pendingDisco = disco
                        pendingUserId = preferencesManager.userId.first()?.toString() ?: ""
                        pendingUserEmail = preferencesManager.userEmail.first() ?: ""
                        pendingUserPhone = preferencesManager.userPhoneNumber.first() ?: phone
                        val country = preferencesManager.userCountry.first() ?: ""
                        _uiState.update {
                            it.copy(
                                isPurchasing = false,
                                requestId = requestId,
                                showMethodPicker = true,
                                pendingAmount = amount.toDouble(),
                                userCountry = country,
                                methods = PaymentMethods.forVtu(country)
                            )
                        }
                    } else {
                        _uiState.update { it.copy(isPurchasing = false, purchaseError = body.message ?: "missing_payment_reference") }
                    }
                } else {
                    _uiState.update { it.copy(isPurchasing = false, purchaseError = body?.message ?: "payment_init_failed") }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isPurchasing = false, purchaseError = e.message ?: "purchase_failed") }
            }
        }
    }

    fun dismissMethodPicker() { _uiState.update { it.copy(showMethodPicker = false) } }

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
                    productName = "Electricity - $pendingDisco",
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
            _uiState.update { it.copy(isPurchasing = true) }
            try {
                val response = api.createPayPalVtuPayment(
                    VtuPayPalRequest(
                        reference = rid,
                        amount = pendingAmount.toDouble(),
                        description = "Electricity - $pendingDisco",
                        returnUrl = "moreplexplus://payment/success",
                        cancelUrl = "moreplexplus://payment/cancel"
                    )
                )
                val url = response.body()?.data?.approvalUrl
                if (response.isSuccessful && !url.isNullOrBlank()) {
                    _uiState.update { it.copy(isPurchasing = false, cryptoInvoiceUrl = url) }
                } else {
                    _uiState.update { it.copy(isPurchasing = false, purchaseError = "paypal_create_failed") }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isPurchasing = false, purchaseError = e.message ?: "an_error_occurred") }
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
                        description = "Electricity - $pendingDisco"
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
                val resp = api.verifyBill(rid)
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
            _uiState.update { it.copy(isPurchasing = true) }
            try {
                val response = api.createCryptoInvoice(
                    locale = "en",
                    request = CryptoInvoiceRequest(
                        reference = rid,
                        amount = pendingAmount.toDouble(),
                        description = "Electricity - $pendingDisco",
                        returnUrl = "moreplexplus://payment/success"
                    )
                )
                val url = response.body()?.data?.redirectUrl
                if (response.isSuccessful && !url.isNullOrBlank()) {
                    _uiState.update { it.copy(isPurchasing = false, cryptoInvoiceUrl = url) }
                } else {
                    _uiState.update { it.copy(isPurchasing = false, purchaseError = "crypto_invoice_failed") }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isPurchasing = false, purchaseError = e.message ?: "an_error_occurred") }
            }
        }
    }

    fun clearCryptoInvoiceUrl() { _uiState.update { it.copy(cryptoInvoiceUrl = null) } }

    fun clearOPayLaunchParams() { _uiState.update { it.copy(oPayLaunchParams = null) } }
    fun clearPurchaseError() { _uiState.update { it.copy(purchaseError = null) } }

    /**
     * After payment, poll verify.
     */
    fun verifyAndDeliver() {
        val rid = _uiState.value.requestId ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isDelivering = true, delivered = false, deliveryPending = false, deliveryError = null) }
            repeat(30) {
                try {
                    val resp = api.verifyBill(rid)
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

    fun clearDelivery() {
        _uiState.update { it.copy(isDelivering = false, delivered = false, deliveryPending = false, deliveryError = null, requestId = null, detailTransaction = null) }
    }

    /** Fetch the meter token after a successful payment. */
    suspend fun fetchToken(requestId: String): String? {
        return try {
            val r = api.verifyBill(requestId)
            r.body()?.data?.token
        } catch (_: Exception) { null }
    }
}
