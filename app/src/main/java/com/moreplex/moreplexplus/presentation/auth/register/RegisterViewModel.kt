package com.moreplex.moreplexplus.presentation.auth.register

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.core.util.Resource
import com.moreplex.moreplexplus.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RegisterUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val isSuccess: Boolean = false,
    val voucherRedeemed: Boolean = false,
    val token: String? = null
)

@HiltViewModel
class RegisterViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = _uiState.asStateFlow()
    
    fun register(
        firstname: String,
        surname: String,
        email: String,
        country: String,
        password: String,
        confirmPassword: String,
        voucherCode: String?
    ) {
        viewModelScope.launch {
            // Validate inputs
            val validationError = validateInputs(
                firstname, surname, email, country, password, confirmPassword
            )
            if (validationError != null) {
                _uiState.value = RegisterUiState(error = validationError)
                return@launch
            }
            
            // Use AuthRepository which handles token saving
            val fullName = "${firstname.trim()} ${surname.trim()}"
            authRepository.register(
                name = fullName,
                email = email.trim().lowercase(),
                password = password,
                passwordConfirmation = confirmPassword,
                country = country,
                voucherCode = voucherCode?.trim()?.uppercase()?.ifBlank { null }
            ).collect { result ->
                when (result) {
                    is Resource.Loading -> {
                        _uiState.value = RegisterUiState(isLoading = true)
                    }
                    is Resource.Success -> {
                        val user = result.data
                        val hasSubscription = user?.subscription != null
                        _uiState.value = RegisterUiState(
                            isSuccess = true,
                            voucherRedeemed = hasSubscription,
                            token = "saved" // Token is saved by repository
                        )
                    }
                    is Resource.Error -> {
                        _uiState.value = RegisterUiState(
                            error = result.message ?: "Registration failed"
                        )
                    }
                }
            }
        }
    }
    
    private fun validateInputs(
        firstname: String,
        surname: String,
        email: String,
        country: String,
        password: String,
        confirmPassword: String
    ): String? {
        if (firstname.isBlank()) return "First name is required"
        if (firstname.length < 2) return "First name must be at least 2 characters"
        
        if (surname.isBlank()) return "Last name is required"
        if (surname.length < 2) return "Last name must be at least 2 characters"
        
        if (email.isBlank()) return "Email is required"
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            return "Invalid email format"
        }
        
        if (country.isBlank()) return "Country is required"
        
        if (password.isBlank()) return "Password is required"
        if (password.length < 8) return "Password must be at least 8 characters"
        
        if (confirmPassword.isBlank()) return "Please confirm your password"
        if (password != confirmPassword) return "Passwords do not match"
        
        return null
    }
    
    private fun generateRandomPhone(): String {
        return (1000000000L..9999999999L).random().toString()
    }
    
    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }
}
