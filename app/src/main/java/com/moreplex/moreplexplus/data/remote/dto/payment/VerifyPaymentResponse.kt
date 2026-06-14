package com.moreplex.moreplexplus.data.remote.dto.payment

import com.google.gson.annotations.SerializedName

data class VerifyPaymentResponse(
    @SerializedName("status")
    val status: Boolean,
    
    @SerializedName("message")
    val message: String,
    
    @SerializedName("data")
    val data: PaymentData?
)

data class PaymentData(
    @SerializedName("id")
    val id: Int,
    
    @SerializedName("status")
    val status: String,
    
    @SerializedName("ref")
    val ref: String,
    
    @SerializedName("invoice")
    val invoice: String,
    
    @SerializedName("amount")
    val amount: String,
    
    @SerializedName("currency")
    val currency: String,
    
    @SerializedName("charges")
    val charges: String,
    
    @SerializedName("total")
    val total: String,
    
    @SerializedName("method")
    val method: String?,
    
    @SerializedName("gateway_ref")
    val gatewayRef: String?,
    
    @SerializedName("gateway_response")
    val gatewayResponse: String?,
    
    @SerializedName("created_date")
    val createdDate: String,
    
    @SerializedName("payment_date")
    val paymentDate: String?
)
