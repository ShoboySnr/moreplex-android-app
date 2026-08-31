package com.moreplex.moreplexplus.presentation.wallet

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.moreplex.moreplexplus.core.i18n.tr
import com.moreplex.moreplexplus.data.remote.dto.transaction.TransactionDto

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletScreen(
    onBackClick: () -> Unit,
    onFundWallet: () -> Unit,
    onTransactionHistory: () -> Unit,
    viewModel: WalletViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.loadBalance()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        tr("wallet").replaceFirstChar { it.uppercase() },
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = tr("back"),
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Black)
            )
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
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = Color(0xFFE50914)
                    )
                }
                uiState.error != null -> {
                    Text(
                        text = uiState.error ?: tr("an_error_occurred"),
                        color = Color.Gray,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(16.dp)
                    )
                }
                else -> {
                    val symbol = uiState.symbol.ifEmpty { if (uiState.currency.isEmpty()) "" else uiState.currency + " " }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        BalanceCard(
                            balance = uiState.balance,
                            symbol = symbol
                        )

                        FundButton(onFundWallet = onFundWallet)

                        TransactionsSection(
                            transactions = uiState.transactions,
                            symbol = symbol,
                            onViewMore = onTransactionHistory
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BalanceCard(
    balance: Double,
    symbol: String
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color(0xFF1A1A1A),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = tr("available_balance"),
                fontSize = 14.sp,
                color = Color.Gray
            )
            Text(
                text = "$symbol${String.format("%.2f", balance)}",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}

@Composable
private fun FundButton(onFundWallet: () -> Unit) {
    Button(
        onClick = onFundWallet,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFFE50914)
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Add,
            contentDescription = null,
            tint = Color.White
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = tr("fund_wallet"),
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White
        )
    }
}

@Composable
private fun TransactionsSection(
    transactions: List<TransactionDto>,
    symbol: String,
    onViewMore: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = tr("recent_transactions"),
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White
        )

        if (transactions.isEmpty()) {
            Text(
                text = tr("no_transactions"),
                fontSize = 14.sp,
                color = Color.Gray,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 28.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        } else {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color(0xFF1A1A1A),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column {
                    transactions.take(5).forEachIndexed { index, tx ->
                        TransactionRow(tx = tx, symbol = symbol)
                        if (index < transactions.take(5).lastIndex) {
                            HorizontalDivider(color = Color(0xFF262626))
                        }
                    }
                }
            }

            TextButton(
                onClick = onViewMore,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = tr("view_more"),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFE50914)
                )
            }
        }
    }
}

@Composable
private fun TransactionRow(tx: TransactionDto, symbol: String) {
    val label = tx.formattedType ?: tx.serviceName ?: tx.transactionType ?: tr("transaction")
    val date = tx.date ?: tx.createdAt
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label.replaceFirstChar { it.uppercase() },
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
            if (date != null) {
                Text(text = date, fontSize = 12.sp, color = Color.Gray)
            }
        }
        Text(
            text = "$symbol${String.format("%.2f", tx.amount ?: 0.0)}",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
    }
}
