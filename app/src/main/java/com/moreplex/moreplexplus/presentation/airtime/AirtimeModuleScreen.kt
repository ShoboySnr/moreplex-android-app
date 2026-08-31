package com.moreplex.moreplexplus.presentation.airtime

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.app.Activity
import android.content.Intent
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moreplex.moreplexplus.R
import com.moreplex.moreplexplus.core.i18n.tr
import androidx.hilt.navigation.compose.hiltViewModel
import com.moreplex.moreplexplus.presentation.payment.MobileMoneyModal
import com.moreplex.moreplexplus.presentation.payment.OPayPaymentActivity
import com.moreplex.moreplexplus.presentation.payment.PaymentMethodPickerSheet
import com.moreplex.moreplexplus.presentation.payment.PaymentWebViewActivity
import com.moreplex.moreplexplus.presentation.components.VtuSuccessOverlay
import com.moreplex.moreplexplus.presentation.components.VtuSuccessDetail
import com.moreplex.moreplexplus.presentation.components.VtuProcessingOverlay
import com.moreplex.moreplexplus.presentation.components.VtuErrorOverlay
import kotlinx.coroutines.flow.first

data class Network(val id: String, val name: String, val color: Color, val logoRes: Int? = null)

private val AMOUNTS = listOf(100, 150, 200, 300, 500, 1000, 1500, 2000, 5000)

private val NETWORKS = listOf(
    Network("mtn", "MTN", Color(0xFFFFCC00), R.drawable.logo_mtn),
    Network("airtel", "Airtel", Color(0xFFFF0000), R.drawable.logo_airtel),
    Network("glo", "Glo", Color(0xFF00A651), R.drawable.logo_glo),
    Network("9mobile", "9mobile", Color(0xFF006F3F), R.drawable.logo_9mobile)
)

/** Maps a network id (from the API) to its local logo + brand colour. Unknown networks
 *  fall back to a coloured badge with the initial. */
fun networkVisual(id: String): Pair<Int?, Color> = when (id.lowercase()) {
    "mtn" -> R.drawable.logo_mtn to Color(0xFFFFCC00)
    "airtel" -> R.drawable.logo_airtel to Color(0xFFFF0000)
    "glo" -> R.drawable.logo_glo to Color(0xFF00A651)
    "9mobile", "etisalat" -> R.drawable.logo_9mobile to Color(0xFF006F3F)
    else -> null to Color(0xFF555555)
}

/**
 * Normalize a raw contact number to an 11-digit local Nigerian format:
 * strips spaces/dashes/parentheses, converts a 234 country code (with or without '+')
 * to a leading 0, and pads a bare 10-digit number with a leading 0.
 */
fun normalizeNigerianPhone(raw: String): String {
    var digits = raw.filter { it.isDigit() }
    if (digits.startsWith("234") && digits.length > 10) {
        digits = "0" + digits.removePrefix("234")
    } else if (digits.length == 10 && !digits.startsWith("0")) {
        digits = "0$digits"
    }
    return digits.take(11)
}

fun detectNigerianNetwork(phone: String): String? {
    val digits = phone.filter { it.isDigit() }
    if (digits.length != 11 || !digits.startsWith("0")) return null
    return when (digits.substring(0, 4)) {
        "0803", "0806", "0813", "0816", "0810", "0814", "0903", "0906", "0913", "0916" -> "mtn"
        "0802", "0808", "0812", "0701", "0708", "0902", "0901", "0904", "0907" -> "airtel"
        "0805", "0807", "0811", "0815", "0905", "0915" -> "glo"
        "0809", "0817", "0818", "0908", "0909" -> "9mobile"
        else -> null
    }
}

