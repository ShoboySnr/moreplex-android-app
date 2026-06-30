package com.moreplex.moreplexplus.presentation.fundwallet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.core.util.MobileMoneyProvider
import com.moreplex.moreplexplus.core.util.PawaPay
import com.moreplex.moreplexplus.core.util.PaymentMethod
import com.moreplex.moreplexplus.core.util.PaymentMethods
import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import com.moreplex.moreplexplus.data.remote.api.MoreplexApiService
import com.moreplex.moreplexplus.data.remote.dto.payment.CryptoInvoiceRequest
import com.moreplex.moreplexplus.data.remote.dto.vtu.VtuPawaPayRequest
import com.moreplex.moreplexplus.data.remote.dto.vtu.VtuPayPalRequest
import com.moreplex.moreplexplus.data.remote.dto.vtu.WalletFundRequest
import com.moreplex.moreplexplus.presentation.payment.MobileMoneyStatus
import com.moreplex.moreplexplus.presentation.selectplan.OPayLaunchParams
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FundWalletUiState(
    val isLoading: Boolean = false,
    val oPayLaunchParams: OPayLaunchParams? = null,
    val requestId: String? = null,
    val error: String? = null,
    val isVerifying: Boolean = false,
    val credited: Boolean = false,
    val creditPending: Boolean = false,
    val showMethodPicker: Boolean = false,
    val methods: List<PaymentMethod> = emptyList(),
    val cryptoInvoiceUrl: String? = null,
    val pendingAmount: Double = 0.0,
    val fundedReference: String = "",
    val userCountry: String = "",
    val showMobileMoneyModal: Boolean = false,
    val mobileMoneyProviders: List<MobileMoneyProvider> = emptyList(),
    val mobileMoneyStatus: MobileMoneyStatus = MobileMoneyStatus.IDLE,
    val mobileMoneyMessage: String? = null
)

