package com.moreplex.moreplexplus.presentation.data

import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import com.moreplex.moreplexplus.data.remote.api.MoreplexApiService
import com.moreplex.moreplexplus.data.remote.dto.vtu.DataPlanDto
import com.moreplex.moreplexplus.data.remote.dto.vtu.DataPurchaseRequest
import com.moreplex.moreplexplus.presentation.vtu.VtuCheckoutViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DataPlansUiState(
    val plans: List<DataPlan> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class DataViewModel @Inject constructor(
    api: MoreplexApiService,
    preferencesManager: PreferencesManager,
) : VtuCheckoutViewModel(api, preferencesManager) {

    private val _uiState = MutableStateFlow(DataPlansUiState())
    val uiState: StateFlow<DataPlansUiState> = _uiState.asStateFlow()

    private val plansCache = mutableMapOf<String, List<DataPlan>>()

    override suspend fun verify(requestId: String): VerifyResult {
        val body = api.verifyData(requestId).let { r -> if (r.isSuccessful) r.body() else null }
        return VerifyResult(body?.success == true, body?.data?.status, body?.message)
    }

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

    fun purchase(network: String, phoneNumber: String, plan: DataPlan, saveBeneficiary: Boolean = false) {
        prepareBeneficiary(
            com.moreplex.moreplexplus.data.remote.dto.vtu.BeneficiaryDraft(
                type = "data", identifier = phoneNumber, provider = network, serviceId = plan.serviceId
            ),
            saveBeneficiary
        )
        viewModelScope.launch {
            updateCheckout { it.copy(isProcessing = true, error = null, oPayLaunchParams = null) }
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
                        val charge = body.data?.amount ?: plan.amount.toDouble()
                        beginCheckout(paymentRef, requestId, charge, "${plan.dataSize} Data - $network", phoneNumber)
                    } else {
                        updateCheckout { it.copy(isProcessing = false, error = body.message ?: "missing_payment_reference") }
                    }
                } else {
                    updateCheckout { it.copy(isProcessing = false, error = body?.message ?: "payment_init_failed") }
                }
            } catch (e: Exception) {
                updateCheckout { it.copy(isProcessing = false, error = e.message ?: "data_purchase_failed") }
            }
        }
    }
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
