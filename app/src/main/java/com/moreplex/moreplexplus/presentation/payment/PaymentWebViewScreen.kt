package com.moreplex.moreplexplus.presentation.payment

import com.moreplex.moreplexplus.core.i18n.tr
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import com.moreplex.moreplexplus.presentation.components.ThreeDotsLoader
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentWebViewScreen(
    paymentUrl: String,
    onPaymentSuccess: (String) -> Unit,
    onPaymentCancelled: () -> Unit,
    onBackClick: () -> Unit,
    viewModel: PaymentWebViewViewModel = hiltViewModel()
) {
    var isLoading by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()
    
    // Get stored payment reference (like frontend's cookie approach)
    val paymentReference by viewModel.paymentReference.collectAsStateWithLifecycle(initialValue = null)
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        tr("complete_payment"),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Black
                )
            )
        },
        containerColor = Color.Black
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            AndroidView(
                factory = { context ->
                    WebView(context).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.loadWithOverviewMode = true
                        settings.useWideViewPort = true
                        settings.setSupportZoom(true)
                        settings.builtInZoomControls = true
                        settings.displayZoomControls = false
                        
                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                isLoading = false
                                
                                url?.let {
                                    when {
                                        it.contains("payment/success") || it.contains("moreplexplus://payment/success") -> {
                                            // Use stored payment reference (like frontend's cookie approach)
                                            val storedRef = paymentReference
                                            if (storedRef != null) {
                                                onPaymentSuccess(storedRef)
                                            } else {
                                            }
                                        }
                                        it.contains("payment/cancel") || it.contains("moreplexplus://payment/cancel") -> {
                                            onPaymentCancelled()
                                        }
                                    }
                                }
                            }
                            
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                url: String?
                            ): Boolean {
                                url?.let {
                                    when {
                                        it.contains("payment/success") || it.contains("moreplexplus://payment/success") -> {
                                            // Use stored payment reference (like frontend's cookie approach)
                                            val storedRef = paymentReference
                                            if (storedRef != null) {
                                                onPaymentSuccess(storedRef)
                                            } else {
                                            }
                                            return true
                                        }
                                        it.contains("payment/cancel") || it.contains("moreplexplus://payment/cancel") -> {
                                            onPaymentCancelled()
                                            return true
                                        }
                                    }
                                }
                                return false
                            }
                        }
                        
                        loadUrl(paymentUrl)
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
            
            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        ThreeDotsLoader(
                            dotSize = 12.dp,
                            dotColor = Color(0xFFE50914)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            tr("loading_payment_page"),
                            color = Color.White,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }
    }
}
