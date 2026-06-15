package com.moreplex.moreplexplus.data.repository

import com.google.gson.Gson
import com.moreplex.moreplexplus.core.util.Constants
import com.moreplex.moreplexplus.core.util.Resource
import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import com.moreplex.moreplexplus.data.remote.api.MoreplexApiService
import com.moreplex.moreplexplus.data.remote.dto.auth.ErrorResponse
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
                    preferencesManager.saveUserEmail(authResponse.message.user.email)
                    authResponse.message.user.firstname?.takeIf { it.isNotBlank() }?.let {
                        preferencesManager.saveUserFirstName(it)
                    }
                    authResponse.message.user.country?.takeIf { it.isNotBlank() }?.let {
                        preferencesManager.saveUserCountry(it)
                    }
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
                // Parse error response body
                val errorMessage = try {
                    val errorBody = response.errorBody()?.string()
                    if (errorBody != null) {
                        val errorResponse = Gson().fromJson(errorBody, ErrorResponse::class.java)
                        errorResponse.message
                    } else {
                        response.message() ?: Constants.ErrorMessages.UNKNOWN_ERROR
                    }
                } catch (e: Exception) {
                    response.message() ?: Constants.ErrorMessages.UNKNOWN_ERROR
                }
                emit(Resource.Error(errorMessage))
            }
        } catch (e: HttpException) {
            // Parse error response from HttpException
            val errorMessage = try {
                val errorBody = e.response()?.errorBody()?.string()
                if (errorBody != null) {
                    val errorResponse = Gson().fromJson(errorBody, ErrorResponse::class.java)
                    errorResponse.message
                } else {
                    e.localizedMessage ?: Constants.ErrorMessages.SERVER_ERROR
                }
            } catch (parseException: Exception) {
                e.localizedMessage ?: Constants.ErrorMessages.SERVER_ERROR
            }
            emit(Resource.Error(errorMessage))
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
            // Split name into firstname and surname
            val nameParts = name.trim().split(" ", limit = 2)
            val firstname = nameParts.getOrNull(0) ?: name
            val surname = nameParts.getOrNull(1) ?: ""
            
            val response = api.register(
                locale = locale,
                request = RegisterRequest(
                    firstname = firstname,
                    surname = surname,
                    email = email,
                    country = country,
                    password = password,
                    confirmPassword = passwordConfirmation,
                    voucherCode = voucherCode,
                    username = email,
                    phone = (1000000000L..9999999999L).random().toString(),
                    locale = locale
                )
            )
            
            if (response.isSuccessful && response.body() != null) {
                val authResponse = response.body()!!
                
                if (authResponse.status.contains("success", ignoreCase = true)) {
                    preferencesManager.saveAuthToken(authResponse.message.token)
                    preferencesManager.saveUserId(authResponse.message.user.id)
                    preferencesManager.saveUserEmail(authResponse.message.user.email)
                    authResponse.message.user.firstname?.takeIf { it.isNotBlank() }?.let {
                        preferencesManager.saveUserFirstName(it)
                    }
                    authResponse.message.user.country?.takeIf { it.isNotBlank() }?.let {
                        preferencesManager.saveUserCountry(it)
                    }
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
                emit(Resource.Error(parseErrorMessage(response.errorBody()?.string(), response.message())))
            }
        } catch (e: HttpException) {
            emit(Resource.Error(parseErrorMessage(e.response()?.errorBody()?.string(), e.localizedMessage ?: Constants.ErrorMessages.SERVER_ERROR)))
        } catch (e: IOException) {
            emit(Resource.Error(Constants.ErrorMessages.NETWORK_ERROR))
        } catch (e: Exception) {
            emit(Resource.Error(e.localizedMessage ?: Constants.ErrorMessages.UNKNOWN_ERROR))
        }
    }

    /** Extract the API's error message from a JSON error body, falling back to [fallback]. */
    private fun parseErrorMessage(errorBody: String?, fallback: String?): String {
        return try {
            if (!errorBody.isNullOrBlank()) {
                Gson().fromJson(errorBody, ErrorResponse::class.java).message
                    ?.takeIf { it.isNotBlank() } ?: (fallback ?: Constants.ErrorMessages.UNKNOWN_ERROR)
            } else {
                fallback ?: Constants.ErrorMessages.UNKNOWN_ERROR
            }
        } catch (e: Exception) {
            fallback ?: Constants.ErrorMessages.UNKNOWN_ERROR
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
    
    override suspend fun checkEmailVerification(id: Int, key: String): Flow<Resource<User>> = flow {
        emit(Resource.Loading())
        
        try {
            val locale = preferencesManager.locale.first()
            val response = api.checkEmailVerification(
                id = id,
                key = key,
                locale = locale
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
                val userResponse = response.body()!!
                
                if (userResponse.status && userResponse.data != null) {
                    val userDto = userResponse.data
                    preferencesManager.saveUserEmail(userDto.email)
                    userDto.firstname?.takeIf { it.isNotBlank() }?.let {
                        preferencesManager.saveUserFirstName(it)
                    }
                    userDto.country?.takeIf { it.isNotBlank() }?.let {
                        preferencesManager.saveUserCountry(it)
                    }

                    // Map all subscriptions from sub_data (like frontend)
                    val allSubscriptions = userResponse.subData?.map { dto ->
                        Subscription(
                            id = dto.id,
                            packageName = dto.packageName?.takeIf { it.isNotBlank() }
                                ?: if (dto.paymentProvider.equals("voucher", ignoreCase = true)) "Voucher Subscription" else "Subscription",
                            period = dto.period ?: "Monthly",
                            amount = dto.amount ?: "0.00",
                            status = dto.status,
                            startDate = dto.startDate,
                            endDate = dto.endDate,
                            paymentProvider = dto.paymentProvider,
                            createdAt = dto.createdAt ?: "",
                            packageId = dto.packageId,
                            code = dto.code,
                            type = dto.type
                        )
                    }
                    
                    // Get first subscription for backward compatibility
                    val subscription = allSubscriptions?.firstOrNull()

                    // Persist subscription state (any subscription with status==1) to gate the
                    // content modules (Movies / Live TV / Offline Movies / Learn).
                    preferencesManager.saveUserSubscribed(allSubscriptions?.any { it.status == 1 } ?: false)

                    val user = User(
                        id = userDto.id,
                        name = userDto.name,
                        email = userDto.email,
                        country = userDto.country,
                        emailVerifiedAt = userDto.emailVerifiedAt,
                        subscription = subscription,
                        subscriptions = allSubscriptions  // All subscriptions (sub_data)
                    )
                    emit(Resource.Success(user))
                } else {
                    emit(Resource.Error(userResponse.message))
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
