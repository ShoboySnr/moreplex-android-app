package com.moreplex.moreplexplus.presentation.more

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.domain.model.DeviceKey
import com.moreplex.moreplexplus.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DeviceKeysUiState(
    val isLoading: Boolean = false,
    val deviceKeys: List<DeviceKey> = emptyList(),
    val error: String? = null,
    val successMessage: String? = null
)

@HiltViewModel
class DeviceKeysViewModel @Inject constructor(
    private val userRepository: UserRepository
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(DeviceKeysUiState())
    val uiState: StateFlow<DeviceKeysUiState> = _uiState.asStateFlow()
    
    init {
        loadDeviceKeys()
    }
    
    fun loadDeviceKeys() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            
            userRepository.getDeviceKeys().fold(
                onSuccess = { keys ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        deviceKeys = keys
                    )
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = error.message ?: "Failed to load device keys"
                    )
                }
            )
        }
    }
    
    fun generateDeviceKey(deviceName: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            
            userRepository.generateDeviceKey(deviceName).fold(
                onSuccess = { newKey ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        successMessage = "Device key generated successfully: ${newKey.keyCode}"
                    )
                    // Reload device keys
                    loadDeviceKeys()
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = error.message ?: "Failed to generate device key"
                    )
                }
            )
        }
    }
    
    fun revokeDeviceKey(keyId: Int) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            
            userRepository.revokeDeviceKey(keyId).fold(
                onSuccess = {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        successMessage = "Device key revoked successfully"
                    )
                    // Reload device keys
                    loadDeviceKeys()
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = error.message ?: "Failed to revoke device key"
                    )
                }
            )
        }
    }
    
    fun clearMessages() {
        _uiState.value = _uiState.value.copy(error = null, successMessage = null)
    }
}
