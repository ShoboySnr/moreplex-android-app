package com.moreplex.moreplexplus.presentation.electricity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import com.moreplex.moreplexplus.data.remote.api.MoreplexApiService
import com.moreplex.moreplexplus.data.remote.dto.vtpass.ElectricityDisco
import com.moreplex.moreplexplus.data.remote.dto.vtpass.ElectricityPurchaseRequest
import com.moreplex.moreplexplus.data.remote.dto.vtpass.ElectricityVerifyRequest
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
    val purchaseError: String? = null
)

@HiltViewModel
class ElectricityViewModel @Inject constructor(
    private val api: MoreplexApiService,
    private val preferencesManager: PreferencesManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(ElectricityUiState())
    val uiState: StateFlow<ElectricityUiState> = _uiState.asStateFlow()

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
                    _uiState.update { it.copy(isVerifying = false, verifyError = body?.message ?: "Could not verify meter") }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isVerifying = false, verifyError = e.message ?: "Verification failed") }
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
                        val userId = preferencesManager.userId.first()?.toString() ?: ""
                        val userEmail = preferencesManager.userEmail.first() ?: ""
                        val userPhone = preferencesManager.userPhoneNumber.first() ?: phone
                        val amountKobo = amount.toLong() * 100L
                        _uiState.update {
                            it.copy(
                                isPurchasing = false,
                                requestId = requestId,
                                oPayLaunchParams = OPayLaunchParams(
                                    reference = paymentRef,
                                    amountKobo = amountKobo,
                                    productName = "Electricity - $disco",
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

    /** Fetch the meter token after a successful payment. */
    suspend fun fetchToken(requestId: String): String? {
        return try {
            val r = api.verifyBill(requestId)
            r.body()?.data?.token
        } catch (_: Exception) { null }
    }
}
