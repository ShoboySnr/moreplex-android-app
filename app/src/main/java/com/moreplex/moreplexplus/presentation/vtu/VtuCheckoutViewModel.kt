package com.moreplex.moreplexplus.presentation.vtu

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.core.util.Constants
import com.moreplex.moreplexplus.core.util.MobileMoneyProvider
import com.moreplex.moreplexplus.core.util.PawaPay
import com.moreplex.moreplexplus.core.util.PaymentMethod
import com.moreplex.moreplexplus.core.util.PaymentMethods
import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import com.moreplex.moreplexplus.data.remote.api.MoreplexApiService
import com.moreplex.moreplexplus.data.remote.dto.payment.CryptoInvoiceRequest
import com.moreplex.moreplexplus.data.remote.dto.vtu.VtuPawaPayRequest
import com.moreplex.moreplexplus.data.remote.dto.vtu.VtuPayPalRequest
import com.moreplex.moreplexplus.data.remote.dto.vtu.WalletPayRequest
import com.moreplex.moreplexplus.presentation.payment.MobileMoneyStatus
import com.moreplex.moreplexplus.presentation.selectplan.OPayLaunchParams
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class VtuCheckoutState(
    val isProcessing: Boolean = false,
    val requestId: String? = null,
    val error: String? = null,
    val oPayLaunchParams: OPayLaunchParams? = null,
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
    val detailTransaction: com.moreplex.moreplexplus.data.remote.dto.transaction.TransactionDto? = null,
)

