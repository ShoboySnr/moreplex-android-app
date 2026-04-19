package com.moreplex.moreplexplus.presentation.auth.login

import com.moreplex.moreplexplus.domain.model.User

data class LoginState(
    val isLoading: Boolean = false,
    val user: User? = null,
    val error: String? = null,
    val isSuccess: Boolean = false
)
