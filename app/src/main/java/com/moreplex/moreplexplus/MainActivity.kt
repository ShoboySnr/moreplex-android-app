package com.moreplex.moreplexplus

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.install.InstallState
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var appUpdateManager: AppUpdateManager
    private val updateRequestCode = 500

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        
        // Initialize the app update manager
        appUpdateManager = AppUpdateManagerFactory.create(this)
        checkForAppUpdates()

        val swipeRefreshLayout = findViewById<SwipeRefreshLayout>(R.id.swipeRefreshLayout)
        val webView = findViewById<WebView>(R.id.webView)
        
        // Set background color to black
        webView.setBackgroundColor(android.graphics.Color.BLACK)
        swipeRefreshLayout.setBackgroundColor(android.graphics.Color.BLACK)

        // Basic WebView setup
        webView.settings.apply {
            // Enable JavaScript
            javaScriptEnabled = true
            
            // Enable DOM storage
            domStorageEnabled = true
            
            // Set cache mode
            cacheMode = WebSettings.LOAD_DEFAULT
            
            // Configure viewport
            useWideViewPort = true
            loadWithOverviewMode = true
            
            // Allow content access
            allowContentAccess = true
            allowFileAccess = true
            
            // Allow mixed content
            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
        }
        
        // Simple WebViewClient
        webView.webViewClient = WebViewClient()

        // Load the website
        webView.loadUrl("https://moreplex.com")

        // Handle back button
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (webView.canGoBack()) {
                    webView.goBack()
                } else {
                    finish()
                }
            }
        })

        // Setup pull-to-refresh
        swipeRefreshLayout.setOnRefreshListener {
            webView.reload()
            swipeRefreshLayout.isRefreshing = false
        }
    }
    
    /**
     * Checks for app updates using the Play Core library
     */
    private fun checkForAppUpdates() {
        val appUpdateInfoTask = appUpdateManager.appUpdateInfo
        
        appUpdateInfoTask.addOnSuccessListener { appUpdateInfo ->
            if (appUpdateInfo.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE
                && appUpdateInfo.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)) {
                // Show update dialog
                showUpdateDialog(appUpdateInfo)
            } else if (appUpdateInfo.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE
                && appUpdateInfo.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)) {
                // For immediate updates, start the update directly
                startImmediateUpdate(appUpdateInfo)
            }
        }
    }
    
    /**
     * Shows a dialog prompting the user to update the app
     */
    private fun showUpdateDialog(appUpdateInfo: AppUpdateInfo) {
        AlertDialog.Builder(this)
            .setTitle("Update Available")
            .setMessage("A new version of Moreplex Plus is available. Would you like to update now?")
            .setPositiveButton("Update") { _, _ ->
                startFlexibleUpdate(appUpdateInfo)
            }
            .setNegativeButton("Later", null)
            .setCancelable(true)
            .show()
    }
    
    /**
     * Starts a flexible update process
     */
    private fun startFlexibleUpdate(appUpdateInfo: AppUpdateInfo) {
        // Create a listener for install state updates
        val listener = InstallStateUpdatedListener { state ->
            if (state.installStatus() == InstallStatus.DOWNLOADED) {
                // Update has been downloaded, prompt user to complete installation
                showCompletionDialog()
            }
        }
        
        // Register the listener
        appUpdateManager.registerListener(listener)
        
        // Start the update
        lifecycleScope.launch {
            try {
                appUpdateManager.startUpdateFlowForResult(
                    appUpdateInfo,
                    AppUpdateType.FLEXIBLE,
                    this@MainActivity,
                    updateRequestCode
                )
            } catch (e: Exception) {
                // Handle any errors
            }
        }
    }
    
    /**
     * Starts an immediate update process
     */
    private fun startImmediateUpdate(appUpdateInfo: AppUpdateInfo) {
        lifecycleScope.launch {
            try {
                appUpdateManager.startUpdateFlowForResult(
                    appUpdateInfo,
                    AppUpdateType.IMMEDIATE,
                    this@MainActivity,
                    updateRequestCode
                )
            } catch (e: Exception) {
                // Handle any errors
            }
        }
    }
    
    /**
     * Shows a dialog prompting the user to complete the update installation
     */
    private fun showCompletionDialog() {
        AlertDialog.Builder(this)
            .setTitle("Update Downloaded")
            .setMessage("Update has been downloaded. Install now?")
            .setPositiveButton("Install") { _, _ ->
                appUpdateManager.completeUpdate()
            }
            .setCancelable(false)
            .show()
    }
    
    override fun onResume() {
        super.onResume()
        
        // Check if an update that was started has been downloaded
        appUpdateManager.appUpdateInfo.addOnSuccessListener { appUpdateInfo ->
            if (appUpdateInfo.installStatus() == InstallStatus.DOWNLOADED) {
                showCompletionDialog()
            } else if (appUpdateInfo.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS) {
                // If an in-app update is already running, resume the update
                try {
                    appUpdateManager.startUpdateFlowForResult(
                        appUpdateInfo,
                        AppUpdateType.IMMEDIATE,
                        this,
                        updateRequestCode
                    )
                } catch (e: Exception) {
                    // Handle any errors
                }
            }
        }
    }
    
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        
        if (requestCode == updateRequestCode) {
            if (resultCode != RESULT_OK) {
                // If the update is cancelled or fails, you can request to start the update again
                // or just log the event
            }
        }
    }
}