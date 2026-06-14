package com.moreplex.moreplexplus.presentation.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class MyProfileUiState(
    val userName: String = "",
    val userEmail: String = "",
    val profilePicture: String? = null
)

@HiltViewModel
class MyProfileViewModel @Inject constructor(
    private val preferencesManager: PreferencesManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(MyProfileUiState())
    val uiState: StateFlow<MyProfileUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                preferencesManager.profileName,
                preferencesManager.userFirstName,
                preferencesManager.userEmail,
                preferencesManager.profilePicture
            ) { profileName, firstName, email, picture ->
                MyProfileUiState(
                    // Prefer the selected profile's name, fall back to the account first name.
                    userName = profileName?.takeIf { it.isNotBlank() }
                        ?: firstName?.takeIf { it.isNotBlank() }
                        ?: "",
                    userEmail = email.orEmpty(),
                    profilePicture = picture
                )
            }.collect { state -> _uiState.value = state }
        }
    }
}
