package com.moreplex.moreplexplus.presentation.auth.verifyemail

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.moreplex.moreplexplus.R
import com.moreplex.moreplexplus.core.i18n.tr
import com.moreplex.moreplexplus.presentation.components.ThreeDotsLoader

@Composable
fun VerifyEmailScreen(
    // Pre-filled email from registration/login
    prefillEmail: String = "",
    onVerified: (hasActiveSubscription: Boolean) -> Unit,
    onLogout: () -> Unit = {},
    onNavigateBack: () -> Unit,
    viewModel: VerifyEmailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { viewModel.start(prefillEmail) }

    LaunchedEffect(uiState.isSuccess) {
        if (uiState.isSuccess) onVerified(uiState.hasActiveSubscription)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        Image(
            painter = painterResource(id = R.drawable.browse_profiles),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.7f))
        )

        // Centered content with the logout at the top-right of the section.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(WindowInsets.statusBars.asPaddingValues())
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 440.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Logout — top-right of this section
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = { viewModel.logout(onLogout) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE50914)),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Text(tr("logout"), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Spacer(modifier = Modifier.height(48.dp))
                Image(
                    painter = painterResource(id = R.drawable.moreplexplus_logo),
                    contentDescription = null,
                    modifier = Modifier.height(44.dp)
                )
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = tr("verify_email"),
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = tr("verify_email_link_sent"),
                    fontSize = 14.sp,
                    color = Color.Gray,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp
                )
                if (uiState.email.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = uiState.email,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    ThreeDotsLoader(dotSize = 7.dp, dotColor = Color(0xFFE50914))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = tr("waiting_for_verification"),
                        fontSize = 13.sp,
                        color = Color.Gray
                    )
                }

                uiState.info?.let {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(tr(it), color = Color(0xFF10B981), fontSize = 13.sp, textAlign = TextAlign.Center)
                }
                uiState.error?.let {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(tr(it), color = Color(0xFFE50914), fontSize = 13.sp, textAlign = TextAlign.Center)
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = { viewModel.sendLink(uiState.email) },
                    enabled = !uiState.isSendingLink,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFE50914),
                        disabledContainerColor = Color(0xFFE50914).copy(alpha = 0.5f)
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    if (uiState.isSendingLink) {
                        ThreeDotsLoader(dotSize = 8.dp, dotColor = Color.White)
                    } else {
                        Text(tr("resend_verification_link"), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                TextButton(onClick = { viewModel.checkNow() }) {
                    Text(tr("ive_verified_my_email"), color = Color.White, fontSize = 14.sp)
                }
            }
        }
    }
}
