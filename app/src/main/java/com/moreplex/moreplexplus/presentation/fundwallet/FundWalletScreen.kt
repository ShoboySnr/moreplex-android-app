package com.moreplex.moreplexplus.presentation.fundwallet

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.moreplex.moreplexplus.core.i18n.tr
import com.moreplex.moreplexplus.presentation.payment.MobileMoneyModal
import com.moreplex.moreplexplus.presentation.payment.OPayPaymentActivity
import com.moreplex.moreplexplus.presentation.payment.PaymentMethodPickerSheet
import com.moreplex.moreplexplus.presentation.payment.PaymentWebViewActivity
import com.moreplex.moreplexplus.presentation.components.VtuSuccessOverlay
import com.moreplex.moreplexplus.presentation.components.VtuSuccessDetail

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FundWalletScreen(
    onNavigateBack: () -> Unit,
    onViewHistory: () -> Unit = {},
    viewModel: FundWalletViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    var amount by remember { mutableStateOf("") }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val oPayLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        viewModel.clearOPayLaunchParams()
        if (result.resultCode == OPayPaymentActivity.RESULT_SUCCESS) {
            viewModel.verifyAndCredit()
            amount = ""
        }
    }

    val cryptoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        viewModel.clearCryptoInvoiceUrl()
        if (result.resultCode == PaymentWebViewActivity.RESULT_SUCCESS) {
            viewModel.verifyAndCredit()
            amount = ""
        }
    }

    // Launch OPay payment
    LaunchedEffect(uiState.oPayLaunchParams) {
        val params = uiState.oPayLaunchParams ?: return@LaunchedEffect
        val intent = Intent(context, OPayPaymentActivity::class.java).apply {
            putExtra(OPayPaymentActivity.EXTRA_REFERENCE, params.reference)
            putExtra(OPayPaymentActivity.EXTRA_AMOUNT_KOBO, params.amountKobo)
            putExtra(OPayPaymentActivity.EXTRA_PRODUCT_NAME, params.productName)
            putExtra(OPayPaymentActivity.EXTRA_USER_ID, params.userId)
            putExtra(OPayPaymentActivity.EXTRA_USER_NAME, params.userName)
            putExtra(OPayPaymentActivity.EXTRA_USER_PHONE, params.userPhone)
            putExtra(OPayPaymentActivity.EXTRA_USER_EMAIL, params.userEmail)
        }
        oPayLauncher.launch(intent)
    }

    // Launch crypto payment
    val fundWalletTitle = tr("fund_wallet")
    LaunchedEffect(uiState.cryptoInvoiceUrl) {
        val url = uiState.cryptoInvoiceUrl ?: return@LaunchedEffect
        val intent = Intent(context, PaymentWebViewActivity::class.java).apply {
            putExtra(PaymentWebViewActivity.EXTRA_PAYMENT_URL, url)
            putExtra(PaymentWebViewActivity.EXTRA_TITLE, fundWalletTitle)
        }
        cryptoLauncher.launch(intent)
    }

    if (uiState.credited) {
        val amt = "₦${String.format("%.2f", uiState.pendingAmount)}"
        VtuSuccessOverlay(
            amount = amt,
            details = listOf(
                VtuSuccessDetail(tr("amount"), amt),
                VtuSuccessDetail(tr("transaction_number"), uiState.fundedReference),
                VtuSuccessDetail(tr("status"), if (uiState.creditPending) tr("pending") else tr("completed"))
            ),
            onDone = {
                viewModel.clearCredit()
                onNavigateBack()
            }
        )
        return
    }

    if (uiState.showMobileMoneyModal) {
        MobileMoneyModal(
            title = tr("fund_wallet"),
            subtitle = "₦${String.format("%.2f", uiState.pendingAmount)}",
            providers = uiState.mobileMoneyProviders,
            status = uiState.mobileMoneyStatus,
            message = uiState.mobileMoneyMessage,
            onSubmit = { phone, provider -> viewModel.submitMobileMoney(phone, provider) },
            onDismiss = { viewModel.dismissMobileMoney() }
        )
    }

    uiState.error?.let { error ->
        AlertDialog(
            onDismissRequest = { viewModel.clearError() },
            title = { Text(tr("error")) },
            text = { Text(tr(error)) },
            confirmButton = {
                TextButton(onClick = { viewModel.clearError() }) {
                    Text(tr("ok"))
                }
            }
        )
    }

    Scaffold(
        modifier = Modifier.padding(WindowInsets.statusBars.asPaddingValues()),
        topBar = {
            TopAppBar(
                title = { Text(tr("fund_wallet"), fontSize = 18.sp, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, null, tint = Color.White)
                    }
                },
                actions = {
                    TextButton(onClick = onViewHistory) {
                        Text(tr("history"), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Black,
                    titleContentColor = Color.White
                ),
                windowInsets = WindowInsets(0, 0, 0, 0)
            )
        },
        containerColor = Color.Black,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = tr("enter_amount"),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White
                )

                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it.filter { c -> c.isDigit() } },
                    label = { Text(tr("amount"), fontSize = 13.sp) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp),
                    enabled = !uiState.isLoading && !uiState.isVerifying
                )

                Button(
                    onClick = {
                        amount.toDoubleOrNull()?.let { viewModel.initiatePayment(it) }
                    },
                    enabled = !uiState.isLoading && !uiState.isVerifying &&
                              amount.isNotEmpty() && amount.toDoubleOrNull() != null && amount.toDouble() > 0,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE50914)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    if (uiState.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(tr("continue"), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                }
                
                // Transaction Summary
                if (amount.isNotEmpty() && amount.toDoubleOrNull() != null && amount.toDouble() > 0) {
                    Spacer(Modifier.height(20.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                tr("transaction_summary"),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(bottom = 10.dp)
                            )
                            SummaryRow(tr("amount"), "₦${String.format("%,.2f", amount.toDouble())}")
                            SummaryRow(tr("service"), tr("fund_wallet"))
                        }
                    }
                }
            }

            // Verifying overlay
            if (uiState.isVerifying) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A))
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            CircularProgressIndicator(color = Color(0xFFE50914))
                            Text(
                                tr("processing"),
                                color = Color.White,
                                fontSize = 16.sp
                            )
                        }
                    }
                }
            }
        }
    }

    // Payment method picker
    if (uiState.showMethodPicker) {
        PaymentMethodPickerSheet(
            methods = uiState.methods,
            price = uiState.pendingAmount,
            country = uiState.userCountry,
            onSelect = { method -> viewModel.payWith(method) },
            onDismiss = { viewModel.dismissMethodPicker() }
        )
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 13.sp, color = Color.Gray)
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Color.White)
    }
}
