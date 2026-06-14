package com.moreplex.moreplexplus.data.remote.dto.auth

import com.google.gson.annotations.SerializedName

data class RegisterRequest(
    @SerializedName("firstname")
    val firstname: String,
    
    @SerializedName("surname")
    val surname: String,
    
    @SerializedName("email")
    val email: String,
    
    @SerializedName("country")
    val country: String,
    
    @SerializedName("password")
    val password: String,
    
    @SerializedName("confirmPassword")
    val confirmPassword: String,
    
    @SerializedName("voucher_code")
    val voucherCode: String? = null,
    
    @SerializedName("username")
    val username: String,
    
    @SerializedName("phone")
    val phone: String,
    
    @SerializedName("locale")
    val locale: String = "en"
)
