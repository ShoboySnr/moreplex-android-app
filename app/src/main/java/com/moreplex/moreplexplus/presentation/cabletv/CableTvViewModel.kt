package com.moreplex.moreplexplus.presentation.cabletv

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.core.util.PaymentMethod
import com.moreplex.moreplexplus.core.util.PaymentMethods
import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import com.moreplex.moreplexplus.data.remote.api.MoreplexApiService
import com.moreplex.moreplexplus.data.remote.dto.payment.CryptoInvoiceRequest
import com.moreplex.moreplexplus.data.remote.dto.vtpass.CablePlan
import com.moreplex.moreplexplus.data.remote.dto.vtpass.TvPurchaseRequest
import com.moreplex.moreplexplus.data.remote.dto.vtpass.TvService
import com.moreplex.moreplexplus.data.remote.dto.vtpass.TvVerifyRequest
import com.moreplex.moreplexplus.presentation.selectplan.OPayLaunchParams
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CableTvUiState(
    val services: List<TvService> = emptyList(),
    val isVerifying: Boolean = false,
    val smartcardName: String? = null,
    val cablePlans: List<CablePlan> = emptyList(),
    val verifyError: String? = null,
    val isPurchasing: Boolean = false,
    val oPayLaunchParams: OPayLaunchParams? = null,
    val requestId: String? = null,
    val purchaseError: String? = null,
    val showMethodPicker: Boolean = false,
    val methods: List<PaymentMethod> = PaymentMethods.vtu,
    val cryptoInvoiceUrl: String? = null,
    val pendingAmount: Double = 0.0,
    val userCountry: String = ""
)

@HiltViewModel
class CableTvViewModel @Inject constructor(
    private val api: MoreplexApiService,
    private val preferencesManager: PreferencesManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(CableTvUiState())
    val uiState: StateFlow<CableTvUiState> = _uiState.asStateFlow()

    private var pendingPaymentRef: String? = null
    private var pendingAmount = 0
    private var pendingProductName = ""
    private var pendingUserId = ""
    private var pendingUserEmail = ""
    private var pendingUserPhone = ""

    init { loadServices() }

    fun loadServices() {
        viewModelScope.launch {
            try {
                val r = api.getTvServices()
                if (r.isSuccessful) r.body()?.data?.let { list -> _uiState.update { it.copy(services = list) } }
            } catch (_: Exception) {}
        }
    }

    fun clearVerification() {
        _uiState.update { it.copy(smartcardName = null, cablePlans = emptyList(), verifyError = null) }
    }

    fun verifySmartcard(serviceId: Int, phone: String, smartcard: String) {
        if (serviceId == 0 || phone.isBlank() || smartcard.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isVerifying = true, verifyError = null, smartcardName = null, cablePlans = emptyList()) }
            try {
                val r = api.verifyCableTv(TvVerifyRequest(serviceId, phone, smartcard))
                val body = r.body()
                if (r.isSuccessful && body?.success == true) {
                    _uiState.update { it.copy(isVerifying = false, smartcardName = body.smartcardName, cablePlans = body.cablePlans) }
                } else {
                    _uiState.update { it.copy(isVerifying = false, verifyError = body?.message ?: "Could not verify smartcard") }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isVerifying = false, verifyError = e.message ?: "Verification failed") }
            }
        }
    }

    fun purchase(serviceId: Int, smartcard: String, phone: String, plan: CablePlan) {
        val code = plan.code ?: return
        val planAmount = plan.price ?: 0
        viewModelScope.launch {
            _uiState.update { it.copy(isPurchasing = true, purchaseError = null, oPayLaunchParams = null) }
            try {
                val r = api.purchaseCableTv(
                    TvPurchaseRequest(
                        serviceId = serviceId,
                        smartcardNumber = smartcard,
                        phoneNumber = phone,
                        planCode = code,
                        planName = plan.name ?: "",
                        amount = planAmount,
                        customerName = _uiState.value.smartcardName
                    )
                )
                val body = r.body()
                if (r.isSuccessful && body?.success == true) {
                    val requestId = body.data?.requestId
                    val paymentRef = body.data?.paymentRef
                    if (requestId != null && paymentRef != null) {
                        pendingPaymentRef = paymentRef
                        pendingAmount = planAmount
                        pendingProductName = plan.name ?: "Cable TV"
                        pendingUserId = preferencesManager.userId.first()?.toString() ?: ""
                        pendingUserEmail = preferencesManager.userEmail.first() ?: ""
                        pendingUserPhone = preferencesManager.userPhoneNumber.first() ?: phone
                        val country = preferencesManager.userCountry.first() ?: ""
                        _uiState.update {
                            it.copy(
                                isPurchasing = false,
                                requestId = requestId,
                                showMethodPicker = true,
                                pendingAmount = planAmount.toDouble(),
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
                _uiState.update { it.copy(isPurchasing = false, purchaseError = e.message ?: "Purchase failed") }
            }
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

    fun clearOPayLaunchParams() { _uiState.update { it.copy(oPayLaunchParams = null) } }
    fun clearPurchaseError() { _uiState.update { it.copy(purchaseError = null) } }
}
