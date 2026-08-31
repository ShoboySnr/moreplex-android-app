package com.moreplex.moreplexplus.presentation.main

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moreplex.moreplexplus.core.i18n.tr

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.moreplex.moreplexplus.presentation.category.CategoryDetailScreen
import com.moreplex.moreplexplus.presentation.components.AppHeader
import com.moreplex.moreplexplus.presentation.main.tabs.*
import com.moreplex.moreplexplus.presentation.dashboard.DashboardScreen
import com.moreplex.moreplexplus.presentation.dashboard.ModuleType
import com.moreplex.moreplexplus.presentation.airtime.AirtimeModuleScreen
import com.moreplex.moreplexplus.presentation.data.DataModuleScreen
import com.moreplex.moreplexplus.presentation.learn.LearnScreen
import com.moreplex.moreplexplus.presentation.electricity.ElectricityModuleScreen
import com.moreplex.moreplexplus.presentation.fundwallet.FundWalletScreen
import com.moreplex.moreplexplus.presentation.profile.MyProfileScreen
import com.moreplex.moreplexplus.presentation.more.SubscriptionsScreen
import com.moreplex.moreplexplus.presentation.services.ServicesScreen
import androidx.compose.ui.platform.LocalContext

sealed class MainNavItem(
    val route: String,
    val icon: ImageVector,
    val label: String
) {
    object Home : MainNavItem("main_home", Icons.Default.Home, "Home")
    object Search : MainNavItem("main_search", Icons.Default.Search, "Search")
    object Services : MainNavItem("main_services", Icons.Default.Apps, "Services")
    object DishTV : MainNavItem("main_dishtv", Icons.Default.Tv, "Dish TV")
    object MyProfile : MainNavItem("main_profile", Icons.Default.Person, "Me")
}

