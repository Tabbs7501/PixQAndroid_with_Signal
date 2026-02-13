@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.pixqandroid.ui.settings

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.example.pixqandroid.data.AppPrefs
import com.example.pixqandroid.data.chat.PixQApi
import com.example.pixqandroid.model.PixQSettings
import com.example.pixqandroid.ui.theme.PixQTeal

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onThemeChanged: (Boolean) -> Unit,
    onSignOut: () -> Unit = {}
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val statusTopPx = WindowInsets.statusBars.getTop(density)
    val statusTopDp = (statusTopPx.toFloat() / density.density).dp

    var showAccountInfoDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var showSetPinDialog by remember { mutableStateOf(false) }

    val userName = remember { AppPrefs.getName(context).ifBlank { "—" } }
    val userEmail = remember { AppPrefs.getEmail(context).ifBlank { "—" } }
    val userPhone = remember { AppPrefs.getPhone(context).ifBlank { "—" } }
    val userPixQ = remember { AppPrefs.getPixQNumber(context) }

    LaunchedEffect(Unit) {
        PixQSettings.nightModeEnabled = AppPrefs.getNightModeEnabled(context)
        PixQSettings.notificationsEnabled = AppPrefs.getNotificationsEnabled(context)
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = statusTopDp)
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp, end = 16.dp, top = 6.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // Scrollable settings
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // DISPLAY
                SettingsSection(title = "Display") {
                    SettingsCard(
                        icon = Icons.Filled.DarkMode,
                        title = "Night mode",
                        subtitle = "Reduces brightness for comfortable use in the dark.",
                        checked = PixQSettings.nightModeEnabled,
                        onCheckedChange = { enabled ->
                            PixQSettings.nightModeEnabled = enabled
                            AppPrefs.setNightModeEnabled(context, enabled)
                            onThemeChanged(enabled)
                        }
                    )
                }

                // NOTIFICATIONS
                SettingsSection(title = "Notifications") {
                    SettingsCard(
                        icon = Icons.Filled.Notifications,
                        title = "Notifications",
                        subtitle = "Receive alerts for new messages and activity.",
                        checked = PixQSettings.notificationsEnabled,
                        onCheckedChange = { enabled ->
                            PixQSettings.notificationsEnabled = enabled
                            AppPrefs.setNotificationsEnabled(context, enabled)
                        }
                    )
                }

                // PRIVACY
                SettingsSection(title = "Privacy") {
                    SettingsCard(
                        icon = Icons.Filled.VisibilityOff,
                        title = "Appear offline",
                        subtitle = "Other people will see you as offline.",
                        checked = PixQSettings.appearOfflineEverywhere,
                        onCheckedChange = {
                            PixQSettings.appearOfflineEverywhere = it
                            AppPrefs.setAppearOffline(context, it)
                            PixQApi.setOnlinePresence(!it)
                        }
                    )
                    Spacer(Modifier.height(10.dp))
                    SettingsCard(
                        icon = Icons.Filled.Timer,
                        title = "Disappearing messages",
                        subtitle = "Messages automatically disappear after a period of time.",
                        checked = PixQSettings.disappearingMessagesEnabled,
                        onCheckedChange = {
                            PixQSettings.disappearingMessagesEnabled = it
                            AppPrefs.setDisappearingMessages(context, it)
                        }
                    )
                    Spacer(Modifier.height(10.dp))
                    SettingsCard(
                        icon = Icons.Filled.DoneAll,
                        title = "Read receipts",
                        subtitle = "Let others see when you've read their messages.",
                        checked = PixQSettings.readReceiptsEnabled,
                        onCheckedChange = {
                            PixQSettings.readReceiptsEnabled = it
                            AppPrefs.setReadReceiptsEnabled(context, it)
                        }
                    )
                }

                // SECURITY
                SettingsSection(title = "Security") {
                    SettingsCard(
                        icon = Icons.Filled.Lock,
                        title = "App Lock",
                        subtitle = "Require PIN or fingerprint to open PixQ.",
                        checked = PixQSettings.appLockEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled) {
                                showSetPinDialog = true
                            } else {
                                PixQSettings.appLockEnabled = false
                                AppPrefs.setAppLockEnabled(context, false)
                                AppPrefs.setPinHash(context, "")
                                AppPrefs.setBiometricEnabled(context, false)
                            }
                        }
                    )
                    if (PixQSettings.appLockEnabled) {
                        Spacer(Modifier.height(10.dp))
                        SettingsCard(
                            icon = Icons.Filled.Fingerprint,
                            title = "Fingerprint unlock",
                            subtitle = "Use biometrics to unlock the app.",
                            checked = AppPrefs.isBiometricEnabled(context),
                            onCheckedChange = { enabled ->
                                AppPrefs.setBiometricEnabled(context, enabled)
                            }
                        )
                    }
                }

                // DASHBOARDS
                SettingsSection(title = "Dashboards") {
                    SettingsCard(
                        icon = Icons.Filled.Dashboard,
                        title = "Turn off dashboards everywhere",
                        subtitle = "Dashboards will be hidden across the entire app.",
                        checked = PixQSettings.hideDashboardsEverywhere,
                        onCheckedChange = { PixQSettings.hideDashboardsEverywhere = it }
                    )
                }

                // ACCOUNT INFO
                SettingsSection(title = "Account") {
                    SettingsTapCard(
                        icon = Icons.Filled.Person,
                        title = "Account info",
                        subtitle = "View your name, age, email, phone and PixQ number.",
                        onClick = { showAccountInfoDialog = true }
                    )
                }

                // LEGAL
                SettingsSection(title = "Legal") {
                    SettingsTapCard(
                        icon = Icons.Filled.Policy,
                        title = "Privacy statement",
                        subtitle = "Read our privacy policy.",
                        onClick = { showPrivacyDialog = true }
                    )
                }

                // SIGN OUT
                Spacer(Modifier.height(4.dp))
                Surface(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                Icons.Filled.Logout,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Sign out",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "Sign out of your PixQ account",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // DELETE ACCOUNT
                Surface(
                    onClick = { showDeleteAccountDialog = true },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                Icons.Filled.DeleteForever,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Delete account",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "Permanently remove your account and data",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))
            }
        }

        if (showAccountInfoDialog) {
            AccountInfoDialog(
                name = userName,
                email = userEmail,
                phone = userPhone,
                pixqNumber = userPixQ,
                onDismiss = { showAccountInfoDialog = false }
            )
        }

        if (showPrivacyDialog) {
            PrivacyStatementDialog(onDismiss = { showPrivacyDialog = false })
        }

        if (showDeleteAccountDialog) {
            DeleteAccountDialog(
                onDismiss = { showDeleteAccountDialog = false },
                onConfirm = {
                    showDeleteAccountDialog = false
                    PixQApi.deleteAccount { success ->
                        if (success) {
                            AppPrefs.setOnboardingDone(context, false)
                            Toast.makeText(context, "Account deleted", Toast.LENGTH_SHORT).show()
                            onSignOut()
                        } else {
                            Toast.makeText(context, "Failed to delete account", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            )
        }

        if (showSetPinDialog) {
            SetPinDialog(
                onDismiss = { showSetPinDialog = false },
                onPinSet = { pin ->
                    showSetPinDialog = false
                    AppPrefs.setPinHash(context, AppPrefs.hashPin(pin))
                    AppPrefs.setAppLockEnabled(context, true)
                    PixQSettings.appLockEnabled = true
                    Toast.makeText(context, "App Lock enabled", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit
) {
    Column {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )
        content()
    }
}

@Composable
private fun SettingsCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier
                    .height(40.dp)
                    .width(40.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = PixQTeal,
                    modifier = Modifier.padding(8.dp)
                )
            }

            Spacer(Modifier.width(14.dp))

            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.width(10.dp))

            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.surface,
                    checkedTrackColor = PixQTeal,
                    uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            )
        }
    }
}

