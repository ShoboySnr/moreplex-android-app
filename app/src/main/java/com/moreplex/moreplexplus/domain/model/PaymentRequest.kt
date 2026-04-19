package com.moreplex.moreplexplus.domain.model

data class PaymentRequest(
    val invoice: String,
    val amount: String,
    val description: String,
    val email: String,
    val packageId: Int,
    val returnUrl: String,
    val cancelUrl: String
)

data class PaymentResponse(
    val status: Boolean,
    val data: PaymentData
)

data class PaymentData(
    val paymentRef: String,
    val redirectUrl: String? = null,
    val approvalUrl: String? = null,
    val depositId: String? = null
)
