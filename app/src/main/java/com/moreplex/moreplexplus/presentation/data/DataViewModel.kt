package com.moreplex.moreplexplus.presentation.data

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import com.moreplex.moreplexplus.data.remote.api.MoreplexApiService
import com.moreplex.moreplexplus.data.remote.dto.vtpass.DataPlanDto
import com.moreplex.moreplexplus.data.remote.dto.vtpass.DataPurchaseRequest
import com.moreplex.moreplexplus.presentation.selectplan.OPayLaunchParams
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DataPlanGroup(
    val label: String,
    val order: Int,
    val plans: List<DataPlan>
)

data class DataPlansUiState(
    val groups: List<DataPlanGroup> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val isPurchasing: Boolean = false,
    val oPayLaunchParams: OPayLaunchParams? = null,
    val requestId: String? = null,
    val purchaseError: String? = null,
    val isDelivering: Boolean = false,
    val delivered: Boolean = false,
    val deliveryPending: Boolean = false
)

@HiltViewModel
class DataViewModel @Inject constructor(
    private val api: MoreplexApiService,
    private val preferencesManager: PreferencesManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(DataPlansUiState())
    val uiState: StateFlow<DataPlansUiState> = _uiState.asStateFlow()

    private val plansCache = mutableMapOf<String, List<DataPlanGroup>>()

    fun loadPlans(network: String) {
        plansCache[network]?.let { cached ->
            _uiState.update { it.copy(isLoading = false, error = null, groups = cached) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, groups = emptyList()) }
            try {
                val response = api.getDataPlans(network)
                val body = response.body()
                if (response.isSuccessful && (body?.success == true || body?.status == true)) {
                    val groups = body?.data?.mapNotNull { g ->
                        val label = g.label ?: "Other"
                        val order = g.order ?: 0
                        val plans = g.plans.mapNotNull { it.toDataPlan(label, order) }
                        if (plans.isEmpty()) null else DataPlanGroup(label, order, plans)
                    } ?: emptyList()
                    plansCache[network] = groups
                    _uiState.update { it.copy(isLoading = false, groups = groups) }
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
                        val userId = preferencesManager.userId.first()?.toString() ?: ""
                        val userEmail = preferencesManager.userEmail.first() ?: ""
                        val userPhone = preferencesManager.userPhoneNumber.first() ?: phoneNumber
                        val amountKobo = plan.amount.toLong() * 100L
                        _uiState.update {
                            it.copy(
                                isPurchasing = false,
                                requestId = requestId,
                                oPayLaunchParams = OPayLaunchParams(
                                    reference = paymentRef,
                                    amountKobo = amountKobo,
                                    productName = "${plan.dataSize} Data - $network",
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
            repeat(20) {
                try {
                    val resp = api.verifyData(rid)
                    if (resp.isSuccessful && resp.body()?.success == true) {
                        _uiState.update { it.copy(isDelivering = false, delivered = true) }
                        return@launch
                    }
                } catch (_: Exception) { /* keep polling */ }
                kotlinx.coroutines.delay(3000)
            }
            _uiState.update { it.copy(isDelivering = false, delivered = true, deliveryPending = true) }
        }
    }

    fun clearDelivery() {
        _uiState.update { it.copy(isDelivering = false, delivered = false, deliveryPending = false, requestId = null) }
    }

    fun clearOPayLaunchParams() { _uiState.update { it.copy(oPayLaunchParams = null) } }
    fun clearPurchaseResult() { _uiState.update { it.copy(purchaseError = null) } }
}

private fun DataPlanDto.toDataPlan(validityLabel: String, order: Int): DataPlan? {
    val code = variationCode?.takeIf { it.isNotBlank() } ?: return null
    val amt = amount ?: 0
    val size = extractSize(name)
    return DataPlan(
        id = code,
        name = name ?: size,
        dataSize = size.ifBlank { name ?: "" },
        validity = validity?.takeIf { it.isNotBlank() } ?: validityLabel,
        amount = amt,
        variationCode = code,
        serviceId = serviceId ?: "",
        category = category ?: "",
        categoryOrder = order
    )
}

private val SIZE_REGEX = Regex("([\\d.]+\\s?(?:MB|GB|TB))", RegexOption.IGNORE_CASE)

private fun extractSize(name: String?): String {
    if (name.isNullOrBlank()) return ""
    return SIZE_REGEX.find(name)?.value?.replace(" ", "")?.uppercase() ?: ""
}
