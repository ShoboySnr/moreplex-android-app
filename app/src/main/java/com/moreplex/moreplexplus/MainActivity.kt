package com.moreplex.moreplexplus

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        enableEdgeToEdge()
        WindowCompat.setDecorFitsSystemWindows(window, false)
        
        setContent {
            MoreplexPlusTheme {
                val systemUiController = rememberSystemUiController()
                systemUiController.setSystemBarsColor(
                    color = Color.Black,
                    darkIcons = false
                )
                
                val isLoggedIn by preferencesManager.isLoggedIn.collectAsState(initial = null)
                val profileId by preferencesManager.profileId.collectAsState(initial = null)
                
                // Only show content when login state is determined
                if (isLoggedIn != null) {
                    // Determine start destination based on login and profile state
                    val startDestination = when {
                        isLoggedIn != true -> Screen.Welcome.route  // Show Welcome screen first
                        profileId != null && profileId?.isNotEmpty() == true -> Screen.Home.route
                        else -> Screen.BrowseProfiles.route
                    }
                    
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        // Use key to restart NavHost when login or profile state changes
                        androidx.compose.runtime.key(isLoggedIn to profileId) {
                            val navController = rememberNavController()
                            NavGraph(
                                navController = navController,
                                startDestination = startDestination
                            )
                        }
                    }
                }
            }
        }
    }
}