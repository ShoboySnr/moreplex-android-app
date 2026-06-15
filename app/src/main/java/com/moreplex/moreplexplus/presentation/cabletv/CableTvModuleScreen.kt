package com.moreplex.moreplexplus.presentation.cabletv

import android.app.Activity
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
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
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.hilt.navigation.compose.hiltViewModel
import com.moreplex.moreplexplus.core.i18n.tr
import com.moreplex.moreplexplus.data.remote.dto.vtpass.CablePlan
import com.moreplex.moreplexplus.presentation.payment.OPayPaymentActivity
import com.moreplex.moreplexplus.presentation.payment.PaymentMethodPickerSheet
import com.moreplex.moreplexplus.presentation.payment.PaymentWebViewActivity
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CableTvModuleScreen(
    onBackToDashboard: () -> Unit = {},
    viewModel: CableTvViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()

    var selectedServiceId by remember { mutableStateOf(0) }
    var phone by remember { mutableStateOf("") }
    var smartcard by remember { mutableStateOf("") }
    var selectedPlan by remember { mutableStateOf<CablePlan?>(null) }

    val selectedService = uiState.services.firstOrNull { it.serviceId == selectedServiceId }
    val title = "Cable TV"

    // Verify the smartcard once provider + phone + smartcard are entered.
    LaunchedEffect(selectedServiceId, phone, smartcard) {
        viewModel.clearVerification()
        selectedPlan = null
        if (selectedService != null && phone.length == 11 && smartcard.length >= 10) {
            delay(400)
            viewModel.verifySmartcard(selectedService.serviceId, phone, smartcard)
        }
    }

    val oPayLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        viewModel.clearOPayLaunchParams()
        if (result.resultCode == Activity.RESULT_OK) {
            android.widget.Toast.makeText(context, "Cable TV subscription successful", android.widget.Toast.LENGTH_LONG).show()
            smartcard = ""; selectedPlan = null
        }
    }

    LaunchedEffect(uiState.oPayLaunchParams) {
        val params = uiState.oPayLaunchParams ?: return@LaunchedEffect
        val intent = Intent(context, OPayPaymentActivity::class.java).apply {
            putExtra(OPayPaymentActivity.EXTRA_REFERENCE,    params.reference)
            putExtra(OPayPaymentActivity.EXTRA_AMOUNT_KOBO,  params.amountKobo)
            putExtra(OPayPaymentActivity.EXTRA_PRODUCT_NAME, params.productName)
            putExtra(OPayPaymentActivity.EXTRA_USER_ID,      params.userId)
            putExtra(OPayPaymentActivity.EXTRA_USER_NAME,    params.userName)
            putExtra(OPayPaymentActivity.EXTRA_USER_PHONE,   params.userPhone)
            putExtra(OPayPaymentActivity.EXTRA_USER_EMAIL,   params.userEmail)
        }
        oPayLauncher.launch(intent)
    }

    // Crypto (NOWPayments) WebView launcher — polls verify, delivers on settlement.
    val cryptoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        viewModel.clearCryptoInvoiceUrl()
        if (result.resultCode == PaymentWebViewActivity.RESULT_SUCCESS) {
            android.widget.Toast.makeText(context, "Cable TV subscription successful", android.widget.Toast.LENGTH_LONG).show()
            smartcard = ""; selectedPlan = null
        }
    }

    LaunchedEffect(uiState.cryptoInvoiceUrl) {
        val url = uiState.cryptoInvoiceUrl ?: return@LaunchedEffect
        val intent = Intent(context, PaymentWebViewActivity::class.java).apply {
            putExtra(PaymentWebViewActivity.EXTRA_PAYMENT_URL, url)
            putExtra(PaymentWebViewActivity.EXTRA_TITLE, title)
            putExtra(PaymentWebViewActivity.EXTRA_REQUEST_ID, uiState.requestId)
            putExtra(PaymentWebViewActivity.EXTRA_VERIFY_TYPE, "bill")
        }
        cryptoLauncher.launch(intent)
    }

    if (uiState.showMethodPicker) {
        PaymentMethodPickerSheet(
            methods = uiState.methods,
            price = uiState.pendingAmount,
            country = uiState.userCountry,
            onSelect = { viewModel.payWith(it) },
            onDismiss = { viewModel.dismissMethodPicker() }
        )
    }

    LaunchedEffect(uiState.purchaseError) {
        uiState.purchaseError?.let {
            android.widget.Toast.makeText(context, it, android.widget.Toast.LENGTH_LONG).show()
            viewModel.clearPurchaseError()
        }
    }

    Scaffold(
        // Hosted in MainScreen's Scaffold, which consumes the status-bar inset for non-tab
        // screens — so windowInsets-based padding here resolves to 0. Read the RAW status-bar
        // height (asPaddingValues bypasses inset consumption) and pad it ourselves, else the
        // bar draws under the status bar and the title/back arrow get cut off.
        modifier = Modifier.padding(WindowInsets.statusBars.asPaddingValues()),
        topBar = {
            TopAppBar(
                title = { Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBackToDashboard) {
                        Icon(Icons.Default.ArrowBack, tr("back"), tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Black, titleContentColor = Color.White),
                windowInsets = WindowInsets(0, 0, 0, 0)
            )
        },
        containerColor = Color(0xFF0A0A0A),
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp)
        ) {
            // Provider dropdown
            TvSectionLabel("Provider")
            var providerExpanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(expanded = providerExpanded, onExpandedChange = { providerExpanded = it }) {
                OutlinedTextField(
                    value = selectedService?.label ?: "Select provider (DStv, GOtv, Startimes)",
                    onValueChange = {},
                    readOnly = true,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = providerExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                    colors = tvFieldColors(),
                    shape = RoundedCornerShape(10.dp)
                )
                ExposedDropdownMenu(expanded = providerExpanded, onDismissRequest = { providerExpanded = false }, modifier = Modifier.background(Color(0xFF1A1A1A))) {
                    uiState.services.forEach { service ->
                        DropdownMenuItem(
                            text = { Text(service.label, color = Color.White) },
                            onClick = { selectedServiceId = service.serviceId; providerExpanded = false }
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            TvSectionLabel(tr("phone_number"))
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it.filter { c -> c.isDigit() }.take(11) },
                placeholder = { Text("08012345678", color = Color.Gray, fontSize = 14.sp) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = tvFieldColors(),
                shape = RoundedCornerShape(10.dp)
            )

            Spacer(Modifier.height(16.dp))

            TvSectionLabel("Smartcard / IUC Number")
            OutlinedTextField(
                value = smartcard,
                onValueChange = { smartcard = it.filter { c -> c.isDigit() }.take(12) },
                placeholder = { Text("Enter smartcard number", color = Color.Gray, fontSize = 14.sp) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                trailingIcon = {
                    if (uiState.isVerifying) CircularProgressIndicator(color = Color(0xFFE50914), modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    else if (uiState.smartcardName != null) Icon(Icons.Default.CheckCircle, null, tint = Color(0xFF10B981))
                },
                modifier = Modifier.fillMaxWidth(),
                colors = tvFieldColors(),
                shape = RoundedCornerShape(10.dp)
            )
            uiState.smartcardName?.let {
                Text(it, fontSize = 13.sp, color = Color(0xFF10B981), modifier = Modifier.padding(top = 6.dp))
            }
            uiState.verifyError?.let {
                Text(it, fontSize = 13.sp, color = Color(0xFFDC2626), modifier = Modifier.padding(top = 6.dp))
            }

            // Plan dropdown (after verification)
            if (uiState.cablePlans.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                TvSectionLabel("Plan / Bouquet")
                var planExpanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(expanded = planExpanded, onExpandedChange = { planExpanded = it }) {
                    OutlinedTextField(
                        value = selectedPlan?.let { "${it.name} - ₦${it.price ?: 0}" } ?: "Select plan",
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = planExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(),
                        colors = tvFieldColors(),
                        shape = RoundedCornerShape(10.dp)
                    )
                    ExposedDropdownMenu(expanded = planExpanded, onDismissRequest = { planExpanded = false }, modifier = Modifier.background(Color(0xFF1A1A1A)).heightIn(max = 360.dp)) {
                        uiState.cablePlans.forEach { plan ->
                            DropdownMenuItem(
                                text = { Text("${plan.name} - ₦${plan.price ?: 0}", color = Color.White, fontSize = 14.sp) },
                                onClick = { selectedPlan = plan; planExpanded = false }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            val ready = selectedService != null && uiState.smartcardName != null && selectedPlan != null && phone.length == 11
            Button(
                onClick = {
                    val s = selectedService ?: return@Button
                    val p = selectedPlan ?: return@Button
                    viewModel.purchase(s.serviceId, smartcard, phone, p)
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE50914), disabledContainerColor = Color(0xFF333333)),
                shape = RoundedCornerShape(10.dp),
                enabled = !uiState.isPurchasing && ready
            ) {
                if (uiState.isPurchasing) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                else Text("Pay Now", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun TvSectionLabel(text: String) {
    Text(text, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Color(0xFF9CA3AF),
        modifier = Modifier.padding(bottom = 8.dp))
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun tvFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Color(0xFFE50914),
    unfocusedBorderColor = Color(0xFF333333),
    focusedContainerColor = Color(0xFF1A1A1A),
    unfocusedContainerColor = Color(0xFF1A1A1A),
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    cursorColor = Color(0xFFE50914)
)
