package com.moreplex.moreplexplus.presentation.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.data.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class EmailVerifiedState(
    val isLoading: Boolean = false,
    val isSuccess: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class EmailVerifiedViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _state = MutableStateFlow(EmailVerifiedState())
    val state: StateFlow<EmailVerifiedState> = _state.asStateFlow()

    fun verifyEmail(userId: String, key: String) {
        viewModelScope.launch {
            _state.value = EmailVerifiedState(isLoading = true)
            
            try {
                authRepository.verifyEmail(userId, key)
                _state.value = EmailVerifiedState(isSuccess = true)
            } catch (e: Exception) {
                _state.value = EmailVerifiedState(
                    error = e.message ?: "Email verification failed"
                )
            }
        }
    }
}
