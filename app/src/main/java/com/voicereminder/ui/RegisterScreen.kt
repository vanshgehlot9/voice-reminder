package com.voicereminder.ui

import android.content.Context
import android.util.Patterns
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voicereminder.R
import com.voicereminder.network.AuthManager
import com.voicereminder.network.RhiviiBackendClient
import com.voicereminder.network.SupabaseAuthClient
import com.voicereminder.ui.theme.RhiviiTypography
import kotlinx.coroutines.launch

private val RegBg = Color(0xFFFFFFFF)
private val RegSurface = Color(0xFFFAFAFA)
private val RegOrange = Color(0xFFC96A2E)
private val RegTextPrimary = Color(0xFF252525)
private val RegTextSecondary = Color(0xFF6B6B6B)
private val RegBorder = Color(0xFFEAEAEA)
private val RegError = Color(0xFFC84444)

@Composable
fun RegisterScreen(
    onRegisterSuccess: () -> Unit,
    onNavigateToLogin: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var fullName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val canSubmit = fullName.isNotBlank() &&
        Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() &&
        password.length >= 6 &&
        password == confirmPassword &&
        !isLoading

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RegBg)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(12.dp))

        // Top Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                onClick = onNavigateToLogin,
                shape = CircleShape,
                color = Color.White,
                border = BorderStroke(1.dp, RegBorder),
                modifier = Modifier.size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Sign In",
                        tint = Color(0xFF303030),
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Image(
                painter = painterResource(id = R.drawable.rhivii_symbol_transparent_charcoal_orange),
                contentDescription = "RHIVII",
                modifier = Modifier.size(28.dp),
                contentScale = ContentScale.Fit,
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "RHIVII",
                fontFamily = RhiviiTypography.UiSans,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                letterSpacing = 1.2.sp,
                color = RegTextPrimary,
            )
        }

        Spacer(Modifier.height(28.dp))

        Text(
            text = "Create Account",
            fontFamily = RhiviiTypography.EditorialSerif,
            fontWeight = FontWeight.SemiBold,
            fontSize = 26.sp,
            color = RegTextPrimary,
        )

        Spacer(Modifier.height(24.dp))

        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            OutlinedTextField(
                value = fullName,
                onValueChange = {
                    fullName = it
                    errorMessage = null
                },
                label = { Text("Full Name") },
                leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null, tint = RegTextSecondary) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = RegOrange,
                    unfocusedBorderColor = RegBorder,
                    focusedContainerColor = RegSurface,
                    unfocusedContainerColor = RegSurface,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = email,
                onValueChange = {
                    email = it
                    errorMessage = null
                },
                label = { Text("Email") },
                leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null, tint = RegTextSecondary) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = RegOrange,
                    unfocusedBorderColor = RegBorder,
                    focusedContainerColor = RegSurface,
                    unfocusedContainerColor = RegSurface,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = password,
                onValueChange = {
                    password = it
                    errorMessage = null
                },
                label = { Text("Password (min 6 characters)") },
                leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null, tint = RegTextSecondary) },
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = if (passwordVisible) "Hide password" else "Show password",
                            tint = RegTextSecondary,
                        )
                    }
                },
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = RegOrange,
                    unfocusedBorderColor = RegBorder,
                    focusedContainerColor = RegSurface,
                    unfocusedContainerColor = RegSurface,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = confirmPassword,
                onValueChange = {
                    confirmPassword = it
                    errorMessage = null
                },
                label = { Text("Confirm Password") },
                leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null, tint = RegTextSecondary) },
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                singleLine = true,
                isError = confirmPassword.isNotEmpty() && password != confirmPassword,
                supportingText = if (confirmPassword.isNotEmpty() && password != confirmPassword) {
                    { Text("Passwords do not match.", color = RegError) }
                } else null,
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = RegOrange,
                    unfocusedBorderColor = RegBorder,
                    focusedContainerColor = RegSurface,
                    unfocusedContainerColor = RegSurface,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (errorMessage != null) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = errorMessage!!,
                fontFamily = RhiviiTypography.UiSans,
                fontSize = 13.sp,
                color = RegError,
            )
        }

        Spacer(Modifier.height(24.dp))

        Button(
            enabled = canSubmit,
            onClick = {
                scope.launch {
                    isLoading = true
                    errorMessage = null
                    val trimmedName = fullName.trim()
                    val trimmedEmail = email.trim()
                    try {
                        val result = SupabaseAuthClient.signUp(
                            fullName = trimmedName,
                            email = trimmedEmail,
                            password = password,
                        )
                        if (result.success) {
                            context.getSharedPreferences("rhivii_profile_prefs", Context.MODE_PRIVATE)
                                .edit()
                                .putString("full_name", trimmedName)
                                .putString("email", trimmedEmail)
                                .apply()
                            if (!result.accessToken.isNullOrBlank()) {
                                AuthManager.accessToken = result.accessToken
                                runCatching { com.voicereminder.network.RhiviiCloudSync.syncAll(context) }
                                onRegisterSuccess()
                            } else {
                                errorMessage = "Account created! Please confirm your email from your inbox, then sign in."
                            }
                        } else {
                            errorMessage = result.errorMessage ?: "Registration failed. Please try again."
                        }
                    } catch (e: Exception) {
                        errorMessage = "Could not reach Supabase Auth. Please check your internet connection."
                    } finally {
                        isLoading = false
                    }
                }
            },
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = RegOrange,
                disabledContainerColor = RegBorder,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            if (isLoading) {
                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
            } else {
                Text(
                    text = "Create Account",
                    color = if (canSubmit) Color.White else RegTextSecondary,
                    fontFamily = RhiviiTypography.UiSans,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        OutlinedButton(
            onClick = {
                AuthManager.accessToken = "lightweight_dummy_token"
                context.getSharedPreferences("rhivii_profile_prefs", Context.MODE_PRIVATE)
                    .edit()
                    .putString("full_name", fullName.trim().ifBlank { "RHIVII User" })
                    .putString("email", email.trim())
                    .apply()
                onRegisterSuccess()
            },
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, RegBorder),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            Text(
                text = "Continue as Guest",
                color = RegTextPrimary,
                fontFamily = RhiviiTypography.UiSans,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
            )
        }

        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Already have an account?",
                fontFamily = RhiviiTypography.UiSans,
                fontSize = 13.5.sp,
                color = RegTextSecondary,
            )
            TextButton(onClick = onNavigateToLogin) {
                Text(
                    text = "Sign In",
                    fontFamily = RhiviiTypography.UiSans,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = RegOrange,
                )
            }
        }

        Spacer(Modifier.height(24.dp))
    }
}
