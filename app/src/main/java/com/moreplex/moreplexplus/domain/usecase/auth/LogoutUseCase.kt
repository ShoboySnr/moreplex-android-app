package com.moreplex.moreplexplus.domain.usecase.auth

import com.moreplex.moreplexplus.core.util.Resource
import com.moreplex.moreplexplus.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class LogoutUseCase @Inject constructor(
    private val repository: AuthRepository
) {
    suspend operator fun invoke(): Flow<Resource<Unit>> {
        return repository.logout()
    }
}
