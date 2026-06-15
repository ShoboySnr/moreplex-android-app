package com.moreplex.moreplexplus

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.compose.ui.unit.dp
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.core.view.WindowCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.rememberNavController
import com.google.accompanist.systemuicontroller.rememberSystemUiController
import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import com.moreplex.moreplexplus.presentation.navigation.NavGraph
import com.moreplex.moreplexplus.presentation.navigation.Screen
import com.moreplex.moreplexplus.ui.theme.MoreplexPlusTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    
    @Inject
    lateinit var preferencesManager: PreferencesManager

    @Inject
    lateinit var localizationManager: com.moreplex.moreplexplus.core.i18n.LocalizationManager
    
    private val requestNotificationPermission =
        registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { /* no-op */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        WindowCompat.setDecorFitsSystemWindows(window, false)

        // Android 13+ requires runtime permission to post notifications
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                != android.content.pm.PackageManager.PERMISSION_GRANTED
            ) {
                requestNotificationPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        
        setContent {
            var deepLinkData by remember { mutableStateOf(handleDeepLink(intent)) }
            

            MoreplexPlusTheme {
                val systemUiController = rememberSystemUiController()
                systemUiController.setSystemBarsColor(
                    color = Color.Black,
                    darkIcons = false
                )

                // Active locale → Localizer, provided down the tree. Switching the
                // stored locale recomposes the whole app into the new language instantly.
                val locale by preferencesManager.locale.collectAsState(initial = "en")
                val localizer by androidx.compose.runtime.produceState(
                    initialValue = com.moreplex.moreplexplus.core.i18n.Localizer.EMPTY,
                    key1 = locale
                ) {
                    value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        localizationManager.load(locale)
                    }
                }

                val mainViewModel: com.moreplex.moreplexplus.presentation.main.MainViewModel = hiltViewModel()
                val isLoggedIn by preferencesManager.isLoggedIn.collectAsState(initial = null)
                val profileId by preferencesManager.profileId.collectAsState(initial = null)
                val subscriptionCheckState by mainViewModel.subscriptionCheckState.collectAsState()
                
                // Check subscription status when user is logged in and start periodic checks
                LaunchedEffect(isLoggedIn) {
                    if (isLoggedIn == true) {
                        mainViewModel.checkSubscriptionStatus()
                        mainViewModel.startPeriodicSubscriptionCheck()
                    } else {
                        mainViewModel.stopPeriodicSubscriptionCheck()
                    }
                }
                
                androidx.compose.runtime.CompositionLocalProvider(
                    com.moreplex.moreplexplus.core.i18n.LocalLocalizer provides localizer
                ) {
                // Wait until login state is known AND (for logged-in users) the subscription
                // check has resolved, so the start destination is computed once and the
                // NavHost isn't recreated mid-session (which caused the screen to load twice).
                val authResolved = isLoggedIn == false ||
                        (isLoggedIn == true && !subscriptionCheckState.isLoading)

                if (isLoggedIn != null && authResolved) {
                    val startDestination = when {
                        isLoggedIn != true -> Screen.Welcome.route
                        profileId != null && profileId?.isNotEmpty() == true -> Screen.Home.route
                        else -> Screen.BrowseProfiles.route
                    }

                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        // Key only on auth state: recreate the graph on login/logout,
                        // never on transient subscription/profile changes.
                        androidx.compose.runtime.key(isLoggedIn) {
                            val navController = rememberNavController()
                            
                            // Handle deep link navigation
                            LaunchedEffect(deepLinkData) {
                                deepLinkData?.let { (userId: String, key: String) ->
                                    // Convert userId from String to Int for navigation
                                    userId.toIntOrNull()?.let { userIdInt ->
                                        navController.navigate(
                                            Screen.EmailVerified.createRoute(userIdInt, key)
                                        )
                                    }
                                    deepLinkData = null // Clear after navigation
                                }
                            }
                            
                            NavGraph(
                                navController = navController,
                                startDestination = startDestination
                            )
                        }
                    }
                } else {
                    // Determining auth/subscription — show a loader instead of a premature screen
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        androidx.compose.foundation.layout.Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = androidx.compose.ui.Alignment.Center
                        ) {
                            com.moreplex.moreplexplus.presentation.components.ThreeDotsLoader(
                                dotSize = 10.dp,
                                dotColor = Color(0xFFE50914)
                            )
                        }
                    }
                }
                }
            }
        }
    }
    
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        // Deep link will be handled in setContent composition
    }
    
    private fun handleDeepLink(intent: Intent?): DeepLinkData? {
        val data = intent?.data
        if (data != null && data.scheme == "https" && data.host == "moreplex.com") {
            val path = data.pathSegments
            if (path.size >= 3 && path[0] == "verify-email") {
                val userId = path[1]
                val key = path[2]
                return DeepLinkData(userId, key)
            }
        }
        return null
    }
    
    private data class DeepLinkData(
        val userId: String,
        val key: String
    )
}