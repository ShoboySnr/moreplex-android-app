package com.moreplex.moreplexplus.presentation.main

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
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

sealed class MainNavItem(
    val route: String,
    val icon: ImageVector,
    val label: String
) {
    object Home : MainNavItem("main_home", Icons.Default.Home, "Home")
    object Search : MainNavItem("main_search", Icons.Default.Search, "Search")
    object Categories : MainNavItem("main_categories", Icons.Default.Category, "Movies")
    object LiveTV : MainNavItem("main_livetv", Icons.Default.Tv, "Live TV")
    object More : MainNavItem("main_more", Icons.Default.Menu, "More")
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
    onNavigateToLiveTVPlayer: (String) -> Unit = {}
) {
    val mainNavController = rememberNavController()
    val navItems = listOf(
        MainNavItem.Home,
        MainNavItem.Search,
        MainNavItem.Categories,
        MainNavItem.LiveTV,
        MainNavItem.More
    )
    
    Scaffold(
        topBar = {
            AppHeader(
                onProfileClick = {
                    mainNavController.navigate(MainNavItem.More.route) {
                        launchSingleTop = true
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
        },
        bottomBar = {
            BottomNavigationBar(
                navController = mainNavController,
                items = navItems
            )
        },
        containerColor = Color.Black
    ) { paddingValues ->
        MainNavHost(
            navController = mainNavController,
            modifier = Modifier.padding(paddingValues),
            onLogout = onLogout,
            onNavigateToBrowseProfiles = onNavigateToBrowseProfiles,
            onNavigateToCategory = { slug, name ->
                mainNavController.navigate("category_detail/$slug/$name")
            },
            onNavigateToMenuItem = onNavigateToMenuItem,
            onNavigateToPlayer = onNavigateToPlayer,
            onMovieDetailClick = onMovieDetailClick,
            onNavigateToNotifications = onNavigateToNotifications,
            onNavigateToLiveTVPlayer = onNavigateToLiveTVPlayer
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
    
    NavigationBar(
        containerColor = Color(0xFF121212),
        contentColor = Color.White
    ) {
        items.forEach { item ->
            NavigationBarItem(
                icon = {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label,
                        modifier = Modifier.size(24.dp)
                    )
                },
                label = {
                    Text(
                        text = item.label,
                        fontSize = 12.sp
                    )
                },
                selected = currentRoute == item.route,
                onClick = {
                    navController.navigate(item.route) {
                        popUpTo(navController.graph.startDestinationId) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Color(0xFFE50914),
                    selectedTextColor = Color(0xFFE50914),
                    unselectedIconColor = Color.Gray,
                    unselectedTextColor = Color.Gray,
                    indicatorColor = Color.Transparent
                )
            )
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
    onNavigateToMenuItem: (String) -> Unit = {},
    onNavigateToPlayer: (String) -> Unit = {},
    onMovieDetailClick: (String) -> Unit = {},
    onNavigateToNotifications: () -> Unit = {},
    onNavigateToLiveTVPlayer: (String) -> Unit = {}
) {
    NavHost(
        navController = navController,
        startDestination = MainNavItem.Home.route,
        modifier = modifier
    ) {
        composable(MainNavItem.Home.route) {
            HomeTab(
                onLogout = onLogout,
                onNavigateToBrowseProfiles = onNavigateToBrowseProfiles,
                onNavigateToCategory = onNavigateToCategory,
                onNavigateToPlayer = onNavigateToPlayer,
                onMovieDetailClick = onMovieDetailClick
            )
        }
        
        composable(MainNavItem.Search.route) {
            SearchTab(
                onNavigateToPlayer = onNavigateToPlayer,
                onMovieDetailClick = onMovieDetailClick
            )
        }
        
        composable(MainNavItem.Categories.route) {
            CategoriesTab(
                onNavigateToCategory = onNavigateToCategory,
                onNavigateToPlayer = onNavigateToPlayer,
                onMovieDetailClick = onMovieDetailClick
            )
        }
        
        composable(MainNavItem.LiveTV.route) {
            LiveTVTab(
                onChannelClick = { channel ->
                    onNavigateToLiveTVPlayer(channel.slug)
                }
            )
        }
        
        composable(MainNavItem.More.route) {
            MoreTab(
                onLogout = onLogout,
                onDismiss = {
                    // Navigate back to Home when menu is dismissed
                    navController.navigate(MainNavItem.Home.route) {
                        popUpTo(MainNavItem.Home.route) {
                            inclusive = false
                        }
                        launchSingleTop = true
                    }
                },
                onNavigateToMenuItem = { route ->
                    // First navigate back to Home tab
                    navController.navigate(MainNavItem.Home.route) {
                        popUpTo(MainNavItem.Home.route) {
                            inclusive = false
                        }
                        launchSingleTop = true
                    }
                    
                    // Then handle the menu item navigation
                    when (route) {
                        "switch_profile" -> {
                            onNavigateToBrowseProfiles()
                        }
                        else -> {
                            // Navigate to the menu item screen from main nav
                            onNavigateToMenuItem(route)
                        }
                    }
                }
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
                onBackClick = {
                    navController.popBackStack()
                }
            )
        }
    }
}
