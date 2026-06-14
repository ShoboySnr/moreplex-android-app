package com.moreplex.moreplexplus.presentation.services

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class ServicesViewModel @Inject constructor(
    preferencesManager: PreferencesManager
) : ViewModel() {

    // VTU modules (airtime/data/electricity/cable) are only offered to Nigeria users.
    val isNigeria: StateFlow<Boolean> = preferencesManager.userCountry
        .map { country ->
            val ng = country?.trim()?.lowercase()
            ng == "nigeria" || ng == "ng"
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
}
