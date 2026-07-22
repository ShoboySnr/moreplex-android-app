package com.moreplex.moreplexplus.presentation.profiles

import com.moreplex.moreplexplus.core.i18n.LocalizationManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import com.moreplex.moreplexplus.domain.model.Profile
import com.moreplex.moreplexplus.domain.repository.ProfileRepository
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
    val deviceLimitError: String? = null
)

@HiltViewModel
class BrowseProfilesViewModel @Inject constructor(
    private val getProfilesUseCase: GetProfilesUseCase,
    private val profileRepository: ProfileRepository,
    private val preferencesManager: PreferencesManager,
    private val localizationManager: LocalizationManager
) : ViewModel() {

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
                        preferencesManager.saveProfileId(profile.id.toString())
                        preferencesManager.saveProfileName(profile.name)
                        preferencesManager.saveProfilePicture(profile.picture)
                        _state.update { it.copy(isCheckingDevice = false) }
                        onAllowed()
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

    fun clearDeviceLimitError() = _state.update { it.copy(deviceLimitError = null) }
}
