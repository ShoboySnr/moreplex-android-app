package com.moreplex.moreplexplus.presentation.more

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import com.moreplex.moreplexplus.domain.model.Device
import com.moreplex.moreplexplus.presentation.components.ThreeDotsLoader
import com.moreplex.moreplexplus.presentation.payment.PaymentWebViewActivity
import com.moreplex.moreplexplus.core.i18n.tr
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DevicesScreen(
    onBackClick: () -> Unit,
    viewModel: DevicesViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showSignOutDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current

    val paymentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == PaymentWebViewActivity.RESULT_SUCCESS) {
            viewModel.loadDevices()
            viewModel.loadSlotPrice()
        }
    }

    val addDeviceTitle = tr("add_device")
    fun startAddDevice() {
        viewModel.startPurchase("https://and.moreplex.com/devices/payment") { url, reference ->
            val intent = Intent(context, PaymentWebViewActivity::class.java).apply {
                putExtra(PaymentWebViewActivity.EXTRA_PAYMENT_URL, url)
                putExtra(PaymentWebViewActivity.EXTRA_TITLE, addDeviceTitle)
                putExtra(PaymentWebViewActivity.EXTRA_REQUEST_ID, reference)
                putExtra(PaymentWebViewActivity.EXTRA_VERIFY_TYPE, "device_slot")
            }
            paymentLauncher.launch(intent)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tr("devices"), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, contentDescription = tr("back"), tint = Color.White)
                    }
                },
                actions = {
                    if (uiState.devices.isNotEmpty()) {
                        TextButton(onClick = { showSignOutDialog = true }) {
                            Text(tr("sign_out_all"), color = Color(0xFFE50914), fontSize = 13.sp)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Black)
            )
        },
        containerColor = Color.Black
    ) { paddingValues ->
        when {
            uiState.isLoading && uiState.devices.isEmpty() -> {
                Box(Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) {
                    ThreeDotsLoader(dotSize = 10.dp, dotColor = Color(0xFFE50914))
                }
            }
            uiState.error != null && uiState.devices.isEmpty() -> {
                Box(Modifier.fillMaxSize().padding(paddingValues).padding(16.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(uiState.error ?: tr("failed_load_devices"), color = Color.Gray, fontSize = 14.sp)
                        Button(
                            onClick = { viewModel.loadDevices() },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE50914), contentColor = Color.White)
                        ) { Text(tr("retry"), color = Color.White) }
                    }
                }
            }
            uiState.devices.isEmpty() -> {
                Box(Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) {
                    Text(tr("no_active_devices"), color = Color.Gray, fontSize = 14.sp)
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(paddingValues).padding(horizontal = 16.dp),
                    contentPadding = PaddingValues(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Text(
                            text = "${uiState.devices.size} active device${if (uiState.devices.size != 1) "s" else ""}",
                            fontSize = 13.sp, color = Color.Gray, modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                    items(uiState.devices, key = { it.id }) { device ->
                        DeviceCard(
                            device = device,
                            removing = uiState.removingId == device.id,
                            onRemove = { viewModel.removeDevice(device.id) }
                        )
                    }

                    uiState.slotPrice?.takeIf { it.available == true }?.let { price ->
                        item {
                            AddDeviceCard(
                                priceLabel = formatMoney(price.amount ?: 0, price.currency ?: "NGN"),
                                purchasing = uiState.purchasing,
                                onAdd = { startAddDevice() }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            title = { Text(tr("sign_out_all_devices"), color = Color.White) },
            text = { Text(tr("sign_out_all_devices_message"), color = Color.Gray) },
            containerColor = Color(0xFF1A1A1A),
            confirmButton = {
                TextButton(
                    onClick = { showSignOutDialog = false; viewModel.signOutAllDevices() },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFE50914))
                ) { Text(tr("sign_out_all")) }
            },
            dismissButton = {
                TextButton(
                    onClick = { showSignOutDialog = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color.Gray)
                ) { Text(tr("cancel")) }
            }
        )
    }
}

@Composable
private fun DeviceCard(device: Device, removing: Boolean = false, onRemove: () -> Unit = {}) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color(0xFF1A1A1A),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(modifier = Modifier.size(40.dp), shape = RoundedCornerShape(8.dp), color = Color(0xFF2A2A2A)) {
                Icon(Icons.Default.Devices, contentDescription = null, tint = Color.Gray, modifier = Modifier.padding(9.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = device.name,
                        fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    if (device.isCurrent) {
                        Surface(color = Color(0xFF10B981), shape = RoundedCornerShape(4.dp)) {
                            Text(tr("this_device"), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                    }
                }
                val meta = listOfNotNull(device.platform, device.browser).joinToString(" • ")
                if (meta.isNotBlank()) Text(meta, fontSize = 12.sp, color = Color.Gray)
                device.lastWatched?.let {
                    val date = SimpleDateFormat("MMM d, yyyy h:mm a", Locale.getDefault()).format(Date(it * 1000))
                    Text("${tr("last_watched")}: $date", fontSize = 12.sp, color = Color.Gray)
                }
            }
            if (!device.isCurrent) {
                if (removing) {
                    ThreeDotsLoader(dotSize = 6.dp, dotColor = Color.Gray)
                } else {
                    TextButton(onClick = onRemove) {
                        Text(tr("remove"), color = Color(0xFFE50914), fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun AddDeviceCard(priceLabel: String, purchasing: Boolean, onAdd: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color(0xFF1A1A1A),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(tr("add_a_device"), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            Text(
                tr("add_device_hint").ifBlank {
                    "Add an extra device for $priceLabel per billing cycle. Remove a device anytime to free a slot."
                },
                fontSize = 12.sp, color = Color.Gray
            )
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onAdd,
                enabled = !purchasing,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE50914), contentColor = Color.White)
            ) {
                Text(if (purchasing) tr("please_wait") else "${tr("add_device")} • $priceLabel", color = Color.White)
            }
        }
    }
}

private fun formatMoney(amount: Int, currency: String): String =
    if (currency == "NGN") "₦${"%,d".format(amount)}" else "$currency ${"%,d".format(amount)}"
