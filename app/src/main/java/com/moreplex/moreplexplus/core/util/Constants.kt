package com.moreplex.moreplexplus.core.util

object Constants {
    
    // API Configuration
    const val BASE_URL = "https://ott-admin.moreplextv.com/api/moreplex/v1/"
    const val CLOUDFRONT_CDN = "https://dddb03ejvo98e.cloudfront.net"
    const val AWS_CDN = "https://d3bdxi8qd6jxuk.cloudfront.net"
    
    // Headers
    const val HEADER_AUTHORIZATION = "Authorization"
    const val HEADER_CSRF_TOKEN = "X-XSRF-TOKEN"
    const val HEADER_DEVICE_TYPE = "X-Device-Type"
    const val HEADER_CONTENT_TYPE = "Content-Type"
    const val HEADER_ACCEPT = "Accept"
    
    // Device Type
    const val DEVICE_TYPE_MOBILE = "mobile"

    const val VTU_DELIVERY_FAILED_STATUS = "vtpass_failed"
    
    // Content Types
    const val CONTENT_TYPE_JSON = "application/json"
    
    // Preferences Keys
    const val PREF_AUTH_TOKEN = "auth_token"
    const val PREF_CSRF_TOKEN = "csrf_token"
    const val PREF_USER_ID = "user_id"
    const val PREF_PROFILE_ID = "profile_id"
    const val PREF_LOCALE = "locale"
    const val PREF_IS_LOGGED_IN = "is_logged_in"
    
    // Default Values
    const val DEFAULT_LOCALE = "en"
    const val DEFAULT_PAGE_SIZE = 20
    
    // Timeouts
    const val NETWORK_TIMEOUT = 30L // seconds
    
    // Database
    const val DATABASE_NAME = "moreplex_database"
    const val DATABASE_VERSION = 1
    
    // Navigation Routes
    object Routes {
        const val SPLASH = "splash"
        const val ONBOARDING = "onboarding"
        const val LOGIN = "login"
        const val REGISTER = "register"
        const val FORGOT_PASSWORD = "forgot_password"
        const val RESET_PASSWORD = "reset_password"
        const val VERIFY_EMAIL = "verify_email"
        const val PROFILE_SELECTION = "profile_selection"
        const val HOME = "home"
        const val BROWSE = "browse"
        const val SEARCH = "search"
        const val MOVIE_DETAIL = "movie_detail/{slug}"
        const val VIDEO_PLAYER = "video_player/{slug}"
        const val MY_LIST = "my_list"
        const val LIVE_TV = "live_tv"
        const val PROFILE = "profile"
        const val SETTINGS = "settings"
    }
    
    // Error Messages
    object ErrorMessages {
        const val NETWORK_ERROR = "Network error occurred. Please check your connection."
        const val SERVER_ERROR = "Server error occurred. Please try again later."
        const val UNKNOWN_ERROR = "An unknown error occurred."
        const val AUTHENTICATION_ERROR = "Authentication failed. Please login again."
        const val VALIDATION_ERROR = "Please check your input and try again."
    }
    
    // Success Messages
    object SuccessMessages {
        const val LOGIN_SUCCESS = "Login successful!"
        const val REGISTER_SUCCESS = "Registration successful! Please verify your email."
        const val LOGOUT_SUCCESS = "Logged out successfully."
        const val PASSWORD_RESET_SUCCESS = "Password reset email sent successfully."
    }
}
