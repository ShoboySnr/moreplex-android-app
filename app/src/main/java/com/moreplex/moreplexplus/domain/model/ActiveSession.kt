package com.moreplex.moreplexplus.domain.model

data class ActiveSession(
    val id: Int,
    val deviceName: String,
    val deviceType: String?,
    val ipAddress: String?,
    val location: String?,
    val lastActive: String,
    val isCurrent: Boolean,
    val createdAt: String
)