/** Captured airtime transaction details, shown on the success screen after payment. */
private data class AirtimePaid(val amount: Int, val phone: String, val network: String, val reference: String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AirtimeModuleScreen(
    preSelectedNetworkId: String? = null,
    onBackToDashboard: () -> Unit = {},
    onViewHistory: () -> Unit = {},
    viewModel: AirtimeViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.checkout.collectAsStateWithLifecycle()
    val beneficiaries by viewModel.beneficiaries.collectAsStateWithLifecycle()
    val networks = NETWORKS

    var selectedNetworkId by remember { mutableStateOf(preSelectedNetworkId ?: NETWORKS.first().id) }

    var phoneNumber by remember { mutableStateOf("") }
    var selectedAmount by remember { mutableStateOf<Int?>(null) }
    var customAmount by remember { mutableStateOf("") }
    var saveBeneficiary by remember { mutableStateOf(false) }
    var successData by remember { mutableStateOf<AirtimePaid?>(null) }

    // tr() is @Composable, so resolve the strings used inside callbacks/non-composable scopes here.
    val buyAirtimeTitle = tr("buy_airtime")

    // Prefill phone number from preferences
    LaunchedEffect(Unit) {
        try {
            val preferencesManager = com.moreplex.moreplexplus.data.local.preferences.PreferencesManager(
                context.applicationContext as android.app.Application
            )
            val savedPhone = preferencesManager.userPhoneNumber.first()
            if (!savedPhone.isNullOrBlank()) {
                phoneNumber = savedPhone
            }
        } catch (e: Exception) {
            // Handle error silently - phone field will just be empty
        }
    }

    // OPay SDK launcher
    val oPayLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        viewModel.clearOPayLaunchParams()
        when (result.resultCode) {
            Activity.RESULT_OK -> {
                val ref = result.data?.getStringExtra(OPayPaymentActivity.EXTRA_OUT_REF)
                    ?: uiState.requestId ?: ""
                val amt = selectedAmount ?: customAmount.toIntOrNull() ?: 0
                val netName = NETWORKS.firstOrNull { it.id == selectedNetworkId }?.name ?: selectedNetworkId
                successData = AirtimePaid(amount = amt, phone = phoneNumber, network = netName, reference = ref)
                // Poll the verify endpoint — this is what triggers the actual VTUGate top-up.
                viewModel.verifyAndDeliver()
                phoneNumber = ""
                selectedAmount = null
                customAmount = ""
            }
            OPayPaymentActivity.RESULT_FAILED -> {
                viewModel.clearError()
            }
            else -> { /* cancelled - no-op */ }
        }
    }

    val contactLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri ->
                context.contentResolver.query(
                    uri, arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER), null, null, null
                )?.use { c ->
                    if (c.moveToFirst()) {
                        phoneNumber = normalizeNigerianPhone(c.getString(0) ?: "")
                    }
                }
            }
        }
    }
    
    // Launch OPay SDK whenever ViewModel surfaces launch params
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

    val cryptoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        viewModel.clearCryptoInvoiceUrl()
        if (result.resultCode == PaymentWebViewActivity.RESULT_SUCCESS) {
            val amt = selectedAmount ?: customAmount.toIntOrNull() ?: 0
            val netName = NETWORKS.firstOrNull { it.id == selectedNetworkId }?.name ?: selectedNetworkId
            successData = AirtimePaid(amount = amt, phone = phoneNumber, network = netName, reference = uiState.requestId ?: "")
            viewModel.verifyAndDeliver()
            phoneNumber = ""; selectedAmount = null; customAmount = ""
        }
    }

    LaunchedEffect(uiState.cryptoInvoiceUrl) {
        val url = uiState.cryptoInvoiceUrl ?: return@LaunchedEffect
        val intent = Intent(context, PaymentWebViewActivity::class.java).apply {
            putExtra(PaymentWebViewActivity.EXTRA_PAYMENT_URL, url)
            putExtra(PaymentWebViewActivity.EXTRA_TITLE, buyAirtimeTitle)
            putExtra(PaymentWebViewActivity.EXTRA_REQUEST_ID, uiState.requestId)
            putExtra(PaymentWebViewActivity.EXTRA_VERIFY_TYPE, "airtime")
        }
        cryptoLauncher.launch(intent)
    }

    if (uiState.showMethodPicker) {
        PaymentMethodPickerSheet(
            methods = uiState.methods,
            price = uiState.pendingAmount,
            country = uiState.userCountry,
            walletEnabled = true,
            onSelect = { viewModel.payWith(it) },
            onDismiss = { viewModel.dismissMethodPicker() }
        )
    }

    if (uiState.showMobileMoneyModal) {
        MobileMoneyModal(
            title = tr("airtime"),
            subtitle = "₦${String.format("%.2f", uiState.pendingAmount)}",
            providers = uiState.mobileMoneyProviders,
            status = uiState.mobileMoneyStatus,
            message = uiState.mobileMoneyMessage,
            onSubmit = { phone, provider -> viewModel.submitMobileMoney(phone, provider) },
            onDismiss = { viewModel.dismissMobileMoney() }
        )
    }

    // Handle purchase button click
    fun handlePurchase() {
        val amount = selectedAmount ?: customAmount.toIntOrNull() ?: 0
        val network = selectedNetworkId.ifEmpty { return }
        viewModel.purchase(network, phoneNumber, amount, saveBeneficiary)
    }

    if (uiState.isDelivering) {
        VtuProcessingOverlay(tr("completing_purchase"))
        return
    }
    uiState.deliveryError?.let { error ->
        VtuErrorOverlay(
            message = tr(error),
            onDone = { viewModel.clearDelivery(); onBackToDashboard() }
        )
        return
    }

    uiState.detailTransaction?.let { tx ->
        com.moreplex.moreplexplus.presentation.transactions.TransactionDetailSheet(tx) {
            successData = null; viewModel.clearDelivery(); onBackToDashboard()
        }
    }
    successData?.let { paid ->
        if (uiState.delivered && uiState.detailTransaction == null) {
            VtuSuccessOverlay(
                amount = "₦${paid.amount}",
                details = listOf(
                    VtuSuccessDetail(tr("phone_number"), paid.phone),
                    VtuSuccessDetail(tr("network"), paid.network),
                    VtuSuccessDetail(tr("payment_method"), "OPay"),
                    VtuSuccessDetail(tr("transaction_number"), paid.reference)
                ),
                onDone = { successData = null; viewModel.clearDelivery(); onBackToDashboard() }
            )
            return
        }
    }

    Scaffold(
        modifier = Modifier.padding(WindowInsets.statusBars.asPaddingValues()),
        topBar = {
            TopAppBar(
                title = { Text(tr("buy_airtime"), fontSize = 18.sp, fontWeight = FontWeight.Bold) },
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
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Black,
                    titleContentColor = Color.White
                ),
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
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                var netExpanded by remember { mutableStateOf(false) }
                val selectedNet = networks.firstOrNull { it.id == selectedNetworkId } ?: networks.firstOrNull()
                ExposedDropdownMenuBox(
                    expanded = netExpanded,
                    onExpandedChange = { netExpanded = it }
                ) {
                    Row(
                        modifier = Modifier
                            .menuAnchor()
                            .height(56.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF1A1A1A))
                            .border(1.dp, Color(0xFF333333), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AirtimeNetworkBadgeSmall(selectedNet)
                        Icon(Icons.Default.KeyboardArrowDown, null, tint = Color(0xFF9CA3AF), modifier = Modifier.size(18.dp))
                    }
                    ExposedDropdownMenu(
                        expanded = netExpanded,
                        onDismissRequest = { netExpanded = false },
                        modifier = Modifier.background(Color(0xFF1A1A1A))
                    ) {
                        networks.forEach { net ->
                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        AirtimeNetworkBadgeSmall(net)
                                    }
                                },
                                onClick = { selectedNetworkId = net.id; netExpanded = false }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = phoneNumber,
                    onValueChange = {
                        val filtered = it.filter { c -> c.isDigit() }.take(11)
                        phoneNumber = filtered
                        detectNigerianNetwork(filtered)?.let { id ->
                            networks.firstOrNull { n -> n.id == id }?.let { match -> selectedNetworkId = match.id }
                        }
                    },
                    placeholder = { Text("0XX XXXX XXXX", color = Color.Gray, fontSize = 14.sp) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp),
                    trailingIcon = {
                        IconButton(onClick = {
                            contactLauncher.launch(
                                Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
                            )
                        }) {
                            Icon(Icons.Default.Contacts, contentDescription = tr("choose_contact"), tint = Color(0xFFE50914))
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = fieldColors(),
                    shape = RoundedCornerShape(10.dp)
                )
            }

            com.moreplex.moreplexplus.presentation.components.BeneficiarySelector(
                beneficiaries = beneficiaries,
                onOpen = { viewModel.loadBeneficiaries("airtime") },
                onSelect = { b ->
                    phoneNumber = normalizeNigerianPhone(b.identifier)
                    b.provider?.let { p -> if (NETWORKS.any { it.id == p }) selectedNetworkId = p }
                },
                modifier = Modifier.align(Alignment.End)
            )

            Spacer(Modifier.height(16.dp))

            // 3. Amount — custom amount first, then smaller preset chips
            SectionLabel(tr("amount"))
            OutlinedTextField(
                value = customAmount,
                onValueChange = { customAmount = it.filter { c -> c.isDigit() }; if (it.isNotEmpty()) selectedAmount = null },
                placeholder = { Text(tr("enter_amount"), color = Color.Gray, fontSize = 13.sp) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp),
                prefix = { Text("₦", color = Color.White, fontSize = 14.sp) },
                modifier = Modifier.fillMaxWidth(),
                colors = fieldColors(),
                shape = RoundedCornerShape(10.dp)
            )
            Spacer(Modifier.height(10.dp))
            // Preset amounts (smaller chips, wrapped 3 per row)
            AMOUNTS.chunked(3).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    row.forEach { amt ->
                        AmountChip(
                            amount = amt,
                            selected = selectedAmount == amt,
                            modifier = Modifier.weight(1f),
                            onClick = { selectedAmount = amt; customAmount = "" }
                        )
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }

            Spacer(Modifier.height(20.dp))

            (uiState.error)?.let { error ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFDC2626).copy(alpha = 0.1f)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = tr(error),
                        color = Color(0xFFDC2626),
                        fontSize = 13.sp,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                Spacer(Modifier.height(12.dp))
            }
            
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

            Button(
                onClick = { handlePurchase() },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFE50914),
                    disabledContainerColor = Color(0xFF333333)
                ),
                shape = RoundedCornerShape(10.dp),
                enabled = !uiState.isProcessing && selectedNetworkId.isNotEmpty() &&
                        phoneNumber.length == 11 && (selectedAmount != null || customAmount.isNotEmpty())
            ) {
                if (uiState.isProcessing) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                } else {
                    Text(tr("buy_airtime"), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
            }

            if (selectedNetworkId.isNotEmpty() && phoneNumber.isNotEmpty() && (selectedAmount != null || customAmount.isNotEmpty())) {
                Spacer(Modifier.height(20.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(tr("transaction_summary"), fontSize = 13.sp, fontWeight = FontWeight.Bold,
                            color = Color.White, modifier = Modifier.padding(bottom = 10.dp))
                        AirtimeSummaryRow(tr("network"), networks.firstOrNull { it.id == selectedNetworkId }?.name ?: "")
                        AirtimeSummaryRow(tr("phone_number"), phoneNumber)
                        val amount = selectedAmount ?: customAmount.toIntOrNull() ?: 0
                        AirtimeSummaryRow(tr("amount"), "₦${String.format("%,d", amount)}")
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Color(0xFF9CA3AF),
        modifier = Modifier.padding(bottom = 8.dp))
}

@Composable
private fun AirtimeSummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 13.sp, color = Color.Gray)
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Color.White)
    }
}

