package com.moreplex.moreplexplus.presentation.more

import com.moreplex.moreplexplus.core.i18n.LocalizationManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import com.moreplex.moreplexplus.domain.model.Movie
import com.moreplex.moreplexplus.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class MyListUiState(
    val isLoading: Boolean = false,
    val movies: List<Movie> = emptyList(),
    val error: String? = null
)

@HiltViewModel
class MyListViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val preferencesManager: PreferencesManager,
    private val localizationManager: LocalizationManager
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(MyListUiState())
    val uiState: StateFlow<MyListUiState> = _uiState.asStateFlow()
    
    init {
        loadMyList()
    }
    
    suspend fun refresh() {
        val profileId = preferencesManager.profileId.first() ?: return
        userRepository.getMyList(profileId.toString()).fold(
            onSuccess = { movies -> _uiState.value = _uiState.value.copy(isLoading = false, movies = movies, error = null) },
            onFailure = { }
        )
    }

    fun loadMyList() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            
            val profileId = preferencesManager.profileId.first()
            if (profileId != null) {
                userRepository.getMyList(profileId.toString()).fold(
                    onSuccess = { movies ->
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            movies = movies
                        )
                    },
                    onFailure = { error ->
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            error = error.message ?: localizationManager.tr("failed_load_my_list")
                        )
                    }
                )
            } else {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = localizationManager.tr("no_profile_selected")
                )
            }
        }
    }
    
    fun removeFromList(movieSlug: String) {
        viewModelScope.launch {
            val profileId = preferencesManager.profileId.first()
            if (profileId != null) {
                userRepository.removeFromMyList(profileId.toString(), movieSlug).fold(
                    onSuccess = {
                        // Reload the list
                        loadMyList()
                    },
                    onFailure = { error ->
                        _uiState.value = _uiState.value.copy(
                            error = error.message ?: localizationManager.tr("failed_remove_from_list")
                        )
                    }
                )
            }
        }
    }
}
