package com.moreplex.moreplexplus.presentation.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
class NotificationsViewModel @Inject constructor() : ViewModel() {
    
    private val _uiState = MutableStateFlow(NotificationsUiState())
    val uiState: StateFlow<NotificationsUiState> = _uiState.asStateFlow()
    
    init {
        loadNotifications()
    }
    
    fun loadNotifications() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            
            try {
                val notifications = listOf(
                    Notification(
                        id = "1",
                        title = "Welcome to Moreplex!",
                        message = "Start exploring thousands of movies and TV shows",
                        timeAgo = "2 hours ago",
                        isRead = false
                    ),
                    Notification(
                        id = "2",
                        title = "New Movies Added",
                        message = "Check out the latest additions to our collection",
                        timeAgo = "1 day ago",
                        isRead = true
                    ),
                    Notification(
                        id = "3",
                        title = "Subscription Reminder",
                        message = "Your subscription will renew in 7 days",
                        timeAgo = "3 days ago",
                        isRead = true
                    )
                )
                
                val unreadCount = notifications.count { !it.isRead }
                
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    notifications = notifications,
                    unreadCount = unreadCount,
                    error = null
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message ?: "Failed to load notifications"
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
