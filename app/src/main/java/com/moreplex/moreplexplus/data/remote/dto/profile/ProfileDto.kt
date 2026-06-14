package com.moreplex.moreplexplus.data.remote.dto.profile

import com.google.gson.annotations.SerializedName

data class ProfilesResponse(
    @SerializedName("status")
    val status: String,
    @SerializedName("data")
    val data: List<ProfileDto>
)

data class ProfileResponse(
    @SerializedName("status")
    val status: String,
    @SerializedName("data")
    val data: ProfileDto
)

data class ProfileDto(
    @SerializedName("id")
    val id: Int,
    @SerializedName("name")
    val name: String,
    @SerializedName("picture")
    val picture: String?,
    @SerializedName("is_kids")
    val isKids: Boolean?,
    @SerializedName("user_id")
    val userId: Int?
)
