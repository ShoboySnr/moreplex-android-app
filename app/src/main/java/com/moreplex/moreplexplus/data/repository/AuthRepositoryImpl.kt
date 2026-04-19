package com.moreplex.moreplexplus.data.repository

import com.moreplex.moreplexplus.core.util.Constants
import com.moreplex.moreplexplus.core.util.Resource
import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import com.moreplex.moreplexplus.data.remote.api.MoreplexApiService
import com.moreplex.moreplexplus.data.remote.dto.auth.LoginRequest
import com.moreplex.moreplexplus.data.remote.dto.auth.RegisterRequest
import com.moreplex.moreplexplus.domain.model.Subscription
import com.moreplex.moreplexplus.domain.model.User
import com.moreplex.moreplexplus.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject

class AuthRepositoryImpl @Inject constructor(
    private val api: MoreplexApiService,
    private val preferencesManager: PreferencesManager
) : AuthRepository {
    
    override suspend fun login(email: String, password: String): Flow<Resource<User>> = flow {
        emit(Resource.Loading())
        
        try {
            val locale = preferencesManager.locale.first()
            val response = api.login(
                locale = locale,
                request = LoginRequest(email, password, locale)
            )
            
            if (response.isSuccessful && response.body() != null) {
                val authResponse = response.body()!!
                
                if (authResponse.status.contains("success", ignoreCase = true)) {
                    preferencesManager.saveAuthToken(authResponse.message.token)
                    preferencesManager.saveUserId(authResponse.message.user.id)
                    preferencesManager.saveLoginState(true)
                    
                    val user = User(
                        id = authResponse.message.user.id,
                        name = authResponse.message.user.name,
                        email = authResponse.message.user.email,
                        country = authResponse.message.user.country,
                        emailVerifiedAt = authResponse.message.user.emailVerifiedAt,
                        subscription = authResponse.message.user.subscription?.let {
                            Subscription(
                                id = it.id,
                                packageName = it.packageName ?: "Unknown Package",
                                period = it.period ?: "Monthly",
                                amount = it.amount ?: "0.00",
                                status = it.status,
                                startDate = it.startDate,
                                endDate = it.endDate,
                                paymentProvider = it.paymentProvider,
                                createdAt = it.createdAt ?: ""
                            )
                        }
                    )
                    
                    emit(Resource.Success(user))
                } else {
                    emit(Resource.Error(authResponse.status))
                }
            } else {
                emit(Resource.Error(response.message() ?: Constants.ErrorMessages.UNKNOWN_ERROR))
            }
        } catch (e: HttpException) {
            emit(Resource.Error(e.localizedMessage ?: Constants.ErrorMessages.SERVER_ERROR))
        } catch (e: IOException) {
            emit(Resource.Error(Constants.ErrorMessages.NETWORK_ERROR))
        } catch (e: Exception) {
            emit(Resource.Error(e.localizedMessage ?: Constants.ErrorMessages.UNKNOWN_ERROR))
        }
    }
    
    override suspend fun register(
        name: String,
        email: String,
        password: String,
        passwordConfirmation: String,
        country: String,
        voucherCode: String?
    ): Flow<Resource<User>> = flow {
        emit(Resource.Loading())
        
        try {
            val locale = preferencesManager.locale.first()
            val response = api.register(
                locale = locale,
                request = RegisterRequest(
                    name = name,
                    email = email,
                    password = password,
                    passwordConfirmation = passwordConfirmation,
                    country = country,
                    voucherCode = voucherCode,
                    locale = locale
                )
            )
            
            if (response.isSuccessful && response.body() != null) {
                val authResponse = response.body()!!
                
                if (authResponse.status.contains("success", ignoreCase = true)) {
                    preferencesManager.saveAuthToken(authResponse.message.token)
                    preferencesManager.saveUserId(authResponse.message.user.id)
                    preferencesManager.saveLoginState(true)
                    
                    val user = User(
                        id = authResponse.message.user.id,
                        name = authResponse.message.user.name,
                        email = authResponse.message.user.email,
                        country = authResponse.message.user.country,
                        emailVerifiedAt = authResponse.message.user.emailVerifiedAt,
                        subscription = authResponse.message.user.subscription?.let {
                            Subscription(
                                id = it.id,
                                packageName = it.packageName ?: "Unknown Package",
                                period = it.period ?: "Monthly",
                                amount = it.amount ?: "0.00",
                                status = it.status,
                                startDate = it.startDate,
                                endDate = it.endDate,
                                paymentProvider = it.paymentProvider,
                                createdAt = it.createdAt ?: ""
                            )
                        }
                    )
                    
                    emit(Resource.Success(user))
                } else {
                    emit(Resource.Error(authResponse.status))
                }
            } else {
                emit(Resource.Error(response.message() ?: Constants.ErrorMessages.UNKNOWN_ERROR))
            }
        } catch (e: HttpException) {
            emit(Resource.Error(e.localizedMessage ?: Constants.ErrorMessages.SERVER_ERROR))
        } catch (e: IOException) {
            emit(Resource.Error(Constants.ErrorMessages.NETWORK_ERROR))
        } catch (e: Exception) {
            emit(Resource.Error(e.localizedMessage ?: Constants.ErrorMessages.UNKNOWN_ERROR))
        }
    }
    
    override suspend fun logout(): Flow<Resource<Unit>> = flow {
        emit(Resource.Loading())
        
        try {
            val locale = preferencesManager.locale.first()
            val response = api.logout(locale)
            
            if (response.isSuccessful) {
                // Clear local auth data
                preferencesManager.clearAuthData()
                emit(Resource.Success(Unit))
            } else {
                // Clear local data anyway
                preferencesManager.clearAuthData()
                emit(Resource.Success(Unit))
            }
        } catch (e: Exception) {
            // Clear local data anyway
            preferencesManager.clearAuthData()
            emit(Resource.Success(Unit))
        }
    }
    
    override suspend fun forgotPassword(email: String): Flow<Resource<String>> = flow {
        emit(Resource.Loading())
        
        try {
            val locale = preferencesManager.locale.first()
            val response = api.forgotPassword(
                locale = locale,
                request = mapOf("email" to email)
            )
            
            if (response.isSuccessful && response.body() != null) {
                val authResponse = response.body()!!
                emit(Resource.Success(authResponse.status))
            } else {
                emit(Resource.Error(response.message() ?: Constants.ErrorMessages.UNKNOWN_ERROR))
            }
        } catch (e: HttpException) {
            emit(Resource.Error(e.localizedMessage ?: Constants.ErrorMessages.SERVER_ERROR))
        } catch (e: IOException) {
            emit(Resource.Error(Constants.ErrorMessages.NETWORK_ERROR))
        } catch (e: Exception) {
            emit(Resource.Error(e.localizedMessage ?: Constants.ErrorMessages.UNKNOWN_ERROR))
        }
    }
    
    override suspend fun resetPassword(
        email: String,
        token: String,
        password: String,
        passwordConfirmation: String
    ): Flow<Resource<String>> = flow {
        emit(Resource.Loading())
        
        try {
            val locale = preferencesManager.locale.first()
            val response = api.resetPassword(
                locale = locale,
                request = mapOf(
                    "email" to email,
                    "token" to token,
                    "password" to password,
                    "password_confirmation" to passwordConfirmation
                )
            )
            
            if (response.isSuccessful && response.body() != null) {
                val authResponse = response.body()!!
                emit(Resource.Success(authResponse.status))
            } else {
                emit(Resource.Error(response.message() ?: Constants.ErrorMessages.UNKNOWN_ERROR))
            }
        } catch (e: HttpException) {
            emit(Resource.Error(e.localizedMessage ?: Constants.ErrorMessages.SERVER_ERROR))
        } catch (e: IOException) {
            emit(Resource.Error(Constants.ErrorMessages.NETWORK_ERROR))
        } catch (e: Exception) {
            emit(Resource.Error(e.localizedMessage ?: Constants.ErrorMessages.UNKNOWN_ERROR))
        }
    }
    
    override suspend fun verifyEmail(email: String, token: String): Flow<Resource<User>> = flow {
        emit(Resource.Loading())
        
        try {
            val locale = preferencesManager.locale.first()
            val response = api.verifyEmail(
                locale = locale,
                request = mapOf("email" to email, "token" to token)
            )
            
            if (response.isSuccessful && response.body() != null) {
                val authResponse = response.body()!!
                
                if (authResponse.status.contains("success", ignoreCase = true)) {
                    val user = User(
                        id = authResponse.message.user.id,
                        name = authResponse.message.user.name,
                        email = authResponse.message.user.email,
                        country = authResponse.message.user.country,
                        emailVerifiedAt = authResponse.message.user.emailVerifiedAt,
                        subscription = authResponse.message.user.subscription?.let {
                            Subscription(
                                id = it.id,
                                packageName = it.packageName ?: "Unknown Package",
                                period = it.period ?: "Monthly",
                                amount = it.amount ?: "0.00",
                                status = it.status,
                                startDate = it.startDate,
                                endDate = it.endDate,
                                paymentProvider = it.paymentProvider,
                                createdAt = it.createdAt ?: ""
                            )
                        }
                    )
                    emit(Resource.Success(user))
                } else {
                    emit(Resource.Error(authResponse.status))
                }
            } else {
                emit(Resource.Error(response.message() ?: Constants.ErrorMessages.UNKNOWN_ERROR))
            }
        } catch (e: HttpException) {
            emit(Resource.Error(e.localizedMessage ?: Constants.ErrorMessages.SERVER_ERROR))
        } catch (e: IOException) {
            emit(Resource.Error(Constants.ErrorMessages.NETWORK_ERROR))
        } catch (e: Exception) {
            emit(Resource.Error(e.localizedMessage ?: Constants.ErrorMessages.UNKNOWN_ERROR))
        }
    }
    
    override suspend fun getCurrentUser(): Flow<Resource<User>> = flow {
        emit(Resource.Loading())
        
        try {
            val locale = preferencesManager.locale.first()
            val response = api.getCurrentUser(locale)
            
            if (response.isSuccessful && response.body() != null) {
                val authResponse = response.body()!!
                
                if (authResponse.status.contains("success", ignoreCase = true)) {
                    val user = User(
                        id = authResponse.message.user.id,
                        name = authResponse.message.user.name,
                        email = authResponse.message.user.email,
                        country = authResponse.message.user.country,
                        emailVerifiedAt = authResponse.message.user.emailVerifiedAt,
                        subscription = authResponse.message.user.subscription?.let {
                            Subscription(
                                id = it.id,
                                packageName = it.packageName ?: "Unknown Package",
                                period = it.period ?: "Monthly",
                                amount = it.amount ?: "0.00",
                                status = it.status,
                                startDate = it.startDate,
                                endDate = it.endDate,
                                paymentProvider = it.paymentProvider,
                                createdAt = it.createdAt ?: ""
                            )
                        }
                    )
                    emit(Resource.Success(user))
                } else {
                    emit(Resource.Error(authResponse.status))
                }
            } else {
                emit(Resource.Error(response.message() ?: Constants.ErrorMessages.UNKNOWN_ERROR))
            }
        } catch (e: HttpException) {
            emit(Resource.Error(e.localizedMessage ?: Constants.ErrorMessages.SERVER_ERROR))
        } catch (e: IOException) {
            emit(Resource.Error(Constants.ErrorMessages.NETWORK_ERROR))
        } catch (e: Exception) {
            emit(Resource.Error(e.localizedMessage ?: Constants.ErrorMessages.UNKNOWN_ERROR))
        }
    }
    
    override suspend fun isLoggedIn(): Boolean {
        return preferencesManager.isLoggedIn.first()
    }
}
