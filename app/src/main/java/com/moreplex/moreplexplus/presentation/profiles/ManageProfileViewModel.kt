package com.moreplex.moreplexplus.presentation.profiles

import com.moreplex.moreplexplus.core.i18n.LocalizationManager
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.domain.model.Profile
import com.moreplex.moreplexplus.domain.repository.ProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ManageProfileState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val success: Boolean = false,
    val profile: Profile? = null
)

@HiltViewModel
class ManageProfileViewModel @Inject constructor(
    private val profileRepository: ProfileRepository,
    private val localizationManager: LocalizationManager
) : ViewModel() {
    
    private val _state = MutableStateFlow(ManageProfileState())
    val state: StateFlow<ManageProfileState> = _state.asStateFlow()
    
    fun createProfile(name: String, language: String, pictureUri: Uri?) {
        viewModelScope.launch {
            _state.value = ManageProfileState(isLoading = true)
            
            
            profileRepository.createProfile(
                name = name,
                language = language,
                pictureUri = pictureUri?.toString()
            ).fold(
                onSuccess = { profile ->
                    _state.value = ManageProfileState(
                        success = true,
                        profile = profile
                    )
                },
                onFailure = { error ->
                    _state.value = ManageProfileState(
                        error = error.message ?: localizationManager.tr("failed_create_profile")
                    )
                }
            )
        }
    }
    
    fun updateProfile(id: Int, name: String, language: String, pictureUri: Uri?) {
        viewModelScope.launch {
            _state.value = ManageProfileState(isLoading = true)
            
            
            profileRepository.updateProfile(
                id = id,
                name = name,
                language = language,
                pictureUri = pictureUri?.toString()
            ).fold(
                onSuccess = { profile ->
                    _state.value = ManageProfileState(
                        success = true,
                        profile = profile
                    )
                },
                onFailure = { error ->
                    _state.value = ManageProfileState(
                        error = error.message ?: localizationManager.tr("failed_update_profile")
                    )
                }
            )
        }
    }
    
    fun deleteProfile(id: Int) {
        viewModelScope.launch {
            _state.value = ManageProfileState(isLoading = true)
            
            
            profileRepository.deleteProfile(id).fold(
                onSuccess = {
                    _state.value = ManageProfileState(success = true)
                },
                onFailure = { error ->
                    _state.value = ManageProfileState(
                        error = error.message ?: localizationManager.tr("failed_delete_profile")
                    )
                }
            )
        }
    }
    
    fun resetState() {
        _state.value = ManageProfileState()
    }
}
