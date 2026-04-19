package com.moreplex.moreplexplus.presentation.auth.register

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.data.remote.api.MoreplexApiService
import com.moreplex.moreplexplus.data.remote.dto.auth.RegisterRequest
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
    private val apiService: MoreplexApiService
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
            try {
                _uiState.value = RegisterUiState(isLoading = true)
                
                // Validate inputs
                val validationError = validateInputs(
                    firstname, surname, email, country, password, confirmPassword
                )
                if (validationError != null) {
                    _uiState.value = RegisterUiState(error = validationError)
                    return@launch
                }
                
                val request = RegisterRequest(
                    firstname = firstname.trim(),
                    surname = surname.trim(),
                    email = email.trim().lowercase(),
                    country = country,
                    password = password,
                    confirmPassword = confirmPassword,
                    voucherCode = voucherCode?.trim()?.uppercase()?.ifBlank { null },
                    username = email.trim().lowercase(),
                    phone = generateRandomPhone()
                )
                
                val response = apiService.register(
                    locale = "en",
                    request = request
                )
                
                if (response.isSuccessful && response.body() != null) {
                    val authResponse = response.body()!!
                    _uiState.value = RegisterUiState(
                        isSuccess = true,
                        voucherRedeemed = authResponse.message.voucherRedeemed,
                        token = authResponse.message.token
                    )
                } else {
                    val errorMessage = response.errorBody()?.string() ?: "Registration failed"
                    _uiState.value = RegisterUiState(error = errorMessage)
                }
            } catch (e: Exception) {
                _uiState.value = RegisterUiState(
                    error = e.message ?: "An error occurred during registration"
                )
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
