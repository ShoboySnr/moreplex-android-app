package com.moreplex.moreplexplus.presentation.more

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import com.moreplex.moreplexplus.domain.model.Profile
import com.moreplex.moreplexplus.domain.repository.ProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PersonalInformationUiState(
    val isLoading: Boolean = false,
    val profiles: List<Profile> = emptyList(),
    val activeProfileId: String? = null,
    val error: String? = null,
    val successMessage: String? = null
)

@HiltViewModel
class PersonalInformationViewModel @Inject constructor(
    private val profileRepository: ProfileRepository,
    private val preferencesManager: PreferencesManager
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
                        error = error.message ?: "Failed to load profiles"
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
                    error = "Profile name is required"
                )
                return@launch
            }
            
            profileRepository.updateProfile(profileId, name, language, pictureUri).fold(
                onSuccess = {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        successMessage = "Profile updated successfully"
                    )
                    // Reload profiles
                    loadProfiles()
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = error.message ?: "Failed to update profile"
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
                    error = "Profile name is required"
                )
                return@launch
            }
            
            profileRepository.createProfile(name, language, pictureUri).fold(
                onSuccess = {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        successMessage = "Profile created successfully"
                    )
                    // Reload profiles
                    loadProfiles()
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = error.message ?: "Failed to create profile"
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
                        successMessage = "Profile deleted successfully"
                    )
                    // Reload profiles
                    loadProfiles()
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = error.message ?: "Failed to delete profile"
                    )
                }
            )
        }
    }
    
    fun clearMessages() {
        _uiState.value = _uiState.value.copy(error = null, successMessage = null)
    }
}
