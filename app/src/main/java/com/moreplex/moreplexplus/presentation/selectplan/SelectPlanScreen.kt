package com.moreplex.moreplexplus.presentation.selectplan

import android.app.Activity
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import com.moreplex.moreplexplus.presentation.components.ThreeDotsLoader
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.moreplex.moreplexplus.R
import com.moreplex.moreplexplus.domain.model.Package
import com.moreplex.moreplexplus.core.i18n.tr
import com.moreplex.moreplexplus.presentation.payment.OPayPaymentActivity
import com.moreplex.moreplexplus.presentation.payment.PaymentMethodPickerSheet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectPlanScreen(
    onPlanSelected: (String) -> Unit,
    onOPaySuccess: (String) -> Unit = {},
    onNavigateBack: () -> Unit,
    onLogout: () -> Unit = {},
    onNavigateToBrowseProfiles: () -> Unit = {},
    viewModel: SelectPlanViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var selectedPackageId by remember { mutableStateOf<Int?>(null) }
    var languageExpanded by remember { mutableStateOf(false) }
    var selectedLanguage by remember { mutableStateOf(com.moreplex.moreplexplus.presentation.components.availableLanguages[0]) }
    val context = LocalContext.current

    val oPayLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        viewModel.clearOPayLaunchParams()
        when (result.resultCode) {
            Activity.RESULT_OK -> {
                val ref = result.data?.getStringExtra(OPayPaymentActivity.EXTRA_OUT_REF)
                    ?: uiState.pendingPaymentRef ?: ""
                if (ref.isNotEmpty()) onOPaySuccess(ref)
            }
            OPayPaymentActivity.RESULT_FAILED -> {
                viewModel.handleOPayFailure("Payment failed. Please try again.")
            }
            else -> {
                viewModel.clearOPayLaunchParams()
            }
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

    LaunchedEffect(Unit) {
        viewModel.loadPackages()
    }
    
    LaunchedEffect(uiState.hasActiveSubscription, uiState.isCheckingSubscription) {
        if (!uiState.isCheckingSubscription && uiState.hasActiveSubscription) {
            onNavigateToBrowseProfiles()
        }
    }
    
    Scaffold(
        topBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color.Black
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    androidx.compose.foundation.Image(
                        painter = painterResource(id = R.drawable.moreplexplus_logo),
                        contentDescription = "Moreplex Logo",
                        modifier = Modifier
                            .fillMaxWidth(0.4f)
                            .height(70.dp),
                        contentScale = ContentScale.Fit
                    )
                    
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFF1E1E1E))
                                    .clickable { languageExpanded = true }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = selectedLanguage.name,
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            
                            DropdownMenu(
                                expanded = languageExpanded,
                                onDismissRequest = { languageExpanded = false },
                                modifier = Modifier
                                    .background(Color.Black)
                                    .width(180.dp)
                                    .heightIn(max = 300.dp)
                            ) {
                                com.moreplex.moreplexplus.presentation.components.availableLanguages.forEach { language ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = language.name,
                                                color = Color.White,
                                                fontSize = 14.sp
                                            )
                                        },
                                        onClick = {
                                            selectedLanguage = language
                                            languageExpanded = false
                                        },
                                        modifier = Modifier.background(
                                            if (selectedLanguage.code == language.code) 
                                                Color(0xFF1E1E1E) 
                                            else 
                                                Color.Transparent
                                        )
                                    )
                                }
                            }
                        }
                        
                        Button(
                            onClick = onLogout,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFE50914),
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = tr("logout"),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        },
        containerColor = Color.Black
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when {
                uiState.isLoading -> {
                    Box(
                        modifier = Modifier.align(Alignment.Center)
                    ) {
                        ThreeDotsLoader(
                            dotSize = 12.dp,
                            dotColor = Color(0xFFE50914)
                        )
                    }
                }
                
                uiState.error != null -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = uiState.error ?: tr("an_error_occurred"),
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            fontSize = 16.sp
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { viewModel.loadPackages() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFE50914),
                                contentColor = Color.White
                            )
                        ) {
                            Text(tr("retry"), color = androidx.compose.ui.graphics.Color.White)
                        }
                    }
                }
                
                uiState.packages.isNotEmpty() -> {
                    Column(
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Text(
                            text = tr("choose_your_plan"),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                        )
                        
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp)
                        ) {
                            items(uiState.packages) { pkg ->
                                PackageCard(
                                    package_ = pkg,
                                    isSelected = selectedPackageId == pkg.id,
                                    onClick = { selectedPackageId = pkg.id }
                                )
                            }
                        }
                        
                        // Continue Button
                        Button(
                            onClick = {
                                selectedPackageId?.let { pkgId ->
                                    val selectedPkg = uiState.packages.find { it.id == pkgId }
                                    selectedPkg?.let {
                                        viewModel.choosePlan(it)
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                                .height(50.dp),
                            enabled = selectedPackageId != null && !uiState.isProcessingPayment,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFE50914),
                                contentColor = Color.White,
                                disabledContainerColor = Color(0xFFE50914).copy(alpha = 0.5f),
                                disabledContentColor = Color.White.copy(alpha = 0.5f)
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            if (uiState.isProcessingPayment) {
                                ThreeDotsLoader(
                                    dotSize = 8.dp,
                                    dotColor = Color.White
                                )
                            } else {
                                Text(
                                    text = tr("continue_to_payment"),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Payment-method picker
    if (uiState.showMethodPicker) {
        PaymentMethodPickerSheet(
            methods = uiState.methods,
            price = uiState.selectedPackage?.price?.toDoubleOrNull() ?: 0.0,
            country = uiState.userCountry,
            onSelect = { method -> viewModel.payWith(method, onPlanSelected) },
            onDismiss = { viewModel.dismissMethodPicker() }
        )
    }

    // PawaPay mobile money input modal
    if (uiState.showPawaPayModal) {
        PawaPayModal(
            plan = uiState.selectedPawaPlan,
            providers = uiState.pawaPayProviders,
            status = uiState.pawaPayStatus,
            message = uiState.pawaPayMessage,
            onSubmit = { phone, provider ->
                viewModel.submitPawaPayPayment(phone, provider) {
                    onNavigateToBrowseProfiles()
                }
            },
            onDismiss = { viewModel.dismissPawaPayModal() }
        )
    }
}

@Composable
private fun PawaPayModal(
    plan: Package?,
    providers: List<com.moreplex.moreplexplus.core.util.MobileMoneyProvider>,
    status: PawaPayStatus,
    message: String?,
    onSubmit: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var phoneNumber by remember { mutableStateOf("") }
    var selectedProvider by remember { mutableStateOf("") }
    var providerExpanded by remember { mutableStateOf(false) }
    val isBusy = status == PawaPayStatus.SUBMITTING || status == PawaPayStatus.WAITING

    Dialog(onDismissRequest = { if (!isBusy) onDismiss() }) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFF1A1A1A),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                when (status) {
                    PawaPayStatus.WAITING, PawaPayStatus.SUBMITTING -> {
                        // Status / waiting view
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            ThreeDotsLoader(dotSize = 10.dp, dotColor = Color(0xFFE50914))
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = if (status == PawaPayStatus.WAITING) tr("waiting_for_payment") else tr("processing"),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = message ?: tr("payment_approval_message"),
                                fontSize = 13.sp,
                                color = Color.Gray,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = tr("average_confirmation_time"),
                                fontSize = 12.sp,
                                color = Color(0xFF4CAF50),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    PawaPayStatus.TIMEOUT -> {
                        Text(tr("payment_pending"), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(message ?: "", fontSize = 13.sp, color = Color.Gray)
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = onDismiss,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE50914))
                        ) { Text(tr("close")) }
                    }
                    else -> {
                        // Input form (IDLE / FAILED)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(tr("mobile_money_payment"), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            IconButton(onClick = onDismiss) {
                                Text("×", fontSize = 24.sp, color = Color.Gray)
                            }
                        }
                        if (plan != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(color = Color(0xFF2A2A2A), shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(plan.name, color = Color.White, fontWeight = FontWeight.SemiBold)
                                    Text(plan.priceText, color = Color.Gray, fontSize = 13.sp)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))

                        // Provider dropdown
                        Text(tr("mobile_money_provider"), color = Color.White, fontSize = 13.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Box {
                            OutlinedButton(
                                onClick = { providerExpanded = true },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = providers.find { it.code == selectedProvider }?.name ?: tr("select_your_provider"),
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                            }
                            DropdownMenu(
                                expanded = providerExpanded,
                                onDismissRequest = { providerExpanded = false },
                                modifier = Modifier.background(Color(0xFF2A2A2A))
                            ) {
                                providers.forEach { p ->
                                    DropdownMenuItem(
                                        text = { Text(p.name, color = Color.White) },
                                        onClick = { selectedProvider = p.code; providerExpanded = false }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(tr("phone_number"), color = Color.White, fontSize = 13.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = phoneNumber,
                            onValueChange = { phoneNumber = it },
                            placeholder = { Text(tr("phone_placeholder"), color = Color.Gray) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = Color(0xFFE50914),
                                unfocusedBorderColor = Color.Gray,
                                cursorColor = Color.White
                            )
                        )

                        if (status == PawaPayStatus.FAILED && message != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(message, color = Color(0xFFE50914), fontSize = 13.sp)
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { if (phoneNumber.isNotBlank() && selectedProvider.isNotBlank()) onSubmit(phoneNumber, selectedProvider) },
                            enabled = phoneNumber.isNotBlank() && selectedProvider.isNotBlank(),
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFE50914),
                                disabledContainerColor = Color(0xFFE50914).copy(alpha = 0.5f)
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(tr("pay_now"), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PackageCard(
    package_: Package,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .then(
                if (isSelected) {
                    Modifier.border(
                        width = 2.dp,
                        color = Color(0xFFE50914),
                        shape = RoundedCornerShape(12.dp)
                    )
                } else {
                    Modifier
                }
            ),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) Color(0xFF1A1A1A) else Color(0xFF0F0F0F)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = package_.name,
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                
                Spacer(modifier = Modifier.height(2.dp))
                
                Text(
                    text = package_.categoryName,
                    color = Color(0xFF9CA3AF),
                    fontSize = 11.sp
                )
                
                Spacer(modifier = Modifier.height(6.dp))
                
                Text(
                    text = package_.priceText,
                    color = Color(0xFFE50914),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                
                Spacer(modifier = Modifier.height(2.dp))
                
                Text(
                    text = "${package_.duration} ${package_.period}",
                    color = Color(0xFF9CA3AF),
                    fontSize = 12.sp
                )
                
                package_.details?.let { details ->
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = Color(0xFF10B981), // Green color
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = details,
                            color = Color(0xFF9CA3AF),
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                    }
                }
                
                package_.caption?.let { caption ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = caption,
                        color = Color(0xFF9CA3AF),
                        fontSize = 12.sp
                    )
                }
            }
            
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .background(Color(0xFFE50914), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = tr("selected"),
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
