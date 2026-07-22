package com.moreplex.moreplexplus.presentation.more

import com.moreplex.moreplexplus.core.i18n.LocalizationManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.domain.model.ActiveSession
import com.moreplex.moreplexplus.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SecurityUiState(
    val isLoading: Boolean = false,
    val activeSessions: List<ActiveSession> = emptyList(),
    val error: String? = null,
    val successMessage: String? = null
)

@HiltViewModel
class SecurityViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val localizationManager: LocalizationManager
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(SecurityUiState())
    val uiState: StateFlow<SecurityUiState> = _uiState.asStateFlow()
    
    init {
        loadActiveSessions()
    }
    
    fun loadActiveSessions() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            
            userRepository.getActiveSessions().fold(
                onSuccess = { sessions ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        activeSessions = sessions
                    )
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = error.message ?: localizationManager.tr("failed_load_sessions")
                    )
                }
            )
        }
    }
    
    fun changePassword(currentPassword: String, newPassword: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            
            userRepository.changePassword(currentPassword, newPassword).fold(
                onSuccess = {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        successMessage = localizationManager.tr("password_changed")
                    )
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = error.message ?: localizationManager.tr("failed_change_password")
                    )
                }
            )
        }
    }
    
    fun signOutSession(sessionId: Int) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            
            userRepository.signOutSession(sessionId).fold(
                onSuccess = {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        successMessage = localizationManager.tr("session_signed_out")
                    )
                    // Reload sessions
                    loadActiveSessions()
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = error.message ?: localizationManager.tr("failed_signout_session")
                    )
                }
            )
        }
    }
    
    fun signOutAllSessions() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            
            userRepository.signOutAllSessions().fold(
                onSuccess = {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        successMessage = localizationManager.tr("all_sessions_signed_out")
                    )
                    // Reload sessions
                    loadActiveSessions()
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = error.message ?: localizationManager.tr("failed_signout_all")
                    )
                }
            )
        }
    }
    
    fun clearMessages() {
        _uiState.value = _uiState.value.copy(error = null, successMessage = null)
    }
}
