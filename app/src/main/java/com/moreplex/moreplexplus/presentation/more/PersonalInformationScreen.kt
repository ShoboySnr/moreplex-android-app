package com.moreplex.moreplexplus.presentation.more

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moreplex.moreplexplus.presentation.components.ThreeDotsLoader
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.rememberAsyncImagePainter
import com.moreplex.moreplexplus.core.i18n.tr

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonalInformationScreen(
    onBackClick: () -> Unit,
    viewModel: PersonalInformationViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedProfile by remember { mutableStateOf<com.moreplex.moreplexplus.domain.model.Profile?>(null) }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (selectedProfile != null) tr("edit_profile") else tr("personal_information"),
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (selectedProfile != null) {
                            selectedProfile = null
                        } else {
                            onBackClick()
                        }
                    }) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = tr("back"),
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Black
                )
            )
        },
        containerColor = Color.Black
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (selectedProfile != null) {
                ProfileEditForm(
                    profile = selectedProfile!!,
                    onSave = { name ->
                        viewModel.updateProfile(
                            profileId = selectedProfile!!.id,
                            name = name,
                            language = "en",  // Default language
                            pictureUri = null
                        )
                        selectedProfile = null
                    }
                )
            } else {
                ProfilesList(
                    profiles = uiState.profiles,
                    activeProfileId = uiState.activeProfileId,
                    isLoading = uiState.isLoading,
                    error = uiState.error,
                    isRequestingInfo = uiState.isRequestingInfo,
                    infoRequestSent = uiState.infoRequestSent,
                    estimatedTime = uiState.estimatedTime,
                    onProfileClick = { profile ->
                        selectedProfile = profile
                    },
                    onRetry = { viewModel.loadProfiles() },
                    onRequestInfo = { viewModel.requestPersonalInfo() }
                )
            }
            
            // Show success/error messages
            uiState.successMessage?.let { message ->
                LaunchedEffect(message) {
                    // Show snackbar or toast
                    viewModel.clearMessages()
                }
            }
        }
    }
}

@Composable
private fun ProfilesList(
    profiles: List<com.moreplex.moreplexplus.domain.model.Profile>,
    activeProfileId: String?,
    isLoading: Boolean,
    error: String?,
    isRequestingInfo: Boolean,
    infoRequestSent: Boolean,
    estimatedTime: String?,
    onProfileClick: (com.moreplex.moreplexplus.domain.model.Profile) -> Unit,
    onRetry: () -> Unit,
    onRequestInfo: () -> Unit
) {
    when {
        isLoading -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                ThreeDotsLoader(
                    dotSize = 12.dp,
                    dotColor = Color(0xFFE50914)
                )
            }
            return
        }
        error != null -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = error,
                        color = Color.White,
                        fontSize = 16.sp
                    )
                    Button(
                        onClick = onRetry,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFE50914)
                        )
                    ) {
                        Text(tr("retry"), color = androidx.compose.ui.graphics.Color.White)
                    }
                }
            }
            return
        }
    }
    
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(profiles, key = { it.id }) { profile ->
            ProfileCard(
                profile = profile,
                isActive = profile.id.toString() == activeProfileId,
                onClick = { onProfileClick(profile) }
            )
        }

        item {
            Spacer(modifier = Modifier.height(8.dp))
            PersonalInfoAccessCard(
                isRequesting = isRequestingInfo,
                requestSent = infoRequestSent,
                estimatedTime = estimatedTime,
                onRequestInfo = onRequestInfo
            )
        }
    }
}

@Composable
private fun PersonalInfoAccessCard(
    isRequesting: Boolean,
    requestSent: Boolean,
    estimatedTime: String?,
    onRequestInfo: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color(0xFF1A1A1A),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            if (requestSent) {
                Text(
                    text = tr("check_your_email"),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = tr("info_email_sent"),
                    fontSize = 12.sp,
                    color = Color.Gray,
                    lineHeight = 16.sp
                )
                if (estimatedTime != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Estimated time to process: $estimatedTime",
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                }
            } else {
                Text(
                    text = tr("request_info_copy"),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = tr("data_export_notice"),
                    fontSize = 12.sp,
                    color = Color.Gray,
                    lineHeight = 16.sp
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onRequestInfo,
                    enabled = !isRequesting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFE50914),
                        disabledContainerColor = Color(0xFFE50914).copy(alpha = 0.5f)
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    if (isRequesting) {
                        ThreeDotsLoader(dotSize = 8.dp, dotColor = Color.White)
                    } else {
                        Text(text = tr("request"), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileCard(
    profile: com.moreplex.moreplexplus.domain.model.Profile,
    isActive: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        color = Color(0xFF1A1A1A),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Profile Image
            if (profile.picture != null) {
                Image(
                    painter = rememberAsyncImagePainter(profile.picture),
                    contentDescription = profile.name,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
            } else {
                Surface(
                    modifier = Modifier.size(48.dp),
                    shape = CircleShape,
                    color = Color(0xFF2A2A2A)
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = profile.name,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
                if (isActive) {
                    Text(
                        text = tr("current_profile"),
                        fontSize = 11.sp,
                        color = Color(0xFFE50914)
                    )
                }
            }

            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = Color.Gray,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun ProfileEditForm(
    profile: com.moreplex.moreplexplus.domain.model.Profile,
    onSave: (String) -> Unit
) {
    var name by remember { mutableStateOf(profile.name) }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Profile Image
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier.size(80.dp),
                shape = CircleShape,
                color = Color(0xFF2A2A2A)
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.padding(18.dp)
                )
            }
        }

        Text(
            text = tr("change_picture"),
            fontSize = 13.sp,
            color = Color(0xFFE50914),
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .clickable { /* TODO: Change picture */ }
        )

        Spacer(modifier = Modifier.height(10.dp))
        
        // Name Field
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(tr("profile_name"), color = Color.Gray) },
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = Color(0xFFE50914),
                unfocusedBorderColor = Color.Gray
            )
        )
        
        
        Spacer(modifier = Modifier.weight(1f))
        
        // Save Button
        Button(
            onClick = { onSave(name) },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFFE50914)
            ),
            shape = RoundedCornerShape(8.dp)
        ) {
            Text(
                text = tr("save_changes"),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

