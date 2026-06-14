package com.moreplex.moreplexplus.presentation.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.core.util.Resource
import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import com.moreplex.moreplexplus.domain.model.User
import com.moreplex.moreplexplus.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SubscriptionCheckState(
    val isLoading: Boolean = true,
    val hasActiveSubscription: Boolean? = null,
    val user: User? = null,
    val error: String? = null
)

@HiltViewModel
class MainViewModel @Inject constructor(
    private val preferencesManager: PreferencesManager,
    private val authRepository: AuthRepository
) : ViewModel() {
    
    val userName: StateFlow<String?> = preferencesManager.profileName
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )
    
    private val _subscriptionCheckState = MutableStateFlow(SubscriptionCheckState())
    val subscriptionCheckState: StateFlow<SubscriptionCheckState> = _subscriptionCheckState.asStateFlow()
    
    fun checkSubscriptionStatus() {
        viewModelScope.launch {
            _subscriptionCheckState.value = SubscriptionCheckState(isLoading = true)
            
            authRepository.getCurrentUser().collect { result ->
                when (result) {
                    is Resource.Loading -> {
                        _subscriptionCheckState.value = SubscriptionCheckState(isLoading = true)
                    }
                    is Resource.Success -> {
                        val user = result.data
                        val hasActiveSubscription = user?.subscription?.isActive == true
                        _subscriptionCheckState.value = SubscriptionCheckState(
                            isLoading = false,
                            hasActiveSubscription = hasActiveSubscription,
                            user = user
                        )
                    }
                    is Resource.Error -> {
                        // If error fetching user, assume no active subscription
                        _subscriptionCheckState.value = SubscriptionCheckState(
                            isLoading = false,
                            hasActiveSubscription = false,
                            error = result.message
                        )
                    }
                }
            }
        }
    }
}
