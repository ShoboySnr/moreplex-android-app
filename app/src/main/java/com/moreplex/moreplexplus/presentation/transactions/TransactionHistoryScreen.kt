package com.moreplex.moreplexplus.presentation.transactions

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.moreplex.moreplexplus.R
import com.moreplex.moreplexplus.core.i18n.tr
import com.moreplex.moreplexplus.data.remote.dto.transaction.TransactionDto
import java.util.Calendar

private val typeFilters = listOf(
    "all" to "all_transactions",
    "wallet" to "pay_with_wallet",
    "airtime" to "airtime",
    "data" to "data",
    "electricity" to "electricity"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionHistoryScreen(
    onBack: () -> Unit = {},
    preSelectedType: String? = null,
    viewModel: TransactionHistoryViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var detail by remember { mutableStateOf<TransactionDto?>(null) }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val pullState = androidx.compose.material3.pulltorefresh.rememberPullToRefreshState()

    LaunchedEffect(Unit) {
        if (!preSelectedType.isNullOrBlank()) viewModel.setType(preSelectedType)
    }

    // Pull-to-refresh
    if (pullState.isRefreshing) {
        LaunchedEffect(true) { viewModel.refresh() }
    }
    LaunchedEffect(state.isRefreshing) { if (!state.isRefreshing) pullState.endRefresh() }

    // Infinite scroll: load the next page when near the end
    val shouldLoadMore by remember {
        derivedStateOf {
            val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            state.transactions.isNotEmpty() && last >= state.transactions.size - 3
        }
    }
    LaunchedEffect(shouldLoadMore) { if (shouldLoadMore) viewModel.loadMore() }

    // Surface newer transactions while the screen stays open
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(20_000)
            viewModel.autoRefresh()
        }
    }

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

        Box(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(pullState.nestedScrollConnection)
        ) {
            when {
                state.isLoading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Color(0xFFE50914), modifier = Modifier.size(28.dp), strokeWidth = 2.dp)
                    }
                }
                state.transactions.isEmpty() -> {
                    com.moreplex.moreplexplus.presentation.components.RefreshableEmptyState {
                        Text(tr("no_transactions"), color = Color.Gray, fontSize = 14.sp)
                    }
                }
                else -> {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(state.transactions, key = { it.id ?: it.requestId ?: it.hashCode() }) { tx ->
                            TransactionRow(tx) { detail = tx }
                        }
                        if (state.isLoadingMore) {
                            item {
                                Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = Color(0xFFE50914), modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                                }
                            }
                        }
                    }
                }
            }
            androidx.compose.material3.pulltorefresh.PullToRefreshContainer(
                state = pullState,
                modifier = Modifier.align(Alignment.TopCenter),
                containerColor = Color(0xFF1A1A1A),
                contentColor = Color(0xFFE50914)
            )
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
    val years = (current downTo 2024).toList()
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
                tx.phoneNumber ?: tx.meterNumber ?: tx.smartcardNumber ?: formatTxDate(tx.date),
                color = Color(0xFF9CA3AF), fontSize = 12.sp, maxLines = 1
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text("₦${tx.amount?.toInt() ?: 0}", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(2.dp))
            Text(tx.status?.let { transactionStatusLabel(it) } ?: "", color = statusColor(tx.status), fontSize = 11.sp, fontWeight = FontWeight.Medium)
        }
    }
}

// Full-screen transaction detail (mirrors the iOS TransactionDetailView). Shown as a
// full-screen dialog so it overlays whatever screen launched it.
@Composable
fun TransactionDetailSheet(tx: TransactionDto, onDismiss: () -> Unit) {
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        TransactionDetailContent(tx, onDismiss)
    }
}

@Composable
private fun TransactionDetailContent(tx: TransactionDto, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var shareMenu by remember { mutableStateOf(false) }
    val receiptTitle = tr("transaction_receipt")
    val receiptFooter = tr("thank_you_message")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(WindowInsets.statusBars.asPaddingValues())
    ) {
        TiledWatermark(modifier = Modifier.matchParentSize())

        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar: back + title + share
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("close"), tint = Color.White)
                }
                Text(
                    tr("transaction_details"), color = Color.White, fontSize = 18.sp,
                    fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f)
                )
                Box {
                    IconButton(onClick = { shareMenu = true }) {
                        Icon(Icons.Default.Share, contentDescription = tr("share"), tint = Color(0xFFE50914))
                    }
                    DropdownMenu(expanded = shareMenu, onDismissRequest = { shareMenu = false },
                        modifier = Modifier.background(Color(0xFF1A1A1A))) {
                        DropdownMenuItem(
                            text = { Text(tr("share_as_image"), color = Color.White) },
                            onClick = { shareMenu = false; TransactionReceipt.shareImage(context, tx, receiptTitle, receiptFooter) }
                        )
                        DropdownMenuItem(
                            text = { Text(tr("share_as_pdf"), color = Color.White) },
                            onClick = { shareMenu = false; TransactionReceipt.sharePdf(context, tx, receiptTitle, receiptFooter) }
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header card: icon, type, amount, status
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF1A1A1A))
                        .padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFE50914).copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(typeIcon(tx.transactionType), null, tint = Color(0xFFE50914), modifier = Modifier.size(40.dp))
                    }
                    Text(tx.formattedType ?: tx.transactionType ?: "", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(tx.amount?.let { "₦${it.toInt()}" } ?: "", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                    StatusBadge(tx.status)
                }

                // Details card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF1A1A1A))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DetailRow(tr("service_name"), tx.serviceName)
                    DetailRow(tr("payment_method"), tx.paymentMethod?.uppercase())
                    DetailRow(tr("phone"), tx.phoneNumber)
                    DetailRow(tr("meter_number"), tx.meterNumber)
                    DetailRow(tr("smartcard_number"), tx.smartcardNumber)
                    DetailRow(tr("customer_name"), tx.customerName)
                    DetailRow(tr("plan_name"), tx.planName)
                    DetailRow(tr("token"), tx.token)
                    DetailRow(tr("transaction_id"), tx.transactionId)
                    DetailRow(tr("request_id"), tx.requestId)
                    DetailRow(tr("transaction_date"), formatTxDate(tx.date ?: tx.createdAt))
                }
            }
        }
    }
}

