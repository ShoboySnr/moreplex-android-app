package com.moreplex.moreplexplus.presentation.data

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.core.util.PaymentMethod
import com.moreplex.moreplexplus.core.util.PaymentMethods
import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import com.moreplex.moreplexplus.data.remote.api.MoreplexApiService
import com.moreplex.moreplexplus.data.remote.dto.payment.CryptoInvoiceRequest
import com.moreplex.moreplexplus.data.remote.dto.vtpass.DataPlanDto
import com.moreplex.moreplexplus.data.remote.dto.vtpass.DataPurchaseRequest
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
    val showMethodPicker: Boolean = false,
    val methods: List<PaymentMethod> = PaymentMethods.vtu,
    val cryptoInvoiceUrl: String? = null,
    val pendingAmount: Double = 0.0,
    val userCountry: String = ""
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
                    _uiState.update { it.copy(isLoading = false, error = "Could not load data plans") }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.message ?: "Could not load data plans") }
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
                                userCountry = country
                            )
                        }
                    } else {
                        _uiState.update { it.copy(isPurchasing = false, purchaseError = body.message ?: "Missing payment reference") }
                    }
                } else {
                    _uiState.update { it.copy(isPurchasing = false, purchaseError = body?.message ?: "Failed to initiate payment") }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isPurchasing = false, purchaseError = e.message ?: "Data purchase failed") }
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
                        return@launch
                    }
                    // Check for vtpass_failed status - payment successful but delivery failed
                    if (resp.body()?.data?.status == "vtpass_failed") {
                        _uiState.update {
                            it.copy(
                                isDelivering = false,
                                delivered = false,
                                purchaseError = resp.body()?.message ?: "Payment successful but data delivery failed. Please contact support."
                            )
                        }
                        return@launch
                    }
                } catch (_: Exception) { /* keep polling */ }
                kotlinx.coroutines.delay(3000)
            }
            _uiState.update { it.copy(isDelivering = false, delivered = true, deliveryPending = true) }
        }
    }

    fun dismissMethodPicker() { _uiState.update { it.copy(showMethodPicker = false) } }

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
                        productName = pendingProductName,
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
                    _uiState.update { it.copy(isPurchasing = false, purchaseError = "Failed to create crypto invoice") }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isPurchasing = false, purchaseError = e.message ?: "An error occurred") }
            }
        }
    }

    fun clearCryptoInvoiceUrl() { _uiState.update { it.copy(cryptoInvoiceUrl = null) } }

    fun clearDelivery() {
        _uiState.update { it.copy(isDelivering = false, delivered = false, deliveryPending = false, requestId = null) }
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