@HiltViewModel
class FundWalletViewModel @Inject constructor(
    private val api: MoreplexApiService,
    private val preferencesManager: PreferencesManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(FundWalletUiState())
    val uiState: StateFlow<FundWalletUiState> = _uiState.asStateFlow()

    private var pendingPaymentRef: String? = null
    private var pendingAmount = 0.0
    private var pendingUserId = ""
    private var pendingUserEmail = ""
    private var pendingUserPhone = ""
    private var userCountry = ""

    init {
        viewModelScope.launch {
            userCountry = preferencesManager.userCountry.first() ?: ""
            _uiState.update { it.copy(userCountry = userCountry) }
        }
    }

    fun initiatePayment(amount: Double) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, oPayLaunchParams = null) }
            try {
                pendingUserId = preferencesManager.userId.first()?.toString() ?: ""
                pendingUserEmail = preferencesManager.userEmail.first() ?: ""
                pendingUserPhone = preferencesManager.userPhoneNumber.first() ?: ""
                userCountry = preferencesManager.userCountry.first() ?: ""

                val response = api.fundWallet(WalletFundRequest(amount = amount.toInt()))
                val body = response.body()
                val requestId = body?.data?.requestId ?: body?.data?.paymentRef

                if (response.isSuccessful && body?.success == true && requestId != null) {
                    pendingPaymentRef = requestId
                    pendingAmount = amount
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            requestId = requestId,
                            pendingAmount = amount,
                            fundedReference = requestId,
                            userCountry = userCountry,
                            showMethodPicker = true,
                            methods = PaymentMethods.forVtu(userCountry).filter { m -> m != PaymentMethod.WALLET }
                        )
                    }
                } else {
                    _uiState.update { it.copy(isLoading = false, error = body?.message ?: "payment_init_failed") }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.message ?: "payment_init_failed") }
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
            PaymentMethod.CARD -> {
                val isNigeria = userCountry.trim().lowercase() in listOf("nigeria", "ng")
                if (isNigeria) payWithOPay() else payWithPayPal()
            }
            else -> {}
        }
    }

    private fun payWithOPay() {
        _uiState.update {
            it.copy(
                oPayLaunchParams = OPayLaunchParams(
                    reference = pendingPaymentRef ?: return,
                    amountKobo = (pendingAmount * 100).toLong(),
                    productName = "Wallet Funding",
                    userId = pendingUserId,
                    userName = "",
                    userPhone = pendingUserPhone,
                    userEmail = pendingUserEmail
                )
            )
        }
    }

    private fun payWithPayPal() {
        val ref = pendingPaymentRef ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val response = api.createPayPalVtuPayment(
                    VtuPayPalRequest(
                        reference = ref,
                        amount = pendingAmount,
                        description = "Wallet Funding",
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
                mobileMoneyProviders = PawaPay.providersFor(userCountry),
                mobileMoneyStatus = MobileMoneyStatus.IDLE,
                mobileMoneyMessage = null
            )
        }
    }

    fun dismissMobileMoney() {
        _uiState.update { it.copy(showMobileMoneyModal = false, mobileMoneyStatus = MobileMoneyStatus.IDLE, mobileMoneyMessage = null) }
    }

    fun submitMobileMoney(phoneNumber: String, provider: String) {
        val ref = pendingPaymentRef ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(mobileMoneyStatus = MobileMoneyStatus.SUBMITTING) }
            try {
                val response = api.createPawaPayVtuDeposit(
                    VtuPawaPayRequest(
                        reference = ref,
                        amount = pendingAmount,
                        phoneNumber = phoneNumber,
                        provider = provider,
                        country = userCountry,
                        description = "Wallet Funding"
                    )
                )
                val depositId = response.body()?.data?.depositId
                if (response.isSuccessful && !depositId.isNullOrBlank()) {
                    _uiState.update { it.copy(mobileMoneyStatus = MobileMoneyStatus.WAITING) }
                    pollMobileMoney(ref)
                } else {
                    _uiState.update {
                        it.copy(mobileMoneyStatus = MobileMoneyStatus.FAILED, mobileMoneyMessage = "payment_create_failed")
                    }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(mobileMoneyStatus = MobileMoneyStatus.FAILED, mobileMoneyMessage = e.message ?: "an_error_occurred") }
            }
        }
    }

    private suspend fun pollMobileMoney(requestId: String) {
        repeat(30) {
            try {
                val resp = api.verifyWalletFunding(requestId)
                if (resp.isSuccessful && resp.body()?.success == true) {
                    _uiState.update {
                        it.copy(showMobileMoneyModal = false, mobileMoneyStatus = MobileMoneyStatus.SUCCESS, credited = true)
                    }
                    return
                }
            } catch (_: Exception) { }
            kotlinx.coroutines.delay(3000)
        }
        _uiState.update {
            it.copy(showMobileMoneyModal = false, mobileMoneyStatus = MobileMoneyStatus.TIMEOUT, credited = true, creditPending = true)
        }
    }

    private fun payCrypto() {
        val ref = pendingPaymentRef ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val response = api.createCryptoInvoice(
                    locale = "en",
                    request = CryptoInvoiceRequest(
                        reference = ref,
                        amount = pendingAmount,
                        description = "Wallet Funding",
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

    fun verifyAndCredit() {
        val requestId = _uiState.value.requestId ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isVerifying = true, credited = false, creditPending = false) }
            repeat(30) {
                try {
                    val resp = api.verifyWalletFunding(requestId)
                    if (resp.isSuccessful && resp.body()?.success == true) {
                        _uiState.update { it.copy(isVerifying = false, credited = true) }
                        return@launch
                    }
                } catch (_: Exception) { }
                kotlinx.coroutines.delay(3000)
            }
            _uiState.update { it.copy(isVerifying = false, credited = true, creditPending = true) }
        }
    }

    fun clearOPayLaunchParams() {
        _uiState.update { it.copy(oPayLaunchParams = null) }
    }

    fun clearCredit() {
        _uiState.update {
            it.copy(isVerifying = false, credited = false, creditPending = false, requestId = null, mobileMoneyStatus = MobileMoneyStatus.IDLE)
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }
}
