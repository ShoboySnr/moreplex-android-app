package com.moreplex.moreplexplus.data.remote.interceptor

import com.moreplex.moreplexplus.core.util.Constants
import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response
import java.util.concurrent.atomic.AtomicReference
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthInterceptor @Inject constructor(
    private val preferencesManager: PreferencesManager
) : Interceptor {
    
    // Cache tokens to avoid blocking on every request
    private val cachedAuthToken = AtomicReference<String?>(null)
    private val cachedCsrfToken = AtomicReference<String?>(null)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    
    init {
        // Initialize token cache in background
        scope.launch {
            preferencesManager.authToken.collect { token ->
                cachedAuthToken.set(token)
            }
        }
        scope.launch {
            preferencesManager.csrfToken.collect { token ->
                cachedCsrfToken.set(token)
            }
        }
    }
    
    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        
        // Get tokens from cache (non-blocking)
        var authToken = cachedAuthToken.get()
        var csrfToken = cachedCsrfToken.get()
        
        // Fallback: if cache is empty, do a blocking read (only happens once at startup)
        if (authToken == null && csrfToken == null) {
            runBlocking {
                authToken = preferencesManager.authToken.first()
                csrfToken = preferencesManager.csrfToken.first()
                cachedAuthToken.set(authToken)
                cachedCsrfToken.set(csrfToken)
            }
        }
        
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
    
    // Method to manually update cached tokens (call when tokens change)
    fun updateTokens(authToken: String?, csrfToken: String?) {
        cachedAuthToken.set(authToken)
        cachedCsrfToken.set(csrfToken)
    }
}