@Composable
private fun AirtimeNetworkBadgeSmall(network: Network?) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .then(if (network?.logoRes == null) Modifier.background(network?.color ?: Color.Gray) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        if (network?.logoRes != null) {
            Image(
                painter = painterResource(network.logoRes),
                contentDescription = network.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = network?.name?.firstOrNull()?.toString() ?: "?",
                fontSize = 13.sp, fontWeight = FontWeight.Bold,
                color = if (network?.id == "mtn") Color.Black else Color.White
            )
        }
    }
}

@Composable
private fun NetworkBadge(network: Network, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(46.dp)
            .clip(CircleShape)
            .then(if (network.logoRes == null) Modifier.background(network.color) else Modifier)
            .then(if (selected) Modifier.border(2.dp, Color.White, CircleShape) else Modifier)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (network.logoRes != null) {
            Image(
                painter = painterResource(network.logoRes),
                contentDescription = network.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = network.name.first().toString(),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = if (network.id == "mtn") Color.Black else Color.White
            )
        }
    }
}

@Composable
private fun AmountChip(amount: Int, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) Color(0xFFE50914).copy(alpha = 0.15f) else Color(0xFF1A1A1A))
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) Color(0xFFE50914) else Color(0xFF333333),
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "₦%,d".format(amount),
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) Color(0xFFE50914) else Color.White
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    focusedBorderColor = Color(0xFF333333),
    unfocusedBorderColor = Color(0xFF333333),
    cursorColor = Color(0xFFE50914)
)
