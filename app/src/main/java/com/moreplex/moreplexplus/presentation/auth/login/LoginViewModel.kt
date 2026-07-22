package com.moreplex.moreplexplus.presentation.auth.login

import com.moreplex.moreplexplus.core.i18n.LocalizationManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.core.util.Resource
import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import com.moreplex.moreplexplus.domain.usecase.auth.LoginUseCase
import com.moreplex.moreplexplus.domain.usecase.auth.LogoutUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val loginUseCase: LoginUseCase,
    private val logoutUseCase: LogoutUseCase,
    private val preferencesManager: PreferencesManager,
    private val localizationManager: LocalizationManager
) : ViewModel() {
    
    private val _state = MutableStateFlow(LoginState())
    val state: StateFlow<LoginState> = _state.asStateFlow()
    
    private val _selectedLanguage = MutableStateFlow("en")
    val selectedLanguage: StateFlow<String> = _selectedLanguage.asStateFlow()
    
    init {
        // Load saved language preference
        viewModelScope.launch {
            preferencesManager.getLanguage().collect { language ->
                _selectedLanguage.value = language
            }
        }
    }
    
    fun login(email: String, password: String) {
        viewModelScope.launch {
            loginUseCase(email, password).onEach { result ->
                when (result) {
                    is Resource.Loading -> {
                        _state.value = LoginState(isLoading = true)
                    }
                    is Resource.Success -> {
                        _state.value = LoginState(
                            user = result.data,
                            isSuccess = true
                        )
                    }
                    is Resource.Error -> {
                        _state.value = LoginState(
                            error = result.message ?: localizationManager.tr("unexpected_error")
                        )
                    }
                }
            }.launchIn(viewModelScope)
        }
    }
    
    fun clearError() {
        _state.value = _state.value.copy(error = null)
    }
    
    fun logout() {
        viewModelScope.launch {
            logoutUseCase().launchIn(viewModelScope)
            _state.value = LoginState()
        }
    }
    
    fun setLanguage(languageCode: String) {
        viewModelScope.launch {
            _selectedLanguage.value = languageCode
            preferencesManager.saveLanguage(languageCode)
        }
    }
}
