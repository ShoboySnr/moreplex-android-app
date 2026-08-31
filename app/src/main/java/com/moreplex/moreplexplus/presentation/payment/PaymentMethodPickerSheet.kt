package com.moreplex.moreplexplus.presentation.payment

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.CurrencyBitcoin
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moreplex.moreplexplus.core.i18n.tr
import com.moreplex.moreplexplus.core.util.PaymentMethod

/**
 * Bottom-sheet list of payment methods. The caller routes on selection. Shared by the
 * subscription and VTU screens.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentMethodPickerSheet(
    methods: List<PaymentMethod>,
    price: Double = 0.0,
    country: String = "",
    walletEnabled: Boolean = false,
    onSelect: (PaymentMethod) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0F0F0F)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 28.dp)) {
            Text(
                text = tr("choose_payment_method"),
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            methods.forEach { method ->
                PaymentMethodRow(
                    method = method,
                    price = price,
                    country = country,
                    walletEnabled = walletEnabled,
                    onClick = { onSelect(method) }
                )
            }
        }
    }
}

@Composable
private fun PaymentMethodRow(
    method: PaymentMethod,
    price: Double,
    country: String,
    walletEnabled: Boolean = false,
    onClick: () -> Unit
) {
    val (icon: ImageVector, titleKey, subtitleKey) = when (method) {
        PaymentMethod.CARD -> Triple(Icons.Filled.CreditCard, "pay_with_card", "card_bank_transfer")
        PaymentMethod.MOBILE_MONEY -> Triple(Icons.Filled.Smartphone, "mobile_money_payment", "pay_with_mobile_money")
        PaymentMethod.CRYPTO -> Triple(Icons.Filled.CurrencyBitcoin, "pay_with_crypto", "pay_with_crypto_subtitle")
        PaymentMethod.WALLET -> Triple(Icons.Filled.Wallet, "pay_with_wallet", "wallet_payment_subtitle")
        PaymentMethod.VOUCHER -> Triple(Icons.Filled.ConfirmationNumber, "pay_with_voucher", "voucher_payment_subtitle")
    }

    val (isDisabled, noticeKey) = com.moreplex.moreplexplus.core.util.PaymentMethods.getDisabledState(method, price, country, walletEnabled)

    Surface(
        color = Color(0xFF1A1A1A),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .clickable(enabled = !isDisabled) { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
                .then(if (isDisabled) Modifier else Modifier),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (isDisabled) Color(0xFF9CA3AF) else Color(0xFFE50914),
                modifier = Modifier.size(26.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    tr(titleKey),
                    color = if (isDisabled) Color(0xFF9CA3AF) else Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    tr(subtitleKey),
                    color = Color(0xFF9CA3AF),
                    fontSize = 12.sp
                )
                if (noticeKey != null) {
                    Text(
                        tr(noticeKey),
                        color = Color(0xFFFFC107),
                        fontSize = 11.sp,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            Icon(
                Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = Color(0xFF9CA3AF),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
