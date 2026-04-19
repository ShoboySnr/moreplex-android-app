package com.moreplex.moreplexplus.presentation.profiles

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.domain.model.Profile
import com.moreplex.moreplexplus.domain.usecase.profile.GetProfilesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BrowseProfilesState(
    val profiles: List<Profile> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class BrowseProfilesViewModel @Inject constructor(
    private val getProfilesUseCase: GetProfilesUseCase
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
                    _state.value = BrowseProfilesState(
                        profiles = profiles
                    )
                },
                onFailure = { error ->
                    _state.value = BrowseProfilesState(
                        error = error.message ?: "An unexpected error occurred"
                    )
                }
            )
        }
    }
}
