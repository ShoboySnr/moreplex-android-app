package com.moreplex.moreplexplus.presentation.navigation

sealed class Screen(val route: String) {
    object Splash : Screen("splash")
    object Welcome : Screen("welcome")
    object Login : Screen("login")
    object Register : Screen("register")
    object ForgotPassword : Screen("forgot_password")
    object VerifyEmail : Screen("verify_email?email={email}") {
        fun createRoute(email: String = "") =
            "verify_email?email=${java.net.URLEncoder.encode(email, "UTF-8")}"
    }
    object EmailVerified : Screen("email_verified/{userId}/{key}") {
        fun createRoute(userId: Int, key: String) = "email_verified/$userId/$key"
    }
    object Modules : Screen("modules")
    object Airtime : Screen("airtime")
    object Data : Screen("data")
    object SelectPlan : Screen("select_plan")
    object PaymentWebView : Screen("payment_webview/{paymentUrl}") {
        fun createRoute(paymentUrl: String) = "payment_webview/${java.net.URLEncoder.encode(paymentUrl, "UTF-8")}"
    }
    object PaymentVerification : Screen("payment_verification/{reference}") {
        fun createRoute(reference: String) = "payment_verification/$reference"
    }
    object BrowseProfiles : Screen("browse_profiles")
    object ManageProfile : Screen("manage_profile?profileId={profileId}") {
        fun createRoute(profileId: Int? = null) = if (profileId != null) {
            "manage_profile?profileId=$profileId"
        } else {
            "manage_profile"
        }
    }
    object Home : Screen("home")
    object CategoryDetail : Screen("category_detail/{slug}/{name}") {
        fun createRoute(slug: String, name: String) = "category_detail/$slug/$name"
    }
    object GenreDetail : Screen("genre_detail/{genreId}/{name}") {
        fun createRoute(genreId: String, name: String) = "genre_detail/$genreId/${java.net.URLEncoder.encode(name, "UTF-8")}"
    }
    object AllMovies : Screen("all_movies")
    // slug can be a movie slug or "episode_{id}" for episode playback
    object MoviePlayer : Screen("movie_player/{slug}?episodeId={episodeId}") {
        fun createRoute(slug: String) = "movie_player/$slug?episodeId="
        fun createEpisodeRoute(episodeId: Int) = "movie_player/episode_$episodeId?episodeId=$episodeId"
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
    object PersonalInformation : Screen("personal_information")
    object Downloads : Screen("downloads_screen")
    object Language : Screen("language")
    object Devices : Screen("devices")
    object OfflineMovies : Screen("offline_movies")
    object EncryptedOfflinePlayer : Screen("encrypted_offline_player")
    object OfflineMoviePlayer : Screen("offline_movie_player/{url}/{title}") {
        fun createRoute(url: String, title: String) =
            "offline_movie_player/${java.net.URLEncoder.encode(url, "UTF-8")}/${java.net.URLEncoder.encode(title.ifBlank { " " }, "UTF-8")}"
    }
}
