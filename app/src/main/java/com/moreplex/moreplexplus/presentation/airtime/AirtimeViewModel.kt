package com.moreplex.moreplexplus.presentation.airtime

import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import com.moreplex.moreplexplus.data.remote.api.MoreplexApiService
import com.moreplex.moreplexplus.data.remote.dto.vtu.AirtimePurchaseRequest
import com.moreplex.moreplexplus.presentation.vtu.VtuCheckoutViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AirtimeViewModel @Inject constructor(
    api: MoreplexApiService,
    preferencesManager: PreferencesManager,
) : VtuCheckoutViewModel(api, preferencesManager) {

    override suspend fun verify(requestId: String): VerifyResult {
        val body = api.verifyAirtime(requestId).let { r -> if (r.isSuccessful) r.body() else null }
        return VerifyResult(body?.success == true, body?.data?.status, body?.message)
    }

    fun purchase(network: String, phoneNumber: String, amount: Int, saveBeneficiary: Boolean = false) {
        prepareBeneficiary(
            com.moreplex.moreplexplus.data.remote.dto.vtu.BeneficiaryDraft(
                type = "airtime", identifier = phoneNumber, provider = network
            ),
            saveBeneficiary
        )
        viewModelScope.launch {
            updateCheckout { it.copy(isProcessing = true, error = null, oPayLaunchParams = null) }
            try {
                val response = api.purchaseAirtime(
                    AirtimePurchaseRequest(network = network, phoneNumber = phoneNumber, amount = amount)
                )
                val body = response.body()
                if (response.isSuccessful && body?.success == true) {
                    val requestId = body.data?.requestId
                    val paymentRef = body.data?.paymentRef
                    if (requestId != null && paymentRef != null) {
                        val charge = body.data?.amount ?: amount.toDouble()
                        beginCheckout(paymentRef, requestId, charge, "Airtime - $network", phoneNumber)
                    } else {
                        updateCheckout { it.copy(isProcessing = false, error = body.message ?: "missing_payment_reference") }
                    }
                } else {
                    updateCheckout { it.copy(isProcessing = false, error = body?.message ?: "payment_init_failed") }
                }
            } catch (e: Exception) {
                updateCheckout { it.copy(isProcessing = false, error = e.message ?: "an_error_occurred") }
            }
        }
    }
}
