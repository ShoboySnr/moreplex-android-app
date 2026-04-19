package com.moreplex.moreplexplus.domain.model

data class Profile(
    val id: Int,
    val name: String,
    val picture: String? = null,
    val isKids: Boolean = false
)
