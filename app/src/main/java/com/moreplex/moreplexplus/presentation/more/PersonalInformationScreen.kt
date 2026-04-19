package com.moreplex.moreplexplus.presentation.more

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
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.rememberAsyncImagePainter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonalInformationScreen(
    onBackClick: () -> Unit,
    viewModel: PersonalInformationViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var selectedProfile by remember { mutableStateOf<com.moreplex.moreplexplus.domain.model.Profile?>(null) }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (selectedProfile != null) "Edit Profile" else "Personal Information",
                        color = Color.White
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
                            contentDescription = "Back",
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
                    onProfileClick = { profile ->
                        selectedProfile = profile
                    },
                    onRetry = { viewModel.loadProfiles() }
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
    onProfileClick: (com.moreplex.moreplexplus.domain.model.Profile) -> Unit,
    onRetry: () -> Unit
) {
    when {
        isLoading -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Color(0xFFE50914))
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
                        Text("Retry")
                    }
                }
            }
            return
        }
    }
    
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(profiles) { profile ->
            ProfileCard(
                profile = profile,
                isActive = profile.id.toString() == activeProfileId,
                onClick = { onProfileClick(profile) }
            )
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
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Profile Image
            if (profile.picture != null) {
                Image(
                    painter = rememberAsyncImagePainter(profile.picture),
                    contentDescription = profile.name,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
            } else {
                Surface(
                    modifier = Modifier.size(64.dp),
                    shape = CircleShape,
                    color = Color(0xFF2A2A2A)
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = profile.name,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
                if (isActive) {
                    Text(
                        text = "Current Profile",
                        fontSize = 12.sp,
                        color = Color(0xFFE50914)
                    )
                }
            }
            
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = Color.Gray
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
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Profile Image
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier.size(100.dp),
                shape = CircleShape,
                color = Color(0xFF2A2A2A)
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.padding(24.dp)
                )
            }
        }
        
        Text(
            text = "Change Picture",
            fontSize = 14.sp,
            color = Color(0xFFE50914),
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .clickable { /* TODO: Change picture */ }
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Name Field
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Profile Name", color = Color.Gray) },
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
                .height(56.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFFE50914)
            ),
            shape = RoundedCornerShape(8.dp)
        ) {
            Text(
                text = "Save Changes",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

