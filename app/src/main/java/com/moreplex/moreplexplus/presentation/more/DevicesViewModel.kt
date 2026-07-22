package com.moreplex.moreplexplus.presentation.more

import com.moreplex.moreplexplus.core.i18n.LocalizationManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.domain.model.Device
import com.moreplex.moreplexplus.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DevicesUiState(
    val isLoading: Boolean = false,
    val devices: List<Device> = emptyList(),
    val error: String? = null,
    val isSigningOut: Boolean = false
)

@HiltViewModel
class DevicesViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val localizationManager: LocalizationManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(DevicesUiState())
    val uiState: StateFlow<DevicesUiState> = _uiState.asStateFlow()

    init {
        loadDevices()
    }

    fun loadDevices() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            userRepository.getDevices().fold(
                onSuccess = { devices -> _uiState.update { it.copy(isLoading = false, devices = devices) } },
                onFailure = { e -> _uiState.update { it.copy(isLoading = false, error = e.message ?: localizationManager.tr("failed_load_devices")) } }
            )
        }
    }

    fun signOutAllDevices() {
        viewModelScope.launch {
            _uiState.update { it.copy(isSigningOut = true) }
            userRepository.signOutAllDevices().fold(
                onSuccess = {
                    _uiState.update { it.copy(isSigningOut = false) }
                    loadDevices()
                },
                onFailure = { e -> _uiState.update { it.copy(isSigningOut = false, error = e.message) } }
            )
        }
    }
}
