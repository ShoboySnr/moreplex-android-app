package com.moreplex.moreplexplus.presentation.auth.verifyemail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.core.util.Resource
import com.moreplex.moreplexplus.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class VerifyEmailUiState(
    val email: String = "",
    val isSendingLink: Boolean = false,
    val linkSent: Boolean = false,
    val isSuccess: Boolean = false,
    val hasActiveSubscription: Boolean = false,
    val error: String? = null,
    val info: String? = null
)

@HiltViewModel
class VerifyEmailViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(VerifyEmailUiState())
    val uiState: StateFlow<VerifyEmailUiState> = _uiState.asStateFlow()

    private var pollingJob: Job? = null
    private var started = false

    fun start(email: String) {
        if (started) return
        started = true
        _uiState.update { it.copy(email = email) }
        sendLink(email)
        startPolling()
    }

    fun sendLink(email: String) {
        if (email.isBlank()) {
            _uiState.update { it.copy(error = "verify_email_missing") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSendingLink = true, error = null, info = null) }
            authRepository.sendVerificationLink(email).collect { result ->
                when (result) {
                    is Resource.Success -> _uiState.update {
                        it.copy(isSendingLink = false, linkSent = true)
                    }
                    is Resource.Error -> _uiState.update {
                        it.copy(isSendingLink = false, error = result.message ?: "verify_email_send_failed")
                    }
                    is Resource.Loading -> {}
                }
            }
        }
    }

    private fun startPolling() {
        if (pollingJob?.isActive == true) return
        pollingJob = viewModelScope.launch {
            repeat(120) { // ~10 minutes at 5s
                val result = authRepository.getCurrentUser().first { it !is Resource.Loading }
                if (result is Resource.Success && !result.data?.emailVerifiedAt.isNullOrEmpty()) {
                    _uiState.update {
                        it.copy(isSuccess = true, hasActiveSubscription = result.data?.hasActiveSubscription == true)
                    }
                    return@launch
                }
                delay(5_000)
            }
        }
    }

    fun checkNow() {
        viewModelScope.launch {
            val result = authRepository.getCurrentUser().first { it !is Resource.Loading }
            if (result is Resource.Success && !result.data?.emailVerifiedAt.isNullOrEmpty()) {
                _uiState.update {
                    it.copy(isSuccess = true, hasActiveSubscription = result.data?.hasActiveSubscription == true)
                }
            } else {
                _uiState.update { it.copy(info = "verify_email_not_yet") }
            }
        }
    }

    fun logout(onDone: () -> Unit) {
        pollingJob?.cancel()
        viewModelScope.launch {
            authRepository.logout().collect {}
            onDone()
        }
    }

    fun clearError() = _uiState.update { it.copy(error = null) }

    override fun onCleared() {
        pollingJob?.cancel()
        super.onCleared()
    }
}
