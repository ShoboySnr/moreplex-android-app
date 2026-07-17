package com.moreplex.moreplexplus.presentation.auth.register

import com.moreplex.moreplexplus.core.i18n.LocalizationManager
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
    private val authRepository: AuthRepository,
    private val localizationManager: LocalizationManager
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
                            error = result.message ?: localizationManager.tr("registration_failed")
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
        if (firstname.isBlank()) return localizationManager.tr("first_name_required")
        if (firstname.length < 2) return localizationManager.tr("first_name_min_length")
        
        if (surname.isBlank()) return localizationManager.tr("last_name_required")
        if (surname.length < 2) return localizationManager.tr("last_name_min_length")
        
        if (email.isBlank()) return localizationManager.tr("email_required")
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            return localizationManager.tr("invalid_email_format")
        }
        
        if (country.isBlank()) return localizationManager.tr("country_required")
        
        if (password.isBlank()) return localizationManager.tr("password_required")
        if (password.length < 8) return localizationManager.tr("password_min_length")
        
        if (confirmPassword.isBlank()) return localizationManager.tr("please_confirm_password")
        if (password != confirmPassword) return localizationManager.tr("passwords_do_not_match")
        
        return null
    }
    
    private fun generateRandomPhone(): String {
        return (1000000000L..9999999999L).random().toString()
    }
    
    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }
}
