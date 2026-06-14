package com.moreplex.moreplexplus.presentation.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.core.util.Resource
import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import com.moreplex.moreplexplus.domain.model.ContinueWatching
import com.moreplex.moreplexplus.domain.model.Movie
import com.moreplex.moreplexplus.domain.usecase.movie.GetComingSoonMoviesUseCase
import com.moreplex.moreplexplus.domain.usecase.movie.GetContinueWatchingUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DashboardUiState(
    val userName: String = "",
    val continueWatching: List<ContinueWatching> = emptyList(),
    val comingSoon: List<Movie> = emptyList(),
    val isLoadingContinueWatching: Boolean = false,
    val isLoadingComingSoon: Boolean = false,
    val isLoading: Boolean = false,
    val error: String? = null,
    // VTU modules (airtime/data/electricity/TV) are only offered to Nigeria users.
    val isNigeria: Boolean = false
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val preferencesManager: PreferencesManager,
    private val getContinueWatchingUseCase: GetContinueWatchingUseCase,
    private val getComingSoonMoviesUseCase: GetComingSoonMoviesUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    init {
        loadUserData()
        loadContinueWatching()
        loadComingSoon()
    }

    private fun loadUserData() {
        viewModelScope.launch {
            combine(
                preferencesManager.userFirstName,
                preferencesManager.profileName,
                preferencesManager.userCountry
            ) { firstName, profileName, country ->
                // Prefer the profile chosen on the Browse Profiles screen.
                val name = profileName?.takeIf { it.isNotBlank() }
                    ?: firstName?.takeIf { it.isNotBlank() }
                    ?: ""
                val ng = country?.trim()?.lowercase()
                name to (ng == "nigeria" || ng == "ng")
            }.collect { (name, isNigeria) ->
                _uiState.update { it.copy(userName = name, isNigeria = isNigeria) }
            }
        }
    }

    private fun loadContinueWatching() {
        viewModelScope.launch {
            val profileId = preferencesManager.profileId.first()
            if (profileId.isNullOrBlank()) return@launch
            _uiState.update { it.copy(isLoadingContinueWatching = true) }
            getContinueWatchingUseCase(profileId).collect { result ->
                when (result) {
                    is Resource.Success -> _uiState.update {
                        it.copy(continueWatching = result.data ?: emptyList(), isLoadingContinueWatching = false)
                    }
                    is Resource.Error -> _uiState.update { it.copy(isLoadingContinueWatching = false) }
                    is Resource.Loading -> {}
                }
            }
        }
    }

    private fun loadComingSoon() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingComingSoon = true) }
            getComingSoonMoviesUseCase().collect { result ->
                when (result) {
                    is Resource.Success -> _uiState.update {
                        it.copy(comingSoon = result.data ?: emptyList(), isLoadingComingSoon = false)
                    }
                    is Resource.Error -> _uiState.update { it.copy(isLoadingComingSoon = false) }
                    is Resource.Loading -> {}
                }
            }
        }
    }

    fun refresh() {
        loadContinueWatching()
        loadComingSoon()
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }
}
