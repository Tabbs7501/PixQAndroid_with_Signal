@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.pixqandroid.ui.auth

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pixqandroid.data.AppPrefs
import com.example.pixqandroid.data.firebase.FirebaseRepo
import com.example.pixqandroid.ui.theme.PixQGold
import com.example.pixqandroid.ui.theme.PixQTeal
import com.google.firebase.auth.FirebaseAuth

@Composable
fun SignUpScreen(
    onComplete: () -> Unit,
    onGoToLogin: () -> Unit = {}
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val statusTopPx = WindowInsets.statusBars.getTop(density)
    val statusTopDp = (statusTopPx.toFloat() / density.density).dp

    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }

    val emailValid = android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()
    val phoneValid = phone.trim().length >= 7
    val passwordValid = password.length >= 6
    val passwordsMatch = password == confirmPassword
    val canProceed = name.isNotBlank() && emailValid && phoneValid && passwordValid && passwordsMatch && !isLoading

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = statusTopDp)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(48.dp))

            Text(
                text = "PixQ",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 38.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 2.sp
                ),
                color = PixQTeal
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = "Private. Encrypted. Yours.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(40.dp))

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Text(
                        text = "Create your account",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Text(
                        text = "Enter your details below to get started with PixQ.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    PremiumInputField(
                        value = name,
                        onValueChange = { name = it; errorMessage = "" },
                        label = "Name",
                        placeholder = "Your name"
                    )

                    PremiumInputField(
                        value = email,
                        onValueChange = { email = it; errorMessage = "" },
                        label = "Email",
                        placeholder = "you@email.com",
                        keyboardType = KeyboardType.Email
                    )

                    PremiumInputField(
                        value = phone,
                        onValueChange = { phone = it; errorMessage = "" },
                        label = "Phone",
                        placeholder = "+1 234 567 8900",
                        keyboardType = KeyboardType.Phone
                    )

                    PremiumInputField(
                        value = password,
                        onValueChange = { password = it; errorMessage = "" },
                        label = "Password",
                        placeholder = "At least 6 characters",
                        isPassword = true
                    )

                    PremiumInputField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it; errorMessage = "" },
                        label = "Confirm Password",
                        placeholder = "Re-enter your password",
                        isPassword = true
                    )

                    if (errorMessage.isNotBlank()) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Spacer(Modifier.height(32.dp))

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(999.dp),
                color = if (canProceed) PixQTeal else MaterialTheme.colorScheme.surfaceVariant,
                shadowElevation = if (canProceed) 10.dp else 0.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.10f)),
                onClick = {
                    if (!canProceed) return@Surface

                    if (!passwordsMatch) {
                        errorMessage = "Passwords don't match."
                        return@Surface
                    }

                    isLoading = true
                    errorMessage = ""

                    FirebaseAuth.getInstance()
                        .createUserWithEmailAndPassword(email.trim(), password)
                        .addOnSuccessListener { result ->
                            val uid = result.user?.uid
                            if (uid == null) {
                                isLoading = false
                                errorMessage = "Account created but UID missing."
                                return@addOnSuccessListener
                            }

                            // Generate a unique PixQ number via Firebase, then save
                            FirebaseRepo.generateUniquePixQNumber(uid = uid, onResult = { pixqNumber ->
                                // Save locally with the verified-unique number
                                AppPrefs.saveProfile(context, name, email, phone)
                                AppPrefs.setPixQNumber(context, pixqNumber)
                                AppPrefs.setOnboardingDone(context, true)

                                // Write to Firebase
                                val profile = FirebaseRepo.UserProfile(
                                    uid = uid,
                                    name = name.trim(),
                                    email = email.trim(),
                                    phone = phone.trim(),
                                    pixqNumber = pixqNumber
                                )
                                FirebaseRepo.writeUserProfile(profile) {
                                    isLoading = false
                                    onComplete()
                                }
                            })
                        }
                        .addOnFailureListener { ex ->
                            isLoading = false
                            errorMessage = when {
                                ex.message?.contains("email address is already", ignoreCase = true) == true ->
                                    "This email is already registered."
                                ex.message?.contains("badly formatted", ignoreCase = true) == true ->
                                    "Invalid email address."
                                ex.message?.contains("weak password", ignoreCase = true) == true ||
                                ex.message?.contains("at least 6 characters", ignoreCase = true) == true ->
                                    "Password must be at least 6 characters."
                                ex.message?.contains("network", ignoreCase = true) == true ->
                                    "Network error. Check your connection."
                                else -> ex.message ?: "Sign up failed."
                            }
                        }
                }
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = PixQGold,
                            modifier = Modifier.height(24.dp)
                        )
                    } else {
                        Text(
                            text = "Get Started",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = if (canProceed) PixQGold
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            TextButton(onClick = onGoToLogin) {
                Text(
                    text = "Already have an account? Sign In",
                    style = MaterialTheme.typography.bodyMedium,
                    color = PixQTeal
                )
            }

            Spacer(Modifier.height(8.dp))

            Text(
                text = "End-to-end encrypted with Signal Protocol",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            )

            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun PremiumInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    isPassword: Boolean = false
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            border = BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    cursorBrush = SolidColor(PixQTeal),
                    keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                    visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    decorationBox = { inner ->
                        if (value.isBlank()) {
                            Text(
                                text = placeholder,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                    alpha = 0.45f
                                )
                            )
                        }
                        inner()
                    }
                )
            }
        }
    }
}
