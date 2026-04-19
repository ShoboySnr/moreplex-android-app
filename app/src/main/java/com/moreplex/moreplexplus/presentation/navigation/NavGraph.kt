package com.moreplex.moreplexplus.presentation.navigation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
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
import com.moreplex.moreplexplus.presentation.auth.login.LoginScreen
import com.moreplex.moreplexplus.presentation.auth.register.RegisterScreen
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
            LoginScreen(
                onLoginSuccess = {
                    navController.navigate(Screen.BrowseProfiles.route) {
                        popUpTo(Screen.Welcome.route) { inclusive = true }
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
            RegisterScreen(
                onRegisterSuccess = {
                    navController.navigate(Screen.BrowseProfiles.route) {
                        popUpTo(Screen.Welcome.route) { inclusive = true }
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
                    navController.navigate(Screen.ManageProfile.route)
                },
                onEditProfile = { profile ->
                    navController.navigate(Screen.ManageProfile.route)
                }
            )
        }
        
        composable(Screen.ManageProfile.route) {
            ManageProfileScreen(
                profile = null,
                onSave = { profileName, language ->
                    // TODO: Call API to create/update profile
                    navController.popBackStack()
                },
                onDelete = null,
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
                onBackClick = {
                    navController.popBackStack()
                },
                onNavigateToPlayer = { movieSlug ->
                    navController.popBackStack()
                }
            )
        }
        
        // Movie Player
        composable(
            route = Screen.MoviePlayer.route,
            arguments = listOf(
                navArgument("slug") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val slug = backStackEntry.arguments?.getString("slug") ?: ""
            com.moreplex.moreplexplus.presentation.player.MoviePlayerScreen(
                movieSlug = slug,
                onBackClick = {
                    navController.popBackStack()
                }
            )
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
        composable(Screen.MyList.route) {
            com.moreplex.moreplexplus.presentation.more.MyListScreen(
                onBackClick = { navController.popBackStack() }
            )
        }
        
        composable(Screen.Subscriptions.route) {
            com.moreplex.moreplexplus.presentation.more.SubscriptionsScreen(
                onBackClick = { navController.popBackStack() }
            )
        }
        
        composable(Screen.AccountSettings.route) {
            com.moreplex.moreplexplus.presentation.more.AccountSettingsScreen(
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
                onBackClick = { navController.popBackStack() }
            )
        }
        
        composable(Screen.ContactUs.route) {
            com.moreplex.moreplexplus.presentation.more.ContactUsScreen(
                onBackClick = { navController.popBackStack() }
            )
        }
        
        composable(Screen.MyProfile.route) {
            com.moreplex.moreplexplus.presentation.more.PersonalInformationScreen(
                onBackClick = { navController.popBackStack() }
            )
        }
    }
}
