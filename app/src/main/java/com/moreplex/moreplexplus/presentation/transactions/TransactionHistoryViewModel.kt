package com.moreplex.moreplexplus.presentation.transactions

import com.moreplex.moreplexplus.core.i18n.LocalizationManager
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
    val isLoading: Boolean = false,         // first page / filter change
    val isRefreshing: Boolean = false,      // pull-to-refresh
    val isLoadingMore: Boolean = false,     // next page
    val hasMore: Boolean = false,
    val error: String? = null,
    val type: String = "all",       // all | airtime | data | electricity | wallet
    val month: Int? = null,         // 1-12, null = any
    val year: Int? = null           // null = any
)

@HiltViewModel
class TransactionHistoryViewModel @Inject constructor(
    private val api: MoreplexApiService,
    private val preferencesManager: PreferencesManager,
    private val localizationManager: LocalizationManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(TransactionHistoryUiState())
    val uiState: StateFlow<TransactionHistoryUiState> = _uiState.asStateFlow()

    private var page = 1

    init { load() }

    fun setType(type: String) { _uiState.update { it.copy(type = type) }; load() }
    fun setMonth(month: Int?) { _uiState.update { it.copy(month = month) }; load() }
    fun setYear(year: Int?) { _uiState.update { it.copy(year = year) }; load() }

    /** Load the first page (used on open and filter change). */
    fun load() {
        page = 1
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            fetch(1)?.let { (items, hasMore) ->
                _uiState.update { it.copy(isLoading = false, transactions = items, hasMore = hasMore) }
            } ?: _uiState.update { it.copy(isLoading = false, error = localizationManager.tr("failed_load_transactions")) }
        }
    }

    /** Pull-to-refresh: reload the first page without the full-screen loader. */
    fun refresh() {
        page = 1
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true, error = null) }
            fetch(1)?.let { (items, hasMore) ->
                _uiState.update { it.copy(isRefreshing = false, transactions = items, hasMore = hasMore) }
            } ?: _uiState.update { it.copy(isRefreshing = false) }
        }
    }

    /** Append the next page when the list end is reached. */
    fun loadMore() {
        val s = _uiState.value
        if (s.isLoadingMore || !s.hasMore || s.isLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true) }
            val next = page + 1
            fetch(next)?.let { (items, hasMore) ->
                page = next
                val existingIds = s.transactions.mapNotNull { it.id }.toHashSet()
                val merged = s.transactions + items.filter { it.id == null || it.id !in existingIds }
                _uiState.update { it.copy(isLoadingMore = false, transactions = merged, hasMore = hasMore) }
            } ?: _uiState.update { it.copy(isLoadingMore = false) }
        }
    }

    /** Silent refresh while on-screen: prepend any newly-created transactions. */
    fun autoRefresh() {
        viewModelScope.launch {
            fetch(1)?.let { (items, _) ->
                val current = _uiState.value.transactions
                val knownIds = current.mapNotNull { it.id }.toHashSet()
                val fresh = items.filter { it.id != null && it.id !in knownIds }
                if (fresh.isNotEmpty()) {
                    _uiState.update { it.copy(transactions = fresh + current) }
                }
            }
        }
    }

    /** Returns (items, hasMore) or null on failure. */
    private suspend fun fetch(pageNum: Int): Pair<List<TransactionDto>, Boolean>? {
        return try {
            val state = _uiState.value
            val response = api.getTransactions(
                type = state.type.takeIf { it != "all" },
                month = state.month,
                year = state.year,
                page = pageNum
            )
            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                val current = body.pagination?.currentPage ?: pageNum
                val last = body.pagination?.lastPage ?: pageNum
                (body.data ?: emptyList()) to (current < last)
            } else null
        } catch (e: Exception) {
            null
        }
    }
}
