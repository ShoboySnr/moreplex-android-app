package com.moreplex.moreplexplus.presentation.more

import com.moreplex.moreplexplus.core.i18n.LocalizationManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import com.moreplex.moreplexplus.domain.model.Profile
import com.moreplex.moreplexplus.domain.repository.ProfileRepository
import com.moreplex.moreplexplus.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PersonalInformationUiState(
    val isLoading: Boolean = false,
    val profiles: List<Profile> = emptyList(),
    val activeProfileId: String? = null,
    val error: String? = null,
    val successMessage: String? = null,
    // GDPR personal info request
    val isRequestingInfo: Boolean = false,
    val infoRequestSent: Boolean = false,
    val estimatedTime: String? = null
)

@HiltViewModel
class PersonalInformationViewModel @Inject constructor(
    private val profileRepository: ProfileRepository,
    private val userRepository: UserRepository,
    private val preferencesManager: PreferencesManager,
    private val localizationManager: LocalizationManager
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(PersonalInformationUiState())
    val uiState: StateFlow<PersonalInformationUiState> = _uiState.asStateFlow()
    
    init {
        loadProfiles()
        loadActiveProfile()
    }
    
    private fun loadActiveProfile() {
        viewModelScope.launch {
            preferencesManager.profileId.collect { profileId ->
                _uiState.value = _uiState.value.copy(activeProfileId = profileId)
            }
        }
    }
    
    fun loadProfiles() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            
            profileRepository.getProfiles().fold(
                onSuccess = { profiles ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        profiles = profiles
                    )
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = error.message ?: localizationManager.tr("failed_load_profiles")
                    )
                }
            )
        }
    }
    
    fun updateProfile(profileId: Int, name: String, language: String, pictureUri: String?) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            
            // Validate inputs
            if (name.isBlank()) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = localizationManager.tr("profile_name_required")
                )
                return@launch
            }
            
            profileRepository.updateProfile(profileId, name, language, pictureUri).fold(
                onSuccess = {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        successMessage = localizationManager.tr("profile_updated")
                    )
                    // Reload profiles
                    loadProfiles()
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = error.message ?: localizationManager.tr("failed_update_profile")
                    )
                }
            )
        }
    }
    
    fun createProfile(name: String, language: String, pictureUri: String?) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            
            // Validate inputs
            if (name.isBlank()) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = localizationManager.tr("profile_name_required")
                )
                return@launch
            }
            
            profileRepository.createProfile(name, language, pictureUri).fold(
                onSuccess = {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        successMessage = localizationManager.tr("profile_created")
                    )
                    // Reload profiles
                    loadProfiles()
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = error.message ?: localizationManager.tr("failed_create_profile")
                    )
                }
            )
        }
    }
    
    fun deleteProfile(profileId: Int) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            
            profileRepository.deleteProfile(profileId).fold(
                onSuccess = {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        successMessage = localizationManager.tr("profile_deleted")
                    )
                    // Reload profiles
                    loadProfiles()
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = error.message ?: localizationManager.tr("failed_delete_profile")
                    )
                }
            )
        }
    }
    
    fun requestPersonalInfo() {
        if (_uiState.value.isRequestingInfo) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isRequestingInfo = true, error = null)
            userRepository.requestPersonalInfo().fold(
                onSuccess = { estimatedTime ->
                    _uiState.value = _uiState.value.copy(
                        isRequestingInfo = false,
                        infoRequestSent = true,
                        estimatedTime = estimatedTime
                    )
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isRequestingInfo = false,
                        error = error.message ?: localizationManager.tr("failed_request_personal_info")
                    )
                }
            )
        }
    }

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(error = null, successMessage = null)
    }
}
