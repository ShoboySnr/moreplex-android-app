package com.moreplex.moreplexplus.presentation.fiber

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moreplex.moreplexplus.core.util.FiberPayments
import com.moreplex.moreplexplus.core.util.GeoData
import com.moreplex.moreplexplus.data.remote.dto.fiber.FiberPackage

private val RED = Color(0xFFE50914)
private val CARD = Color(0xFF1A1A1A)
private val FIELD = Color(0xFF111111)

private fun naira(n: Int) = "₦" + "%,d".format(n)

@Composable
fun FiberScreen(
    onBack: () -> Unit,
    viewModel: FiberViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var selected by remember { mutableStateOf<FiberPackage?>(null) }

    LaunchedEffect(state.paymentUrl) {
        val url = state.paymentUrl
        if (!url.isNullOrBlank()) {
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            } catch (_: Exception) {
            }
            viewModel.onPaymentUrlOpened()
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Text("Fiber (Internet)", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }

        when {
            state.loading -> Loading()
            state.verifying -> Info("Confirming your payment…")
            state.hasActive -> StatusView(state, viewModel)
            selected != null -> SetupView(selected!!, state, viewModel, onBack = { selected = null })
            else -> PackagesView(state) { selected = it }
        }

        state.error?.let {
            Text(it, color = RED, fontSize = 13.sp, modifier = Modifier.padding(16.dp))
        }
    }
}

@Composable
private fun Loading() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = RED)
    }
}

@Composable
private fun Info(text: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = RED)
            Spacer(Modifier.height(16.dp))
            Text(text, color = Color.White)
        }
    }
}

@Composable
private fun PackagesView(state: FiberUiState, onSelect: (FiberPackage) -> Unit) {
    Text(
        "Choose your Fiber plan",
        color = Color.White,
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(16.dp)
    )
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(state.packages) { pkg ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CARD, RoundedCornerShape(16.dp))
                    .border(1.dp, Color(0xFF333333), RoundedCornerShape(16.dp))
                    .clickable { onSelect(pkg) }
                    .padding(20.dp)
            ) {
                Text(pkg.name, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("${pkg.speedDown} Mbps", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    "${naira(pkg.price)} / ${FiberPayments.cycleLabel(pkg.billingCycle)}",
                    color = RED,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    if (pkg.fairUsageGb != null) "${pkg.fairUsageGb} GB fair usage" else "Unlimited data",
                    color = Color(0xFFBBBBBB),
                    fontSize = 13.sp
                )
                Text("Installation ${naira(pkg.installFee)}", color = Color(0xFFBBBBBB), fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun SetupView(pkg: FiberPackage, state: FiberUiState, viewModel: FiberViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val countries = remember { GeoData.countries(context) }
    var address by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var zip by remember { mutableStateOf("") }
    var stateName by remember { mutableStateOf("") }
    var country by remember(state.country) {
        mutableStateOf(countries.firstOrNull { it.name.equals(state.country, ignoreCase = true) }?.name ?: "")
    }
    val states = remember(country) { GeoData.statesOf(context, country) }
    var phone by remember { mutableStateOf("") }
    val providers = remember(state.country) { FiberPayments.providersForCountry(state.country) }
    var provider by remember(state.country) { mutableStateOf(providers.firstOrNull()?.id ?: "opay") }
    var menuOpen by remember { mutableStateOf(false) }
    val total = pkg.price + pkg.installFee + pkg.activationFee

    Column(modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Set up Moreplex Fiber", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)

        OutlinedTextField(
            value = address,
            onValueChange = { address = it },
            label = { Text("Installation address") },
            placeholder = { Text("Enter full complete address") },
            modifier = Modifier.fillMaxWidth()
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = city,
                onValueChange = { city = it },
                label = { Text("City") },
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = zip,
                onValueChange = { zip = it },
                label = { Text("Zip") },
                modifier = Modifier.weight(1f)
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FormDropdown(
                label = "Country",
                value = country,
                options = countries.map { it.name },
                modifier = Modifier.weight(1f)
            ) { country = it; stateName = "" }
            FormDropdown(
                label = "State",
                value = stateName,
                options = states,
                enabled = states.isNotEmpty(),
                modifier = Modifier.weight(1f)
            ) { stateName = it }
        }

        Box {
            OutlinedButton(onClick = { menuOpen = true }, modifier = Modifier.fillMaxWidth()) {
                Text(providers.firstOrNull { it.id == provider }?.name ?: provider, color = Color.White)
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                providers.forEach { p ->
                    DropdownMenuItem(text = { Text(p.name) }, onClick = { provider = p.id; menuOpen = false })
                }
            }
        }

        if (provider == "pawapay") {
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("Mobile money number") },
                modifier = Modifier.fillMaxWidth()
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth().background(CARD, RoundedCornerShape(12.dp)).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SummaryRow("${pkg.name} (${pkg.speedDown} Mbps)", naira(pkg.price))
            if (pkg.installFee > 0) SummaryRow("Installation", naira(pkg.installFee))
            if (pkg.activationFee > 0) SummaryRow("Activation", naira(pkg.activationFee))
            SummaryRow("Total", naira(total), bold = true)
        }

        Button(
            onClick = { viewModel.subscribeAndPay(pkg, address, city, zip, stateName, country, provider, phone) },
            enabled = !state.submitting && address.isNotBlank(),
            colors = ButtonDefaults.buttonColors(containerColor = RED),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (state.submitting) "Processing…" else "Subscribe & Pay", color = Color.White)
        }

        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
            Text("Back to plans", color = Color.White)
        }
    }
}

