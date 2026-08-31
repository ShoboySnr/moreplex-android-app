package com.moreplex.moreplexplus.presentation.wallet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import com.moreplex.moreplexplus.data.remote.api.MoreplexApiService
import com.moreplex.moreplexplus.data.remote.dto.transaction.TransactionDto
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class WalletUiState(
    val isLoading: Boolean = true,
    val balance: Double = 0.0,
    val currency: String = "",
    val symbol: String = "",
    val transactions: List<TransactionDto> = emptyList(),
    val error: String? = null
)

@HiltViewModel
class WalletViewModel @Inject constructor(
    private val api: MoreplexApiService,
    private val preferencesManager: PreferencesManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(WalletUiState())
    val uiState: StateFlow<WalletUiState> = _uiState.asStateFlow()

    fun loadBalance() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val profileId = preferencesManager.profileId.first() ?: ""
                val response = api.getWalletBalance(profileId)
                val body = response.body()

                if (response.isSuccessful && body?.success == true && body.data != null) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            balance = body.data.balance ?: 0.0,
                            currency = body.data.currency ?: "",
                            symbol = body.data.symbol ?: ""
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = "Failed to load balance"
                        )
                    }
                }

                loadRecentTransactions(profileId)
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = e.message ?: "An error occurred"
                    )
                }
            }
        }
    }

    private suspend fun loadRecentTransactions(profileId: String) {
        try {
            val response = api.getTransactions(type = "wallet", profileId = profileId, page = 1, perPage = 5)
            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                _uiState.update { it.copy(transactions = body.data ?: emptyList()) }
            }
        } catch (_: Exception) {
        }
    }
}