/** Shared checkout engine (payment-method dispatch, delivery polling) for the VTU flows. */
abstract class VtuCheckoutViewModel(
    protected val api: MoreplexApiService,
    protected val preferencesManager: PreferencesManager,
) : ViewModel() {

    private val _checkout = MutableStateFlow(VtuCheckoutState())
    val checkout: StateFlow<VtuCheckoutState> = _checkout.asStateFlow()

    protected val checkoutState get() = _checkout.value
    protected fun updateCheckout(block: (VtuCheckoutState) -> VtuCheckoutState) = _checkout.update(block)

    private var pendingPaymentRef: String? = null
    private var pendingAmount = 0.0
    private var pendingProductName = ""
    private var pendingUserId = ""
    private var pendingUserEmail = ""
    private var pendingUserPhone = ""

    private var pendingBeneficiary: com.moreplex.moreplexplus.data.remote.dto.vtu.BeneficiaryDraft? = null
    private var shouldSaveBeneficiary = false

    private val _beneficiaries = MutableStateFlow<List<com.moreplex.moreplexplus.data.remote.dto.vtu.BeneficiaryDto>>(emptyList())
    val beneficiaries: StateFlow<List<com.moreplex.moreplexplus.data.remote.dto.vtu.BeneficiaryDto>> = _beneficiaries.asStateFlow()

    fun prepareBeneficiary(draft: com.moreplex.moreplexplus.data.remote.dto.vtu.BeneficiaryDraft?, save: Boolean) {
        pendingBeneficiary = draft
        shouldSaveBeneficiary = save
    }

    fun loadBeneficiaries(type: String) {
        viewModelScope.launch {
            val profileId = preferencesManager.profileId.first()
            val resp = try { api.getBeneficiaries(type, profileId) } catch (_: Exception) { null }
            if (resp?.isSuccessful == true) _beneficiaries.value = resp.body()?.data ?: emptyList()
        }
    }

    private fun saveBeneficiaryIfNeeded() {
        val draft = pendingBeneficiary
        if (!shouldSaveBeneficiary || draft == null) return
        viewModelScope.launch {
            val profileId = preferencesManager.profileId.first()
            try {
                api.saveBeneficiary(
                    com.moreplex.moreplexplus.data.remote.dto.vtu.BeneficiarySaveRequest(
                        type = draft.type,
                        identifier = draft.identifier,
                        provider = draft.provider,
                        serviceId = draft.serviceId,
                        name = draft.name,
                        profileId = profileId
                    )
                )
            } catch (_: Exception) {}
        }
    }

    protected data class VerifyResult(val success: Boolean, val status: String?, val message: String?)

    protected abstract suspend fun verify(requestId: String): VerifyResult

    protected suspend fun beginCheckout(
        paymentRef: String,
        requestId: String,
        amount: Double,
        productName: String,
        phoneFallback: String,
    ) {
        pendingPaymentRef = paymentRef
        pendingAmount = amount
        pendingProductName = productName
        pendingUserId = preferencesManager.userId.first()?.toString() ?: ""
        pendingUserEmail = preferencesManager.userEmail.first() ?: ""
        pendingUserPhone = preferencesManager.userPhoneNumber.first() ?: phoneFallback
        val country = preferencesManager.userCountry.first() ?: ""
        updateCheckout {
            it.copy(
                isProcessing = false,
                requestId = requestId,
                showMethodPicker = true,
                pendingAmount = amount,
                userCountry = country,
                methods = PaymentMethods.forVtu(country),
            )
        }
    }

    fun dismissMethodPicker() = updateCheckout { it.copy(showMethodPicker = false) }

    fun payWith(method: PaymentMethod) {
        updateCheckout { it.copy(showMethodPicker = false) }
        when (method) {
            PaymentMethod.CRYPTO -> payCrypto()
            PaymentMethod.MOBILE_MONEY -> openMobileMoney()
            PaymentMethod.WALLET -> payWithWallet()
            else -> {
                val isNigeria = checkoutState.userCountry.trim().lowercase() in listOf("nigeria", "ng")
                if (isNigeria) payWithOPay() else payWithPayPal()
            }
        }
    }

    private fun payWithWallet() {
        val rid = checkoutState.requestId ?: return
        viewModelScope.launch {
            updateCheckout { it.copy(isDelivering = true, delivered = false, deliveryError = null, deliveryPending = false) }
            try {
                val response = api.payWithWallet(WalletPayRequest(requestId = rid))
                val body = response.body()
                if (response.isSuccessful && body?.success == true) {
                    updateCheckout { it.copy(isDelivering = false, delivered = true) }
                    saveBeneficiaryIfNeeded()
                } else {
                    val msg = when {
                        response.code() == 402 -> "insufficient_wallet_balance"
                        else -> body?.message ?: "payment_failed"
                    }
                    updateCheckout { it.copy(isDelivering = false, deliveryError = msg) }
                }
            } catch (e: Exception) {
                updateCheckout { it.copy(isDelivering = false, deliveryError = e.message ?: "an_error_occurred") }
            }
        }
    }

    private fun payWithOPay() {
        val ref = pendingPaymentRef ?: return
        updateCheckout {
            it.copy(
                oPayLaunchParams = OPayLaunchParams(
                    reference = ref,
                    amountKobo = (pendingAmount * 100).toLong(),
                    productName = pendingProductName,
                    userId = pendingUserId,
                    userName = "",
                    userPhone = pendingUserPhone,
                    userEmail = pendingUserEmail,
                )
            )
        }
    }

    private fun payWithPayPal() {
        val rid = checkoutState.requestId ?: return
        viewModelScope.launch {
            updateCheckout { it.copy(isProcessing = true) }
            try {
                val response = api.createPayPalVtuPayment(
                    VtuPayPalRequest(
                        reference = rid,
                        amount = pendingAmount,
                        description = pendingProductName,
                        returnUrl = "moreplexplus://payment/success",
                        cancelUrl = "moreplexplus://payment/cancel",
                    )
                )
                val url = response.body()?.data?.approvalUrl
                if (response.isSuccessful && !url.isNullOrBlank()) {
                    updateCheckout { it.copy(isProcessing = false, cryptoInvoiceUrl = url) }
                } else {
                    updateCheckout { it.copy(isProcessing = false, error = "paypal_create_failed") }
                }
            } catch (e: Exception) {
                updateCheckout { it.copy(isProcessing = false, error = e.message ?: "an_error_occurred") }
            }
        }
    }

    private fun openMobileMoney() {
        updateCheckout {
            it.copy(
                showMobileMoneyModal = true,
                mobileMoneyProviders = PawaPay.providersFor(it.userCountry),
                mobileMoneyStatus = MobileMoneyStatus.IDLE,
                mobileMoneyMessage = null,
            )
        }
    }

    fun dismissMobileMoney() = updateCheckout {
        it.copy(showMobileMoneyModal = false, mobileMoneyStatus = MobileMoneyStatus.IDLE, mobileMoneyMessage = null)
    }

    fun submitMobileMoney(phoneNumber: String, provider: String) {
        val rid = checkoutState.requestId ?: return
        viewModelScope.launch {
            updateCheckout { it.copy(mobileMoneyStatus = MobileMoneyStatus.SUBMITTING) }
            try {
                val response = api.createPawaPayVtuDeposit(
                    VtuPawaPayRequest(
                        reference = rid,
                        amount = pendingAmount,
                        phoneNumber = phoneNumber,
                        provider = provider,
                        country = checkoutState.userCountry,
                        description = pendingProductName,
                    )
                )
                val depositId = response.body()?.data?.depositId
                if (response.isSuccessful && !depositId.isNullOrBlank()) {
                    updateCheckout { it.copy(mobileMoneyStatus = MobileMoneyStatus.WAITING) }
                    pollMobileMoney(rid)
                } else {
                    updateCheckout { it.copy(mobileMoneyStatus = MobileMoneyStatus.FAILED, mobileMoneyMessage = "payment_create_failed") }
                }
            } catch (e: Exception) {
                updateCheckout { it.copy(mobileMoneyStatus = MobileMoneyStatus.FAILED, mobileMoneyMessage = e.message ?: "an_error_occurred") }
            }
        }
    }

    private suspend fun pollMobileMoney(rid: String) {
        repeat(30) {
            try {
                if (verify(rid).success) {
                    updateCheckout { it.copy(showMobileMoneyModal = false, mobileMoneyStatus = MobileMoneyStatus.SUCCESS, delivered = true) }
                    saveBeneficiaryIfNeeded()
                    fetchDetail(rid)
                    return
                }
            } catch (_: Exception) { }
            kotlinx.coroutines.delay(3000)
        }
        updateCheckout { it.copy(showMobileMoneyModal = false, mobileMoneyStatus = MobileMoneyStatus.TIMEOUT, delivered = true, deliveryPending = true) }
        saveBeneficiaryIfNeeded()
        fetchDetail(rid)
    }

    private fun payCrypto() {
        val rid = checkoutState.requestId ?: return
        viewModelScope.launch {
            updateCheckout { it.copy(isProcessing = true) }
            try {
                val response = api.createCryptoInvoice(
                    locale = "en",
                    request = CryptoInvoiceRequest(
                        reference = rid,
                        amount = pendingAmount,
                        description = pendingProductName,
                        returnUrl = "moreplexplus://payment/success",
                    )
                )
                val url = response.body()?.data?.redirectUrl
                if (response.isSuccessful && !url.isNullOrBlank()) {
                    updateCheckout { it.copy(isProcessing = false, cryptoInvoiceUrl = url) }
                } else {
                    updateCheckout { it.copy(isProcessing = false, error = "crypto_invoice_failed") }
                }
            } catch (e: Exception) {
                updateCheckout { it.copy(isProcessing = false, error = e.message ?: "an_error_occurred") }
            }
        }
    }

    fun clearCryptoInvoiceUrl() = updateCheckout { it.copy(cryptoInvoiceUrl = null) }

    fun verifyAndDeliver() {
        val rid = checkoutState.requestId ?: return
        viewModelScope.launch {
            updateCheckout { it.copy(isDelivering = true, delivered = false, deliveryError = null, deliveryPending = false) }
            repeat(30) {
                try {
                    val r = verify(rid)
                    if (r.success) {
                        updateCheckout { it.copy(isDelivering = false, delivered = true) }
                        saveBeneficiaryIfNeeded()
                        fetchDetail(rid)
                        return@launch
                    }
                    if (r.status == Constants.VTU_DELIVERY_FAILED_STATUS) {
                        updateCheckout {
                            it.copy(
                                isDelivering = false,
                                delivered = false,
                                deliveryError = r.message ?: "delivery_failed_contact_support",
                            )
                        }
                        return@launch
                    }
                } catch (_: Exception) { /* keep polling */ }
                kotlinx.coroutines.delay(3000)
            }
            updateCheckout { it.copy(isDelivering = false, delivered = true, deliveryPending = true) }
            saveBeneficiaryIfNeeded()
            fetchDetail(rid)
        }
    }

    private fun fetchDetail(requestId: String) {
        viewModelScope.launch {
            try {
                val r = api.getTransaction(requestId)
                if (r.isSuccessful) {
                    r.body()?.data?.let { tx -> updateCheckout { it.copy(detailTransaction = tx) } }
                }
            } catch (_: Exception) { }
        }
    }

    fun clearOPayLaunchParams() = updateCheckout { it.copy(oPayLaunchParams = null) }

    fun clearDelivery() = updateCheckout {
        it.copy(isDelivering = false, delivered = false, deliveryPending = false, deliveryError = null, requestId = null, detailTransaction = null)
    }

    fun clearError() = updateCheckout { it.copy(error = null) }
}
