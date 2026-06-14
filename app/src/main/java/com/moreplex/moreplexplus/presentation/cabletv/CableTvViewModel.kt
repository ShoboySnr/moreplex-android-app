package com.moreplex.moreplexplus.presentation.cabletv

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import com.moreplex.moreplexplus.data.remote.api.MoreplexApiService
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
    val purchaseError: String? = null
)

@HiltViewModel
class CableTvViewModel @Inject constructor(
    private val api: MoreplexApiService,
    private val preferencesManager: PreferencesManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(CableTvUiState())
    val uiState: StateFlow<CableTvUiState> = _uiState.asStateFlow()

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
                        val userId = preferencesManager.userId.first()?.toString() ?: ""
                        val userEmail = preferencesManager.userEmail.first() ?: ""
                        val userPhone = preferencesManager.userPhoneNumber.first() ?: phone
                        val amountKobo = planAmount.toLong() * 100L
                        _uiState.update {
                            it.copy(
                                isPurchasing = false,
                                requestId = requestId,
                                oPayLaunchParams = OPayLaunchParams(
                                    reference = paymentRef,
                                    amountKobo = amountKobo,
                                    productName = plan.name ?: "Cable TV",
                                    userId = userId,
                                    userName = "",
                                    userPhone = userPhone,
                                    userEmail = userEmail
                                )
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

    fun clearOPayLaunchParams() { _uiState.update { it.copy(oPayLaunchParams = null) } }
    fun clearPurchaseError() { _uiState.update { it.copy(purchaseError = null) } }
}
