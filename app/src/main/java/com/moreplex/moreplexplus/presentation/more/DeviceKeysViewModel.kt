package com.moreplex.moreplexplus.presentation.more

import com.moreplex.moreplexplus.core.i18n.LocalizationManager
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
    private val userRepository: UserRepository,
    private val localizationManager: LocalizationManager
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
                        error = error.message ?: localizationManager.tr("failed_load_device_keys")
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
                        successMessage = localizationManager.tr("device_key_generated") + ": ${newKey.apiKey}"
                    )
                    // Reload device keys
                    loadDeviceKeys()
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = error.message ?: localizationManager.tr("failed_generate_device_key")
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
                        successMessage = localizationManager.tr("device_key_revoked")
                    )
                    // Reload device keys
                    loadDeviceKeys()
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = error.message ?: localizationManager.tr("failed_revoke_device_key")
                    )
                }
            )
        }
    }
    
    fun clearMessages() {
        _uiState.value = _uiState.value.copy(error = null, successMessage = null)
    }
}
