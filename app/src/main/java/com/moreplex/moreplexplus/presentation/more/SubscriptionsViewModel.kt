package com.moreplex.moreplexplus.presentation.more

import com.moreplex.moreplexplus.core.i18n.LocalizationManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.core.util.Resource
import com.moreplex.moreplexplus.domain.model.Subscription
import com.moreplex.moreplexplus.domain.model.User
import com.moreplex.moreplexplus.domain.repository.AuthRepository
import com.moreplex.moreplexplus.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SubscriptionsUiState(
    val isLoading: Boolean = false,
    val subscriptions: List<Subscription> = emptyList(),
    val error: String? = null,
    val successMessage: String? = null
)

@HiltViewModel
class SubscriptionsViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val authRepository: AuthRepository,
    private val localizationManager: LocalizationManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(SubscriptionsUiState())
    val uiState: StateFlow<SubscriptionsUiState> = _uiState.asStateFlow()

    init {
        loadSubscriptions()
    }

    // Subscriptions come from the user's sub_data (like the web frontend's useUser),
    // not a dedicated /subscriptions endpoint.
    fun loadSubscriptions() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            authRepository.getCurrentUser().collect { result ->
                when (result) {
                    is Resource.Loading<*> -> {}
                    is Resource.Success<*> -> {
                        val user = result.data as? User
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            subscriptions = user?.subscriptions ?: emptyList()
                        )
                    }
                    is Resource.Error<*> -> {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            error = result.message ?: localizationManager.tr("failed_load_subscriptions")
                        )
                    }
                }
            }
        }
    }
    
    fun cancelSubscription(subscriptionId: Int) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            
            userRepository.cancelSubscription(subscriptionId).fold(
                onSuccess = {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        successMessage = localizationManager.tr("subscription_cancelled")
                    )
                    // Reload subscriptions
                    loadSubscriptions()
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = error.message ?: localizationManager.tr("failed_cancel_subscription")
                    )
                }
            )
        }
    }
    
    fun clearMessages() {
        _uiState.value = _uiState.value.copy(error = null, successMessage = null)
    }
}
