package com.moreplex.moreplexplus.domain.model

data class User(
    val id: Int,
    val name: String,
    val email: String,
    val country: String?,
    val emailVerifiedAt: String?,
    val subscription: Subscription?
)
