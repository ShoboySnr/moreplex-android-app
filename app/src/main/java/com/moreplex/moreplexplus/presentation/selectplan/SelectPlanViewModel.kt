package com.moreplex.moreplexplus.presentation.selectplan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.moreplex.moreplexplus.core.util.MobileMoneyProvider
import com.moreplex.moreplexplus.core.util.PawaPay
import com.moreplex.moreplexplus.core.util.PaymentMethod
import com.moreplex.moreplexplus.core.util.PaymentMethods
import com.moreplex.moreplexplus.core.util.Resource
import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import com.moreplex.moreplexplus.data.remote.api.MoreplexApiService
import com.moreplex.moreplexplus.data.remote.dto.auth.ErrorResponse
import com.moreplex.moreplexplus.domain.model.Package
import com.moreplex.moreplexplus.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

// PawaPay deposit status while polling
enum class PawaPayStatus { IDLE, SUBMITTING, WAITING, SUCCESS, FAILED, TIMEOUT }

data class OPayLaunchParams(
    val reference: String,
    val amountKobo: Long,
    val productName: String,
    val userId: String,
    val userName: String,
    val userPhone: String,
    val userEmail: String
)

data class SelectPlanUiState(
    val isLoading: Boolean = false,
    val packages: List<Package> = emptyList(),
    val error: String? = null,
    val isProcessingPayment: Boolean = false,
    val hasActiveSubscription: Boolean = false,
    val isCheckingSubscription: Boolean = true,
    // OPay native SDK launch params (Nigeria)
    val oPayLaunchParams: OPayLaunchParams? = null,
    val pendingPaymentRef: String? = null,
    // PawaPay (mobile money)
    val showPawaPayModal: Boolean = false,
    val pawaPayProviders: List<MobileMoneyProvider> = emptyList(),
    val pawaPayCountry: String = "",
    val selectedPawaPlan: Package? = null,
    val pawaPayStatus: PawaPayStatus = PawaPayStatus.IDLE,
    val pawaPayMessage: String? = null,
    val showMethodPicker: Boolean = false,
    val methods: List<PaymentMethod> = emptyList(),
    val selectedPackage: Package? = null,
    val userCountry: String = ""
)

