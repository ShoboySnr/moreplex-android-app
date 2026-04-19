package com.moreplex.moreplexplus.data.remote.dto.auth

import com.google.gson.annotations.SerializedName

data class LoginRequest(
    @SerializedName("email")
    val email: String,
    
    @SerializedName("password")
    val password: String,
    
    @SerializedName("locale")
    val locale: String = "en"
)
