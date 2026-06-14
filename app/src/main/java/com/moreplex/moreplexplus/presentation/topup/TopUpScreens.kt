package com.moreplex.moreplexplus.presentation.topup

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val OPERATORS = listOf("MTN", "Airtel", "Glo", "9mobile")
private val AIRTIME_AMOUNTS = listOf("100", "200", "500", "1000", "2000")
private val DATA_BUNDLES = listOf(
    "500MB • 1 day" to "300",
    "1GB • 7 days" to "500",
    "2GB • 30 days" to "1000",
    "5GB • 30 days" to "2500",
    "10GB • 30 days" to "4000"
)

@Composable
fun AirtimeScreen(onBack: () -> Unit) = TopUpScreen(title = "Airtime", isData = false, onBack = onBack)

@Composable
fun DataScreen(onBack: () -> Unit) = TopUpScreen(title = "Data", isData = true, onBack = onBack)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TopUpScreen(title: String, isData: Boolean, onBack: () -> Unit) {
    val context = LocalContext.current
    var operator by remember { mutableStateOf(OPERATORS.first()) }
    var operatorExpanded by remember { mutableStateOf(false) }
    var phone by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var selectedBundle by remember { mutableStateOf<Int?>(null) }

    val canContinue = phone.isNotBlank() && (if (isData) selectedBundle != null else amount.isNotBlank())

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Black)
            )
        },
        containerColor = Color.Black
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Text(
                text = if (isData) "Buy a data bundle" else "Top up airtime",
                fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White
            )
            Spacer(Modifier.height(20.dp))

            // Network operator
            FieldLabel("Network")
            Box {
                FieldBox(onClick = { operatorExpanded = true }) {
                    Text(operator, color = Color.White, fontSize = 16.sp, modifier = Modifier.weight(1f))
                    Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = Color.White)
                }
                DropdownMenu(
                    expanded = operatorExpanded,
                    onDismissRequest = { operatorExpanded = false },
                    modifier = Modifier.background(Color(0xFF1F1F1F))
                ) {
                    OPERATORS.forEach { op ->
                        DropdownMenuItem(
                            text = { Text(op, color = Color.White) },
                            onClick = { operator = op; operatorExpanded = false }
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Phone number
            FieldLabel("Phone number")
            OutlinedTextField(
                value = phone,
                onValueChange = { if (it.length <= 11) phone = it.filter { c -> c.isDigit() } },
                placeholder = { Text("e.g. 08012345678", color = Color(0xFF6B7280)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                colors = fieldColors()
            )

            Spacer(Modifier.height(16.dp))

            if (isData) {
                FieldLabel("Choose a bundle")
                DATA_BUNDLES.forEachIndexed { index, (label, price) ->
                    val selected = selectedBundle == index
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) Color(0xFFE50914).copy(alpha = 0.15f) else Color(0xFF1A1A1A))
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) Color(0xFFE50914) else Color(0xFF333333),
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable { selectedBundle = index }
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(label, color = Color.White, fontSize = 15.sp)
                        Text("₦$price", color = if (selected) Color(0xFFE50914) else Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                FieldLabel("Amount")
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it.filter { c -> c.isDigit() } },
                    placeholder = { Text("Enter amount", color = Color(0xFF6B7280)) },
                    leadingIcon = { Text("₦", color = Color.White, fontSize = 18.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = fieldColors()
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AIRTIME_AMOUNTS.forEach { amt ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF1A1A1A))
                                .clickable { amount = amt }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text("₦$amt", color = Color.White, fontSize = 13.sp)
                        }
                    }
                }
            }

            Spacer(Modifier.height(28.dp))

            Button(
                onClick = {
                    android.widget.Toast.makeText(
                        context,
                        "$title purchase is coming soon",
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                },
                enabled = canContinue,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFE50914),
                    contentColor = Color.White,
                    disabledContainerColor = Color(0xFFE50914).copy(alpha = 0.4f),
                    disabledContentColor = Color.White
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Continue", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(text, fontSize = 13.sp, color = Color(0xFF9CA3AF), modifier = Modifier.padding(bottom = 6.dp))
}

@Composable
private fun FieldBox(onClick: () -> Unit, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(8.dp))
            .border(1.dp, Color(0xFF404040), RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Color(0xFFE50914),
    unfocusedBorderColor = Color(0xFF404040),
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    cursorColor = Color(0xFFE50914)
)
