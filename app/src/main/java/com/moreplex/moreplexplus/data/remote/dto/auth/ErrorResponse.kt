package com.moreplex.moreplexplus.data.remote.dto.auth

import com.google.gson.annotations.SerializedName

data class ErrorResponse(
    @SerializedName("status")
    val status: String,
    
    @SerializedName("message")
    val message: String
)
