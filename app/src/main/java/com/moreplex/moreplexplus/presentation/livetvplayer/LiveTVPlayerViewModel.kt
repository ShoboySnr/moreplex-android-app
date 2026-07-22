package com.moreplex.moreplexplus.presentation.livetvplayer

import com.moreplex.moreplexplus.core.i18n.LocalizationManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import com.moreplex.moreplexplus.domain.model.LiveChannel
import com.moreplex.moreplexplus.domain.repository.LiveTVRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LiveTVPlayerUiState(
    val isLoading: Boolean = false,
    val channel: LiveChannel? = null,
    val error: String? = null,
    val isPlaying: Boolean = false,
    val currentPosition: Long = 0L,
    val duration: Long = 0L,
    val isBuffering: Boolean = false,
    val userEmail: String? = null,
    val userId: String? = null
)

@HiltViewModel
class LiveTVPlayerViewModel @Inject constructor(
    private val liveTVRepository: LiveTVRepository,
    private val preferencesManager: PreferencesManager,
    private val localizationManager: LocalizationManager
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(LiveTVPlayerUiState())
    val uiState: StateFlow<LiveTVPlayerUiState> = _uiState.asStateFlow()
    
    init {
        loadUserInfo()
    }
    
    private fun loadUserInfo() {
        viewModelScope.launch {
            val profileId = preferencesManager.profileId.first()
            val profileName = preferencesManager.profileName.first()
            
            _uiState.value = _uiState.value.copy(
                userEmail = profileName,
                userId = profileId
            )
        }
    }
    
    fun loadChannel(slug: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            
            liveTVRepository.getChannelBySlug(slug).fold(
                onSuccess = { channel ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        channel = channel,
                        error = null
                    )
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = error.message ?: localizationManager.tr("failed_load_channel")
                    )
                }
            )
        }
    }
    
    fun updatePlaybackState(
        isPlaying: Boolean? = null,
        currentPosition: Long? = null,
        duration: Long? = null
    ) {
        _uiState.value = _uiState.value.copy(
            isPlaying = isPlaying ?: _uiState.value.isPlaying,
            currentPosition = currentPosition ?: _uiState.value.currentPosition,
            duration = duration ?: _uiState.value.duration
        )
    }
    
    fun setBuffering(isBuffering: Boolean) {
        _uiState.value = _uiState.value.copy(isBuffering = isBuffering)
    }
}
