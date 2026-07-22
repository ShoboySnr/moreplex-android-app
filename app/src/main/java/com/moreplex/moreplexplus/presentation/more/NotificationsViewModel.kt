package com.moreplex.moreplexplus.presentation.more

import com.moreplex.moreplexplus.core.i18n.LocalizationManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moreplex.moreplexplus.domain.model.NotificationSettings
import com.moreplex.moreplexplus.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NotificationsUiState(
    val isLoading: Boolean = false,
    val settings: NotificationSettings? = null,
    val error: String? = null,
    val successMessage: String? = null
)

@HiltViewModel
class NotificationsViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val localizationManager: LocalizationManager
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(NotificationsUiState())
    val uiState: StateFlow<NotificationsUiState> = _uiState.asStateFlow()
    
    init {
        loadNotificationSettings()
    }
    
    fun loadNotificationSettings() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            
            userRepository.getNotificationSettings().fold(
                onSuccess = { settings ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        settings = settings
                    )
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = error.message ?: localizationManager.tr("failed_load_notif_settings")
                    )
                }
            )
        }
    }
    
    fun updateNotificationSettings(
        emailNotifications: Boolean,
        pushNotifications: Boolean,
        newReleases: Boolean,
        recommendations: Boolean,
        promotions: Boolean
    ) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            
            val settings = mapOf(
                "email_notifications" to emailNotifications,
                "push_notifications" to pushNotifications,
                "new_releases" to newReleases,
                "recommendations" to recommendations,
                "promotions" to promotions
            )
            
            userRepository.updateNotificationSettings(settings).fold(
                onSuccess = {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        successMessage = localizationManager.tr("notif_settings_updated"),
                        settings = NotificationSettings(
                            emailNotifications = emailNotifications,
                            pushNotifications = pushNotifications,
                            newReleases = newReleases,
                            recommendations = recommendations,
                            promotions = promotions
                        )
                    )
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = error.message ?: localizationManager.tr("failed_update_notif_settings")
                    )
                }
            )
        }
    }
    
    fun clearMessages() {
        _uiState.value = _uiState.value.copy(error = null, successMessage = null)
    }
}
