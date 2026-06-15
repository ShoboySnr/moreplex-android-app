package com.moreplex.moreplexplus.presentation.transactions

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.moreplex.moreplexplus.core.i18n.tr
import com.moreplex.moreplexplus.data.remote.dto.transaction.TransactionDto
import java.util.Calendar

private val typeFilters = listOf(
    "all" to "all_transactions",
    "airtime" to "airtime",
    "data" to "data",
    "electricity" to "electricity",
    "cable_tv" to "cable_tv"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionHistoryScreen(
    onBack: () -> Unit = {},
    viewModel: TransactionHistoryViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    var detail by remember { mutableStateOf<TransactionDto?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            // Non-tab screen hosted in MainScreen's Scaffold (which consumes the status-bar inset);
            // read the raw inset so the header clears the status bar.
            .padding(WindowInsets.statusBars.asPaddingValues())
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("close"), tint = Color.White)
            }
            Text(tr("transaction_history"), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }

        // Type filter chips
        LazyRowChips(
            selected = state.type,
            onSelect = viewModel::setType
        )

        // Month + Year filters
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MonthDropdown(state.month, Modifier.weight(1f), viewModel::setMonth)
            YearDropdown(state.year, Modifier.weight(1f), viewModel::setYear)
        }

        when {
            state.isLoading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Color(0xFFE50914), modifier = Modifier.size(28.dp), strokeWidth = 2.dp)
                }
            }
            state.transactions.isEmpty() -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(tr("no_transactions"), color = Color.Gray, fontSize = 14.sp)
                }
            }
            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.transactions) { tx ->
                        TransactionRow(tx) { detail = tx }
                    }
                }
            }
        }
    }

    detail?.let { tx ->
        TransactionDetailSheet(tx) { detail = null }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LazyRowChips(selected: String, onSelect: (String) -> Unit) {
    androidx.compose.foundation.lazy.LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(typeFilters) { (id, labelKey) ->
            val isSel = selected == id
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (isSel) Color(0xFFE50914) else Color(0xFF1A1A1A))
                    .border(1.dp, if (isSel) Color(0xFFE50914) else Color(0xFF333333), RoundedCornerShape(20.dp))
                    .clickable { onSelect(id) }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(tr(labelKey), fontSize = 13.sp, fontWeight = FontWeight.Medium,
                    color = if (isSel) Color.White else Color(0xFF9CA3AF))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MonthDropdown(month: Int?, modifier: Modifier, onSelect: (Int?) -> Unit) {
    val months = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )
    var expanded by remember { mutableStateOf(false) }
    val label = month?.let { months[it - 1] } ?: tr("all_transactions")
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }, modifier = modifier) {
        FilterField(label = tr("filter_by_month"), value = label, modifier = Modifier.menuAnchor())
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }, modifier = Modifier.background(Color(0xFF1A1A1A))) {
            DropdownMenuItem(text = { Text(tr("all_transactions"), color = Color.White) }, onClick = { onSelect(null); expanded = false })
            months.forEachIndexed { i, name ->
                DropdownMenuItem(text = { Text(name, color = Color.White) }, onClick = { onSelect(i + 1); expanded = false })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun YearDropdown(year: Int?, modifier: Modifier, onSelect: (Int?) -> Unit) {
    val current = Calendar.getInstance().get(Calendar.YEAR)
    val years = (current downTo current - 4).toList()
    var expanded by remember { mutableStateOf(false) }
    val label = year?.toString() ?: tr("all_transactions")
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }, modifier = modifier) {
        FilterField(label = tr("transaction_date"), value = label, modifier = Modifier.menuAnchor())
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }, modifier = Modifier.background(Color(0xFF1A1A1A))) {
            DropdownMenuItem(text = { Text(tr("all_transactions"), color = Color.White) }, onClick = { onSelect(null); expanded = false })
            years.forEach { y ->
                DropdownMenuItem(text = { Text(y.toString(), color = Color.White) }, onClick = { onSelect(y); expanded = false })
            }
        }
    }
}

@Composable
private fun FilterField(label: String, value: String, modifier: Modifier) {
    Column(modifier = modifier) {
        Text(label, color = Color(0xFF9CA3AF), fontSize = 11.sp)
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF1A1A1A))
                .border(1.dp, Color(0xFF333333), RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(value, color = Color.White, fontSize = 13.sp, maxLines = 1, modifier = Modifier.weight(1f))
            Icon(Icons.Default.KeyboardArrowDown, null, tint = Color(0xFF9CA3AF), modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun TransactionRow(tx: TransactionDto, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF1A1A1A))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(tx.serviceName ?: tx.formattedType ?: "—", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Spacer(Modifier.height(2.dp))
            Text(
                tx.phoneNumber ?: tx.meterNumber ?: tx.smartcardNumber ?: (tx.date ?: ""),
                color = Color(0xFF9CA3AF), fontSize = 12.sp, maxLines = 1
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text("₦${tx.amount?.toInt() ?: 0}", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(2.dp))
            Text(tx.status ?: "", color = statusColor(tx.status), fontSize = 11.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TransactionDetailSheet(tx: TransactionDto, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Color(0xFF111111)) {
        Column(modifier = Modifier.fillMaxWidth().padding(20.dp).padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(tr("transaction_details"), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            DetailRow(tr("transaction_type"), tx.formattedType ?: tx.transactionType)
            DetailRow(tr("service_name"), tx.serviceName)
            DetailRow(tr("transaction_amount"), tx.amount?.let { "₦${it.toInt()}" })
            DetailRow(tr("transaction_status"), tx.status)
            DetailRow(tr("phone"), tx.phoneNumber)
            DetailRow(tr("meter_number"), tx.meterNumber)
            DetailRow(tr("smartcard_number"), tx.smartcardNumber)
            DetailRow(tr("customer_name"), tx.customerName)
            DetailRow(tr("plan_name"), tx.planName)
            DetailRow(tr("transaction_id"), tx.transactionId)
            DetailRow(tr("request_id"), tx.requestId)
            DetailRow(tr("transaction_date"), tx.date ?: tx.createdAt)
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String?) {
    if (value.isNullOrBlank()) return
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Color(0xFF9CA3AF), fontSize = 13.sp, modifier = Modifier.weight(1f))
        Text(value, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
            textAlign = androidx.compose.ui.text.style.TextAlign.End, modifier = Modifier.weight(1.4f))
    }
}

private fun statusColor(status: String?): Color = when (status?.lowercase()) {
    "delivered", "success", "successful", "completed" -> Color(0xFF10B981)
    "failed", "vtpass_failed", "payment_failed" -> Color(0xFFE50914)
    else -> Color(0xFFEAB308)
}
