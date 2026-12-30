package com.voicereminder.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Patterns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PictureInPictureAlt
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.voicereminder.R
import com.voicereminder.network.AuthManager
import com.voicereminder.network.RhiviiCloudSync
import com.voicereminder.network.SupabaseAuthClient
import com.voicereminder.ui.components.RhiviiHeroMascotIllustration
import com.voicereminder.ui.theme.RhiviiTypography
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val OnboardPaperBg = Color(0xFFFFFFFF)
private val OnboardCardWhite = Color(0xFFFFFFFF)
private val OnboardOrange = Color(0xFFC96A2E)
private val OnboardTextPrimary = Color(0xFF302820)
private val OnboardTextSecondary = Color(0xFF786C63)
private val OnboardBorder = Color(0xFFEAE6E1)

private enum class OnboardingStep {
    WELCOME,
    AUTH,
    PERMISSIONS,
}

@Composable
fun OnboardingFlowScreen(
    onOnboardingFinished: () -> Unit,
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var currentStep by rememberSaveable { mutableStateOf(OnboardingStep.WELCOME) }

    var micGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED,
        )
    }
    var micDeniedOnce by rememberSaveable { mutableStateOf(false) }

    var notifGranted by remember {
        mutableStateOf(
            NotificationManagerCompat.from(context).areNotificationsEnabled() &&
                (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED),
        )
    }
    var notifDeniedOnce by rememberSaveable { mutableStateOf(false) }

    var overlayGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context),
        )
    }

    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                micGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                notifGranted = NotificationManagerCompat.from(context).areNotificationsEnabled() &&
                    (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)
                overlayGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        micGranted = granted
        if (!granted) micDeniedOnce = true
    }

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notifGranted = granted
        if (!granted) notifDeniedOnce = true
    }

    val openAppSettings: () -> Unit = {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")),
            )
        }
    }

    val completeOnboarding: () -> Unit = {
        context.getSharedPreferences("rhivii_onboarding_prefs", Context.MODE_PRIVATE)
            .edit()
            .putBoolean("onboarding_completed", true)
            .apply()
        onOnboardingFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OnboardPaperBg),
    ) {
        // Subtle paper texture
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 28.dp.toPx()
            var y = 0f
            while (y < size.height) {
                var x = ((y.toInt() % 2) * (step * 0.5f))
                while (x < size.width) {
                    drawCircle(
                        color = OnboardTextPrimary.copy(alpha = 0.016f),
                        radius = 0.8.dp.toPx(),
                        center = Offset(x, y),
                    )
                    x += step
                }
                y += step
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            // Top Bar: Back, Logo & Pagination
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (currentStep != OnboardingStep.WELCOME) {
                        IconButton(onClick = {
                            currentStep = when (currentStep) {
                                OnboardingStep.AUTH -> OnboardingStep.WELCOME
                                OnboardingStep.PERMISSIONS -> OnboardingStep.AUTH
                                OnboardingStep.WELCOME -> OnboardingStep.WELCOME
                            }
                        }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = OnboardTextPrimary)
                        }
                    } else {
                        Spacer(Modifier.width(8.dp))
                    }
                    Image(
                        painter = painterResource(id = R.drawable.rhivii_symbol_transparent_charcoal_orange),
                        contentDescription = "RHIVII",
                        modifier = Modifier.size(26.dp),
                        contentScale = ContentScale.Fit,
                    )
                    Spacer(Modifier.width(6.dp))
                    Image(
                        painter = painterResource(id = R.drawable.rhivii_wordmark_transparent_charcoal),
                        contentDescription = null,
                        modifier = Modifier.height(19.dp).width(58.dp),
                        contentScale = ContentScale.Fit,
                    )
                }

                // Three-step pagination indicator
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OnboardingStep.entries.forEach { step ->
                        val active = currentStep == step
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .height(6.dp)
                                .width(if (active) 20.dp else 6.dp)
                                .clip(CircleShape)
                                .background(if (active) OnboardOrange else OnboardBorder),
                        )
                    }
                }
            }

            AnimatedContent(
                targetState = currentStep,
                modifier = Modifier.weight(1f),
                label = "OnboardingStep",
            ) { step ->
                when (step) {
                    // ── Screen 1: Welcome ───────────────────────────────────────
                    OnboardingStep.WELCOME -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 24.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = OnboardTextPrimary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(200.dp),
                            ) {
                                RhiviiHeroMascotIllustration(modifier = Modifier.fillMaxSize().padding(12.dp))
                            }

                            Spacer(Modifier.height(16.dp))

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "Your Personal AI Companion",
                                    fontFamily = RhiviiTypography.EditorialSerif,
                                    fontSize = 27.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = OnboardTextPrimary,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Talk, plan, remember, and stay on track with voice, wherever you are.",
                                    fontFamily = RhiviiTypography.UiSans,
                                    fontSize = 14.sp,
                                    lineHeight = 20.sp,
                                    color = OnboardTextSecondary,
                                    textAlign = TextAlign.Center,
                                )
                            }

                            Spacer(Modifier.height(16.dp))

                            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                ExpressHighlightCard(
                                    icon = Icons.Outlined.Mic,
                                    title = "Voice First",
                                    subtitle = "Talk naturally, get things done.",
                                )
                                ExpressHighlightCard(
                                    icon = Icons.Outlined.CalendarMonth,
                                    title = "Stay Organised",
                                    subtitle = "Tasks, reminders and daily routines.",
                                )
                                ExpressHighlightCard(
                                    icon = Icons.Outlined.FavoriteBorder,
                                    title = "Wellbeing, Together",
                                    subtitle = "Health, mood, learning and more.",
                                )
                            }

                            Spacer(Modifier.height(18.dp))

                            Button(
                                onClick = { currentStep = OnboardingStep.AUTH },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = OnboardOrange),
                                modifier = Modifier.fillMaxWidth().height(52.dp),
                            ) {
                                Text("Get Started", color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
                                Spacer(Modifier.width(6.dp))
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    // ── Screen 2: Account (AUTH) ────────────────────────────────
                    OnboardingStep.AUTH -> {
                        var isRegister by rememberSaveable { mutableStateOf(false) }
                        var name by rememberSaveable { mutableStateOf("") }
                        var email by rememberSaveable { mutableStateOf("") }
                        var password by rememberSaveable { mutableStateOf("") }
                        var confirmPassword by rememberSaveable { mutableStateOf("") }
                        var passwordVisible by rememberSaveable { mutableStateOf(false) }
                        var isLoading by remember { mutableStateOf(false) }
                        var authError by remember { mutableStateOf<String?>(null) }
                        var showForgotDialog by remember { mutableStateOf(false) }

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 24.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = "Welcome to RHIVII",
                                fontFamily = RhiviiTypography.EditorialSerif,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = OnboardTextPrimary,
                            )
                            Text(
                                text = "Your personal space starts here.",
                                fontFamily = RhiviiTypography.UiSans,
                                fontSize = 13.5.sp,
                                color = OnboardTextSecondary,
                            )

                            // Segmented selection: Sign In | Create Account
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(false to "Sign In", true to "Create Account").forEach { (reg, label) ->
                                    val active = isRegister == reg
                                    Surface(
                                        onClick = { isRegister = reg; authError = null },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (active) OnboardOrange else OnboardCardWhite,
                                        border = BorderStroke(1.dp, if (active) OnboardOrange else OnboardBorder),
                                    ) {
                                        Text(
                                            text = label,
                                            textAlign = TextAlign.Center,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (active) Color.White else OnboardTextPrimary,
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                                        )
                                    }
                                }
                            }

                            if (isRegister) {
                                OutlinedTextField(
                                    value = name,
                                    onValueChange = { name = it; authError = null },
                                    label = { Text("Name") },
                                    leadingIcon = { Icon(Icons.Outlined.Person, null, tint = OnboardTextSecondary) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = OnboardOrange,
                                        unfocusedBorderColor = OnboardBorder,
                                    ),
                                )
                            }

                            OutlinedTextField(
                                value = email,
                                onValueChange = { email = it; authError = null },
                                label = { Text("Email") },
                                leadingIcon = { Icon(Icons.Outlined.Email, null, tint = OnboardTextSecondary) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = OnboardOrange,
                                    unfocusedBorderColor = OnboardBorder,
                                ),
                            )

                            OutlinedTextField(
                                value = password,
                                onValueChange = { password = it; authError = null },
                                label = { Text("Password") },
                                leadingIcon = { Icon(Icons.Outlined.Lock, null, tint = OnboardTextSecondary) },
                                trailingIcon = {
                                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                        Icon(
                                            imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                            contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                            tint = OnboardTextSecondary,
                                        )
                                    }
                                },
                                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = OnboardOrange,
                                    unfocusedBorderColor = OnboardBorder,
                                ),
                            )

                            if (isRegister) {
                                OutlinedTextField(
                                    value = confirmPassword,
                                    onValueChange = { confirmPassword = it; authError = null },
                                    label = { Text("Confirm Password") },
                                    leadingIcon = { Icon(Icons.Outlined.Lock, null, tint = OnboardTextSecondary) },
                                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = OnboardOrange,
                                        unfocusedBorderColor = OnboardBorder,
                                    ),
                                )
                            } else {
                                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                                    TextButton(onClick = { showForgotDialog = true }) {
                                        Text("Forgot Password?", color = OnboardOrange, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }

                            authError?.let {
                                Text(it, color = Color(0xFFD93025), fontSize = 12.5.sp)
                            }

                            Button(
                                onClick = {
                                    val cleanEmail = email.trim()
                                    if (isRegister && name.isBlank()) {
                                        authError = "Please enter your name."
                                        return@Button
                                    }
                                    if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
                                        authError = "Enter a valid email address."
                                        return@Button
                                    }
                                    if (password.length < 6) {
                                        authError = "Password must be at least 6 characters."
                                        return@Button
                                    }
                                    if (isRegister && password != confirmPassword) {
                                        authError = "Passwords do not match."
                                        return@Button
                                    }
                                    isLoading = true
                                    authError = null
                                    scope.launch {
                                        val authResult = if (isRegister) {
                                            SupabaseAuthClient.signUp(name.trim(), cleanEmail, password)
                                        } else {
                                            SupabaseAuthClient.signIn(cleanEmail, password)
                                        }
                                        if (authResult.success) {
                                            val ed = context.getSharedPreferences("rhivii_profile_prefs", Context.MODE_PRIVATE).edit()
                                            ed.putString("email", authResult.email ?: cleanEmail)
                                            val resolvedName = authResult.fullName ?: name.trim()
                                            if (resolvedName.isNotBlank()) ed.putString("full_name", resolvedName)
                                            ed.apply()
                                            if (!authResult.accessToken.isNullOrBlank()) {
                                                AuthManager.accessToken = authResult.accessToken
                                                runCatching { RhiviiCloudSync.syncAll(context) }
                                                isLoading = false
                                                currentStep = OnboardingStep.PERMISSIONS
                                            } else {
                                                isLoading = false
                                                authError = "Account created! Please confirm your email from your inbox, then sign in."
                                            }
                                        } else {
                                            isLoading = false
                                            authError = authResult.errorMessage ?: "Authentication failed. Please try again."
                                        }
                                    }
                                },
                                enabled = !isLoading,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = OnboardOrange),
                                modifier = Modifier.fillMaxWidth().height(50.dp),
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                } else {
                                    Text(
                                        text = if (isRegister) "Create Account" else "Sign In",
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                HorizontalDivider(color = OnboardBorder, modifier = Modifier.weight(1f))
                                Text("  or  ", fontSize = 12.sp, color = OnboardTextSecondary)
                                HorizontalDivider(color = OnboardBorder, modifier = Modifier.weight(1f))
                            }

                            OutlinedButton(
                                onClick = { currentStep = OnboardingStep.PERMISSIONS },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, OnboardBorder),
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                            ) {
                                Text("Continue as Guest", color = OnboardTextPrimary, fontWeight = FontWeight.Medium)
                            }

                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Outlined.Info, null, tint = OnboardTextSecondary, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "Your data stays on this device and won't sync across devices.",
                                    fontSize = 11.5.sp,
                                    color = OnboardTextSecondary,
                                )
                            }
                        }

                        if (showForgotDialog) {
                            AlertDialog(
                                onDismissRequest = { showForgotDialog = false },
                                containerColor = OnboardCardWhite,
                                title = { Text("Reset Password", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.SemiBold) },
                                text = {
                                    Text(
                                        text = "Password reset is handled through your RHIVII account backend or you can continue as a guest on this device.",
                                        fontSize = 13.sp,
                                        color = OnboardTextSecondary,
                                    )
                                },
                                confirmButton = {
                                    TextButton(onClick = { showForgotDialog = false }) {
                                        Text("OK", color = OnboardOrange)
                                    }
                                },
                            )
                        }
                    }

                    // ── Screen 3: Essential Permissions ─────────────────────────
                    OnboardingStep.PERMISSIONS -> {
                        val micPermanentlyDenied = !micGranted && micDeniedOnce && activity != null &&
                            !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.RECORD_AUDIO)
                        val notifRequired = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                        val notifPermanentlyDenied = notifRequired && !notifGranted && notifDeniedOnce && activity != null &&
                            !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.POST_NOTIFICATIONS)

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 24.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = "Allow Essential Permissions",
                                    fontFamily = RhiviiTypography.EditorialSerif,
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = OnboardTextPrimary,
                                )
                                Text(
                                    text = "A few permissions help RHIVII work smoothly, especially with voice.",
                                    fontFamily = RhiviiTypography.UiSans,
                                    fontSize = 13.5.sp,
                                    color = OnboardTextSecondary,
                                )

                                // 1. Microphone
                                ExpressPermissionCard(
                                    icon = Icons.Outlined.Mic,
                                    title = "Microphone",
                                    badgeText = null,
                                    description = "Talk to RHIVII, create notes, reminders and more.",
                                    statusText = when {
                                        micGranted -> "Allowed"
                                        micPermanentlyDenied -> "Denied — Enable in Settings"
                                        micDeniedOnce -> "Denied"
                                        else -> "Not requested"
                                    },
                                    isGranted = micGranted,
                                    actionLabel = when {
                                        micGranted -> "Allowed"
                                        micPermanentlyDenied -> "Settings"
                                        else -> "Allow"
                                    },
                                    onAction = {
                                        if (!micGranted) {
                                            if (micPermanentlyDenied) openAppSettings()
                                            else micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    },
                                )

                                // 2. Notifications
                                ExpressPermissionCard(
                                    icon = Icons.Outlined.Notifications,
                                    title = "Notifications",
                                    badgeText = null,
                                    description = "Get timely reminders, updates and important alerts.",
                                    statusText = when {
                                        notifGranted -> "Allowed"
                                        notifPermanentlyDenied -> "Denied — Enable in Settings"
                                        notifDeniedOnce -> "Denied"
                                        else -> "Not allowed"
                                    },
                                    isGranted = notifGranted,
                                    actionLabel = when {
                                        notifGranted -> "Allowed"
                                        notifPermanentlyDenied || !notifRequired -> "Settings"
                                        else -> "Allow"
                                    },
                                    onAction = {
                                        if (!notifGranted) {
                                            if (notifPermanentlyDenied || !notifRequired) openAppSettings()
                                            else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            }
                                        }
                                    },
                                )

                                // 3. Floating Voice Overlay (Optional)
                                ExpressPermissionCard(
                                    icon = Icons.Outlined.PictureInPictureAlt,
                                    title = "Floating Voice Overlay",
                                    badgeText = "Optional",
                                    description = "Use voice with RHIVII while in other apps.",
                                    statusText = if (overlayGranted) "Enabled" else "Optional — Not enabled",
                                    isGranted = overlayGranted,
                                    actionLabel = if (overlayGranted) "Enabled" else "Configure",
                                    onAction = {
                                        if (!overlayGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}")),
                                                )
                                            }
                                        }
                                    },
                                )
                            }

                            Spacer(Modifier.height(16.dp))

                            Button(
                                onClick = completeOnboarding,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = OnboardOrange),
                                modifier = Modifier.fillMaxWidth().height(52.dp),
                            ) {
                                Text("Continue", color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpressHighlightCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = OnboardCardWhite,
        border = BorderStroke(1.dp, OnboardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(icon, contentDescription = null, tint = OnboardOrange, modifier = Modifier.size(24.dp))
            Column {
                Text(title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = OnboardTextPrimary)
                Text(subtitle, fontSize = 12.5.sp, color = OnboardTextSecondary)
            }
        }
    }
}

@Composable
private fun ExpressPermissionCard(
    icon: ImageVector,
    title: String,
    badgeText: String?,
    description: String,
    statusText: String,
    isGranted: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = OnboardCardWhite,
        border = BorderStroke(1.dp, if (isGranted) Color(0xFF2D8A57).copy(alpha = 0.45f) else OnboardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(OnboardOrange.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = OnboardOrange, modifier = Modifier.size(24.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(title, fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp, color = OnboardTextPrimary)
                    if (badgeText != null) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = OnboardBorder,
                        ) {
                            Text(
                                text = badgeText,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = OnboardTextSecondary,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Text(description, fontSize = 12.sp, lineHeight = 16.sp, color = OnboardTextSecondary)
                Text(
                    text = statusText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (isGranted) Color(0xFF2D8A57) else OnboardOrange,
                )
            }
            if (isGranted) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = "Granted", tint = Color(0xFF2D8A57), modifier = Modifier.size(22.dp))
                }
            } else {
                OutlinedButton(
                    onClick = onAction,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, OnboardOrange),
                ) {
                    Text(actionLabel, fontSize = 12.sp, color = OnboardOrange, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
