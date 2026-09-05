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
    val isSigningOut: Boolean = false,
    val removingId: Int? = null,
    val slotPrice: com.moreplex.moreplexplus.data.remote.dto.device.DeviceSlotPriceDto? = null,
    val purchasing: Boolean = false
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
        loadSlotPrice()
    }

    fun loadSlotPrice() {
        viewModelScope.launch {
            userRepository.getDeviceSlotPrice().onSuccess { price ->
                _uiState.update { it.copy(slotPrice = price) }
            }
        }
    }

    fun removeDevice(deviceId: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(removingId = deviceId) }
            userRepository.removeDevice(deviceId).fold(
                onSuccess = {
                    _uiState.update { it.copy(removingId = null) }
                    loadDevices()
                },
                onFailure = { e -> _uiState.update { it.copy(removingId = null, error = e.message) } }
            )
        }
    }

    fun startPurchase(returnUrl: String, onLaunch: (url: String, reference: String) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(purchasing = true, error = null) }
            val provider = _uiState.value.slotPrice?.defaultProvider
            userRepository.purchaseDeviceSlot(provider, returnUrl).fold(
                onSuccess = { data ->
                    _uiState.update { it.copy(purchasing = false) }
                    val url = data.redirectUrl
                    val ref = data.reference
                    if (!url.isNullOrBlank() && !ref.isNullOrBlank()) onLaunch(url, ref)
                    else _uiState.update { it.copy(error = "Payment could not be started") }
                },
                onFailure = { e -> _uiState.update { it.copy(purchasing = false, error = e.message) } }
            )
        }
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
