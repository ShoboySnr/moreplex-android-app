package com.moreplex.moreplexplus.presentation.electricity

import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.ui.text.style.TextOverflow
import com.moreplex.moreplexplus.core.i18n.tr
import com.moreplex.moreplexplus.presentation.payment.OPayPaymentActivity
import com.moreplex.moreplexplus.presentation.payment.MobileMoneyModal
import com.moreplex.moreplexplus.presentation.payment.PaymentMethodPickerSheet
import com.moreplex.moreplexplus.presentation.payment.PaymentWebViewActivity
import com.moreplex.moreplexplus.presentation.components.VtuProcessingOverlay
import com.moreplex.moreplexplus.presentation.components.VtuErrorOverlay
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ElectricityModuleScreen(
    onBackToDashboard: () -> Unit = {},
    onViewHistory: () -> Unit = {},
    viewModel: ElectricityViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val checkout by viewModel.checkout.collectAsStateWithLifecycle()
    val beneficiaries by viewModel.beneficiaries.collectAsStateWithLifecycle()

    var selectedDiscoId by remember { mutableStateOf(0) }
    var meterNo by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var token by remember { mutableStateOf<String?>(null) }
    var saveBeneficiary by remember { mutableStateOf(false) }

    val selectedDisco = uiState.discos.firstOrNull { it.serviceId == selectedDiscoId }

    val title = tr("electricity").let { if (it == "electricity") "Electricity" else it }

    // Auto-verify the meter once a plausible number has been entered.
    LaunchedEffect(selectedDiscoId, meterNo) {
        viewModel.clearVerification()
        if (selectedDisco != null && meterNo.length >= 11) {
            delay(400)
            viewModel.verifyMeter(selectedDisco.serviceId, selectedDisco.disco, meterNo)
        }
    }

    val oPayLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        viewModel.clearOPayLaunchParams()
        if (result.resultCode == Activity.RESULT_OK) {
            val rid = checkout.requestId
            if (rid != null) {
                viewModel.verifyAndDeliver()
            }
        }
    }

    LaunchedEffect(checkout.oPayLaunchParams) {
        val params = checkout.oPayLaunchParams ?: return@LaunchedEffect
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

    val cryptoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        viewModel.clearCryptoInvoiceUrl()
        if (result.resultCode == PaymentWebViewActivity.RESULT_SUCCESS) {
            viewModel.verifyAndDeliver()
        }
    }

    LaunchedEffect(checkout.cryptoInvoiceUrl) {
        val url = checkout.cryptoInvoiceUrl ?: return@LaunchedEffect
        val intent = Intent(context, PaymentWebViewActivity::class.java).apply {
            putExtra(PaymentWebViewActivity.EXTRA_PAYMENT_URL, url)
            putExtra(PaymentWebViewActivity.EXTRA_TITLE, title)
            putExtra(PaymentWebViewActivity.EXTRA_REQUEST_ID, checkout.requestId)
            putExtra(PaymentWebViewActivity.EXTRA_VERIFY_TYPE, "bill")
        }
        cryptoLauncher.launch(intent)
    }

    if (checkout.showMethodPicker) {
        PaymentMethodPickerSheet(
            methods = checkout.methods,
            price = checkout.pendingAmount,
            country = checkout.userCountry,
            walletEnabled = true,
            onSelect = { viewModel.payWith(it) },
            onDismiss = { viewModel.dismissMethodPicker() }
        )
    }

    if (checkout.showMobileMoneyModal) {
        MobileMoneyModal(
            title = tr("electricity"),
            subtitle = "₦${String.format("%.2f", checkout.pendingAmount)}",
            providers = checkout.mobileMoneyProviders,
            status = checkout.mobileMoneyStatus,
            message = checkout.mobileMoneyMessage,
            onSubmit = { phone, provider -> viewModel.submitMobileMoney(phone, provider) },
            onDismiss = { viewModel.dismissMobileMoney() }
        )
    }

    val purchaseErrorMsg = checkout.error?.let { tr(it) }
    LaunchedEffect(purchaseErrorMsg) {
        purchaseErrorMsg?.let {
            android.widget.Toast.makeText(context, it, android.widget.Toast.LENGTH_LONG).show()
            viewModel.clearError()
        }
    }

    // After payment: confirm delivery (poll verify), then show the token.
    if (checkout.isDelivering) {
        VtuProcessingOverlay(tr("completing_purchase"))
        return
    }
    checkout.deliveryError?.let { error ->
        VtuErrorOverlay(
            message = tr(error),
            onDone = { viewModel.clearDelivery(); onBackToDashboard() }
        )
        return
    }
    LaunchedEffect(checkout.delivered) {
        if (checkout.delivered && checkout.requestId != null) {
            val rid = checkout.requestId
            scope.launch {
                token = rid?.let { viewModel.fetchToken(it) }
                if (token != null) {
                    meterNo = ""; amount = ""
                }
            }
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
                actions = {
                    TextButton(onClick = onViewHistory) {
                        Text(tr("history"), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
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
            // Disco dropdown
            SectionLabel(tr("provider"))
            var discoExpanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(expanded = discoExpanded, onExpandedChange = { discoExpanded = it }) {
                OutlinedTextField(
                    value = selectedDisco?.label ?: tr("select_provider"),
                    onValueChange = {},
                    readOnly = true,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = discoExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                    colors = billFieldColors(),
                    shape = RoundedCornerShape(10.dp)
                )
                ExposedDropdownMenu(expanded = discoExpanded, onDismissRequest = { discoExpanded = false }, modifier = Modifier.background(Color(0xFF1A1A1A))) {
                    uiState.discos.forEach { disco ->
                        DropdownMenuItem(
                            text = { Text(disco.label, color = Color.White) },
                            onClick = { selectedDiscoId = disco.serviceId; discoExpanded = false }
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Meter number
            SectionLabel(tr("meter_number"))
            OutlinedTextField(
                value = meterNo,
                onValueChange = { meterNo = it.filter { c -> c.isDigit() }.take(13) },
                placeholder = { Text(tr("enter_meter_number"), color = Color.Gray, fontSize = 14.sp) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                trailingIcon = {
                    if (uiState.isVerifying) CircularProgressIndicator(color = Color(0xFFE50914), modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    else if (uiState.meterName != null) Icon(Icons.Default.CheckCircle, null, tint = Color(0xFF10B981))
                },
                modifier = Modifier.fillMaxWidth(),
                colors = billFieldColors(),
                shape = RoundedCornerShape(10.dp)
            )
            uiState.meterName?.let {
                Text(it, fontSize = 13.sp, color = Color(0xFF10B981), modifier = Modifier.padding(top = 6.dp))
            }
            uiState.verifyError?.let {
                Text(tr(it), fontSize = 13.sp, color = Color(0xFFDC2626), modifier = Modifier.padding(top = 6.dp))
            }

            com.moreplex.moreplexplus.presentation.components.BeneficiarySelector(
                beneficiaries = beneficiaries,
                onOpen = { viewModel.loadBeneficiaries("electricity") },
                onSelect = { b ->
                    meterNo = b.identifier
                    b.provider?.let { p -> uiState.discos.firstOrNull { it.disco == p }?.let { selectedDiscoId = it.serviceId } }
                },
                modifier = Modifier.align(Alignment.End)
            )

            Spacer(Modifier.height(16.dp))

            // Amount
            SectionLabel(tr("amount"))
            OutlinedTextField(
                value = amount,
                onValueChange = { amount = it.filter { c -> c.isDigit() } },
                placeholder = { Text(tr("enter_amount"), color = Color.Gray, fontSize = 14.sp) },
                prefix = { Text("₦", color = Color.White, fontSize = 14.sp) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = billFieldColors(),
                shape = RoundedCornerShape(10.dp)
            )

            Spacer(Modifier.height(16.dp))

            // Phone
            SectionLabel(tr("phone_number"))
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it.filter { c -> c.isDigit() }.take(11) },
                placeholder = { Text("08012345678", color = Color.Gray, fontSize = 14.sp) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = billFieldColors(),
                shape = RoundedCornerShape(10.dp)
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
            ) {
                Text("Save beneficiary", color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f))
                Switch(
                    checked = saveBeneficiary,
                    onCheckedChange = { saveBeneficiary = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Color(0xFFE50914))
                )
            }

            Spacer(Modifier.height(24.dp))

            val amt = amount.toIntOrNull() ?: 0
            val ready = selectedDisco != null && uiState.meterName != null && amt >= 100 && phone.length == 11
            Button(
                onClick = {
                    val d = selectedDisco ?: return@Button
                    viewModel.purchase(d.serviceId, d.disco, meterNo, amt, phone, saveBeneficiary)
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE50914), disabledContainerColor = Color(0xFF333333)),
                shape = RoundedCornerShape(10.dp),
                enabled = !checkout.isProcessing && ready
            ) {
                if (checkout.isProcessing) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                else Text(tr("pay_now"), fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }

            if (ready) {
                Spacer(Modifier.height(20.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(tr("transaction_summary"), fontSize = 13.sp, fontWeight = FontWeight.Bold,
                            color = Color.White, modifier = Modifier.padding(bottom = 10.dp))
                        ElectricitySummaryRow(tr("provider"), selectedDisco?.label ?: "")
                        ElectricitySummaryRow(tr("meter_number"), meterNo)
                        uiState.meterName?.let {
                            ElectricitySummaryRow(tr("customer_name"), it)
                        }
                        ElectricitySummaryRow(tr("phone_number"), phone)
                        ElectricitySummaryRow(tr("amount"), "₦${String.format("%,d", amt)}")
                    }
                }
            }
        }
    }


    checkout.detailTransaction?.let { tx ->
        com.moreplex.moreplexplus.presentation.transactions.TransactionDetailSheet(tx) {
            token = null; viewModel.clearDelivery(); onBackToDashboard()
        }
    }
    if (token != null && checkout.detailTransaction == null) {
        AlertDialog(
            onDismissRequest = { token = null },
            confirmButton = { TextButton(onClick = { token = null }) { Text(tr("done"), color = Color(0xFFE50914)) } },
            title = { Text(tr("purchase_successful"), color = Color.White) },
            text = {
                Column {
                    Text(tr("your_meter_token"), color = Color.Gray, fontSize = 13.sp)
                    Spacer(Modifier.height(6.dp))
                    Text(token ?: "", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            },
            containerColor = Color(0xFF1A1A1A)
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Color(0xFF9CA3AF),
        modifier = Modifier.padding(bottom = 8.dp))
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun billFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Color(0xFFE50914),
    unfocusedBorderColor = Color(0xFF333333),
    focusedContainerColor = Color(0xFF1A1A1A),
    unfocusedContainerColor = Color(0xFF1A1A1A),
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    cursorColor = Color(0xFFE50914)
)

@Composable
fun ElectricitySummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 13.sp, color = Color.Gray)
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Color.White)
    }
}