@HiltViewModel
class SelectPlanViewModel @Inject constructor(
    private val apiService: MoreplexApiService,
    private val preferencesManager: PreferencesManager,
    private val authRepository: AuthRepository
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(SelectPlanUiState())
    val uiState: StateFlow<SelectPlanUiState> = _uiState.asStateFlow()
    
    init {
        checkUserSubscription()
    }
    
    fun checkUserSubscription() {
        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(isCheckingSubscription = true)
                
                // Collect all emissions from the Flow (Loading -> Success/Error)
                authRepository.getCurrentUser().collect { result ->
                    when (result) {
                        is Resource.Loading<*> -> {
                        }
                        is Resource.Success<*> -> {
                            val user = result.data as? com.moreplex.moreplexplus.domain.model.User
                            
                            // Check if ANY subscription is active (status == 1), matching frontend logic:
                            // const activeSubscription = subData?.find((sub) => sub.status === 1);
                            val hasActiveSubscription = user?.subscriptions?.any { it.status == 1 } ?: false
                            
                            user?.subscriptions?.forEachIndexed { index, sub ->
                            }
                            
                            _uiState.value = _uiState.value.copy(
                                hasActiveSubscription = hasActiveSubscription,
                                isCheckingSubscription = false
                            )
                        }
                        is Resource.Error<*> -> {
                            _uiState.value = _uiState.value.copy(
                                hasActiveSubscription = false,
                                isCheckingSubscription = false
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    hasActiveSubscription = false,
                    isCheckingSubscription = false
                )
            }
        }
    }
    
    fun loadPackages() {
        viewModelScope.launch {
            try {
                _uiState.value = SelectPlanUiState(isLoading = true)
                
                // Check authentication
                val authToken = preferencesManager.authToken.first()
                val userId = preferencesManager.userId.first()
                
                val locale = preferencesManager.locale.first()
                val response = apiService.getPackages(locale = locale)
                
                if (response.isSuccessful && response.body() != null) {
                    val packagesResponse = response.body()!!
                    
                    val packages = packagesResponse.data?.map { it.toDomain() } ?: emptyList()
                    
                    if (packages.isEmpty() && packagesResponse.data == null) {
                        // API returned null data - show error message
                        _uiState.value = SelectPlanUiState(
                            error = "No subscription packages available at the moment. Please contact support or try again later."
                        )
                    } else {
                        _uiState.value = SelectPlanUiState(packages = packages)
                    }
                } else {
                    // Parse error response body
                    val errorMessage = try {
                        val errorBody = response.errorBody()?.string()
                        if (errorBody != null) {
                            val errorResponse = Gson().fromJson(errorBody, ErrorResponse::class.java)
                            errorResponse.message
                        } else {
                            "Failed to load subscription packages"
                        }
                    } catch (e: Exception) {
                        "Failed to load subscription packages"
                    }
                    
                    _uiState.value = SelectPlanUiState(error = errorMessage)
                }
            } catch (e: Exception) {
                _uiState.value = SelectPlanUiState(
                    error = e.message ?: "An error occurred while loading packages"
                )
            }
        }
    }
    
    private var selectedPackage: Package? = null
    private var userEmail = ""
    private var userCountry = ""
    private var userId = ""

    /** Step 1: pick a plan → load the user and show the payment-method picker. */
    fun choosePlan(package_: Package) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isProcessingPayment = true)
            selectedPackage = package_

            try {
                authRepository.getCurrentUser().collect { result ->
                    if (result is Resource.Success<*>) {
                        val user = result.data as? com.moreplex.moreplexplus.domain.model.User
                        userEmail = user?.email ?: ""
                        userCountry = user?.country ?: ""
                        userId = user?.id?.toString() ?: ""
                    }
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isProcessingPayment = false,
                    error = "Unable to retrieve user information. Please try again."
                )
                return@launch
            }

            if (userEmail.isEmpty()) {
                _uiState.value = _uiState.value.copy(
                    isProcessingPayment = false,
                    error = "User email is empty. Please log in again."
                )
                return@launch
            }

            _uiState.value = _uiState.value.copy(
                isProcessingPayment = false,
                showMethodPicker = true,
                methods = PaymentMethods.forSubscription(userCountry),
                selectedPackage = package_,
                userCountry = userCountry
            )
        }
    }

    fun dismissMethodPicker() {
        _uiState.value = _uiState.value.copy(showMethodPicker = false)
    }

    /** Step 2: route the chosen method to its gateway. */
    fun payWith(method: PaymentMethod, onPaymentUrlReady: (String) -> Unit) {
        val package_ = selectedPackage ?: return
        _uiState.value = _uiState.value.copy(showMethodPicker = false)
        when (method) {
            PaymentMethod.MOBILE_MONEY -> {
                _uiState.value = _uiState.value.copy(
                    showPawaPayModal = true,
                    pawaPayProviders = PawaPay.providersFor(userCountry),
                    pawaPayCountry = userCountry,
                    selectedPawaPlan = package_,
                    pawaPayStatus = PawaPayStatus.IDLE
                )
            }
            PaymentMethod.CRYPTO -> payCrypto(package_, onPaymentUrlReady)
            PaymentMethod.CARD -> payCard(package_, onPaymentUrlReady)
            PaymentMethod.WALLET -> { /* Wallet is "coming soon" — disabled in the picker. */ }
            PaymentMethod.VOUCHER -> { /* TODO: voucher redemption flow. */ }
        }
    }

    private fun buildPaymentRequest(package_: Package) =
        com.moreplex.moreplexplus.data.remote.dto.payment.PaymentRequest(
            invoice = "INV-${System.currentTimeMillis()}",
            amount = package_.price.toString(),
            description = package_.priceText,
            email = userEmail,
            packageId = package_.id,
            returnUrl = "moreplexplus://payment/success",
            cancelUrl = null,
            locationId = package_.locationId,
            name = package_.name,
            period = package_.period,
            code = package_.code,
            type = package_.type,
            duration = package_.duration,
            price = package_.price
        )

    private fun payCard(package_: Package, onPaymentUrlReady: (String) -> Unit) {
        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(isProcessingPayment = true)
                val paymentRequest = buildPaymentRequest(package_)
                val isNigeria = userCountry.equals("nigeria", ignoreCase = true)
                    || userCountry.equals("ng", ignoreCase = true)

                if (isNigeria) {
                    val createResponse = apiService.createPayment(locale = "en", request = paymentRequest)
                    if (!createResponse.isSuccessful || createResponse.body() == null) {
                        val errorMsg = try {
                            val errorBody = createResponse.errorBody()?.string()
                            if (errorBody != null) Gson().fromJson(errorBody, ErrorResponse::class.java).message
                            else "Failed to initiate payment"
                        } catch (e: Exception) { "Failed to initiate payment" }
                        _uiState.value = _uiState.value.copy(isProcessingPayment = false, error = errorMsg)
                        return@launch
                    }
                    val paymentRef = createResponse.body()!!.data.paymentRef
                    preferencesManager.savePaymentReference(paymentRef)
                    _uiState.value = _uiState.value.copy(
                        isProcessingPayment = false,
                        pendingPaymentRef = paymentRef,
                        oPayLaunchParams = OPayLaunchParams(
                            reference   = paymentRef,
                            amountKobo  = (package_.price * 100).toLong(),
                            productName = package_.name,
                            userId      = userId,
                            userName    = "",
                            userPhone   = "",
                            userEmail   = userEmail
                        )
                    )
                    return@launch
                }

                val response = apiService.createPayPalPayment(locale = "en", request = paymentRequest)
                if (response.isSuccessful && response.body() != null) {
                    val paymentResponse = response.body()!!
                    preferencesManager.savePaymentReference(paymentResponse.data.paymentRef)
                    val paymentUrl = paymentResponse.data.redirectUrl ?: paymentResponse.data.approvalUrl ?: ""
                    if (paymentUrl.isNotEmpty()) onPaymentUrlReady(paymentUrl)
                    else _uiState.value = _uiState.value.copy(isProcessingPayment = false, error = "Payment URL not available")
                } else {
                    val errorMessage = try {
                        val errorBody = response.errorBody()?.string()
                        if (errorBody != null) Gson().fromJson(errorBody, ErrorResponse::class.java).message
                        else "Failed to initiate payment"
                    } catch (e: Exception) { "Failed to initiate payment" }
                    _uiState.value = _uiState.value.copy(isProcessingPayment = false, error = errorMessage)
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isProcessingPayment = false,
                    error = e.message ?: "An error occurred during payment initiation"
                )
            }
        }
    }

    private fun payCrypto(package_: Package, onPaymentUrlReady: (String) -> Unit) {
        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(isProcessingPayment = true)
                val response = apiService.createNowPaymentsPayment(locale = "en", request = buildPaymentRequest(package_))
                if (response.isSuccessful && response.body() != null) {
                    val paymentResponse = response.body()!!
                    preferencesManager.savePaymentReference(paymentResponse.data.paymentRef)
                    val paymentUrl = paymentResponse.data.redirectUrl ?: paymentResponse.data.approvalUrl ?: ""
                    if (paymentUrl.isNotEmpty()) onPaymentUrlReady(paymentUrl)
                    else _uiState.value = _uiState.value.copy(isProcessingPayment = false, error = "Crypto payment is not available")
                } else {
                    val errorMessage = try {
                        val errorBody = response.errorBody()?.string()
                        if (errorBody != null) Gson().fromJson(errorBody, ErrorResponse::class.java).message
                        else "Failed to create crypto invoice"
                    } catch (e: Exception) { "Failed to create crypto invoice" }
                    _uiState.value = _uiState.value.copy(isProcessingPayment = false, error = errorMessage)
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isProcessingPayment = false,
                    error = e.message ?: "An error occurred during payment initiation"
                )
            }
        }
    }

    fun clearOPayLaunchParams() {
        _uiState.value = _uiState.value.copy(oPayLaunchParams = null)
    }

    fun handleOPayFailure(message: String) {
        _uiState.value = _uiState.value.copy(
            oPayLaunchParams = null,
            pendingPaymentRef = null,
            error = message
        )
    }

    fun dismissPawaPayModal() {
        _uiState.value = _uiState.value.copy(
            showPawaPayModal = false,
            pawaPayStatus = PawaPayStatus.IDLE,
            pawaPayMessage = null,
            selectedPawaPlan = null
        )
    }

    // Submit mobile-money payment, then poll verify-payment for the deposit (matches frontend).
    fun submitPawaPayPayment(phoneNumber: String, provider: String, onSuccess: () -> Unit) {
        val plan = _uiState.value.selectedPawaPlan ?: return
        val country = _uiState.value.pawaPayCountry
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(pawaPayStatus = PawaPayStatus.SUBMITTING)

            var userEmail = ""
            authRepository.getCurrentUser().collect { result ->
                if (result is Resource.Success<*>) {
                    userEmail = (result.data as? com.moreplex.moreplexplus.domain.model.User)?.email ?: ""
                }
            }

            val invoice = (1..32).map { (('a'..'z') + ('0'..'9')).random() }.joinToString("")
            val request = com.moreplex.moreplexplus.data.remote.dto.payment.PaymentRequest(
                invoice = invoice,
                amount = String.format("%.2f", plan.price),
                description = plan.priceText,
                email = userEmail,
                packageId = plan.id,
                returnUrl = "moreplexplus://payment/success",
                cancelUrl = null,
                locationId = plan.locationId,
                name = plan.name,
                period = plan.period,
                code = plan.code,
                type = plan.type,
                duration = plan.duration,
                price = plan.price,
                phoneNumber = phoneNumber,
                provider = provider,
                country = country
            )

            try {
                val response = apiService.createPawaPayPayment(locale = "en", request = request)
                if (response.isSuccessful && response.body() != null) {
                    val depositId = response.body()!!.data.depositId
                    if (depositId.isNullOrBlank()) {
                        _uiState.value = _uiState.value.copy(
                            pawaPayStatus = PawaPayStatus.FAILED,
                            pawaPayMessage = "Could not start mobile money payment. Please try again."
                        )
                        return@launch
                    }
                    preferencesManager.savePaymentReference(depositId)
                    _uiState.value = _uiState.value.copy(
                        pawaPayStatus = PawaPayStatus.WAITING,
                        pawaPayMessage = "Please check your phone and approve the payment using your mobile money PIN."
                    )
                    pollPawaPayStatus(depositId, onSuccess)
                } else {
                    _uiState.value = _uiState.value.copy(
                        pawaPayStatus = PawaPayStatus.FAILED,
                        pawaPayMessage = "Failed to initiate mobile money payment. Please try again."
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    pawaPayStatus = PawaPayStatus.FAILED,
                    pawaPayMessage = e.message ?: "An error occurred. Please try again."
                )
            }
        }
    }

    // Poll verify-payment up to 24 times at 5s intervals (120s total) to allow webhook time to land
    private suspend fun pollPawaPayStatus(depositId: String, onSuccess: () -> Unit) {
        var checkCount = 0
        while (checkCount < 24) {
            delay(5000)
            checkCount++
            try {
                val response = apiService.verifyPayment(depositId, "en")
                if (response.isSuccessful && response.body()?.status == true) {
                    val paymentData = response.body()?.data
                    val isPaid = paymentData?.status?.equals("Paid", ignoreCase = true) == true
                    if (isPaid) {
                        preferencesManager.clearPaymentReference()
                        _uiState.value = _uiState.value.copy(pawaPayStatus = PawaPayStatus.SUCCESS)
                        onSuccess()
                        return
                    }
                }
                if (response.code() == 400) {
                    _uiState.value = _uiState.value.copy(
                        pawaPayStatus = PawaPayStatus.FAILED,
                        pawaPayMessage = "Payment failed. Please try again."
                    )
                    return
                }
            } catch (_: Exception) { /* keep polling */ }
        }
        // Timeout — subscription will activate once the provider confirms
        _uiState.value = _uiState.value.copy(
            pawaPayStatus = PawaPayStatus.TIMEOUT,
            pawaPayMessage = "Payment is taking longer than expected. Your subscription will be activated once we receive confirmation. You can close this and check back later."
        )
    }
}
