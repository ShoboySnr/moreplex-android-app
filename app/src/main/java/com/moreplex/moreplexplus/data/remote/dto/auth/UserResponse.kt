package com.moreplex.moreplexplus.data.remote.dto.auth

import com.google.gson.annotations.SerializedName

data class UserResponse(
    @SerializedName("status")
    val status: Boolean,
    
    @SerializedName("message")
    val message: String,
    
    @SerializedName("data")
    val data: UserDto?,
    
    @SerializedName("sub_data")
    val subData: List<SubscriptionDto>?
)
