package com.moreplex.moreplexplus.domain.model

data class Subscription(
    val id: Int,
    val packageName: String,
    val period: String,
    val amount: String,
    val status: Int,
    val startDate: String?,
    val endDate: String?,
    val paymentProvider: String?,
    val createdAt: String
) {
    val isActive: Boolean
        get() = status == 1
    
    val statusText: String
        get() = when (status) {
            1 -> "Active"
            0 -> "Pending"
            else -> "Inactive"
        }
}