@Composable
fun MainScreen(
    onLogout: () -> Unit,
    onNavigateToBrowseProfiles: () -> Unit = {},
    onNavigateToCategory: (String, String) -> Unit = { _, _ -> },
    onNavigateToMenuItem: (String) -> Unit = {},
    onNavigateToPlayer: (String) -> Unit = {},
    onMovieDetailClick: (String) -> Unit = {},
    onNavigateToNotifications: () -> Unit = {},
    onNavigateToLiveTVPlayer: (String) -> Unit = {},
    onNavigateToSelectPlan: () -> Unit = {}
) {
    val mainNavController = rememberNavController()
    val navItems = listOf(
        MainNavItem.Home,
        MainNavItem.Search,
        MainNavItem.Services,
        MainNavItem.DishTV,
        MainNavItem.MyProfile
    )

    val navBackStackEntry by mainNavController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    var previousTab by remember { mutableStateOf(MainNavItem.Home.route) }
    
    // Only show header and bottom nav on main tab screens
    val isMainTabScreen = currentRoute in listOf(
        MainNavItem.Home.route,
        MainNavItem.Search.route,
        MainNavItem.Services.route,
        MainNavItem.DishTV.route,
        MainNavItem.MyProfile.route
    )

    Scaffold(
        topBar = {
            if (isMainTabScreen) {
                AppHeader(
                    showProfile = true,
                    onProfileClick = {
                        if (currentRoute == MainNavItem.MyProfile.route) {
                            mainNavController.navigate(previousTab) { launchSingleTop = true }
                        } else {
                            previousTab = currentRoute ?: MainNavItem.Home.route
                            mainNavController.navigate(MainNavItem.MyProfile.route) { launchSingleTop = true }
                        }
                    },
                    onNotificationClick = onNavigateToNotifications,
                    onLogoClick = {
                        mainNavController.navigate(MainNavItem.Home.route) {
                            popUpTo(MainNavItem.Home.route) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }
        },
        bottomBar = {
            if (isMainTabScreen) {
                BottomNavigationBar(
                    navController = mainNavController,
                    items = navItems
                )
            }
        },
        containerColor = Color.Black
    ) { paddingValues ->
        MainNavHost(
            navController = mainNavController,
            modifier = if (isMainTabScreen) Modifier.padding(paddingValues) else Modifier,
            onLogout = onLogout,
            onNavigateToBrowseProfiles = onNavigateToBrowseProfiles,
            onNavigateToCategory = { slug, name ->
                mainNavController.navigate("category_detail/$slug/$name")
            },
            onNavigateToGenre = { genreId, name ->
                mainNavController.navigate("genre_detail/$genreId/${java.net.URLEncoder.encode(name, "UTF-8")}")
            },
            onNavigateToMenuItem = onNavigateToMenuItem,
            onNavigateToPlayer = onNavigateToPlayer,
            onMovieDetailClick = onMovieDetailClick,
            onNavigateToNotifications = onNavigateToNotifications,
            onNavigateToLiveTVPlayer = onNavigateToLiveTVPlayer,
            onNavigateToSelectPlan = onNavigateToSelectPlan
        )
    }
}

@Composable
fun BottomNavigationBar(
    navController: NavHostController,
    items: List<MainNavItem>
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    
    // Custom bar (instead of Material3 NavigationBar) so it can be a compact 60dp height
    // while still sitting ABOVE the device's system navigation buttons via navigationBarsPadding.
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF121212))
            .navigationBarsPadding()
            .height(60.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEach { item ->
            val selected = currentRoute == item.route && item.route != MainNavItem.Home.route
            val tint = if (selected) Color(0xFFE50914) else Color.Gray
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        // Always allow navigation, even if on a nested route
                        navController.navigate(item.route) {
                            // Pop up to the start destination to clear the back stack
                            popUpTo(navController.graph.startDestinationId) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = item.label,
                    tint = tint,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(text = item.label, fontSize = 10.sp, color = tint)
            }
        }
    }
}

@Composable
fun MainNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
    onLogout: () -> Unit,
    onNavigateToBrowseProfiles: () -> Unit = {},
    onNavigateToCategory: (String, String) -> Unit = { _, _ -> },
    onNavigateToGenre: (String, String) -> Unit = { _, _ -> },
    onNavigateToMenuItem: (String) -> Unit = {},
    onNavigateToPlayer: (String) -> Unit = {},
    onMovieDetailClick: (String) -> Unit = {},
    onNavigateToNotifications: () -> Unit = {},
    onNavigateToLiveTVPlayer: (String) -> Unit = {},
    onNavigateToSelectPlan: () -> Unit = {}
) {
    NavHost(
        navController = navController,
        startDestination = MainNavItem.Home.route,
        modifier = modifier
    ) {
        composable(MainNavItem.Home.route) {
            // Dashboard Screen (Home)
            val preferencesManager: com.moreplex.moreplexplus.data.local.preferences.PreferencesManager = androidx.hilt.navigation.compose.hiltViewModel<com.moreplex.moreplexplus.presentation.main.MainViewModel>().preferencesManager
            val isSubscribed by preferencesManager.userSubscribed.collectAsStateWithLifecycle(initialValue = false)
            
            DashboardScreen(
                onMovieClick = onMovieDetailClick,
                onContinueWatchingClick = { slug, watchedDuration ->
                    // Navigate directly to player with resume position
                    onNavigateToPlayer(slug)
                },
                onTransactionHistoryClick = {
                    navController.navigate("transaction_history")
                },
                onFundWalletClick = {
                    navController.navigate("fund_wallet")
                },
                onModuleClick = { moduleType ->
                    // Subscriber-only content modules redirect non-subscribers to the plan screen.
                    val subscriberOnlyModules = setOf(ModuleType.MOVIES, ModuleType.OFFLINE_MOVIES, ModuleType.LIVE_TV, ModuleType.LEARN)
                    if (subscriberOnlyModules.contains(moduleType) && !isSubscribed) {
                        onNavigateToSelectPlan()
                        return@DashboardScreen
                    }
                    
                    when (moduleType) {
                        ModuleType.MOVIES -> navController.navigate("ott_home")
                        ModuleType.OFFLINE_MOVIES -> onNavigateToMenuItem("offline_movies")
                        ModuleType.LIVE_TV -> navController.navigate("live_tv")
                        ModuleType.FIBER -> navController.navigate("fiber")
                        ModuleType.LEARN -> navController.navigate("learn")
                        ModuleType.FUND_WALLET -> navController.navigate("fund_wallet")
                        ModuleType.AIRTIME -> navController.navigate("airtime_module/none")
                        ModuleType.DATA -> navController.navigate("data_module/none")
                        ModuleType.ELECTRICITY -> navController.navigate("electricity_module")
                    }
                }
            )
        }
        
        composable(MainNavItem.Search.route) {
            SearchTab(
                onNavigateToPlayer = onNavigateToPlayer,
                onMovieDetailClick = onMovieDetailClick,
                onNavigateToAirtime = { navController.navigate("airtime_module/none") },
                onNavigateToData = { navController.navigate("data_module/none") }
            )
        }
        
        composable(MainNavItem.Services.route) {
            val preferencesManager: com.moreplex.moreplexplus.data.local.preferences.PreferencesManager = androidx.hilt.navigation.compose.hiltViewModel<com.moreplex.moreplexplus.presentation.main.MainViewModel>().preferencesManager
            val isSubscribed by preferencesManager.userSubscribed.collectAsStateWithLifecycle(initialValue = false)
            
            ServicesScreen(
                onServiceClick = { serviceId ->
                    // Subscriber-only content modules redirect non-subscribers to the plan screen.
                    val subscriberOnlyServices = setOf("movies", "offline_movies", "live_tv", "learn")
                    if (subscriberOnlyServices.contains(serviceId) && !isSubscribed) {
                        onNavigateToSelectPlan()
                        return@ServicesScreen
                    }
                    
                    when (serviceId) {
                        "movies" -> navController.navigate("ott_home")
                        "offline_movies" -> onNavigateToMenuItem("offline_movies")
                        "live_tv" -> navController.navigate("live_tv")
                        "learn" -> navController.navigate("learn")
                        "airtime" -> navController.navigate("airtime_module/none")
                        "data" -> navController.navigate("data_module/none")
                        "electricity" -> navController.navigate("electricity_module")
                    }
                }
            )
        }

        composable(MainNavItem.DishTV.route) {
            // Dish TV opens the Moreplex TV website in the browser.
            val ctx = LocalContext.current
            LaunchedEffect(Unit) {
                try {
                    ctx.startActivity(
                        android.content.Intent(
                            android.content.Intent.ACTION_VIEW,
                            android.net.Uri.parse("http://www.moreplextv.com/")
                        )
                    )
                } catch (_: Exception) { }
            }
            Box(modifier = Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
                Text(tr("opening_dish_tv"), color = Color.White)
            }
        }

        // Movies Module - accessed from Dashboard (profile already chosen beforehand).
        composable("ott_home") {
            HomeTab(
                onLogout = onLogout,
                onNavigateToBrowseProfiles = onNavigateToBrowseProfiles,
                onNavigateToCategory = onNavigateToCategory,
                onNavigateToPlayer = onNavigateToPlayer,
                onMovieDetailClick = onMovieDetailClick,
                onBackToDashboard = {
                    navController.navigate(MainNavItem.Home.route) {
                        popUpTo(MainNavItem.Home.route) { inclusive = false }
                        launchSingleTop = true
                    }
                },
                onNavigateToAllMovies = { onNavigateToMenuItem("all_movies") }
            )
        }

        // Live TV Module
        composable("live_tv") {
            LiveTVTab(
                onChannelClick = { channel -> onNavigateToLiveTVPlayer(channel.slug) },
                onBack = {
                    navController.navigate(MainNavItem.Home.route) {
                        popUpTo(MainNavItem.Home.route) { inclusive = false }
                        launchSingleTop = true
                    }
                }
            )
        }

        composable("fiber") {
            com.moreplex.moreplexplus.presentation.fiber.FiberScreen(
                onBack = {
                    navController.navigate(MainNavItem.Home.route) {
                        popUpTo(MainNavItem.Home.route) { inclusive = false }
                        launchSingleTop = true
                    }
                }
            )
        }

        // Learn Module
        composable("learn") {
            LearnScreen(
                onBack = {
                    navController.navigate(MainNavItem.Home.route) {
                        popUpTo(MainNavItem.Home.route) { inclusive = false }
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(
            route = "transaction_history?type={type}",
            arguments = listOf(navArgument("type") {
                type = NavType.StringType; nullable = true; defaultValue = null
            })
        ) { backStackEntry ->
            com.moreplex.moreplexplus.presentation.transactions.TransactionHistoryScreen(
                onBack = { navController.popBackStack() },
                preSelectedType = backStackEntry.arguments?.getString("type")
            )
        }

        // Airtime Module - accessed from Dashboard with optional pre-selected network
        // Fund Wallet Module
        composable(route = "fund_wallet") {
            FundWalletScreen(
                onNavigateBack = {
                    navController.navigate(MainNavItem.Home.route) {
                        popUpTo(MainNavItem.Home.route) { inclusive = false }
                    }
                },
                onViewHistory = { navController.navigate("transaction_history?type=wallet") }
            )
        }

        composable(route = "wallet") {
            com.moreplex.moreplexplus.presentation.wallet.WalletScreen(
                onBackClick = { navController.popBackStack() },
                onFundWallet = { navController.navigate("fund_wallet") },
                onTransactionHistory = { navController.navigate("transaction_history?type=wallet") }
            )
        }

        composable(
            route = "airtime_module/{networkId}",
            arguments = listOf(navArgument("networkId") { type = NavType.StringType })
        ) { backStackEntry ->
            val networkId = backStackEntry.arguments?.getString("networkId") ?: "none"
            AirtimeModuleScreen(
                preSelectedNetworkId = if (networkId != "none") networkId else null,
                onBackToDashboard = {
                    navController.navigate(MainNavItem.Home.route) {
                        popUpTo(MainNavItem.Home.route) { inclusive = false }
                    }
                },
                onViewHistory = { navController.navigate("transaction_history?type=airtime") }
            )
        }

        // Electricity Module
        composable(route = "electricity_module") {
            ElectricityModuleScreen(
                onBackToDashboard = {
                    navController.navigate(MainNavItem.Home.route) {
                        popUpTo(MainNavItem.Home.route) { inclusive = false }
                    }
                },
                onViewHistory = { navController.navigate("transaction_history?type=electricity") }
            )
        }

        // Data Module - accessed from Dashboard with optional pre-selected network
        composable(
            route = "data_module/{networkId}",
            arguments = listOf(navArgument("networkId") { type = NavType.StringType })
        ) { backStackEntry ->
            val networkId = backStackEntry.arguments?.getString("networkId") ?: "none"
            DataModuleScreen(
                preSelectedNetworkId = if (networkId != "none") networkId else null,
                onBackToDashboard = {
                    navController.navigate(MainNavItem.Home.route) {
                        popUpTo(MainNavItem.Home.route) { inclusive = false }
                    }
                },
                onViewHistory = { navController.navigate("transaction_history?type=data") }
            )
        }
        
        composable(MainNavItem.MyProfile.route) {
            MyProfileScreen(
                onNavigateToMenuItem = { route ->
                    when (route) {
                        "switch_profile" -> onNavigateToBrowseProfiles()
                        "wallet" -> navController.navigate("wallet")   // hosted in this inner graph
                        else -> onNavigateToMenuItem(route)   // real, registered routes
                    }
                },
                onLogout = onLogout
            )
        }
        
        // Category Detail Screen (with bottom navigation)
        composable(
            route = "category_detail/{slug}/{name}",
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
                onBackClick = { navController.popBackStack() }
            )
        }

        // Genre Detail Screen (with bottom navigation)
        composable(
            route = "genre_detail/{genreId}/{name}",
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
                onNavigateToPlayer = onNavigateToPlayer
            )
        }
    }
}
