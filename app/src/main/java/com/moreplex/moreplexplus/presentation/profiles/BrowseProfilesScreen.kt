package com.moreplex.moreplexplus.presentation.profiles

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moreplex.moreplexplus.presentation.components.ThreeDotsLoader
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.moreplex.moreplexplus.core.i18n.tr
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.moreplex.moreplexplus.data.local.preferences.PreferencesManager
import com.moreplex.moreplexplus.domain.model.Profile
import kotlinx.coroutines.launch

@Composable
fun BrowseProfilesScreen(
    preferencesManager: PreferencesManager,
    onProfileSelected: (Profile) -> Unit,
    onAddProfile: () -> Unit,
    onEditProfile: (Profile) -> Unit,
    viewModel: BrowseProfilesViewModel = hiltViewModel()
) {
    var showEditIcons by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val switchDeviceTitle = tr("switch_device")

    val changePaymentLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == com.moreplex.moreplexplus.presentation.payment.PaymentWebViewActivity.RESULT_SUCCESS) {
            viewModel.retryAfterChangePayment()
        }
    }

    // Reload profiles whenever this screen returns to the foreground (e.g. coming back
    // from Edit Profile) so an updated profile picture reflects immediately.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.loadProfiles()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        Image(
            painter = painterResource(id = com.moreplex.moreplexplus.R.drawable.browse_profiles),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.7f))
        )
        
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = tr("profiles_who_title"),
                fontSize = 32.sp,
                lineHeight = 40.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = tr("profiles_who_subtitle"),
                fontSize = 15.sp,
                color = Color.Gray,
                textAlign = TextAlign.Center
            )
            
            Spacer(modifier = Modifier.height(32.dp))

            if (state.isLoading) {
                ThreeDotsLoader(
                    dotSize = 7.dp,
                    dotColor = Color(0xFFE50914)
                )
            } else if (state.error != null) {
                Text(
                    text = state.error ?: tr("an_error_occurred"),
                    color = Color.Red,
                    fontSize = 16.sp,
                    textAlign = TextAlign.Center
                )
            } else {
                // Narrow width + tighter spacing so avatars pack closely instead of spreading.
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .widthIn(max = 260.dp)
                ) {
                    items(state.profiles, key = { it.id }) { profile ->
                    ProfileItem(
                        profile = profile,
                        showEditIcon = showEditIcons,
                        onClick = {
                            if (showEditIcons) {
                                onEditProfile(profile)
                            } else {
                                // Enforce concurrent-device limit before activating the profile
                                viewModel.selectProfile(profile) {
                                    onProfileSelected(profile)
                                }
                            }
                        }
                        )
                    }
                    
                    if (state.profiles.size < 4) {
                        item {
                            AddProfileItem(
                                onClick = onAddProfile
                            )
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(32.dp))

                Button(
                    onClick = { showEditIcons = !showEditIcons },
                    modifier = Modifier
                        .width(200.dp)
                        .height(48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF3A3939),
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = if (showEditIcons) tr("done") else tr("manage_profiles"),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White
                    )
                }
            }
        }

        // Concurrent device limit reached
        if (state.deviceLimitError != null) {
            AlertDialog(
                onDismissRequest = { viewModel.clearDeviceLimitError() },
                title = { Text(tr("device_limit_reached"), color = Color.White) },
                text = { Text(state.deviceLimitError ?: "", color = Color.Gray) },
                containerColor = Color(0xFF1A1A1A),
                confirmButton = {
                    TextButton(
                        onClick = { viewModel.clearDeviceLimitError() },
                        colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFE50914))
                    ) { Text(tr("ok")) }
                }
            )
        }

        // Device change beyond the free allowance — pay the change fee to switch device.
        if (state.deviceChangeRequired) {
            val fee = state.changeFee
            val feeLabel = fee?.amount?.let {
                if (fee.currency == "NGN") "₦${"%,d".format(it)}" else "${fee.currency} ${"%,d".format(it)}"
            } ?: ""
            AlertDialog(
                onDismissRequest = { viewModel.dismissDeviceChange() },
                title = { Text(tr("switch_device"), color = Color.White) },
                text = {
                    Text(
                        "${tr("device_change_fee_message")}${if (feeLabel.isNotEmpty()) " ($feeLabel)" else ""}.",
                        color = Color.Gray
                    )
                },
                containerColor = Color(0xFF1A1A1A),
                confirmButton = {
                    TextButton(
                        onClick = {
                            viewModel.startChangePurchase("https://and.moreplex.com/devices/payment?type=change") { url, reference ->
                                val intent = android.content.Intent(context, com.moreplex.moreplexplus.presentation.payment.PaymentWebViewActivity::class.java).apply {
                                    putExtra(com.moreplex.moreplexplus.presentation.payment.PaymentWebViewActivity.EXTRA_PAYMENT_URL, url)
                                    putExtra(com.moreplex.moreplexplus.presentation.payment.PaymentWebViewActivity.EXTRA_TITLE, switchDeviceTitle)
                                    putExtra(com.moreplex.moreplexplus.presentation.payment.PaymentWebViewActivity.EXTRA_REQUEST_ID, reference)
                                    putExtra(com.moreplex.moreplexplus.presentation.payment.PaymentWebViewActivity.EXTRA_VERIFY_TYPE, "device_change")
                                }
                                changePaymentLauncher.launch(intent)
                            }
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFE50914))
                    ) { Text(if (feeLabel.isNotEmpty()) "${tr("pay")} $feeLabel" else tr("pay")) }
                },
                dismissButton = {
                    TextButton(
                        onClick = { viewModel.dismissDeviceChange() },
                        colors = ButtonDefaults.textButtonColors(contentColor = Color.Gray)
                    ) { Text(tr("cancel")) }
                }
            )
        }
    }
}

@Composable
fun ProfileItem(
    profile: Profile,
    showEditIcon: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(4.dp)
    ) {
        Box(
            modifier = Modifier.size(90.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(90.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF808080))
                    .border(2.dp, Color.White.copy(alpha = 0.3f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(profile.picture?.takeIf { it.isNotEmpty() })
                        .crossfade(true)
                        // Always fetch fresh so an updated picture reflects immediately
                        .memoryCachePolicy(CachePolicy.DISABLED)
                        .diskCachePolicy(CachePolicy.DISABLED)
                        .placeholder(com.moreplex.moreplexplus.R.drawable.default_user)
                        .error(com.moreplex.moreplexplus.R.drawable.default_user)
                        .fallback(com.moreplex.moreplexplus.R.drawable.default_user)
                        .build(),
                    contentDescription = profile.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            
            if (showEditIcon) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(Color(0xFF3A3939))
                        .border(2.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = tr("edit"),
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
        
        Spacer(modifier = Modifier.height(12.dp))
        
        Text(
            text = profile.name,
            fontSize = 14.sp,
            color = Color.White,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun AddProfileItem(
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(90.dp)
                .clip(CircleShape)
                .background(Color(0xFF3A3939))
                .border(2.dp, Color.White.copy(alpha = 0.3f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = tr("add_profile"),
                tint = Color.White,
                modifier = Modifier.size(36.dp)
            )
        }
        
        Spacer(modifier = Modifier.height(12.dp))
        
        Text(
            text = tr("add_profile"),
            fontSize = 14.sp,
            color = Color.White,
            textAlign = TextAlign.Center
        )
    }
}