@Composable
private fun StatusBadge(status: String?) {
    val c = statusColor(status)
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(c.copy(alpha = 0.2f))
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            status?.let { transactionStatusLabel(it) } ?: "",
            color = c, fontSize = 13.sp, fontWeight = FontWeight.SemiBold
        )
    }
}

private fun typeIcon(type: String?): androidx.compose.ui.graphics.vector.ImageVector = when (type?.lowercase()) {
    "airtime" -> Icons.Default.Phone
    "data" -> Icons.Default.Wifi
    "electricity" -> Icons.Default.Bolt
    "subscription" -> Icons.Default.Subscriptions
    else -> Icons.Default.ReceiptLong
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

private fun maskPersonal(s: String): String {
    val t = s.trim()
    if (t.contains("@")) return "${t.substringBefore("@").take(1)}***@${t.substringAfter("@", "")}"
    if (t.length <= 4) return "*".repeat(maxOf(t.length, 3))
    return "${t.take(3)}****${t.takeLast(2)}"
}

private fun buildShareText(tx: TransactionDto): String {
    val lines = mutableListOf("Moreplex+ Transaction")
    (tx.formattedType ?: tx.transactionType)?.let { lines.add("Type: $it") }
    tx.serviceName?.let { lines.add("Service: $it") }
    tx.amount?.let { lines.add("Amount: ₦${it.toInt()}") }
    tx.status?.let { lines.add("Status: $it") }
    tx.paymentMethod?.let { lines.add("Payment: ${it.uppercase()}") }
    (tx.phoneNumber ?: tx.meterNumber ?: tx.smartcardNumber)?.let { lines.add("Recipient: ${maskPersonal(it)}") }
    tx.planName?.let { lines.add("Plan: $it") }
    tx.token?.let { lines.add("Token: $it") }
    (tx.transactionId ?: tx.requestId)?.let { lines.add("Reference: $it") }
    (tx.date ?: tx.createdAt)?.let { lines.add("Date: ${formatTxDate(it)}") }
    return lines.joinToString("\n")
}

private fun statusColor(status: String?): Color = when (status?.lowercase()) {
    "delivered", "success", "successful", "completed" -> Color(0xFF10B981)
    "failed", "vtpass_failed", "payment_failed" -> Color(0xFFE50914)
    else -> Color(0xFFEAB308)
}


@Composable
private fun TiledWatermark(
    modifier: Modifier = Modifier,
    opacity: Float = 0.05f,
    tileWidth: Int = 130,
    spacing: Int = 36
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .rotate(-30f),
            verticalArrangement = Arrangement.spacedBy(spacing.dp)
        ) {
            repeat(12) {
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.dp)) {
                    repeat(6) {
                        Image(
                            painter = painterResource(id = R.drawable.moreplexplus_logo),
                            contentDescription = null,
                            modifier = Modifier
                                .width(tileWidth.dp)
                                .alpha(opacity)
                        )
                    }
                }
            }
        }
    }
}


/** Parses a backend timestamp (ISO-8601 or "yyyy-MM-dd HH:mm:ss" UTC) into a human-readable date. */
fun formatTxDate(raw: String?): String {
    if (raw.isNullOrBlank()) return ""
    val patterns = listOf(
        "yyyy-MM-dd'T'HH:mm:ssXXX",
        "yyyy-MM-dd'T'HH:mm:ss.SSSSSSXXX",
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd'T'HH:mm:ss.SSSSSS'Z'",
        "yyyy-MM-dd HH:mm:ss"
    )
    for (p in patterns) {
        try {
            val parser = java.text.SimpleDateFormat(p, java.util.Locale.US)
            if (p.endsWith("'Z'") || p == "yyyy-MM-dd HH:mm:ss") {
                parser.timeZone = java.util.TimeZone.getTimeZone("UTC")
            }
            val d = parser.parse(raw) ?: continue
            return java.text.SimpleDateFormat("MMM d, yyyy h:mm a", java.util.Locale.getDefault()).format(d)
        } catch (_: Exception) { /* try next */ }
    }
    return raw
}
