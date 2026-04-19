package com.moreplex.moreplexplus.domain.usecase.auth

import com.moreplex.moreplexplus.core.util.Resource
import com.moreplex.moreplexplus.domain.model.User
import com.moreplex.moreplexplus.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class RegisterUseCase @Inject constructor(
    private val repository: AuthRepository
) {
    suspend operator fun invoke(
        name: String,
        email: String,
        password: String,
        passwordConfirmation: String,
        country: String,
        voucherCode: String? = null
    ): Flow<Resource<User>> {
        return repository.register(name, email, password, passwordConfirmation, country, voucherCode)
    }
}
