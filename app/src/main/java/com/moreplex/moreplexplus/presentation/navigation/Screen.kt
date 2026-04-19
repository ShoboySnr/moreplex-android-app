package com.moreplex.moreplexplus.presentation.navigation

sealed class Screen(val route: String) {
    object Splash : Screen("splash")
    object Welcome : Screen("welcome")
    object Login : Screen("login")
    object Register : Screen("register")
    object ForgotPassword : Screen("forgot_password")
    object BrowseProfiles : Screen("browse_profiles")
    object ManageProfile : Screen("manage_profile")
    object Home : Screen("home")
    object CategoryDetail : Screen("category_detail/{slug}/{name}") {
        fun createRoute(slug: String, name: String) = "category_detail/$slug/$name"
    }
    object MoviePlayer : Screen("movie_player/{slug}") {
        fun createRoute(slug: String) = "movie_player/$slug"
    }
    object MovieDetail : Screen("movie_detail/{slug}") {
        fun createRoute(slug: String) = "movie_detail/$slug"
    }
    object LiveTVPlayer : Screen("livetv_player/{slug}") {
        fun createRoute(slug: String) = "livetv_player/$slug"
    }
    
    // More menu screens
    object MyList : Screen("my_list")
    object Subscriptions : Screen("subscriptions")
    object AccountSettings : Screen("account_settings")
    object Notifications : Screen("notifications")
    object NotificationsMain : Screen("notifications_main")
    object DeviceKeys : Screen("device_keys")
    object Decoders : Screen("decoders")
    object ResetPassword : Screen("reset_password")
    object Security : Screen("security")
    object ContactUs : Screen("contact_us")
    object MyProfile : Screen("my_profile")
}
