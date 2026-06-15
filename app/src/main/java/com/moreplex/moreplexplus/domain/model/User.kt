package com.moreplex.moreplexplus.domain.model

data class User(
    val id: Int,
    val name: String,
    val email: String,
    val country: String?,
    val emailVerifiedAt: String?,
    val subscription: Subscription?,
    val subscriptions: List<Subscription>? = null  // All user subscriptions (sub_data from backend)
) {
    val hasActiveSubscription: Boolean
        get() = subscriptions?.any { it.status == 1 } ?: (subscription?.status == 1 ?: false)
}
