package com.moreplex.moreplexplus.domain.usecase.auth

import com.moreplex.moreplexplus.core.util.Resource
import com.moreplex.moreplexplus.domain.model.User
import com.moreplex.moreplexplus.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class LoginUseCase @Inject constructor(
    private val repository: AuthRepository
) {
    suspend operator fun invoke(email: String, password: String): Flow<Resource<User>> {
        return repository.login(email, password)
    }
}
