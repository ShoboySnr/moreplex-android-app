package com.moreplex.moreplexplus.presentation.notifications

import com.moreplex.moreplexplus.core.i18n.LocalizationManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

data class Notification(
    val id: String,
    val title: String,
    val message: String,
    val timeAgo: String,
    val isRead: Boolean = false,
    val type: String = "general",
    val timestamp: Long = System.currentTimeMillis()
)

data class NotificationsUiState(
    val isLoading: Boolean = false,
    val notifications: List<Notification> = emptyList(),
    val unreadCount: Int = 0,
    val error: String? = null
)

@HiltViewModel
class NotificationsViewModel @Inject constructor(
    private val localizationManager: LocalizationManager
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(NotificationsUiState())
    val uiState: StateFlow<NotificationsUiState> = _uiState.asStateFlow()
    
    init {
        loadNotifications()
    }
    
    suspend fun refresh() {
        _uiState.value = _uiState.value.copy(isLoading = true)
        loadNotifications()
        uiState.first { !it.isLoading }
    }

    fun loadNotifications() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)

            try {
                // No notifications backend yet — show an empty state instead of mock content.
                val notifications = emptyList<Notification>()

                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    notifications = notifications,
                    unreadCount = notifications.count { !it.isRead },
                    error = null
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: localizationManager.tr("failed_load_notifications")
                )
            }
        }
    }
    
    fun markAsRead(notificationId: String) {
        viewModelScope.launch {
            val updatedNotifications = _uiState.value.notifications.map { notification ->
                if (notification.id == notificationId) {
                    notification.copy(isRead = true)
                } else {
                    notification
                }
            }
            
            val unreadCount = updatedNotifications.count { !it.isRead }
            
            _uiState.value = _uiState.value.copy(
                notifications = updatedNotifications,
                unreadCount = unreadCount
            )
        }
    }
    
    fun markAllAsRead() {
        viewModelScope.launch {
            val updatedNotifications = _uiState.value.notifications.map { notification ->
                notification.copy(isRead = true)
            }
            
            _uiState.value = _uiState.value.copy(
                notifications = updatedNotifications,
                unreadCount = 0
            )
        }
    }
}
