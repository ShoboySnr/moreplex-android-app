package com.moreplex.moreplexplus.presentation.payment

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.moreplex.moreplexplus.core.i18n.tr
import com.moreplex.moreplexplus.core.util.MobileMoneyProvider
import com.moreplex.moreplexplus.presentation.components.ThreeDotsLoader

enum class MobileMoneyStatus { IDLE, SUBMITTING, WAITING, SUCCESS, FAILED, TIMEOUT }

@Composable
fun MobileMoneyModal(
    title: String,
    subtitle: String?,
    providers: List<MobileMoneyProvider>,
    status: MobileMoneyStatus,
    message: String?,
    onSubmit: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var phoneNumber by remember { mutableStateOf("") }
    var selectedProvider by remember { mutableStateOf("") }
    var providerExpanded by remember { mutableStateOf(false) }
    val isBusy = status == MobileMoneyStatus.SUBMITTING || status == MobileMoneyStatus.WAITING

    Dialog(onDismissRequest = { if (!isBusy) onDismiss() }) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFF1A1A1A),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                when (status) {
                    MobileMoneyStatus.WAITING, MobileMoneyStatus.SUBMITTING -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            ThreeDotsLoader(dotSize = 10.dp, dotColor = Color(0xFFE50914))
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = if (status == MobileMoneyStatus.WAITING) tr("waiting_for_payment") else tr("processing"),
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
                    MobileMoneyStatus.TIMEOUT -> {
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
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(color = Color(0xFF2A2A2A), shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(title, color = Color.White, fontWeight = FontWeight.SemiBold)
                                if (!subtitle.isNullOrBlank()) {
                                    Text(subtitle, color = Color.Gray, fontSize = 13.sp)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))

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

                        if (status == MobileMoneyStatus.FAILED && message != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(tr(message), color = Color(0xFFE50914), fontSize = 13.sp)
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
