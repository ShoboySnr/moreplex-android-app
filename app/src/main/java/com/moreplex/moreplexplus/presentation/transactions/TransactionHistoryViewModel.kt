package com.moreplex.moreplexplus.presentation.transactions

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

data class TransactionHistoryUiState(
    val transactions: List<TransactionDto> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val type: String = "all",       // all | airtime | data | electricity | cable_tv
    val month: Int? = null,         // 1-12, null = any
    val year: Int? = null           // null = any
)

@HiltViewModel
class TransactionHistoryViewModel @Inject constructor(
    private val api: MoreplexApiService,
    private val preferencesManager: PreferencesManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(TransactionHistoryUiState())
    val uiState: StateFlow<TransactionHistoryUiState> = _uiState.asStateFlow()

    init { load() }

    fun setType(type: String) { _uiState.update { it.copy(type = type) }; load() }
    fun setMonth(month: Int?) { _uiState.update { it.copy(month = month) }; load() }
    fun setYear(year: Int?) { _uiState.update { it.copy(year = year) }; load() }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val profileId = preferencesManager.profileId.first()
                val state = _uiState.value
                val response = api.getTransactions(
                    type = state.type.takeIf { it != "all" },
                    month = state.month,
                    year = state.year,
                    profileId = profileId
                )
                val body = response.body()
                if (response.isSuccessful && body?.success == true) {
                    _uiState.update { it.copy(isLoading = false, transactions = body.data ?: emptyList()) }
                } else {
                    _uiState.update { it.copy(isLoading = false, error = "Could not load transactions") }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.message ?: "Could not load transactions") }
            }
        }
    }
}
