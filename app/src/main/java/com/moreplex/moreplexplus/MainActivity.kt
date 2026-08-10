package com.moreplex.moreplexplus

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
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

    private companion object {
        const val HOME_URL = "https://and.moreplex.com"
        const val SITE_HOST = "and.moreplex.com"

        // Purchase routes are blocked so the app can never reach a non-Play payment flow.
        val BLOCKED_PATHS = listOf(
            "/select-plan",
            "/my-profile/subscriptions",
            "/verify-payment"
        )
    }

    private lateinit var appUpdateManager: AppUpdateManager
    private lateinit var swipeRefreshLayout: SwipeRefreshLayout
    private lateinit var errorView: View
    private val updateRequestCode = 500
    private var loadFailed = false

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        
        appUpdateManager = AppUpdateManagerFactory.create(this)
        checkForAppUpdates()

        swipeRefreshLayout = findViewById(R.id.swipeRefreshLayout)
        errorView = findViewById(R.id.errorView)
        val rootLayout = findViewById<View>(R.id.rootLayout)
        val webView = findViewById<WebView>(R.id.webView)

        webView.setBackgroundColor(android.graphics.Color.BLACK)
        swipeRefreshLayout.setBackgroundColor(android.graphics.Color.BLACK)

        // Edge-to-edge is enforced with no opt-out from API 36
        ViewCompat.setOnApplyWindowInsetsListener(rootLayout) { view, windowInsets ->
            val bars = windowInsets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            view.updatePadding(
                left = bars.left,
                top = bars.top,
                right = bars.right,
                bottom = bars.bottom
            )
            WindowInsetsCompat.CONSUMED
        }

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            cacheMode = WebSettings.LOAD_DEFAULT
            useWideViewPort = true
            loadWithOverviewMode = true

            // No local file access: the app only loads a remote HTTPS site
            allowContentAccess = false
            allowFileAccess = false
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW

            // Identifies app traffic in backend/analytics logs
            userAgentString = "$userAgentString MoreplexAndroid/${BuildConfig.VERSION_NAME}"
        }
        
        // Handle back button. Stays disabled with no page history so the system keeps
        // ownership of back, preserving the predictive back animation.
        val backCallback = object : OnBackPressedCallback(false) {
            override fun handleOnBackPressed() {
                if (webView.canGoBack()) {
                    webView.goBack()
                } else {
                    isEnabled = false
                }
            }
        }
        onBackPressedDispatcher.addCallback(this, backCallback)

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView,
                request: WebResourceRequest
            ): Boolean {
                if (!request.isForMainFrame) return false
                if (!isAllowed(request.url)) {
                    onPurchaseFlowBlocked()
                    return true
                }
                return false
            }

            override fun doUpdateVisitedHistory(view: WebView, url: String, isReload: Boolean) {
                super.doUpdateVisitedHistory(view, url, isReload)
                backCallback.isEnabled = view.canGoBack()

                // shouldOverrideUrlLoading does not fire for the site's client-side
                // (History API) navigations, so blocked routes are caught here too.
                if (!isAllowed(Uri.parse(url))) {
                    view.stopLoading()
                    if (view.canGoBack()) view.goBack() else view.loadUrl(HOME_URL)
                    onPurchaseFlowBlocked()
                }
            }

            override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                loadFailed = false
            }

            override fun onPageFinished(view: WebView, url: String) {
                super.onPageFinished(view, url)
                swipeRefreshLayout.isRefreshing = false
                if (loadFailed) showError() else showContent()
            }

            override fun onReceivedError(
                view: WebView,
                request: WebResourceRequest,
                error: WebResourceError
            ) {
                super.onReceivedError(view, request, error)
                // Subresource failures shouldn't replace the whole page
                if (request.isForMainFrame) {
                    loadFailed = true
                    swipeRefreshLayout.isRefreshing = false
                    showError()
                }
            }
        }

        // The WebView can't render downloads, so hand them to the browser
        webView.setDownloadListener { url, _, _, _, _ ->
            openInBrowser(url)
        }

        errorView.findViewById<Button>(R.id.retryButton).setOnClickListener {
            showContent()
            webView.reload()
        }

        webView.loadUrl(HOME_URL)

        swipeRefreshLayout.setOnRefreshListener {
            webView.reload()
        }
    }

    /**
     * Allows navigation only within and.moreplex.com and outside the purchase routes.
     */
    private fun isAllowed(uri: Uri): Boolean {
        val host = uri.host ?: return false
        if (host != SITE_HOST && !host.endsWith(".$SITE_HOST")) return false
        val path = uri.path.orEmpty()
        return BLOCKED_PATHS.none { path.contains(it, ignoreCase = true) }
    }

    private fun onPurchaseFlowBlocked() {
        if (isFinishing || isDestroyed) return
        AlertDialog.Builder(this)
            .setMessage(R.string.purchase_unavailable_message)
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }

    private fun showError() {
        errorView.visibility = View.VISIBLE
        swipeRefreshLayout.visibility = View.GONE
    }

    private fun showContent() {
        errorView.visibility = View.GONE
        swipeRefreshLayout.visibility = View.VISIBLE
    }

    private fun openInBrowser(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            Toast.makeText(this, R.string.download_started, Toast.LENGTH_SHORT).show()
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, R.string.download_failed, Toast.LENGTH_SHORT).show()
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
            .setTitle(R.string.update_title)
            .setMessage(R.string.update_message)
            .setPositiveButton(R.string.update_action) { _, _ ->
                startFlexibleUpdate(appUpdateInfo)
            }
            .setNegativeButton(R.string.update_later, null)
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
            .setTitle(R.string.update_downloaded_title)
            .setMessage(R.string.update_downloaded_message)
            .setPositiveButton(R.string.update_install) { _, _ ->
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