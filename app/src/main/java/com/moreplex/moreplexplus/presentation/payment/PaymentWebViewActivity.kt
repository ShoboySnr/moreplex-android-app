package com.moreplex.moreplexplus.presentation.payment

import android.annotation.SuppressLint
import android.os.Bundle
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.lifecycleScope
import com.moreplex.moreplexplus.core.i18n.tr
import com.moreplex.moreplexplus.data.remote.api.MoreplexApiService
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * WebView Activity for handling airtime/data payment (OPay).
 * Opens the OPay cashier page and polls the backend verify endpoint so completion
 * no longer depends on the browser redirect returning to the app.
 */
@AndroidEntryPoint
class PaymentWebViewActivity : ComponentActivity() {

    @Inject lateinit var api: MoreplexApiService

    companion object {
        const val EXTRA_PAYMENT_URL = "payment_url"
        const val EXTRA_TITLE = "title"
        const val EXTRA_REQUEST_ID = "request_id"
        const val EXTRA_VERIFY_TYPE = "verify_type"
        const val RESULT_SUCCESS = 1
        const val RESULT_FAILED = 2
        const val RESULT_CANCELLED = 3
    }

    @Volatile private var completed = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val paymentUrl = intent.getStringExtra(EXTRA_PAYMENT_URL) ?: run {
            finish()
            return
        }

        val title = intent.getStringExtra(EXTRA_TITLE) ?: "Payment"
        val requestId = intent.getStringExtra(EXTRA_REQUEST_ID)
        val verifyType = intent.getStringExtra(EXTRA_VERIFY_TYPE) ?: "airtime"

        if (!requestId.isNullOrBlank()) {
            startPolling(requestId, verifyType)
        }

        setContent {
            PaymentWebViewScreen(
                paymentUrl = paymentUrl,
                title = title,
                onClose = { finish() },
                onPaymentComplete = { success ->
                    if (success) finishWith(RESULT_SUCCESS)
                    else finishWith(RESULT_FAILED)
                }
            )
        }
    }

    /** Poll vtugate/{type}/verify/{requestId} until the backend confirms the payment. */
    private fun startPolling(requestId: String, verifyType: String) {
        lifecycleScope.launch {
            repeat(15) { // ~90s at 3s intervals
                if (completed || !isActive) return@launch
                delay(2000)
                if (completed || !isActive) return@launch
                try {
                    val ok = when (verifyType) {
                        "bill" -> {
                            val r = api.verifyBill(requestId)
                            // Check for vtpass_failed status - payment successful but delivery failed
                            if (r.body()?.data?.status == "vtpass_failed") {
                                finishWith(RESULT_FAILED)
                                return@launch
                            }
                            r.isSuccessful && r.body()?.success == true
                        }
                        "data" -> {
                            val r = api.verifyData(requestId)
                            // Check for vtpass_failed status - payment successful but delivery failed
                            if (r.body()?.data?.status == "vtpass_failed") {
                                finishWith(RESULT_FAILED)
                                return@launch
                            }
                            r.isSuccessful && r.body()?.success == true
                        }
                        "device_slot" -> {
                            val r = api.verifyDeviceSlot(requestId)
                            r.isSuccessful && r.body()?.success == true
                        }
                        "device_change" -> {
                            val r = api.verifyDeviceChange(requestId)
                            r.isSuccessful && r.body()?.success == true
                        }
                        else -> {
                            val r = api.verifyAirtime(requestId)
                            // Check for vtpass_failed status - payment successful but delivery failed
                            if (r.body()?.data?.status == "vtpass_failed") {
                                finishWith(RESULT_FAILED)
                                return@launch
                            }
                            r.isSuccessful && r.body()?.success == true
                        }
                    }
                    if (ok) {
                        finishWith(RESULT_SUCCESS)
                        return@launch
                    }
                } catch (_: Exception) {
                    // ignore and keep polling
                }
            }
        }
    }

    private fun finishWith(result: Int) {
        if (completed) return
        completed = true
        setResult(result)
        finish()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentWebViewScreen(
    paymentUrl: String,
    title: String,
    onClose: () -> Unit,
    onPaymentComplete: (Boolean) -> Unit
) {
    var isLoading by remember { mutableStateOf(true) }
    var currentUrl by remember { mutableStateOf(paymentUrl) }
    var webView by remember { mutableStateOf<WebView?>(null) }
    var canGoBack by remember { mutableStateOf(false) }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Text(
                        title, 
                        fontSize = 18.sp, 
                        fontWeight = FontWeight.Bold
                    ) 
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (canGoBack && webView?.canGoBack() == true) {
                            webView?.goBack()
                        } else {
                            onClose()
                        }
                    }) {
                        Icon(
                            if (canGoBack) Icons.Default.ArrowBack else Icons.Default.Close,
                            contentDescription = if (canGoBack) tr("back") else tr("close"),
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Black,
                    titleContentColor = Color.White
                )
            )
        },
        containerColor = Color(0xFF0A0A0A)
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            PaymentWebView(
                url = paymentUrl,
                onLoadingChanged = { loading -> isLoading = loading },
                onUrlChanged = { url -> currentUrl = url },
                onPaymentComplete = onPaymentComplete,
                onWebViewCreated = { wv -> webView = wv },
                onCanGoBackChanged = { canBack -> canGoBack = canBack }
            )
            
            // Loading indicator
            if (isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        CircularProgressIndicator(
                            color = Color(0xFFE50914),
                            strokeWidth = 3.dp
                        )
                        Text(
                            tr("loading_payment"),
                            color = Color.White,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun PaymentWebView(
    url: String,
    onLoadingChanged: (Boolean) -> Unit,
    onUrlChanged: (String) -> Unit,
    onPaymentComplete: (Boolean) -> Unit,
    onWebViewCreated: (WebView) -> Unit,
    onCanGoBackChanged: (Boolean) -> Unit
) {
    AndroidView(
        factory = { context ->
            WebView(context).apply {
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    loadWithOverviewMode = true
                    useWideViewPort = true
                    builtInZoomControls = false
                    displayZoomControls = false
                }
                
                webViewClient = object : WebViewClient() {
                    override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                        super.onPageStarted(view, url, favicon)
                        onLoadingChanged(true)
                        url?.let { onUrlChanged(it) }
                        view?.let { onCanGoBackChanged(it.canGoBack()) }
                    }
                    
                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        onLoadingChanged(false)
                        view?.let { onCanGoBackChanged(it.canGoBack()) }
                        
                        // Check if payment was successful or failed based on URL
                        url?.let { currentUrl ->
                            // Success is confirmed by polling the verify endpoint (see the
                            // Activity), not by the redirect URL — the OPay return URL is itself
                            // the verify endpoint and may still be pending when it loads.
                            when {
                                currentUrl.contains("failed", ignoreCase = true) ||
                                currentUrl.contains("cancelled", ignoreCase = true) ||
                                currentUrl.contains("error", ignoreCase = true) -> {
                                    onPaymentComplete(false)
                                }
                            }
                        }
                    }
                    
                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): Boolean {
                        request?.url?.toString()?.let { url ->
                            onUrlChanged(url)
                        }
                        return false
                    }
                }
                
                onWebViewCreated(this)
                loadUrl(url)
            }
        },
        modifier = Modifier.fillMaxSize()
    )
}
