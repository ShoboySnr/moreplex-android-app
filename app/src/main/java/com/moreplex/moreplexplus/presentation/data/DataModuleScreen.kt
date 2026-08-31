package com.moreplex.moreplexplus.presentation.data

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.CheckCircle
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
import com.moreplex.moreplexplus.presentation.payment.OPayPaymentActivity
import com.moreplex.moreplexplus.presentation.payment.MobileMoneyModal
import com.moreplex.moreplexplus.presentation.payment.PaymentMethodPickerSheet
import com.moreplex.moreplexplus.presentation.payment.PaymentWebViewActivity
import com.moreplex.moreplexplus.presentation.components.VtuSuccessOverlay
import com.moreplex.moreplexplus.presentation.components.VtuSuccessDetail
import com.moreplex.moreplexplus.presentation.components.VtuProcessingOverlay
import com.moreplex.moreplexplus.presentation.components.VtuErrorOverlay
import com.moreplex.moreplexplus.presentation.airtime.networkVisual
import com.moreplex.moreplexplus.presentation.airtime.detectNigerianNetwork
import com.moreplex.moreplexplus.presentation.airtime.normalizeNigerianPhone
import androidx.compose.foundation.lazy.LazyRow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState

data class DataPlan(
    val id: String,
    val name: String,
    val dataSize: String,
    val validity: String,
    val amount: Int,
    val variationCode: String,
    val serviceId: String = "",
    val category: String = "",
    val categoryOrder: Int = 9999
)

data class DataNetwork(val id: String, val name: String, val color: Color, val logoRes: Int? = null)

/** Captured data transaction details, shown on the success screen after payment. */
private data class DataPaid(val amount: Int, val phone: String, val network: String, val plan: String, val reference: String)

