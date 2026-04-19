package com.moreplex.moreplexplus.data.remote.interceptor

import com.moreplex.moreplexplus.core.util.Constants
import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject

class AuthInterceptor @Inject constructor(
    private val preferencesManager: PreferencesManager
) : Interceptor {
    
    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        
        // Get tokens from preferences
        val authToken = runBlocking { preferencesManager.authToken.first() }
        val csrfToken = runBlocking { preferencesManager.csrfToken.first() }
        
        // Build new request with headers
        val requestBuilder = originalRequest.newBuilder()
            .header(Constants.HEADER_ACCEPT, Constants.CONTENT_TYPE_JSON)
            .header(Constants.HEADER_CONTENT_TYPE, Constants.CONTENT_TYPE_JSON)
            .header(Constants.HEADER_DEVICE_TYPE, Constants.DEVICE_TYPE_MOBILE)
        
        // Add auth token if available
        if (!authToken.isNullOrEmpty()) {
            requestBuilder.header(Constants.HEADER_AUTHORIZATION, "Bearer $authToken")
        }
        
        // Add CSRF token if available
        if (!csrfToken.isNullOrEmpty()) {
            requestBuilder.header(Constants.HEADER_CSRF_TOKEN, csrfToken)
        }
        
        val request = requestBuilder.build()
        return chain.proceed(request)
    }
}