@Composable
private fun FormDropdown(
    label: String,
    value: String,
    options: List<String>,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    onSelect: (String) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        OutlinedButton(
            onClick = { if (enabled) open = true },
            enabled = enabled,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = value.ifEmpty { label },
                color = if (value.isEmpty()) Color(0xFFBBBBBB) else Color.White,
                maxLines = 1
            )
        }
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            modifier = Modifier.heightIn(max = 320.dp)
        ) {
            options.forEach { opt ->
                DropdownMenuItem(text = { Text(opt) }, onClick = { onSelect(opt); open = false })
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String, bold: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = if (bold) Color.White else Color(0xFFBBBBBB), fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)
        Text(value, color = Color.White, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)
    }
}

@Composable
private fun StatusView(state: FiberUiState, viewModel: FiberViewModel) {
    val ent = state.entitlement ?: return
    var menuOpen by remember { mutableStateOf(false) }
    var upgradeTo by remember { mutableStateOf<FiberPackage?>(null) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("My Fiber", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)

        Column(modifier = Modifier.fillMaxWidth().background(CARD, RoundedCornerShape(16.dp)).padding(20.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(ent.pkg?.name ?: "Moreplex Fiber", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text("● ${statusLabel(ent.status)}", color = RED, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(12.dp))
            Text("Speed: " + (ent.pkg?.speedDown?.let { "$it Mbps" } ?: "—"), color = Color(0xFFCCCCCC))
            Text("Bandwidth: " + (ent.bandwidthProfile ?: "—"), color = Color(0xFFCCCCCC))
            Text("Renews: " + (ent.expiresAt?.take(10) ?: "—"), color = Color(0xFFCCCCCC))
        }

        Button(
            onClick = { viewModel.renew() },
            enabled = !state.submitting,
            colors = ButtonDefaults.buttonColors(containerColor = RED),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (state.submitting) "Please wait…" else "Renew", color = Color.White)
        }

        if (state.packages.isNotEmpty()) {
            Box {
                OutlinedButton(onClick = { menuOpen = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(upgradeTo?.let { "Upgrade to ${it.name}" } ?: "Upgrade to…", color = Color.White)
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    state.packages.filter { it.id != ent.packageId }.forEach { p ->
                        DropdownMenuItem(
                            text = { Text("${p.name} (${p.speedDown} Mbps)") },
                            onClick = { upgradeTo = p; menuOpen = false }
                        )
                    }
                }
            }
            upgradeTo?.let { target ->
                Button(
                    onClick = { viewModel.upgrade(target.id) },
                    enabled = !state.submitting,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF333333)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Upgrade", color = Color.White)
                }
            }
        }
    }
}

private fun statusLabel(status: String): String =
    status.split("_").joinToString(" ") { it.lowercase().replaceFirstChar { c -> c.uppercase() } }