@Composable
private fun AccountInfoDialog(
    name: String,
    email: String,
    phone: String,
    pixqNumber: String,
    onDismiss: () -> Unit
) {
    val rows = listOf(
        "Name" to name,
        "Email" to email,
        "Phone" to phone,
        "PixQ #" to pixqNumber
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Account Info") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rows.forEach { (label, value) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = value,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = PixQTeal)
            }
        }
    )
}

@Composable
private fun SettingsTapCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 4.dp,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier
                    .height(40.dp)
                    .width(40.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = PixQTeal,
                    modifier = Modifier.padding(8.dp)
                )
            }

            Spacer(Modifier.width(14.dp))

            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PrivacyStatementDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Privacy Statement") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Your privacy is important to us. PixQ is built with " +
                            "end-to-end encryption powered by the Signal Protocol, " +
                            "ensuring that only you and the people you communicate " +
                            "with can read your messages.\n\n" +
                            "We do not sell, share, or monetise your personal data. " +
                            "Messages, media, and voice recordings are encrypted on " +
                            "your device before being transmitted and are never stored " +
                            "in plaintext on our servers.\n\n" +
                            "Account information (name, email, phone number) is used " +
                            "solely for identification and communication within the " +
                            "app. You may delete your account at any time, which will " +
                            "permanently erase all associated data from our systems.\n\n" +
                            "By using PixQ, you agree to this privacy policy. For " +
                            "questions or concerns, contact us at privacy@pixq.app.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = PixQTeal)
            }
        }
    )
}

@Composable
private fun SetPinDialog(
    onDismiss: () -> Unit,
    onPinSet: (String) -> Unit
) {
    var step by remember { mutableStateOf(1) }
    var pin1 by remember { mutableStateOf("") }
    var pin2 by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

    val currentPin = if (step == 1) pin1 else pin2

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(if (step == 1) "Set a PIN" else "Confirm PIN") },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    if (step == 1) "Enter a 4-digit PIN" else "Re-enter your PIN to confirm",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    repeat(4) { i ->
                        Surface(
                            modifier = Modifier.size(16.dp),
                            shape = CircleShape,
                            color = if (currentPin.length > i) PixQTeal
                                    else MaterialTheme.colorScheme.surfaceVariant
                        ) {}
                    }
                }

                BasicTextField(
                    value = currentPin,
                    onValueChange = { v ->
                        val filtered = v.filter { it.isDigit() }.take(4)
                        if (step == 1) pin1 = filtered else pin2 = filtered
                        error = ""

                        if (filtered.length == 4) {
                            if (step == 1) {
                                step = 2
                            } else {
                                if (pin1 == pin2) {
                                    onPinSet(pin1)
                                } else {
                                    error = "PINs don't match. Try again."
                                    pin1 = ""
                                    pin2 = ""
                                    step = 1
                                }
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    cursorBrush = SolidColor(PixQTeal),
                    textStyle = MaterialTheme.typography.headlineMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                )

                if (error.isNotBlank()) {
                    Text(error, color = Color(0xFFE53935), style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun DeleteAccountDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                "Delete account?",
                color = MaterialTheme.colorScheme.onSurface  // Fixed: was Color.Black
            )
        },
        text = {
            Text(
                "This will permanently delete your account and all associated " +
                        "data including messages, dashboards, and media. This action " +
                        "cannot be undone.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Delete", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
