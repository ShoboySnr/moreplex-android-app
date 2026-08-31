package com.moreplex.moreplexplus.presentation.fiber

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.core.util.FiberPayments
import com.moreplex.moreplexplus.core.util.Resource
import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import com.moreplex.moreplexplus.data.remote.api.MoreplexApiService
import com.moreplex.moreplexplus.data.remote.dto.fiber.FiberEntitlement
import com.moreplex.moreplexplus.data.remote.dto.fiber.FiberPackage
import com.moreplex.moreplexplus.data.remote.dto.fiber.FiberPayRequest
import com.moreplex.moreplexplus.data.remote.dto.fiber.FiberSubscribeRequest
import com.moreplex.moreplexplus.data.remote.dto.fiber.FiberUpgradeRequest
import com.moreplex.moreplexplus.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FiberUiState(
    val loading: Boolean = true,
    val packages: List<FiberPackage> = emptyList(),
    val entitlement: FiberEntitlement? = null,
    val hasActive: Boolean = false,
    val country: String = "",
    val submitting: Boolean = false,
    val paymentUrl: String? = null,
    val pendingReference: String? = null,
    val verifying: Boolean = false,
    val verified: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class FiberViewModel @Inject constructor(
    private val apiService: MoreplexApiService,
    private val preferencesManager: PreferencesManager,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(FiberUiState())
    val uiState: StateFlow<FiberUiState> = _uiState.asStateFlow()

    private val ongoing = setOf("ACTIVE", "GRACE", "PROVISIONING")
    private val returnUrl = "https://www.moreplextv.com/"

    init {
        loadStatus()
    }

    fun loadStatus() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(loading = true, error = null)
            val country = fetchCountry()
            try {
                val resp = apiService.getFiberStatus()
                val ent = resp.body()?.data?.entitlement
                if (ent != null && ongoing.contains(ent.status.uppercase())) {
                    _uiState.value = _uiState.value.copy(loading = false, hasActive = true, entitlement = ent, country = country)
                } else {
                    _uiState.value = _uiState.value.copy(hasActive = false, entitlement = ent, country = country)
                    loadPackages()
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(country = country)
                loadPackages()
            }
        }
    }

    private fun loadPackages() {
        viewModelScope.launch {
            try {
                val locale = preferencesManager.locale.first()
                val resp = apiService.getFiberPackages(locale = locale)
                _uiState.value = _uiState.value.copy(loading = false, packages = resp.body()?.data ?: emptyList())
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(loading = false, error = e.message)
            }
        }
    }

    fun subscribeAndPay(
        pkg: FiberPackage,
        address: String,
        city: String,
        zip: String,
        state: String,
        country: String,
        provider: String,
        phone: String
    ) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(submitting = true, error = null)
            try {
                val subResp = apiService.subscribeFiber(
                    FiberSubscribeRequest(
                        pkg.id,
                        address.trim(),
                        city.trim(),
                        zip.trim(),
                        state.trim(),
                        country.trim()
                    )
                )
                val sub = subResp.body()
                if (!subResp.isSuccessful || sub?.success != true || sub.data == null) {
                    _uiState.value = _uiState.value.copy(submitting = false, error = sub?.message ?: "Could not create your order.")
                    return@launch
                }
                payInvoice(sub.data.invoice.id, provider, phone)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(submitting = false, error = e.message ?: "Something went wrong.")
            }
        }
    }

    fun renew() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(submitting = true, error = null)
            try {
                val resp = apiService.renewFiber()
                val inv = resp.body()?.data
                if (!resp.isSuccessful || inv == null) {
                    _uiState.value = _uiState.value.copy(submitting = false, error = resp.body()?.message ?: "Could not create renewal.")
                    return@launch
                }
                payInvoice(inv.id, FiberPayments.defaultProvider(_uiState.value.country), "")
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(submitting = false, error = e.message ?: "Something went wrong.")
            }
        }
    }

    fun upgrade(packageId: Int) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(submitting = true, error = null)
            try {
                val resp = apiService.upgradeFiber(FiberUpgradeRequest(packageId))
                val inv = resp.body()?.data
                if (!resp.isSuccessful || inv == null) {
                    _uiState.value = _uiState.value.copy(submitting = false, error = resp.body()?.message ?: "Could not create upgrade.")
                    return@launch
                }
                payInvoice(inv.id, FiberPayments.defaultProvider(_uiState.value.country), "")
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(submitting = false, error = e.message ?: "Something went wrong.")
            }
        }
    }

    private suspend fun payInvoice(invoiceId: Int, provider: String, phone: String) {
        val payResp = apiService.payFiberInvoice(
            invoiceId,
            FiberPayRequest(provider = provider, phoneNumber = phone.ifBlank { null }, returnUrl = returnUrl)
        )
        val pay = payResp.body()
        if (!payResp.isSuccessful || pay?.success != true) {
            _uiState.value = _uiState.value.copy(submitting = false, error = pay?.message ?: "Could not start payment.")
            return
        }
        _uiState.value = _uiState.value.copy(
            submitting = false,
            paymentUrl = pay.data?.redirectUrl,
            pendingReference = pay.data?.reference ?: invoiceId.toString()
        )
    }

    fun onPaymentUrlOpened() {
        _uiState.value = _uiState.value.copy(paymentUrl = null)
        startVerify()
    }

    private fun startVerify() {
        val ref = _uiState.value.pendingReference ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(verifying = true)
            repeat(15) {
                delay(4000)
                try {
                    val r = apiService.verifyFiberPayment(ref)
                    if (r.isSuccessful && r.body()?.success == true) {
                        _uiState.value = _uiState.value.copy(verifying = false, verified = true)
                        loadStatus()
                        return@launch
                    }
                } catch (_: Exception) {
                }
            }
            _uiState.value = _uiState.value.copy(verifying = false)
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }

    private suspend fun fetchCountry(): String {
        return try {
            val res = authRepository.getCurrentUser().first { it !is Resource.Loading<*> }
            ((res as? Resource.Success<*>)?.data as? com.moreplex.moreplexplus.domain.model.User)?.country ?: ""
        } catch (e: Exception) {
            ""
        }
    }
}
