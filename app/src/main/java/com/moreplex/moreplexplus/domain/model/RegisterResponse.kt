package com.moreplex.moreplexplus.domain.model

data class RegisterResponse(
    val status: Boolean,
    val message: RegisterMessage
)

data class RegisterMessage(
    val token: String,
    val user: User,
    val voucherRedeemed: Boolean = false
)
