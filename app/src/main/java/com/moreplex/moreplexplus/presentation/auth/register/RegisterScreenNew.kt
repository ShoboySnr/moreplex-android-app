package com.moreplex.moreplexplus.presentation.auth.register

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moreplex.moreplexplus.presentation.components.ThreeDotsLoader
import androidx.hilt.navigation.compose.hiltViewModel
import com.moreplex.moreplexplus.domain.model.Country
import com.moreplex.moreplexplus.core.i18n.tr

// Brand palette (no new colors introduced)
private val Brand = Color(0xFFE50914)
private val FieldBg = Color(0xFF141414)
private val FieldBorder = Color(0xFF2A2A2A)
private val MutedText = Color(0xFF9CA3AF)
private val PlaceholderText = Color(0xFF6B7280)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterScreenNew(
    onRegisterSuccess: () -> Unit,
    onNavigateToSelectPlan: () -> Unit,
    onNavigateToLogin: () -> Unit,
    onNavigateBack: () -> Unit,
    viewModel: RegisterViewModel = hiltViewModel()
) {
    val focusManager = LocalFocusManager.current
    val scrollState = rememberScrollState()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var firstname by remember { mutableStateOf("") }
    var surname by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var voucherCode by remember { mutableStateOf("") }
    var country by remember { mutableStateOf("") }
    var selectedCountryName by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmPasswordVisible by remember { mutableStateOf(false) }
    var expandedCountry by remember { mutableStateOf(false) }
    var showErrorDialog by remember { mutableStateOf(false) }

    val countries = Country.getAllCountries()

    LaunchedEffect(uiState.isSuccess) {
        if (uiState.isSuccess) {
            if (uiState.voucherRedeemed) onRegisterSuccess() else onNavigateToSelectPlan()
        }
    }

    LaunchedEffect(uiState.error) {
        if (uiState.error != null) showErrorDialog = true
    }

    if (showErrorDialog && uiState.error != null) {
        AlertDialog(
            onDismissRequest = { showErrorDialog = false; viewModel.clearError() },
            title = { Text(tr("registration_error"), color = Color.White) },
            text = { Text(uiState.error ?: "", color = Color.White) },
            confirmButton = {
                TextButton(onClick = { showErrorDialog = false; viewModel.clearError() }) {
                    Text(tr("ok"), color = Brand)
                }
            },
            containerColor = Color(0xFF1F1F1F)
        )
    }

    Scaffold(
        topBar = {
            Surface(modifier = Modifier.fillMaxWidth(), color = Color.Black) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    androidx.compose.foundation.layout.Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clickable(onClick = onNavigateBack),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.ArrowBack,
                            contentDescription = tr("back"),
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        },
        containerColor = Color.Black
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(scrollState)
                .padding(horizontal = 32.dp)
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = com.moreplex.moreplexplus.R.drawable.moreplex_logo),
                contentDescription = "Moreplex+ Logo",
                modifier = Modifier.height(44.dp),
                contentScale = ContentScale.Fit
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Hero heading
            Text(
                text = tr("create_account"),
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = tr("profiles_who_subtitle"),
                color = MutedText,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(0.9f)
            )

            Spacer(modifier = Modifier.height(28.dp))

            // First + last name side by side
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AuthField(
                    value = firstname,
                    onValueChange = { firstname = it },
                    label = tr("firstname"),
                    placeholder = tr("enter_firstname"),
                    leadingIcon = Icons.Default.Person,
                    modifier = Modifier.weight(1f),
                    onImeNext = { focusManager.moveFocus(FocusDirection.Next) }
                )
                AuthField(
                    value = surname,
                    onValueChange = { surname = it },
                    label = tr("lastname"),
                    placeholder = tr("enter_lastname"),
                    leadingIcon = Icons.Default.Person,
                    modifier = Modifier.weight(1f),
                    onImeNext = { focusManager.moveFocus(FocusDirection.Down) }
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            AuthField(
                value = email,
                onValueChange = { email = it },
                label = tr("email"),
                placeholder = tr("enter_email"),
                leadingIcon = Icons.Default.Email,
                keyboardType = KeyboardType.Email,
                onImeNext = { focusManager.moveFocus(FocusDirection.Down) }
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Country selector (styled to match the fields)
            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = selectedCountryName,
                    onValueChange = {},
                    label = { Text(tr("country")) },
                    placeholder = { Text(tr("select_country")) },
                    leadingIcon = { Icon(Icons.Default.Public, contentDescription = null) },
                    trailingIcon = { Icon(Icons.Default.ArrowDropDown, contentDescription = null) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { expandedCountry = true },
                    enabled = false,
                    readOnly = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        disabledBorderColor = FieldBorder,
                        disabledContainerColor = FieldBg,
                        disabledLabelColor = MutedText,
                        disabledTextColor = Color.White,
                        disabledPlaceholderColor = PlaceholderText,
                        disabledLeadingIconColor = MutedText,
                        disabledTrailingIconColor = MutedText
                    )
                )

                DropdownMenu(
                    expanded = expandedCountry,
                    onDismissRequest = { expandedCountry = false },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp)
                        .background(Color(0xFF1F1F1F))
                ) {
                    countries.forEach { countryItem ->
                        DropdownMenuItem(
                            text = { Text(text = countryItem.name, color = Color.White) },
                            onClick = {
                                country = countryItem.name
                                selectedCountryName = countryItem.name
                                expandedCountry = false
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            AuthField(
                value = password,
                onValueChange = { password = it },
                label = tr("password"),
                placeholder = tr("enter_password"),
                leadingIcon = Icons.Default.Lock,
                keyboardType = KeyboardType.Password,
                isPassword = true,
                visible = passwordVisible,
                onToggleVisible = { passwordVisible = !passwordVisible },
                onImeNext = { focusManager.moveFocus(FocusDirection.Down) }
            )

            Spacer(modifier = Modifier.height(14.dp))

            AuthField(
                value = confirmPassword,
                onValueChange = { confirmPassword = it },
                label = tr("confirm_password"),
                placeholder = tr("enter_confirm_password"),
                leadingIcon = Icons.Default.Lock,
                keyboardType = KeyboardType.Password,
                isPassword = true,
                visible = confirmPasswordVisible,
                onToggleVisible = { confirmPasswordVisible = !confirmPasswordVisible },
                onImeNext = { focusManager.moveFocus(FocusDirection.Down) }
            )

            Spacer(modifier = Modifier.height(14.dp))

            AuthField(
                value = voucherCode,
                onValueChange = { voucherCode = it },
                label = tr("voucher_code_optional"),
                placeholder = tr("enter_voucher_code"),
                leadingIcon = Icons.Default.CardGiftcard,
                imeAction = ImeAction.Done,
                onImeDone = { focusManager.clearFocus() }
            )

            Spacer(modifier = Modifier.height(28.dp))

            Button(
                onClick = {
                    viewModel.register(
                        firstname = firstname,
                        surname = surname,
                        email = email,
                        country = country,
                        password = password,
                        confirmPassword = confirmPassword,
                        voucherCode = voucherCode.ifBlank { null }
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                enabled = !uiState.isLoading,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Brand,
                    contentColor = Color.White,
                    disabledContainerColor = Brand.copy(alpha = 0.5f),
                    disabledContentColor = Color.White
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                if (uiState.isLoading) {
                    ThreeDotsLoader(dotSize = 8.dp, dotColor = Color.White)
                } else {
                    Text(tr("create_account"), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = tr("already_have_account"), color = MutedText, fontSize = 14.sp)
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = tr("login"),
                    color = Brand,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { onNavigateToLogin() }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    leadingIcon: ImageVector,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    onImeNext: () -> Unit = {},
    onImeDone: () -> Unit = {},
    isPassword: Boolean = false,
    visible: Boolean = false,
    onToggleVisible: () -> Unit = {}
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        // Single-line + ellipsis so a long hint (e.g. "Enter your first name") can't wrap to a
        // second line in the narrow half-width name fields and make them taller than the rest.
        placeholder = { Text(placeholder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        leadingIcon = { Icon(leadingIcon, contentDescription = null) },
        visualTransformation = if (isPassword && !visible) PasswordVisualTransformation() else VisualTransformation.None,
        trailingIcon = if (isPassword) {
            {
                IconButton(onClick = onToggleVisible) {
                    Icon(
                        imageVector = if (visible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                        contentDescription = if (visible) tr("hide_password") else tr("show_password")
                    )
                }
            }
        } else null,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
        keyboardActions = KeyboardActions(onNext = { onImeNext() }, onDone = { onImeDone() }),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Brand,
            unfocusedBorderColor = FieldBorder,
            focusedContainerColor = FieldBg,
            unfocusedContainerColor = FieldBg,
            focusedLabelColor = Brand,
            unfocusedLabelColor = MutedText,
            cursorColor = Brand,
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedPlaceholderColor = PlaceholderText,
            unfocusedPlaceholderColor = PlaceholderText,
            focusedLeadingIconColor = Brand,
            unfocusedLeadingIconColor = MutedText,
            focusedTrailingIconColor = Color.White,
            unfocusedTrailingIconColor = MutedText
        )
    )
}
