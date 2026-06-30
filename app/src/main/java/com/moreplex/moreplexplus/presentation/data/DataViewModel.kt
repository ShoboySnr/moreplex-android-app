package com.moreplex.moreplexplus.presentation.data

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.core.util.MobileMoneyProvider
import com.moreplex.moreplexplus.core.util.PawaPay
import com.moreplex.moreplexplus.core.util.PaymentMethod
import com.moreplex.moreplexplus.core.util.PaymentMethods
import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import com.moreplex.moreplexplus.data.remote.api.MoreplexApiService
import com.moreplex.moreplexplus.data.remote.dto.payment.CryptoInvoiceRequest
import com.moreplex.moreplexplus.data.remote.dto.vtu.DataPlanDto
import com.moreplex.moreplexplus.data.remote.dto.vtu.DataPurchaseRequest
import com.moreplex.moreplexplus.data.remote.dto.vtu.VtuPawaPayRequest
import com.moreplex.moreplexplus.data.remote.dto.vtu.VtuPayPalRequest
import com.moreplex.moreplexplus.presentation.payment.MobileMoneyStatus
import com.moreplex.moreplexplus.presentation.selectplan.OPayLaunchParams
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DataPlansUiState(
    val plans: List<DataPlan> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val isPurchasing: Boolean = false,
    val oPayLaunchParams: OPayLaunchParams? = null,
    val requestId: String? = null,
    val purchaseError: String? = null,
    val isDelivering: Boolean = false,
    val delivered: Boolean = false,
    val deliveryPending: Boolean = false,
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
class DataViewModel @Inject constructor(
    private val api: MoreplexApiService,
    private val preferencesManager: PreferencesManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(DataPlansUiState())
    val uiState: StateFlow<DataPlansUiState> = _uiState.asStateFlow()

    private val plansCache = mutableMapOf<String, List<DataPlan>>()

    private var pendingPaymentRef: String? = null
    private var pendingAmount = 0
    private var pendingProductName = ""
    private var pendingUserId = ""
    private var pendingUserEmail = ""
    private var pendingUserPhone = ""

    fun loadPlans(network: String) {
        plansCache[network]?.let { cached ->
            _uiState.update { it.copy(isLoading = false, error = null, plans = cached) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, plans = emptyList()) }
            try {
                val response = api.getDataPlans(network)
                val body = response.body()
                if (response.isSuccessful && (body?.success == true || body?.status == true)) {
                    val plans = body?.data?.mapNotNull { it.toDataPlan() } ?: emptyList()
                    plansCache[network] = plans
                    _uiState.update { it.copy(isLoading = false, plans = plans) }
                } else {
                    _uiState.update { it.copy(isLoading = false, error = "data_plans_load_failed") }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.message ?: "data_plans_load_failed") }
            }
        }
    }

    fun purchase(network: String, phoneNumber: String, plan: DataPlan) {
        viewModelScope.launch {
            _uiState.update { it.copy(isPurchasing = true, purchaseError = null, oPayLaunchParams = null) }
            try {
                val response = api.purchaseData(
                    DataPurchaseRequest(
                        network = network,
                        phoneNumber = phoneNumber,
                        serviceId = plan.serviceId,
                        variationCode = plan.variationCode,
                        amount = plan.amount,
                        planName = plan.name,
                        dataSize = plan.dataSize,
                        validity = plan.validity
                    )
                )
                val body = response.body()
                if (response.isSuccessful && body?.success == true) {
                    val requestId = body.data?.requestId
                    val paymentRef = body.data?.paymentRef
                    if (requestId != null && paymentRef != null) {
                        pendingPaymentRef = paymentRef
                        pendingAmount = plan.amount
                        pendingProductName = "${plan.dataSize} Data - $network"
                        pendingUserId = preferencesManager.userId.first()?.toString() ?: ""
                        pendingUserEmail = preferencesManager.userEmail.first() ?: ""
                        pendingUserPhone = preferencesManager.userPhoneNumber.first() ?: phoneNumber
                        val country = preferencesManager.userCountry.first() ?: ""
                        _uiState.update {
                            it.copy(
                                isPurchasing = false,
                                requestId = requestId,
                                showMethodPicker = true,
                                pendingAmount = plan.amount.toDouble(),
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
                _uiState.update { it.copy(isPurchasing = false, purchaseError = e.message ?: "data_purchase_failed") }
            }
        }
    }

    /**
     * After payment, poll verify.
     */
    fun verifyAndDeliver() {
        val rid = _uiState.value.requestId ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isDelivering = true, delivered = false, deliveryPending = false) }
            repeat(30) {
                try {
                    val resp = api.verifyData(rid)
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
                                purchaseError = resp.body()?.message ?: "delivery_failed_contact_support"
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
                    productName = pendingProductName,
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
                        description = pendingProductName,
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
                        description = pendingProductName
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
                val resp = api.verifyData(rid)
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
                        description = pendingProductName,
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

    fun clearDelivery() {
        _uiState.update { it.copy(isDelivering = false, delivered = false, deliveryPending = false, requestId = null, detailTransaction = null) }
    }

    fun clearOPayLaunchParams() { _uiState.update { it.copy(oPayLaunchParams = null) } }
    fun clearPurchaseResult() { _uiState.update { it.copy(purchaseError = null) } }
}

private fun DataPlanDto.toDataPlan(): DataPlan? {
    val code = variationCode?.takeIf { it.isNotBlank() } ?: return null
    val amt = amount ?: 0
    val size = extractSize(name)
    return DataPlan(
        id = code,
        name = name ?: size,
        dataSize = size.ifBlank { name ?: "" },
        validity = validity?.takeIf { it.isNotBlank() } ?: "",
        amount = amt,
        variationCode = code,
        serviceId = serviceId ?: "",
        category = category ?: "",
        categoryOrder = 0
    )
}

private val SIZE_REGEX = Regex("([\\d.]+\\s?(?:MB|GB|TB))", RegexOption.IGNORE_CASE)

private fun extractSize(name: String?): String {
    if (name.isNullOrBlank()) return ""
    return SIZE_REGEX.find(name)?.value?.replace(" ", "")?.uppercase() ?: ""
}
