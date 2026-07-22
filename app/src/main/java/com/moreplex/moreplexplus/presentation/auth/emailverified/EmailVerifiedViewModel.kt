package com.moreplex.moreplexplus.presentation.auth.emailverified

import com.moreplex.moreplexplus.core.i18n.LocalizationManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.domain.repository.AuthRepository
import com.moreplex.moreplexplus.core.util.Resource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class EmailVerifiedUiState(
    val isLoading: Boolean = false,
    val isSuccess: Boolean = false,
    val hasActiveSubscription: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class EmailVerifiedViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val localizationManager: LocalizationManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(EmailVerifiedUiState())
    val uiState: StateFlow<EmailVerifiedUiState> = _uiState.asStateFlow()

    fun verifyEmail(userId: Int, verificationKey: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            
            authRepository.checkEmailVerification(userId, verificationKey).collect { result ->
                when (result) {
                    is Resource.Success -> {
                        val hasSubscription = result.data?.hasActiveSubscription ?: false
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            isSuccess = true,
                            hasActiveSubscription = hasSubscription,
                            error = null
                        )
                    }
                    is Resource.Error -> {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            isSuccess = false,
                            error = result.message ?: localizationManager.tr("verification_failed")
                        )
                    }
                    is Resource.Loading -> {
                        _uiState.value = _uiState.value.copy(isLoading = true, error = null)
                    }
                }
            }
        }
    }
}
