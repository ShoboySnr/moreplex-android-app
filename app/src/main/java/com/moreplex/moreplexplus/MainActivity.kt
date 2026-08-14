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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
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

    private var pendingDeepLink by mutableStateOf<DeepLinkData?>(null)

    private val requestNotificationPermission =
        registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { /* no-op */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        WindowCompat.setDecorFitsSystemWindows(window, false)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                != android.content.pm.PackageManager.PERMISSION_GRANTED
            ) {
                requestNotificationPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        
        pendingDeepLink = handleDeepLink(intent)

        setContent {


            MoreplexPlusTheme {
                val systemUiController = rememberSystemUiController()
                systemUiController.setSystemBarsColor(
                    color = Color.Black,
                    darkIcons = false
                )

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
                
                LaunchedEffect(isLoggedIn) {
                    if (isLoggedIn == true) {
                        mainViewModel.checkSubscriptionStatus()
                        mainViewModel.startPeriodicSubscriptionCheck()
                    } else {
                        mainViewModel.stopPeriodicSubscriptionCheck()
                    }
                }

                // Re-check subscription each time the app returns to the foreground (skipping the
                // first resume, already covered above) so expiration is caught promptly.
                val lifecycleOwner = LocalLifecycleOwner.current
                var firstResume by remember { mutableStateOf(true) }
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            if (firstResume) firstResume = false
                            else if (isLoggedIn == true) mainViewModel.refreshSubscriptionSilently()
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }
                
                androidx.compose.runtime.CompositionLocalProvider(
                    com.moreplex.moreplexplus.core.i18n.LocalLocalizer provides localizer
                ) {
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
                        androidx.compose.runtime.key(isLoggedIn) {
                            val navController = rememberNavController()
                            
                            // Handle verify-email deep link navigation
                            LaunchedEffect(pendingDeepLink) {
                                pendingDeepLink?.let { (userId: String, key: String) ->
                                    userId.toIntOrNull()?.let { userIdInt ->
                                        navController.navigate(
                                            Screen.EmailVerified.createRoute(userIdInt, key)
                                        )
                                    }
                                    pendingDeepLink = null // Clear after navigation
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

        pendingDeepLink = handleDeepLink(intent)
    }

    private fun handleDeepLink(intent: Intent?): DeepLinkData? {
        val data = intent?.data ?: return null
        val host = data.host ?: return null
        val isMoreplexHost = host.endsWith("moreplextv.com") || host.endsWith("moreplex.com")
        if (data.scheme != "https" || !isMoreplexHost) return null
        if (data.path?.startsWith("/verify-email") != true) return null

        val queryId = data.getQueryParameter("id")
        val queryKey = data.getQueryParameter("key")
        if (!queryId.isNullOrBlank() && !queryKey.isNullOrBlank()) {
            return DeepLinkData(queryId, queryKey)
        }

        val path = data.pathSegments
        if (path.size >= 3 && path[0] == "verify-email") {
            return DeepLinkData(path[1], path[2])
        }
        return null
    }
    
    private data class DeepLinkData(
        val userId: String,
        val key: String
    )
}