package com.moreplex.moreplexplus.presentation.auth.verifyemail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.core.util.Resource
import com.moreplex.moreplexplus.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class VerifyEmailUiState(
    val isLoading: Boolean = false,
    val isSuccess: Boolean = false,
    val hasActiveSubscription: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class VerifyEmailViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(VerifyEmailUiState())
    val uiState: StateFlow<VerifyEmailUiState> = _uiState.asStateFlow()

    fun verifyEmail(email: String, token: String) {
        if (email.isBlank() || token.isBlank()) {
            _uiState.update { it.copy(error = "Please enter your email and verification code") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            authRepository.verifyEmail(email, token).collect { result ->
                when (result) {
                    is Resource.Success -> {
                        val hasSubscription = result.data?.subscription?.isActive == true
                        _uiState.update {
                            it.copy(isLoading = false, isSuccess = true, hasActiveSubscription = hasSubscription)
                        }
                    }
                    is Resource.Error -> {
                        _uiState.update { it.copy(isLoading = false, error = result.message ?: "Verification failed") }
                    }
                    is Resource.Loading -> {}
                }
            }
        }
    }

    fun clearError() = _uiState.update { it.copy(error = null) }
}
