package com.moreplex.moreplexplus.presentation.profiles

import com.moreplex.moreplexplus.core.i18n.LocalizationManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import com.moreplex.moreplexplus.domain.model.Profile
import com.moreplex.moreplexplus.domain.repository.ProfileRepository
import com.moreplex.moreplexplus.domain.repository.ProfileActivation
import com.moreplex.moreplexplus.domain.repository.UserRepository
import com.moreplex.moreplexplus.data.remote.dto.device.DeviceSlotPriceDto
import com.moreplex.moreplexplus.domain.usecase.profile.GetProfilesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BrowseProfilesState(
    val profiles: List<Profile> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val isCheckingDevice: Boolean = false,
    val deviceLimitError: String? = null,
    val deviceChangeRequired: Boolean = false,
    val changeFee: DeviceSlotPriceDto? = null
)

@HiltViewModel
class BrowseProfilesViewModel @Inject constructor(
    private val getProfilesUseCase: GetProfilesUseCase,
    private val profileRepository: ProfileRepository,
    private val userRepository: UserRepository,
    private val preferencesManager: PreferencesManager,
    private val localizationManager: LocalizationManager
) : ViewModel() {

    private var pendingProfile: Profile? = null
    private var pendingOnAllowed: (() -> Unit)? = null

    private val _state = MutableStateFlow(BrowseProfilesState())
    val state: StateFlow<BrowseProfilesState> = _state.asStateFlow()

    init {
        loadProfiles()
    }

    fun loadProfiles() {
        viewModelScope.launch {
            _state.value = BrowseProfilesState(isLoading = true)
            getProfilesUseCase().fold(
                onSuccess = { profiles ->
                    _state.value = BrowseProfilesState(profiles = profiles)
                },
                onFailure = { error ->
                    _state.value = BrowseProfilesState(
                        error = error.message ?: localizationManager.tr("unexpected_error")
                    )
                }
            )
        }
    }

    // Enforce the subscription's concurrent-device limit before activating a profile.
    fun selectProfile(profile: Profile, onAllowed: () -> Unit) {
        if (_state.value.isCheckingDevice) return
        viewModelScope.launch {
            _state.update { it.copy(isCheckingDevice = true, deviceLimitError = null) }
            profileRepository.checkDeviceLimit(profile.id.toString()).fold(
                onSuccess = { canAddDevice ->
                    if (canAddDevice) {
                        activateAndProceed(profile, onAllowed)
                    } else {
                        _state.update {
                            it.copy(
                                isCheckingDevice = false,
                                deviceLimitError = localizationManager.tr("device_limit_reached_full")
                            )
                        }
                    }
                },
                onFailure = { e ->
                    _state.update {
                        it.copy(
                            isCheckingDevice = false,
                            deviceLimitError = e.message ?: localizationManager.tr("max_device_limit")
                        )
                    }
                }
            )
        }
    }

    private fun activateAndProceed(profile: Profile, onAllowed: () -> Unit) {
        viewModelScope.launch {
            when (val outcome = profileRepository.activateForSelection(profile.id)) {
                is ProfileActivation.Allowed -> {
                    preferencesManager.saveProfileId(profile.id.toString())
                    preferencesManager.saveProfileName(profile.name)
                    preferencesManager.saveProfilePicture(profile.picture)
                    _state.update { it.copy(isCheckingDevice = false) }
                    onAllowed()
                }
                is ProfileActivation.ChangeFeeRequired -> {
                    pendingProfile = profile
                    pendingOnAllowed = onAllowed
                    _state.update {
                        it.copy(isCheckingDevice = false, deviceChangeRequired = true, changeFee = outcome.fee)
                    }
                }
                is ProfileActivation.Failed -> {
                    _state.update { it.copy(isCheckingDevice = false, deviceLimitError = outcome.message) }
                }
            }
        }
    }

    // Called after the device-change fee is paid — retries activation (the credit is now consumed).
    fun retryAfterChangePayment() {
        val profile = pendingProfile
        val onAllowed = pendingOnAllowed
        _state.update { it.copy(deviceChangeRequired = false, changeFee = null) }
        if (profile != null && onAllowed != null) {
            _state.update { it.copy(isCheckingDevice = true) }
            activateAndProceed(profile, onAllowed)
        }
    }

    fun dismissDeviceChange() {
        pendingProfile = null
        pendingOnAllowed = null
        _state.update { it.copy(deviceChangeRequired = false, changeFee = null) }
    }

    // Starts the change-fee payment; delivers the gateway URL + reference to the screen to launch.
    fun startChangePurchase(returnUrl: String, onLaunch: (url: String, reference: String) -> Unit) {
        viewModelScope.launch {
            val provider = _state.value.changeFee?.defaultProvider
            userRepository.purchaseDeviceChange(provider, returnUrl).fold(
                onSuccess = { data ->
                    val url = data.redirectUrl
                    val ref = data.reference
                    if (!url.isNullOrBlank() && !ref.isNullOrBlank()) onLaunch(url, ref)
                    else _state.update { it.copy(deviceLimitError = "Payment could not be started") }
                },
                onFailure = { e -> _state.update { it.copy(deviceLimitError = e.message) } }
            )
        }
    }

    fun clearDeviceLimitError() = _state.update { it.copy(deviceLimitError = null) }
}
