package com.moreplex.moreplexplus.presentation.welcome

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class WelcomeViewModel @Inject constructor(
    private val preferencesManager: PreferencesManager
) : ViewModel() {
    
    private val _selectedLanguage = MutableStateFlow("en")
    val selectedLanguage: StateFlow<String> = _selectedLanguage.asStateFlow()

    private val _isLanguageDropdownExpanded = MutableStateFlow(false)
    val isLanguageDropdownExpanded: StateFlow<Boolean> = _isLanguageDropdownExpanded.asStateFlow()

    init {
        // Reflect the currently saved language in the selector.
        viewModelScope.launch {
            preferencesManager.locale.collect { _selectedLanguage.value = it }
        }
    }

    fun onLanguageSelected(languageCode: String) {
        _selectedLanguage.value = languageCode
        _isLanguageDropdownExpanded.value = false
        
        viewModelScope.launch {
            preferencesManager.saveLanguage(languageCode)
        }
    }
    
    fun toggleLanguageDropdown() {
        _isLanguageDropdownExpanded.value = !_isLanguageDropdownExpanded.value
    }
    
    fun dismissLanguageDropdown() {
        _isLanguageDropdownExpanded.value = false
    }
}
