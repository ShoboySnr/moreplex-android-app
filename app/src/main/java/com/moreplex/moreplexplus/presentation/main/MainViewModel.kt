package com.moreplex.moreplexplus.presentation.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.core.util.Resource
import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import com.moreplex.moreplexplus.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SubscriptionCheckState(
    val isLoading: Boolean = true
)

@HiltViewModel
class MainViewModel @Inject constructor(
    val preferencesManager: PreferencesManager,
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
    
    private var periodicCheckJob: Job? = null
    
    // Check subscription once every 24 hours to detect expiration
    private val SUBSCRIPTION_CHECK_INTERVAL = 24 * 60 * 60 * 1000L // 24 hours
    
    // getCurrentUser() persists the subscription flag (userSubscribed) as a side effect; the gating
    // reads that flag. This check only holds the splash until the first refresh completes.
    fun checkSubscriptionStatus() {
        viewModelScope.launch {
            _subscriptionCheckState.value = SubscriptionCheckState(isLoading = true)
            authRepository.getCurrentUser().collect { result ->
                if (result !is Resource.Loading) {
                    _subscriptionCheckState.value = SubscriptionCheckState(isLoading = false)
                }
            }
        }
    }

    // Silent refresh (foreground / periodic) — updates the persisted flag without touching the splash.
    fun refreshSubscriptionSilently() {
        viewModelScope.launch {
            authRepository.getCurrentUser().collect { }
        }
    }

    fun startPeriodicSubscriptionCheck() {
        periodicCheckJob?.cancel()
        periodicCheckJob = viewModelScope.launch {
            while (true) {
                delay(SUBSCRIPTION_CHECK_INTERVAL)
                refreshSubscriptionSilently()
            }
        }
    }
    
    fun stopPeriodicSubscriptionCheck() {
        periodicCheckJob?.cancel()
        periodicCheckJob = null
    }
    
    override fun onCleared() {
        super.onCleared()
        stopPeriodicSubscriptionCheck()
    }
}
