package com.moreplex.moreplexplus.domain.repository

import com.moreplex.moreplexplus.core.util.Resource
import com.moreplex.moreplexplus.domain.model.User
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    
    suspend fun login(email: String, password: String): Flow<Resource<User>>
    
    suspend fun register(
        name: String,
        email: String,
        password: String,
        passwordConfirmation: String,
        country: String,
        voucherCode: String? = null
    ): Flow<Resource<User>>
    
    suspend fun logout(): Flow<Resource<Unit>>
    
    suspend fun forgotPassword(email: String): Flow<Resource<String>>
    
    suspend fun resetPassword(
        email: String,
        token: String,
        password: String,
        passwordConfirmation: String
    ): Flow<Resource<String>>
    
    suspend fun verifyEmail(email: String, token: String): Flow<Resource<User>>
    
    suspend fun checkEmailVerification(id: Int, key: String): Flow<Resource<User>>
    
    suspend fun getCurrentUser(): Flow<Resource<User>>
    
    suspend fun isLoggedIn(): Boolean
}
