package com.moreplex.moreplexplus.data.remote.interceptor

import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject

class UnauthorizedInterceptor @Inject constructor(
    private val preferencesManager: PreferencesManager
) : Interceptor {
    
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val response = chain.proceed(request)
        
        // Check if response is 401 Unauthorized
        if (response.code == 401) {
            // Clear auth data
            runBlocking {
                preferencesManager.clearAuthData()
            }
        }
        
        return response
    }
}
