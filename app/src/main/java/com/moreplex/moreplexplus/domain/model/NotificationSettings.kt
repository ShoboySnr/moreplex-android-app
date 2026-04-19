package com.moreplex.moreplexplus.domain.model

data class NotificationSettings(
    val emailNotifications: Boolean,
    val pushNotifications: Boolean,
    val newReleases: Boolean,
    val recommendations: Boolean,
    val promotions: Boolean
)
