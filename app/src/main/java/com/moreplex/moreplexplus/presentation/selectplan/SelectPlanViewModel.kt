package com.moreplex.moreplexplus.presentation.selectplan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.moreplex.moreplexplus.core.util.MobileMoneyProvider
import com.moreplex.moreplexplus.core.util.PawaPay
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
    val pawaPayMessage: String? = null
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
    
    fun initiatePayment(package_: Package, onPaymentUrlReady: (String) -> Unit) {
        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(isProcessingPayment = true)
                
                var userEmail = ""
                var userCountry = ""
                var userId = ""
                var hasError = false

                try {
                    authRepository.getCurrentUser().collect { result ->
                        when (result) {
                            is Resource.Success<*> -> {
                                val user = result.data as? com.moreplex.moreplexplus.domain.model.User
                                userEmail = user?.email ?: ""
                                userCountry = user?.country ?: ""
                                userId = user?.id?.toString() ?: ""
                            }
                            is Resource.Error<*> -> {
                                _uiState.value = _uiState.value.copy(
                                    isProcessingPayment = false,
                                    error = result.message ?: "Unable to retrieve user information. Please try again."
                                )
                                hasError = true
                            }
                            is Resource.Loading<*> -> {
                            }
                        }
                    }
                } catch (e: Exception) {
                    _uiState.value = _uiState.value.copy(
                        isProcessingPayment = false,
                        error = "Unable to retrieve user information. Please try again."
                    )
                    return@launch
                }
                
                if (hasError) {
                    return@launch
                }
                
                
                if (userEmail.isEmpty()) {
                    _uiState.value = _uiState.value.copy(
                        isProcessingPayment = false,
                        error = "User email is empty. Please log in again."
                    )
                    return@launch
                }
                
                // Country-based payment routing, matching the web frontend:
                //  - PawaPay countries -> mobile money modal (create-pawapay-payment)
                //  - Nigeria           -> MoreplexPay/OPay (create-payment)
                //  - other countries   -> PayPal (create-paypal-payment)
                if (PawaPay.isPawaPayCountry(userCountry)) {
                    _uiState.value = _uiState.value.copy(
                        isProcessingPayment = false,
                        showPawaPayModal = true,
                        pawaPayProviders = PawaPay.providersFor(userCountry),
                        pawaPayCountry = userCountry,
                        selectedPawaPlan = package_,
                        pawaPayStatus = PawaPayStatus.IDLE
                    )
                    return@launch
                }

                val invoice = "INV-${System.currentTimeMillis()}"

                val paymentRequest = com.moreplex.moreplexplus.data.remote.dto.payment.PaymentRequest(
                    invoice = invoice,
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

                val isNigeria = userCountry.equals("nigeria", ignoreCase = true)
                    || userCountry.equals("ng", ignoreCase = true)

                if (isNigeria) {
                    // Step 1: register order with backend to get real paymentRef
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
                    // Step 2: launch OPay SDK with the backend-issued paymentRef
                    val paymentRef = createResponse.body()!!.data.paymentRef
                    preferencesManager.savePaymentReference(paymentRef)
                    val amountKobo = (package_.price * 100).toLong()
                    _uiState.value = _uiState.value.copy(
                        isProcessingPayment = false,
                        pendingPaymentRef = paymentRef,
                        oPayLaunchParams = OPayLaunchParams(
                            reference   = paymentRef,
                            amountKobo  = amountKobo,
                            productName = package_.name,
                            userId      = userId.toString(),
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

                    val paymentRef = paymentResponse.data.paymentRef
                    preferencesManager.savePaymentReference(paymentRef)

                    val paymentUrl = paymentResponse.data.redirectUrl
                        ?: paymentResponse.data.approvalUrl
                        ?: ""
                    
                    if (paymentUrl.isNotEmpty()) {
                        onPaymentUrlReady(paymentUrl)
                    } else {
                        _uiState.value = _uiState.value.copy(
                            isProcessingPayment = false,
                            error = "Payment URL not available"
                        )
                    }
                } else {
                    val errorMessage = try {
                        val errorBody = response.errorBody()?.string()
                        if (errorBody != null) {
                            val errorResponse = Gson().fromJson(errorBody, ErrorResponse::class.java)
                            errorResponse.message
                        } else {
                            "Failed to initiate payment"
                        }
                    } catch (e: Exception) {
                        "Failed to initiate payment"
                    }
                    
                    _uiState.value = _uiState.value.copy(
                        isProcessingPayment = false,
                        error = errorMessage
                    )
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

    // Poll verify-payment up to 8 times at 5s intervals (matches the frontend's smart polling).
    private suspend fun pollPawaPayStatus(depositId: String, onSuccess: () -> Unit) {
        var checkCount = 0
        while (checkCount < 8) {
            delay(5000)
            checkCount++
            try {
                val response = apiService.verifyPayment(depositId, "en")
                if (response.isSuccessful && response.body()?.status == true) {
                    preferencesManager.clearPaymentReference()
                    _uiState.value = _uiState.value.copy(pawaPayStatus = PawaPayStatus.SUCCESS)
                    onSuccess()
                    return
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
            pawaPayMessage = "Payment is taking longer than expected. Your subscription will be activated once we receive confirmation."
        )
    }
}
