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
    val username: String = email,
    
    @SerializedName("phone")
    val phone: String = generateRandomPhone(),
    
    @SerializedName("locale")
    val locale: String = "en"
) {
    companion object {
        private fun generateRandomPhone(): String {
            return (1000000000L..9999999999L).random().toString()
        }
    }
}
