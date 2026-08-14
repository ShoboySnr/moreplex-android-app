package com.moreplex.moreplexplus.presentation.navigation

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.moreplex.moreplexplus.presentation.auth.forgotpassword.ForgotPasswordScreen
import com.moreplex.moreplexplus.presentation.category.CategoryDetailScreen
import com.moreplex.moreplexplus.presentation.main.MainScreen
import com.moreplex.moreplexplus.presentation.profiles.BrowseProfilesScreen
import com.moreplex.moreplexplus.presentation.profiles.ManageProfileScreen
import com.moreplex.moreplexplus.presentation.welcome.WelcomeScreen
import javax.inject.Inject

@Composable
fun NavGraph(
    navController: NavHostController,
    startDestination: String = Screen.Welcome.route
) {
    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(Screen.Welcome.route) {
            WelcomeScreen(
                onNavigateToLogin = {
                    navController.navigate(Screen.Login.route)
                },
                onNavigateToRegister = {
                    navController.navigate(Screen.Register.route)
                }
            )
        }
        
        composable(Screen.Login.route) {
            val viewModel: com.moreplex.moreplexplus.presentation.auth.login.LoginViewModel = hiltViewModel()
            val state = viewModel.state.collectAsStateWithLifecycle()
            
            com.moreplex.moreplexplus.presentation.auth.login.LoginScreenNew(
                viewModel = viewModel,
                onLoginSuccess = {
                    navController.navigate(Screen.BrowseProfiles.route) {
                        popUpTo(Screen.Welcome.route) { inclusive = true }
                    }
                },
                onNeedsEmailVerification = { emailToVerify ->
                    navController.navigate(Screen.VerifyEmail.createRoute(emailToVerify)) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                },
                onNavigateToRegister = {
                    navController.navigate(Screen.Register.route)
                },
                onNavigateToForgotPassword = {
                    navController.navigate(Screen.ForgotPassword.route)
                },
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
        
        composable(Screen.Register.route) {
            val viewModel: com.moreplex.moreplexplus.presentation.auth.register.RegisterViewModel = hiltViewModel()
            val state = viewModel.uiState.collectAsStateWithLifecycle()
            
            com.moreplex.moreplexplus.presentation.auth.register.RegisterScreenNew(
                viewModel = viewModel,
                onRegisterSuccess = {
                    // After registration, prompt email verification
                    navController.navigate(Screen.VerifyEmail.createRoute()) {
                        popUpTo(Screen.Register.route) { inclusive = false }
                    }
                },
                onNavigateToSelectPlan = {
                    // No forced subscription after signup — proceed to email verification like the
                    // voucher path. Subscription is only required for the content modules.
                    navController.navigate(Screen.VerifyEmail.createRoute()) {
                        popUpTo(Screen.Register.route) { inclusive = false }
                    }
                },
                onNavigateToLogin = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Register.route) { inclusive = true }
                    }
                },
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
        
        composable(
            route = Screen.VerifyEmail.route,
            arguments = listOf(
                navArgument("email") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = ""
                }
            )
        ) { backStackEntry ->
            val emailArg = java.net.URLDecoder.decode(
                backStackEntry.arguments?.getString("email") ?: "", "UTF-8"
            )
            com.moreplex.moreplexplus.presentation.auth.verifyemail.VerifyEmailScreen(
                prefillEmail = emailArg,
                onVerified = { _ ->
                    navController.navigate(Screen.BrowseProfiles.route) {
                        popUpTo(Screen.Welcome.route) { inclusive = true }
                    }
                },
                onLogout = {
                    navController.navigate(Screen.Welcome.route) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Screen.EmailVerified.route,
            arguments = listOf(
                navArgument("userId") {
                    type = NavType.IntType
                },
                navArgument("key") {
                    type = NavType.StringType
                }
            )
        ) { backStackEntry ->
            val userId = backStackEntry.arguments?.getInt("userId") ?: 0
            val key = backStackEntry.arguments?.getString("key") ?: ""
            com.moreplex.moreplexplus.presentation.auth.emailverified.EmailVerifiedScreen(
                userId = userId,
                verificationKey = key,
                onVerified = { _ ->
                    navController.navigate(Screen.BrowseProfiles.route) {
                        popUpTo(Screen.Welcome.route) { inclusive = true }
                    }
                },
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.ForgotPassword.route) {
            ForgotPasswordScreen(
                onNavigateToLogin = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.ForgotPassword.route) { inclusive = true }
                    }
                },
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
        
        composable(Screen.SelectPlan.route) {
            com.moreplex.moreplexplus.presentation.selectplan.SelectPlanScreen(
                onPlanSelected = { paymentUrl ->
                    navController.navigate(Screen.PaymentWebView.createRoute(paymentUrl))
                },
                onOPaySuccess = { paymentRef ->
                    // OPay SDK handled checkout natively — go straight to verification
                    navController.navigate(Screen.PaymentVerification.createRoute(paymentRef)) {
                        popUpTo(Screen.SelectPlan.route) { inclusive = true }
                    }
                },
                onNavigateBack = {
                    navController.popBackStack()
                },
                onLogout = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Home.route) { inclusive = true }
                    }
                },
                onNavigateToBrowseProfiles = {
                    navController.navigate(Screen.BrowseProfiles.route) {
                        popUpTo(Screen.SelectPlan.route) { inclusive = true }
                    }
                }
            )
        }
        
        composable(
            route = Screen.PaymentWebView.route,
            arguments = listOf(
                navArgument("paymentUrl") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val paymentUrl = backStackEntry.arguments?.getString("paymentUrl") ?: ""
            val decodedUrl = java.net.URLDecoder.decode(paymentUrl, "UTF-8")
            
            com.moreplex.moreplexplus.presentation.payment.PaymentWebViewScreen(
                paymentUrl = decodedUrl,
                onPaymentSuccess = { reference ->
                    navController.navigate(Screen.PaymentVerification.createRoute(reference)) {
                        popUpTo(Screen.SelectPlan.route) { inclusive = true }
                    }
                },
                onPaymentCancelled = {
                    navController.popBackStack()
                },
                onBackClick = {
                    navController.popBackStack()
                }
            )
        }
        
        composable(
            route = Screen.PaymentVerification.route,
            arguments = listOf(
                navArgument("reference") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val reference = backStackEntry.arguments?.getString("reference") ?: ""
            
            com.moreplex.moreplexplus.presentation.payment.PaymentVerificationScreen(
                paymentReference = reference,
                onVerificationComplete = {
                },
                onBackToHome = {
                    navController.navigate(Screen.BrowseProfiles.route) {
                        popUpTo(Screen.Welcome.route) { inclusive = true }
                    }
                },
                onLogout = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Home.route) { inclusive = true }
                    }
                }
            )
        }
        
        composable(Screen.BrowseProfiles.route) {
            val context = androidx.compose.ui.platform.LocalContext.current
            val preferencesManager = remember {
                PreferencesManager(context)
            }
            BrowseProfilesScreen(
                preferencesManager = preferencesManager,
                onProfileSelected = { profile ->
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.BrowseProfiles.route) { inclusive = false }
                    }
                },
                onAddProfile = {
                    navController.navigate(Screen.ManageProfile.createRoute())
                },
                onEditProfile = { profile ->
                    navController.navigate(Screen.ManageProfile.createRoute(profile.id))
                }
            )
        }
        
        composable(
            route = Screen.ManageProfile.route,
            arguments = listOf(
                navArgument("profileId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val profileIdString = backStackEntry.arguments?.getString("profileId")
            val profileId = profileIdString?.toIntOrNull()
            
            ManageProfileScreen(
                profileId = profileId,
                onSuccess = {
                    // Reload profiles and navigate back
                    navController.popBackStack()
                },
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
        
        composable(Screen.Home.route) {
            val viewModel: com.moreplex.moreplexplus.presentation.auth.login.LoginViewModel = hiltViewModel()
            MainScreen(
                onLogout = {
                    viewModel.logout()
                    navController.navigate(Screen.Welcome.route) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onNavigateToBrowseProfiles = {
                    navController.navigate(Screen.BrowseProfiles.route) {
                        popUpTo(Screen.Home.route) { inclusive = true }
                    }
                },
                onNavigateToMenuItem = { route ->
                    navController.navigate(route)
                },
                onNavigateToPlayer = { slug ->
                    navController.navigate(Screen.MoviePlayer.createRoute(slug))
                },
                onMovieDetailClick = { slug ->
                    navController.navigate(Screen.MovieDetail.createRoute(slug))
                },
                onNavigateToNotifications = {
                    navController.navigate(Screen.NotificationsMain.route)
                },
                onNavigateToLiveTVPlayer = { slug ->
                    navController.navigate(Screen.LiveTVPlayer.createRoute(slug))
                },
                onNavigateToSelectPlan = {
                    navController.navigate(Screen.SelectPlan.route)
                }
            )
        }

        // Movie Detail
        composable(
            route = Screen.MovieDetail.route,
            arguments = listOf(
                navArgument("slug") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val slug = backStackEntry.arguments?.getString("slug") ?: ""
            com.moreplex.moreplexplus.presentation.moviedetail.MovieDetailScreen(
                movieSlug = slug,
                onBackClick = { navController.popBackStack() },
                onNavigateToPlayer = { playerArg ->
                    if (playerArg.startsWith("episode_")) {
                        val episodeId = playerArg.removePrefix("episode_").toIntOrNull()
                        if (episodeId != null) {
                            navController.navigate(Screen.MoviePlayer.createEpisodeRoute(episodeId))
                        }
                    } else {
                        navController.navigate(Screen.MoviePlayer.createRoute(playerArg))
                    }
                },
                onMovieClick = { movie ->
                    navController.navigate(Screen.MovieDetail.createRoute(movie.slug))
                },
                onNavigateToBrowseProfiles = {
                    navController.navigate(Screen.BrowseProfiles.route)
                },
                onNavigateToNotifications = {
                    navController.navigate(Screen.NotificationsMain.route)
                }
            )
        }
        
        // Category Detail (See More)
        composable(
            route = Screen.CategoryDetail.route,
            arguments = listOf(
                navArgument("slug") { type = NavType.StringType },
                navArgument("name") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val slug = backStackEntry.arguments?.getString("slug") ?: ""
            val name = backStackEntry.arguments?.getString("name") ?: ""
            CategoryDetailScreen(
                categorySlug = slug,
                categoryName = name,
                onBackClick = {
                    navController.popBackStack()
                },
                onNavigateToPlayer = { movieSlug ->
                    navController.navigate(Screen.MoviePlayer.createRoute(movieSlug))
                }
            )
        }
        
        // All Movies
        composable(Screen.AllMovies.route) {
            com.moreplex.moreplexplus.presentation.movies.AllMoviesScreen(
                onBackClick = { navController.popBackStack() },
                onNavigateToPlayer = { slug ->
                    navController.navigate(Screen.MoviePlayer.createRoute(slug))
                },
                onMovieDetailClick = { slug ->
                    navController.navigate(Screen.MovieDetail.createRoute(slug))
                }
            )
        }

        // Genre Detail
        composable(
            route = Screen.GenreDetail.route,
            arguments = listOf(
                navArgument("genreId") { type = NavType.StringType },
                navArgument("name") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val genreId = backStackEntry.arguments?.getString("genreId") ?: ""
            val name = java.net.URLDecoder.decode(
                backStackEntry.arguments?.getString("name") ?: "", "UTF-8"
            )
            com.moreplex.moreplexplus.presentation.genre.GenreDetailScreen(
                genreId = genreId,
                genreName = name,
                onBackClick = { navController.popBackStack() },
                onNavigateToPlayer = { slug ->
                    navController.navigate(Screen.MoviePlayer.createRoute(slug))
                }
            )
        }

        // Movie Player (also handles episode playback via episodeId)
        composable(
            route = Screen.MoviePlayer.route,
            arguments = listOf(
                navArgument("slug") { type = NavType.StringType },
                navArgument("episodeId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val slug = backStackEntry.arguments?.getString("slug") ?: ""
            val episodeIdStr = backStackEntry.arguments?.getString("episodeId")
            val episodeId = episodeIdStr?.toIntOrNull()

            val context = androidx.compose.ui.platform.LocalContext.current
            val preferencesManager = remember { PreferencesManager(context) }
            val isSubscribed by preferencesManager.userSubscribed.collectAsStateWithLifecycle(initialValue = true)
            val gateViewModel: com.moreplex.moreplexplus.presentation.main.MainViewModel = hiltViewModel()
            LaunchedEffect(isSubscribed) {
                if (!isSubscribed) {
                    navController.navigate(Screen.SelectPlan.route) {
                        popUpTo(Screen.MoviePlayer.route) { inclusive = true }
                    }
                }
            }
            // Re-verify while watching so a mid-playback expiry interrupts and routes to SelectPlan.
            LaunchedEffect(Unit) {
                while (true) {
                    kotlinx.coroutines.delay(25 * 60 * 1000L)
                    gateViewModel.refreshSubscriptionSilently()
                }
            }

            if (isSubscribed) {
                com.moreplex.moreplexplus.presentation.player.MoviePlayerScreen(
                    movieSlug = slug,
                    episodeId = episodeId,
                    onBackClick = { navController.popBackStack() },
                    onNavigateToMovie = { nextSlug ->
                        navController.navigate(Screen.MoviePlayer.createRoute(nextSlug)) {
                            popUpTo(Screen.MoviePlayer.route) { inclusive = true }
                        }
                    }
                )
            }
        }
        
        // Live TV Player
        composable(
            route = Screen.LiveTVPlayer.route,
            arguments = listOf(
                navArgument("slug") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val slug = backStackEntry.arguments?.getString("slug") ?: ""
            com.moreplex.moreplexplus.presentation.livetvplayer.LiveTVPlayerScreen(
                channelSlug = slug,
                onBackClick = {
                    navController.popBackStack()
                }
            )
        }
        
        // More menu screens
        
        composable(Screen.Subscriptions.route) {
            com.moreplex.moreplexplus.presentation.more.SubscriptionsScreen(
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(Screen.MyList.route) {
            com.moreplex.moreplexplus.presentation.more.MyListScreen(
                onBackClick = { navController.popBackStack() },
                onMovieClick = { movie ->
                    navController.navigate(Screen.MovieDetail.createRoute(movie.slug))
                }
            )
        }
        
        composable(Screen.AccountSettings.route) {
            val viewModel: com.moreplex.moreplexplus.presentation.auth.login.LoginViewModel = hiltViewModel()
            com.moreplex.moreplexplus.presentation.more.AccountSettingsScreen(
                onBackClick = { navController.popBackStack() },
                onNavigateToSetting = { route -> navController.navigate(route) },
                onSwitchProfile = {
                    navController.navigate(Screen.BrowseProfiles.route)
                },
                onLogout = {
                    viewModel.logout()
                    navController.navigate(Screen.Welcome.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Language.route) {
            com.moreplex.moreplexplus.presentation.more.LanguageScreen(
                onBackClick = { navController.popBackStack() }
            )
        }
        
        composable(Screen.Notifications.route) {
            com.moreplex.moreplexplus.presentation.more.NotificationsScreen(
                onBackClick = { navController.popBackStack() }
            )
        }
        
        composable(Screen.NotificationsMain.route) {
            com.moreplex.moreplexplus.presentation.notifications.NotificationsScreen(
                onBackClick = { navController.popBackStack() },
                onProfileClick = {
                    navController.navigate(Screen.BrowseProfiles.route)
                }
            )
        }
        
        composable(Screen.DeviceKeys.route) {
            com.moreplex.moreplexplus.presentation.more.DeviceKeysScreen(
                onBackClick = { navController.popBackStack() }
            )
        }
        
        composable(Screen.Decoders.route) {
            com.moreplex.moreplexplus.presentation.more.DecodersScreen(
                onBackClick = { navController.popBackStack() }
            )
        }
        
        composable(Screen.ResetPassword.route) {
            com.moreplex.moreplexplus.presentation.more.ResetPasswordScreen(
                onBackClick = { navController.popBackStack() }
            )
        }
        
        composable(Screen.Security.route) {
            com.moreplex.moreplexplus.presentation.more.SecurityScreen(
                onBackClick = { navController.popBackStack() },
                onNavigateToResetPassword = { navController.navigate(Screen.ResetPassword.route) },
                onNavigateToDevices = { navController.navigate(Screen.Devices.route) }
            )
        }

        composable(Screen.Devices.route) {
            com.moreplex.moreplexplus.presentation.more.DevicesScreen(
                onBackClick = { navController.popBackStack() }
            )
        }
        
        composable(Screen.ContactUs.route) {
            com.moreplex.moreplexplus.presentation.more.ContactUsScreen(
                onBackClick = { navController.popBackStack() }
            )
        }
        
        composable(Screen.MyProfile.route) {
            com.moreplex.moreplexplus.presentation.more.MyProfileScreen(
                onBackClick = { navController.popBackStack() },
                onNavigateToSetting = { route -> navController.navigate(route) }
            )
        }

        composable(Screen.PersonalInformation.route) {
            com.moreplex.moreplexplus.presentation.more.PersonalInformationScreen(
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(Screen.Downloads.route) {
            com.moreplex.moreplexplus.presentation.downloads.DownloadsScreen(
                onPlayOffline = { url, title ->
                    navController.navigate(Screen.OfflineMoviePlayer.createRoute(url, title))
                }
            )
        }

        // Offline / "Play Offline" — folder-based encrypted local movies (mirrors the frontend).
        composable(Screen.OfflineMovies.route) {
            com.moreplex.moreplexplus.presentation.offline.LocalMoviesScreen(
                onBack = { navController.popBackStack() },
                onPlay = { navController.navigate(Screen.EncryptedOfflinePlayer.route) }
            )
        }

        // Encrypted offline player (reads the selected movie + files from LocalMovieCache).
        composable(Screen.EncryptedOfflinePlayer.route) {
            com.moreplex.moreplexplus.presentation.player.offline.EncryptedOfflinePlayerScreen(
                onBack = { navController.popBackStack() }
            )
        }

        // Offline player — plays the resolved download/stream URL directly.
        composable(
            route = Screen.OfflineMoviePlayer.route,
            arguments = listOf(
                navArgument("url") { type = NavType.StringType },
                navArgument("title") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val url = java.net.URLDecoder.decode(backStackEntry.arguments?.getString("url") ?: "", "UTF-8")
            val title = java.net.URLDecoder.decode(backStackEntry.arguments?.getString("title") ?: "", "UTF-8")
            com.moreplex.moreplexplus.presentation.player.OfflineMoviePlayerScreen(
                url = url,
                title = title,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