private val DATA_NETWORKS = listOf(
    DataNetwork("mtn", "MTN", Color(0xFFFFCC00), R.drawable.logo_mtn),
    DataNetwork("airtel", "Airtel", Color(0xFFFF0000), R.drawable.logo_airtel),
    DataNetwork("glo", "Glo", Color(0xFF00A651), R.drawable.logo_glo),
    DataNetwork("9mobile", "9mobile", Color(0xFF006F3F), R.drawable.logo_9mobile)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DataModuleScreen(
    preSelectedNetworkId: String? = null,
    onBackToDashboard: () -> Unit = {},
    onViewHistory: () -> Unit = {},
    viewModel: DataViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val plansState by viewModel.uiState.collectAsStateWithLifecycle()
    val checkout by viewModel.checkout.collectAsStateWithLifecycle()

    val networks = DATA_NETWORKS

    val beneficiaries by viewModel.beneficiaries.collectAsStateWithLifecycle()
    var selectedNetworkId by remember { mutableStateOf(preSelectedNetworkId ?: DATA_NETWORKS.first().id) }
    var phoneNumber by remember { mutableStateOf("") }
    var selectedPlan by remember { mutableStateOf<DataPlan?>(null) }
    var saveBeneficiary by remember { mutableStateOf(false) }
    // Currently-selected validity tab (e.g. "7 Days", "1 Month"). Defaults to the first group.
    var selectedValidity by remember { mutableStateOf<String?>(null) }
    var successData by remember { mutableStateOf<DataPaid?>(null) }

    val buyDataTitle = tr("buy_data")

    val oPayLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        viewModel.clearOPayLaunchParams()
        when (result.resultCode) {
            Activity.RESULT_OK -> {
                val ref = result.data?.getStringExtra(OPayPaymentActivity.EXTRA_OUT_REF)
                    ?: checkout.requestId ?: ""
                val plan = selectedPlan
                successData = DataPaid(
                    amount = plan?.amount ?: 0,
                    phone = phoneNumber,
                    network = selectedNetworkId.uppercase(),
                    plan = plan?.name ?: "",
                    reference = ref
                )
                // Poll verify — this triggers the actual VTUGate data top-up.
                viewModel.verifyAndDeliver()
                selectedPlan = null
            }
            else -> {}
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
            val plan = selectedPlan
            successData = DataPaid(
                amount = plan?.amount ?: 0,
                phone = phoneNumber,
                network = selectedNetworkId.uppercase(),
                plan = plan?.name ?: "",
                reference = checkout.requestId ?: ""
            )
            viewModel.verifyAndDeliver()
            selectedPlan = null
        }
    }

    LaunchedEffect(checkout.cryptoInvoiceUrl) {
        val url = checkout.cryptoInvoiceUrl ?: return@LaunchedEffect
        val intent = Intent(context, PaymentWebViewActivity::class.java).apply {
            putExtra(PaymentWebViewActivity.EXTRA_PAYMENT_URL, url)
            putExtra(PaymentWebViewActivity.EXTRA_TITLE, buyDataTitle)
            putExtra(PaymentWebViewActivity.EXTRA_REQUEST_ID, checkout.requestId)
            putExtra(PaymentWebViewActivity.EXTRA_VERIFY_TYPE, "data")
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
            title = tr("data"),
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

    // Auto-load the plans whenever the selected network changes; reset the chosen plan/tab.
    LaunchedEffect(selectedNetworkId) {
        if (selectedNetworkId.isNotEmpty()) {
            selectedPlan = null
            selectedValidity = null
            viewModel.loadPlans(selectedNetworkId)
        }
    }

    LaunchedEffect(Unit) {
        try {
            val preferencesManager = com.moreplex.moreplexplus.data.local.preferences.PreferencesManager(
                context.applicationContext as android.app.Application
            )
            val savedPhone = preferencesManager.userPhoneNumber.first()
            if (!savedPhone.isNullOrBlank()) {
                phoneNumber = savedPhone
            }
        } catch (_: Exception) {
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

    // After payment: confirm delivery (poll verify), then show the transaction-details screen.
    if (checkout.isDelivering) {
        VtuProcessingOverlay(tr("completing_purchase"))
        return
    }
    checkout.error?.let { error ->
        VtuErrorOverlay(
            message = tr(error),
            onDone = { viewModel.clearDelivery(); onBackToDashboard() }
        )
        return
    }
    checkout.detailTransaction?.let { tx ->
        com.moreplex.moreplexplus.presentation.transactions.TransactionDetailSheet(tx) {
            successData = null; viewModel.clearDelivery(); onBackToDashboard()
        }
    }
    successData?.let { paid ->
        if (checkout.delivered && checkout.detailTransaction == null) {
            VtuSuccessOverlay(
                amount = "₦${paid.amount}",
                details = listOf(
                    VtuSuccessDetail(tr("phone_number"), paid.phone),
                    VtuSuccessDetail(tr("network"), paid.network),
                    VtuSuccessDetail(tr("data_plan"), paid.plan),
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
                title = { Text(tr("buy_data"), fontSize = 18.sp, fontWeight = FontWeight.Bold) },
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
            // Network dropdown + phone number + contact icon, inline on one row.
            DataSectionLabel(tr("phone_number"))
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
                        NetworkBadgeSmall(selectedNet)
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
                                        NetworkBadgeSmall(net)
                                    }
                                },
                                onClick = {
                                    selectedNetworkId = net.id
                                    selectedPlan = null
                                    netExpanded = false
                                }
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
                    colors = dataFieldColors(),
                    shape = RoundedCornerShape(10.dp)
                )
            }

            com.moreplex.moreplexplus.presentation.components.BeneficiarySelector(
                beneficiaries = beneficiaries,
                onOpen = { viewModel.loadBeneficiaries("data") },
                onSelect = { b ->
                    phoneNumber = normalizeNigerianPhone(b.identifier)
                    b.provider?.let { p -> if (DATA_NETWORKS.any { it.id == p }) selectedNetworkId = p }
                },
                modifier = Modifier.align(Alignment.End)
            )

            Spacer(Modifier.height(16.dp))

            DataSectionLabel(tr("data_plan"))
            when {
                plansState.isLoading -> {
                    Box(modifier = Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Color(0xFFE50914), modifier = Modifier.size(26.dp), strokeWidth = 2.dp)
                    }
                }
                else -> {
                    val allPlans = plansState.plans
                    if (allPlans.isEmpty()) {
                        Text(
                            if (selectedNetworkId.isEmpty()) "Select a network" else "No plans available",
                            fontSize = 13.sp, color = Color.Gray, modifier = Modifier.padding(vertical = 12.dp)
                        )
                    } else {
                        var planExpanded by remember { mutableStateOf(false) }
                        ExposedDropdownMenuBox(
                            expanded = planExpanded,
                            onExpandedChange = { planExpanded = it }
                        ) {
                            Row(
                                modifier = Modifier
                                    .menuAnchor()
                                    .fillMaxWidth()
                                    .height(56.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF1A1A1A))
                                    .border(1.dp, Color(0xFF333333), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = selectedPlan?.let { dataPlanLabel(it) } ?: "Select a plan",
                                    color = if (selectedPlan == null) Color(0xFF9CA3AF) else Color.White,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(Icons.Default.KeyboardArrowDown, null, tint = Color(0xFF9CA3AF), modifier = Modifier.size(18.dp))
                            }
                            ExposedDropdownMenu(
                                expanded = planExpanded,
                                onDismissRequest = { planExpanded = false },
                                modifier = Modifier.background(Color(0xFF1A1A1A))
                            ) {
                                // Bounded, lazy list so only visible rows compose even when a
                                // network returns 50-100+ plans.
                                LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                                    items(allPlans, key = { it.id }) { plan ->
                                        DropdownMenuItem(
                                            text = { Text(dataPlanLabel(plan), color = Color.White, fontSize = 14.sp) },
                                            onClick = {
                                                selectedPlan = plan
                                                planExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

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
                onClick = {
                    val plan = selectedPlan
                    if (selectedNetworkId.isNotEmpty() && plan != null) viewModel.purchase(selectedNetworkId, phoneNumber, plan, saveBeneficiary)
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFE50914),
                    disabledContainerColor = Color(0xFF333333)
                ),
                shape = RoundedCornerShape(10.dp),
                enabled = !checkout.isProcessing && selectedNetworkId.isNotEmpty() &&
                        phoneNumber.length == 11 && selectedPlan != null
            ) {
                if (checkout.isProcessing) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                } else {
                    Text(tr("buy_data"), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
            }

            if (selectedNetworkId.isNotEmpty() && phoneNumber.isNotEmpty() && selectedPlan != null) {
                Spacer(Modifier.height(20.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A1A)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(tr("transaction_summary"), fontSize = 13.sp, fontWeight = FontWeight.Bold,
                            color = Color.White, modifier = Modifier.padding(bottom = 10.dp))
                        DataSummaryRow(tr("network"), networks.firstOrNull { it.id == selectedNetworkId }?.name ?: "")
                        DataSummaryRow(tr("phone_number"), phoneNumber)
                        DataSummaryRow(tr("data_plan"), selectedPlan?.name ?: "")
                        DataSummaryRow(tr("amount"), "₦${selectedPlan?.amount?.let { String.format("%,d", it) } ?: "0"}")
                    }
                }
            }
        }
    }
}

@Composable
private fun DataPlanCell(
    plan: DataPlan,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val accent = Color(0xFFE50914)
    Box(
        modifier = modifier
            .height(70.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) accent.copy(alpha = 0.15f) else Color(0xFF1A1A1A))
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) accent else Color(0xFF333333),
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = plan.dataSize.ifBlank { plan.name },
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            Text(
                text = "₦${String.format("%,d", plan.amount)}",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) accent else Color.Gray,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun NetworkBadgeSmall(network: DataNetwork?) {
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
private fun DataSectionLabel(text: String) {
    Text(text, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Color(0xFF9CA3AF),
        modifier = Modifier.padding(bottom = 8.dp))
}

private fun dataPlanLabel(plan: DataPlan): String {
    val title = plan.name.ifBlank { plan.dataSize }
    return "$title — ₦${plan.amount}"
}

@Composable
private fun DataNetworkBadge(network: DataNetwork, selected: Boolean, onClick: () -> Unit) {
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
fun DataSummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 13.sp, color = Color.Gray)
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Color.White)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun dataFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    focusedBorderColor = Color(0xFF333333),
    unfocusedBorderColor = Color(0xFF333333),
    cursorColor = Color(0xFFE50914)
)
