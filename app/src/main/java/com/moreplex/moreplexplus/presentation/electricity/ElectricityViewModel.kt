package com.moreplex.moreplexplus.presentation.electricity

import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import com.moreplex.moreplexplus.data.remote.api.MoreplexApiService
import com.moreplex.moreplexplus.data.remote.dto.vtu.ElectricityDisco
import com.moreplex.moreplexplus.data.remote.dto.vtu.ElectricityPurchaseRequest
import com.moreplex.moreplexplus.data.remote.dto.vtu.ElectricityVerifyRequest
import com.moreplex.moreplexplus.presentation.vtu.VtuCheckoutViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ElectricityUiState(
    val discos: List<ElectricityDisco> = emptyList(),
    val isVerifying: Boolean = false,
    val meterName: String? = null,
    val verifyError: String? = null,
)

@HiltViewModel
class ElectricityViewModel @Inject constructor(
    api: MoreplexApiService,
    preferencesManager: PreferencesManager,
) : VtuCheckoutViewModel(api, preferencesManager) {

    private val _uiState = MutableStateFlow(ElectricityUiState())
    val uiState: StateFlow<ElectricityUiState> = _uiState.asStateFlow()

    init { loadDiscos() }

    override suspend fun verify(requestId: String): VerifyResult {
        val body = api.verifyBill(requestId).let { r -> if (r.isSuccessful) r.body() else null }
        return VerifyResult(body?.success == true, body?.data?.status, body?.message)
    }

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

    fun purchase(serviceId: Int, disco: String, meterNo: String, amount: Int, phone: String, saveBeneficiary: Boolean = false) {
        prepareBeneficiary(
            com.moreplex.moreplexplus.data.remote.dto.vtu.BeneficiaryDraft(
                type = "electricity", identifier = meterNo, provider = disco,
                serviceId = serviceId.toString(), name = _uiState.value.meterName
            ),
            saveBeneficiary
        )
        viewModelScope.launch {
            updateCheckout { it.copy(isProcessing = true, error = null, oPayLaunchParams = null) }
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
                        val charge = body.data?.amount ?: amount.toDouble()
                        beginCheckout(paymentRef, requestId, charge, "Electricity - $disco", phone)
                    } else {
                        updateCheckout { it.copy(isProcessing = false, error = body.message ?: "missing_payment_reference") }
                    }
                } else {
                    updateCheckout { it.copy(isProcessing = false, error = body?.message ?: "payment_init_failed") }
                }
            } catch (e: Exception) {
                updateCheckout { it.copy(isProcessing = false, error = e.message ?: "purchase_failed") }
            }
        }
    }

    suspend fun fetchToken(requestId: String): String? {
        return try {
            val r = api.verifyBill(requestId)
            r.body()?.data?.token
        } catch (_: Exception) { null }
    }
}
