package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.auth.DevicePasskeyAuthenticator
import com.example.auth.PasswordSecurity
import com.example.data.PasskeyRecoveryEligibility
import com.example.data.RecoveryPasswordIssued
import com.example.localization.AppLanguage
import com.example.localization.LocalStrings
import com.example.notifications.GoatNotificationHelper
import com.example.ui.components.LanguageTogglePill
import com.example.ui.components.TelegramSupportFloatingButton
import com.example.ui.theme.LocalBirrTapColors
import kotlinx.coroutines.delay

private const val MAX_FAILED_LOGIN_ATTEMPTS = 5
private const val LOCKOUT_DURATION_SECONDS = 30

@Composable
fun AuthScreen(
    hasRegisteredAccount: Boolean,
    savedPhone: String,
    activeCountryIso: String = "ET",
    rememberMeEnabled: Boolean,
    rememberedPassword: String,
    language: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onRegister: (displayName: String, phone: String, password: String, rememberMe: Boolean, onFinished: (String?) -> Unit) -> Unit,
    onLogin: (phone: String, password: String, rememberMe: Boolean, onFinished: (String?) -> Unit) -> Unit,
    onCheckRecoveryEligibility: (phone: String, onResult: (PasskeyRecoveryEligibility) -> Unit) -> Unit,
    onIssueRecoveryPassword: (phone: String, onResult: (Result<RecoveryPasswordIssued>) -> Unit) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val strings = LocalStrings.current
    val extended = LocalBirrTapColors.current
    val focusManager = LocalFocusManager.current
    var isRegisterMode by remember(hasRegisteredAccount) { mutableStateOf(!hasRegisteredAccount) }

    var displayName by remember { mutableStateOf("") }
    var phone by remember(hasRegisteredAccount, savedPhone) {
        mutableStateOf(if (hasRegisteredAccount) savedPhone else "")
    }
    var rememberMe by remember(rememberMeEnabled) { mutableStateOf(rememberMeEnabled) }
    var password by remember(hasRegisteredAccount, rememberMeEnabled, rememberedPassword) {
        mutableStateOf(
            if (hasRegisteredAccount && rememberMeEnabled && rememberedPassword.isNotEmpty()) {
                rememberedPassword
            } else {
                ""
            },
        )
    }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmPasswordVisible by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var recoverySuccessBanner by remember { mutableStateOf<String?>(null) }
    var showPasskeyNotActivatedDialog by remember { mutableStateOf(false) }
    var showReplaceAccountConfirmDialog by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }

    // Login brute-force throttling
    var failedAttempts by remember { mutableIntStateOf(0) }
    var lockoutSeconds by remember { mutableIntStateOf(0) }

    fun completeVerifiedRecovery() {
        onIssueRecoveryPassword(phone) { result ->
            result.onSuccess { issued ->
                errorMessage = null
                recoverySuccessBanner = if (issued.notificationSent) {
                    "Identity verified! A temporary password for ${issued.phoneNumber} (valid for ${issued.validMinutes} min) was sent to your notification bar. Log in with it and change your password in Settings."
                } else {
                    "Identity verified, but notifications are blocked for GOAT. Please enable notifications in Android Settings and tap Forgot Password again to receive your temporary password."
                }
            }.onFailure {
                errorMessage = "Unable to generate a temporary recovery password. Please try again."
            }
        }
    }

    val legacyPasskeyLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            completeVerifiedRecovery()
        } else {
            errorMessage = "Device passkey verification was canceled."
        }
    }

    fun launchDevicePasskeyRecovery() {
        DevicePasskeyAuthenticator.authenticate(
            context = context,
            title = "Verify It's You",
            subtitle = "Use your Fingerprint, Face ID, PIN, or Pattern to receive a short-time GOAT recovery password.",
            onVerified = { completeVerifiedRecovery() },
            onError = { msg -> errorMessage = msg },
            onLaunchLegacyCredentialIntent = { intent -> legacyPasskeyLauncher.launch(intent) },
        )
    }

    // Ensure POST_NOTIFICATIONS permission on Android 13+ before issuing recovery notification
    val recoveryNotificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted || GoatNotificationHelper.hasNotificationPermission(context)) {
            launchDevicePasskeyRecovery()
        } else {
            errorMessage = "Please allow GOAT notifications so we can deliver your short-time recovery password."
        }
    }

    fun handleForgotPasswordClick() {
        if (isSubmitting || lockoutSeconds > 0) return
        focusManager.clearFocus()
        errorMessage = null
        recoverySuccessBanner = null

        onCheckRecoveryEligibility(phone) { eligibility ->
            when (eligibility) {
                PasskeyRecoveryEligibility.INVALID_PHONE -> {
                    errorMessage = strings.authInvalidPhoneError
                }
                PasskeyRecoveryEligibility.NO_ACCOUNT -> {
                    errorMessage = strings.authNoAccountError
                }
                PasskeyRecoveryEligibility.PHONE_MISMATCH -> {
                    errorMessage = "Entered phone number does not match the registered GOAT account."
                }
                PasskeyRecoveryEligibility.ADMIN_NOT_SUPPORTED -> {
                    errorMessage = "Admin account does not support passkey password recovery."
                }
                PasskeyRecoveryEligibility.PASSKEY_NOT_ACTIVATED -> {
                    showPasskeyNotActivatedDialog = true
                }
                PasskeyRecoveryEligibility.ELIGIBLE -> {
                    if (
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !GoatNotificationHelper.hasNotificationPermission(context)
                    ) {
                        runCatching {
                            recoveryNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }.onFailure {
                            launchDevicePasskeyRecovery()
                        }
                    } else {
                        launchDevicePasskeyRecovery()
                    }
                }
            }
        }
    }

    LaunchedEffect(lockoutSeconds) {
        if (lockoutSeconds > 0) {
            delay(1_000L)
            lockoutSeconds -= 1
            if (lockoutSeconds == 0) {
                failedAttempts = 0
                errorMessage = null
            }
        }
    }

    fun mapErrorCode(code: String): String = when (code) {
        "INVALID_PHONE" -> strings.authInvalidPhoneError
        "INVALID_PASSWORD" -> strings.authWeakPasswordError
        "NO_ACCOUNT" -> strings.authNoAccountError
        "ACCOUNT_EXISTS" -> "This phone number is already registered. Please log in instead."
        else -> strings.authInvalidCredentialsError
    }

    fun executeRegistration() {
        isSubmitting = true
        onRegister(displayName, phone, password, rememberMe) { errorCode ->
            isSubmitting = false
            if (errorCode != null) {
                errorMessage = mapErrorCode(errorCode)
            }
        }
    }

    fun handleSubmit() {
        if (isSubmitting || lockoutSeconds > 0) return
        focusManager.clearFocus()
        errorMessage = null

        if (!PasswordSecurity.isValidPhone(phone, activeCountryIso)) {
            errorMessage = strings.authInvalidPhoneError
            return
        }

        if (isRegisterMode) {
            if (!PasswordSecurity.isValidPassword(password)) {
                errorMessage = strings.authWeakPasswordError
                return
            }
            if (password != confirmPassword) {
                errorMessage = strings.authPasswordMismatchError
                return
            }
            if (hasRegisteredAccount && !PasswordSecurity.isReservedAdminPhone(phone)) {
                val inputKey = PasswordSecurity.phoneMatchKey(phone)
                val storedKey = PasswordSecurity.phoneMatchKey(savedPhone)
                if (inputKey == storedKey) {
                    errorMessage = mapErrorCode("ACCOUNT_EXISTS")
                    return
                }
                showReplaceAccountConfirmDialog = true
                return
            }
            executeRegistration()
        } else {
            if (password.isEmpty()) {
                errorMessage = strings.authWeakPasswordError
                return
            }
            isSubmitting = true
            onLogin(phone, password, rememberMe) { errorCode ->
                isSubmitting = false
                if (errorCode != null) {
                    failedAttempts += 1
                    if (failedAttempts >= MAX_FAILED_LOGIN_ATTEMPTS) {
                        lockoutSeconds = LOCKOUT_DURATION_SECONDS
                        errorMessage = null
                    } else {
                        errorMessage = mapErrorCode(errorCode)
                    }
                } else {
                    failedAttempts = 0
                    lockoutSeconds = 0
                }
            }
        }
    }

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = extended.gold,
        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
        focusedLabelColor = extended.goldText,
        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        focusedLeadingIconColor = extended.goldText,
        unfocusedLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        focusedTextColor = MaterialTheme.colorScheme.onSurface,
        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
        cursorColor = extended.gold,
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top bar with expandable multi-language dropdown
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LanguageTogglePill(
                    currentLanguage = language,
                    onSelectLanguage = onSelectLanguage,
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Golden GOAT Brand Emblem
            Image(
                painter = painterResource(id = R.drawable.img_goat_logo),
                contentDescription = strings.appName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(92.dp)
                    .clip(CircleShape)
                    .border(2.5.dp, extended.gold, CircleShape),
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = strings.appName,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = extended.goldText,
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Mode Status Badge (New User -> Register | Returning User -> Log In)
            Surface(
                shape = RoundedCornerShape(50),
                color = if (isRegisterMode) extended.emeraldContainer else extended.gold.copy(alpha = 0.18f),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isRegisterMode) extended.emerald.copy(alpha = 0.45f) else extended.gold.copy(alpha = 0.5f),
                ),
                modifier = Modifier.testTag(if (isRegisterMode) "auth_mode_register_badge" else "auth_mode_login_badge"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (isRegisterMode) Icons.Rounded.PersonAdd else Icons.AutoMirrored.Rounded.Login,
                        contentDescription = null,
                        tint = if (isRegisterMode) extended.emeraldText else extended.goldText,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isRegisterMode) strings.authTabRegister else strings.authTabLogin,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isRegisterMode) extended.emeraldText else extended.goldText,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = if (isRegisterMode) strings.authRegisterTitle else strings.authLoginTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = if (isRegisterMode) strings.authRegisterSubtitle else strings.authLoginSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(22.dp))

            // Auth Form Card
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                ),
                border = BorderStroke(1.dp, extended.gold.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (isRegisterMode) {
                        OutlinedTextField(
                            value = displayName,
                            onValueChange = {
                                if (it.length <= 28) {
                                    displayName = it
                                    errorMessage = null
                                }
                            },
                            label = { Text(strings.authFullNameOptionalLabel) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = null,
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Next,
                            ),
                            keyboardActions = KeyboardActions(
                                onNext = { focusManager.moveFocus(FocusDirection.Down) },
                            ),
                            colors = textFieldColors,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_name_input"),
                        )
                    }

                    OutlinedTextField(
                        value = phone,
                        onValueChange = { input ->
                            val filtered = input.filter { it.isDigit() || it == '+' || it == ' ' || it == '-' }
                            if (filtered.length <= 20) {
                                phone = filtered
                                errorMessage = null
                            }
                        },
                        label = { Text(strings.authPhoneLabel) },
                        placeholder = { Text(strings.authPhonePlaceholder) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Phone,
                                contentDescription = null,
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Phone,
                            imeAction = ImeAction.Next,
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { focusManager.moveFocus(FocusDirection.Down) },
                        ),
                        colors = textFieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_phone_input"),
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            if (it.length <= 128) {
                                password = it
                                errorMessage = null
                            }
                        },
                        label = { Text(strings.authPasswordLabel) },
                        placeholder = { Text(strings.authPasswordPlaceholder) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                            )
                        },
                        trailingIcon = {
                            IconButton(
                                onClick = { passwordVisible = !passwordVisible },
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .testTag("auth_toggle_password_visibility"),
                            ) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (passwordVisible) strings.authHidePasswordDesc else strings.authShowPasswordDesc,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        },
                        visualTransformation = if (passwordVisible) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = if (isRegisterMode) ImeAction.Next else ImeAction.Done,
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { focusManager.moveFocus(FocusDirection.Down) },
                            onDone = { handleSubmit() },
                        ),
                        colors = textFieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_password_input"),
                    )

                    if (isRegisterMode) {
                        OutlinedTextField(
                            value = confirmPassword,
                            onValueChange = {
                                if (it.length <= 128) {
                                    confirmPassword = it
                                    errorMessage = null
                                }
                            },
                            label = { Text(strings.authConfirmPasswordLabel) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                )
                            },
                            trailingIcon = {
                                IconButton(
                                    onClick = { confirmPasswordVisible = !confirmPasswordVisible },
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                        .testTag("auth_toggle_confirm_visibility"),
                                ) {
                                    Icon(
                                        imageVector = if (confirmPasswordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (confirmPasswordVisible) strings.authHidePasswordDesc else strings.authShowPasswordDesc,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            },
                            visualTransformation = if (confirmPasswordVisible) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done,
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { handleSubmit() },
                            ),
                            colors = textFieldColors,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_confirm_password_input"),
                        )
                    }

                    // Remember Me checkbox + Forgot Password? action
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .defaultMinSize(minHeight = 48.dp)
                                .clickable { rememberMe = !rememberMe }
                                .padding(end = 6.dp)
                                .testTag("auth_remember_me_row"),
                        ) {
                            Checkbox(
                                checked = rememberMe,
                                onCheckedChange = { rememberMe = it },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = extended.gold,
                                    checkmarkColor = extended.onGold,
                                ),
                                modifier = Modifier.testTag("auth_remember_me_checkbox"),
                            )
                            Text(
                                text = strings.authRememberMeLabel,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }

                        if (!isRegisterMode) {
                            TextButton(
                                onClick = { handleForgotPasswordClick() },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("auth_forgot_password_button"),
                            ) {
                                Text(
                                    text = strings.authForgotPasswordCta,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = extended.goldText,
                                )
                            }
                        }
                    }

                    if (recoverySuccessBanner != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = extended.emeraldContainer,
                            border = BorderStroke(1.dp, extended.emerald),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_recovery_success_banner"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = extended.emerald,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = recoverySuccessBanner.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                        }
                    }

                    val activeBannerText = when {
                        lockoutSeconds > 0 -> strings.authTooManyAttemptsError(lockoutSeconds)
                        errorMessage != null -> errorMessage
                        else -> null
                    }

                    if (activeBannerText != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_error_banner"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = activeBannerText,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                            }
                        }
                    }

                    Button(
                        onClick = { handleSubmit() },
                        enabled = !isSubmitting && lockoutSeconds == 0,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = extended.gold,
                            contentColor = extended.onGold,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 54.dp)
                            .testTag("auth_submit_button"),
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                color = extended.onGold,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(22.dp),
                            )
                        } else {
                            Text(
                                text = if (isRegisterMode) strings.authRegisterCta else strings.authLoginCta,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }

                    TextButton(
                        onClick = {
                            val nextRegister = !isRegisterMode
                            isRegisterMode = nextRegister
                            errorMessage = null
                            recoverySuccessBanner = null
                            confirmPassword = ""
                            if (nextRegister) {
                                phone = ""
                                password = ""
                            } else {
                                phone = if (hasRegisteredAccount) savedPhone else ""
                                password = if (hasRegisteredAccount && rememberMeEnabled && rememberedPassword.isNotEmpty()) {
                                    rememberedPassword
                                } else {
                                    ""
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("auth_switch_mode_button"),
                    ) {
                        Text(
                            text = if (isRegisterMode) {
                                strings.authSwitchToLoginPrompt
                            } else {
                                strings.authSwitchToRegisterPrompt
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = extended.goldText,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Local Cryptographic Protection Note
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = extended.emeraldText,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = strings.authLocalSecurityNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(modifier = Modifier.height(72.dp))
        }

        TelegramSupportFloatingButton(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 18.dp),
        )
    }

    if (showPasskeyNotActivatedDialog) {
        AlertDialog(
            onDismissRequest = { showPasskeyNotActivatedDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Fingerprint,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(34.dp),
                )
            },
            title = {
                Text(
                    text = strings.passkeyNotActivatedTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Text(
                    text = strings.passkeyNotActivatedBody,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                Button(
                    onClick = { showPasskeyNotActivatedDialog = false },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extended.gold,
                        contentColor = extended.onGold,
                    ),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("passkey_not_activated_ok_button"),
                ) {
                    Text(strings.understoodCta, fontWeight = FontWeight.Bold)
                }
            },
        )
    }

    if (showReplaceAccountConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showReplaceAccountConfirmDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.PersonAdd,
                    contentDescription = null,
                    tint = extended.gold,
                    modifier = Modifier.size(32.dp),
                )
            },
            title = {
                Text(
                    text = strings.registerNewAccountDialogTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Text(
                    text = strings.registerNewAccountDialogBody(savedPhone),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            dismissButton = {
                TextButton(
                    onClick = { showReplaceAccountConfirmDialog = false },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                    Text(strings.cancelCta)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showReplaceAccountConfirmDialog = false
                        executeRegistration()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extended.gold,
                        contentColor = extended.onGold,
                    ),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("confirm_replace_account_button"),
                ) {
                    Text(strings.createAccountCta, fontWeight = FontWeight.Bold)
                }
            },
        )
    }
}
