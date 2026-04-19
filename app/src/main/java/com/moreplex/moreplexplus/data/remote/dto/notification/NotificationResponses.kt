package com.moreplex.moreplexplus.data.remote.dto.notification

import com.google.gson.annotations.SerializedName

data class NotificationSettingsResponse(
    @SerializedName("data")
    val data: NotificationSettings
)

data class NotificationSettings(
    @SerializedName("email_notifications")
    val emailNotifications: Boolean,
    @SerializedName("push_notifications")
    val pushNotifications: Boolean,
    @SerializedName("new_releases")
    val newReleases: Boolean,
    @SerializedName("recommendations")
    val recommendations: Boolean,
    @SerializedName("promotions")
    val promotions: Boolean
)

data class NotificationsResponse(
    @SerializedName("data")
    val data: List<NotificationDto>,
    @SerializedName("meta")
    val meta: NotificationMeta?
)

data class NotificationDto(
    @SerializedName("id")
    val id: Int,
    @SerializedName("title")
    val title: String,
    @SerializedName("message")
    val message: String,
    @SerializedName("type")
    val type: String,
    @SerializedName("read")
    val read: Boolean,
    @SerializedName("created_at")
    val createdAt: String
)

data class NotificationMeta(
    @SerializedName("current_page")
    val currentPage: Int,
    @SerializedName("last_page")
    val lastPage: Int,
    @SerializedName("total")
    val total: Int
)
