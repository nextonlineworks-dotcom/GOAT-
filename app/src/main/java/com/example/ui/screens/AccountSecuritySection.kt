package com.example.ui.screens

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.auth.DevicePasskeyAuthenticator
import com.example.auth.PasswordSecurity
import com.example.localization.LocalStrings
import com.example.ui.theme.LocalBirrTapColors

@Composable
fun AccountSecuritySettingsCard(
    passkeyRecoveryEnabled: Boolean,
    loggedInWithTempPassword: Boolean,
    onSetPasskeyRecoveryEnabled: (Boolean) -> Unit,
    onChangePassword: (currentPassword: String, newPassword: String, onResult: (String?) -> Unit) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val strings = LocalStrings.current
    val extended = LocalBirrTapColors.current

    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var statusIsError by remember { mutableStateOf(false) }

    val legacyPasskeyLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            onSetPasskeyRecoveryEnabled(true)
            statusIsError = false
            statusMessage = "Device Passkey activated! You can now recover your password using Fingerprint, Face ID, PIN, or Pattern."
        } else {
            statusIsError = true
            statusMessage = "Device passkey verification was canceled."
        }
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        border = BorderStroke(
            width = if (loggedInWithTempPassword) 1.5.dp else 1.dp,
            color = if (loggedInWithTempPassword) extended.gold else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (loggedInWithTempPassword) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = extended.gold.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, extended.gold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("temp_password_change_banner"),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LockReset,
                            contentDescription = null,
                            tint = extended.goldText,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = strings.tempPasswordBannerNote,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            // Device Passkey Activation Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Fingerprint,
                    contentDescription = null,
                    tint = if (passkeyRecoveryEnabled) extended.emerald else extended.gold,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = strings.devicePasskeyRecoveryTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (passkeyRecoveryEnabled) extended.emeraldContainer else MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            Text(
                                text = if (passkeyRecoveryEnabled) strings.statusActiveLabel else strings.statusOffLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (passkeyRecoveryEnabled) extended.emeraldText else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = strings.devicePasskeyRecoverySub,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = passkeyRecoveryEnabled,
                    onCheckedChange = { wantEnable ->
                        statusMessage = null
                        if (wantEnable) {
                            DevicePasskeyAuthenticator.authenticate(
                                context = context,
                                title = "Activate GOAT Passkey",
                                subtitle = "Verify with your Fingerprint, Face ID, PIN, or Pattern to enable password recovery.",
                                onVerified = {
                                    onSetPasskeyRecoveryEnabled(true)
                                    statusIsError = false
                                    statusMessage = "Device Passkey activated! Forgot Password recovery is now enabled for your account."
                                },
                                onError = { errMsg ->
                                    statusIsError = true
                                    statusMessage = errMsg
                                },
                                onLaunchLegacyCredentialIntent = { intent ->
                                    legacyPasskeyLauncher.launch(intent)
                                },
                            )
                        } else {
                            onSetPasskeyRecoveryEnabled(false)
                            statusIsError = false
                            statusMessage = "Device Passkey Recovery turned off. Forgot Password recovery is now disabled."
                        }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFF1A1200),
                        checkedTrackColor = extended.gold,
                    ),
                    modifier = Modifier.testTag("passkey_recovery_switch"),
                )
            }

            if (statusMessage != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (statusIsError) MaterialTheme.colorScheme.errorContainer else extended.emeraldContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = if (statusIsError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = if (statusIsError) MaterialTheme.colorScheme.onErrorContainer else extended.emerald,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = statusMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = if (statusIsError) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Change Password Action
            Button(
                onClick = { showChangePasswordDialog = true },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (loggedInWithTempPassword) extended.gold else MaterialTheme.colorScheme.surface,
                    contentColor = if (loggedInWithTempPassword) extended.onGold else MaterialTheme.colorScheme.onSurface,
                ),
                border = if (loggedInWithTempPassword) null else BorderStroke(1.dp, extended.gold.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("settings_change_password_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Key,
                    contentDescription = null,
                    tint = if (loggedInWithTempPassword) extended.onGold else extended.goldText,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.changePasswordCta,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }

    if (showChangePasswordDialog) {
        ChangePasswordDialog(
            requireCurrentPassword = !loggedInWithTempPassword,
            onDismiss = { showChangePasswordDialog = false },
            onSubmit = { currentPwd, newPwd, onDone ->
                onChangePassword(currentPwd, newPwd) { err ->
                    if (err == null) {
                        showChangePasswordDialog = false
                        statusIsError = false
                        statusMessage = "Password updated successfully!"
                        onDone(null)
                    } else {
                        val friendly = when (err) {
                            "WRONG_CURRENT_PASSWORD" -> "Current password is incorrect."
                            "INVALID_NEW_PASSWORD" -> "New password must be at least 6 characters."
                            else -> "Unable to update password. Please try again."
                        }
                        onDone(friendly)
                    }
                }
            },
        )
    }
}

@Composable
private fun ChangePasswordDialog(
    requireCurrentPassword: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (currentPassword: String, newPassword: String, onDone: (String?) -> Unit) -> Unit,
) {
    val extended = LocalBirrTapColors.current
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showCurrent by remember { mutableStateOf(false) }
    var showNew by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        icon = {
            Icon(
                imageVector = Icons.Rounded.Security,
                contentDescription = null,
                tint = extended.gold,
                modifier = Modifier.size(30.dp),
            )
        },
        title = {
            Text(
                text = if (requireCurrentPassword) "Change Password" else "Set New Password",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!requireCurrentPassword) {
                    Text(
                        text = "Your identity was verified via Device Passkey. Choose a new password (at least 6 characters).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (requireCurrentPassword) {
                    OutlinedTextField(
                        value = currentPassword,
                        onValueChange = {
                            if (it.length <= 128) {
                                currentPassword = it
                                errorText = null
                            }
                        },
                        label = { Text("Current Password") },
                        singleLine = true,
                        visualTransformation = if (showCurrent) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showCurrent = !showCurrent }) {
                                Icon(
                                    imageVector = if (showCurrent) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = "Toggle password visibility",
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("change_pwd_current_input"),
                    )
                }

                OutlinedTextField(
                    value = newPassword,
                    onValueChange = {
                        if (it.length <= 128) {
                            newPassword = it
                            errorText = null
                        }
                    },
                    label = { Text("New Password") },
                    placeholder = { Text("At least 6 characters") },
                    singleLine = true,
                    visualTransformation = if (showNew) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showNew = !showNew }) {
                            Icon(
                                imageVector = if (showNew) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = "Toggle password visibility",
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("change_pwd_new_input"),
                )

                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = {
                        if (it.length <= 128) {
                            confirmPassword = it
                            errorText = null
                        }
                    },
                    label = { Text("Confirm New Password") },
                    singleLine = true,
                    visualTransformation = if (showNew) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("change_pwd_confirm_input"),
                )

                if (errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                enabled = !isSaving,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
            ) {
                Text("Cancel")
            }
        },
        confirmButton = {
            Button(
                enabled = !isSaving,
                colors = ButtonDefaults.buttonColors(
                    containerColor = extended.gold,
                    contentColor = extended.onGold,
                ),
                onClick = {
                    if (requireCurrentPassword && currentPassword.isEmpty()) {
                        errorText = "Please enter your current password."
                        return@Button
                    }
                    if (!PasswordSecurity.isValidPassword(newPassword)) {
                        errorText = "New password must be at least 6 characters."
                        return@Button
                    }
                    if (newPassword != confirmPassword) {
                        errorText = "New passwords do not match."
                        return@Button
                    }
                    isSaving = true
                    onSubmit(currentPassword, newPassword) { err ->
                        isSaving = false
                        if (err != null) {
                            errorText = err
                        }
                    }
                },
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("change_pwd_save_button"),
            ) {
                Text("Save Password", fontWeight = FontWeight.Bold)
            }
        },
    )
}
