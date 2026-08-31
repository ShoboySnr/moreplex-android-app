package com.moreplex.moreplexplus.presentation.more

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moreplex.moreplexplus.domain.model.Subscription
import com.moreplex.moreplexplus.presentation.components.ThreeDotsLoader
import androidx.hilt.navigation.compose.hiltViewModel
import com.moreplex.moreplexplus.core.i18n.tr

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionsScreen(
    onBackClick: () -> Unit,
    viewModel: SubscriptionsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { viewModel.loadSubscriptions() }

    val active = uiState.subscriptions.firstOrNull { it.status == 1 }
    val previous = uiState.subscriptions.filter { it.status != 1 }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tr("subscriptions"), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, contentDescription = tr("back"), tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Black)
            )
        },
        containerColor = Color.Black
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            when {
                uiState.isLoading -> {
                    Box(modifier = Modifier.align(Alignment.Center)) {
                        ThreeDotsLoader(dotSize = 10.dp, dotColor = Color(0xFFE50914))
                    }
                }
                uiState.error != null -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center).padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(uiState.error ?: "An error occurred", color = Color.White, fontSize = 14.sp)
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = { viewModel.loadSubscriptions() },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE50914))
                        ) { Text(tr("retry"), color = Color.White) }
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                        contentPadding = PaddingValues(bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Current subscription
                        item {
                            Text(
                                text = tr("your_current_subscription"),
                                fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White
                            )
                        }
                        if (active != null) {
                            item { CurrentSubscriptionCard(active) }
                        } else {
                            item { NoActiveSubscription() }
                        }

                        // Previous subscriptions
                        if (previous.isNotEmpty()) {
                            item {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = tr("previous_subscriptions"),
                                    fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color.White
                                )
                            }
                            items(previous.size) { idx ->
                                PreviousSubscriptionCard(previous[idx])
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NoActiveSubscription() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(tr("no_active_subscription"), color = Color.Gray, fontSize = 15.sp)
        Spacer(Modifier.height(4.dp))
        Text(tr("no_active_subscription_hint"), color = Color(0xFF6B7280), fontSize = 12.sp)
    }
}

@Composable
private fun CurrentSubscriptionCard(sub: Subscription) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color(0xFF1A1A1A),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            // Status badge at the top
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                StatusBadge(text = tr("active"), color = Color(0xFF10B981))
            }
            
            Spacer(Modifier.height(8.dp))
            
            // Package name below badge
            Text(
                text = sub.packageName,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.fillMaxWidth()
            )
            
            Spacer(Modifier.height(12.dp))
            Divider(color = Color(0xFF2A2A2A))
            Spacer(Modifier.height(12.dp))

            DetailRow(tr("price"), formatAmount(sub.amount))
            sub.endDate?.let { DetailRow(tr("expires"), formatDate(it)) }
            sub.paymentProvider?.takeIf { it.isNotBlank() }?.let {
                DetailRow(tr("provider"), it.replaceFirstChar { c -> c.uppercase() })
            }
            if (sub.isVoucher) {
                sub.code?.takeIf { it.isNotBlank() }?.let { DetailRow(tr("code"), it) }
                Spacer(Modifier.height(8.dp))
                Text(
                    tr("voucher_subscription_note"),
                    fontSize = 11.sp, color = Color.Gray,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                )
            }
        }
    }
}

@Composable
private fun PreviousSubscriptionCard(sub: Subscription) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color(0xFF141414),
        shape = RoundedCornerShape(10.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF2A2A2A))
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
            // Status badge at the top
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                StatusBadge(
                    text = if (sub.status == 0) tr("expired") else tr("inactive"),
                    color = Color(0xFF3A3A3A)
                )
            }
            
            Spacer(Modifier.height(6.dp))
            
            // Package name below badge
            Text(
                text = sub.packageName,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                modifier = Modifier.fillMaxWidth()
            )
            
            Spacer(Modifier.height(8.dp))
            sub.endDate?.let { DetailRow(tr("ended"), formatDate(it), compact = true) }
            sub.paymentProvider?.takeIf { it.isNotBlank() }?.let {
                DetailRow(tr("provider"), it.replaceFirstChar { c -> c.uppercase() }, compact = true)
            }
            sub.code?.takeIf { it.isNotBlank() }?.let { DetailRow(tr("code"), it, compact = true) }
        }
    }
}

@Composable
private fun StatusBadge(text: String, color: Color) {
    Surface(color = color, shape = RoundedCornerShape(6.dp)) {
        Text(
            text = text,
            fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = Color.White,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun DetailRow(label: String, value: String, compact: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = if (compact) 2.dp else 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = if (compact) 12.sp else 13.sp, color = Color.Gray)
        Text(
            value,
            fontSize = if (compact) 12.sp else 13.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White
        )
    }
}

private fun formatAmount(amount: String): String {
    val n = amount.toDoubleOrNull()
    return if (n != null && n > 0) {
        "₦%,.2f".format(n)
    } else {
        amount.ifBlank { "₦0.00" }
    }
}

private fun formatDate(raw: String): String {
    return try {
        val inputFormat = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US)
        val date = inputFormat.parse(raw)
        if (date != null) {
            val outputFormat = java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.getDefault())
            outputFormat.format(date)
        } else {
            raw.substringBefore("T").substringBefore(" ").ifBlank { raw }
        }
    } catch (e: Exception) {
        raw.substringBefore("T").substringBefore(" ").ifBlank { raw }
    }
}
