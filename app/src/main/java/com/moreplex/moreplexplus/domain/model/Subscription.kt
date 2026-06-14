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
    val createdAt: String,
    val packageId: Int? = null,
    val code: String? = null,
    val type: String? = null
) {
    val isActive: Boolean
        get() = status == 1

    val statusText: String
        get() = when (status) {
            1 -> "Active"
            0 -> "Expired"
            else -> "Inactive"
        }

    // A voucher-activated subscription (package_id == 0 or paid via voucher).
    val isVoucher: Boolean
        get() = packageId == 0 || paymentProvider.equals("voucher", ignoreCase = true)
}
