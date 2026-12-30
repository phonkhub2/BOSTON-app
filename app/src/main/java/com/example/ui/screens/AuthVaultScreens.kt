package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.R
import com.example.core.onGoogleSignInClicked
import com.example.ui.components.BassEqualizerBars
import com.example.ui.components.NeonGlassCard
import com.example.ui.components.PhonkAvatar
import com.example.ui.components.SubwooferPulseRing
import com.example.ui.theme.AccentTheme
import com.example.ui.theme.LocalPhonkExtras

@Composable
fun GoogleAuthScreen(
    onAuthSuccess: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf<String?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val extras = LocalPhonkExtras.current
    val previewBg = if (LocalInspectionMode.current) painterResource(R.drawable.img_vault_gate_1798376722177) else null
    val previewLogo = if (LocalInspectionMode.current) painterResource(R.drawable.ic_boston_logo) else null

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = R.drawable.img_vault_gate_1798376722177,
            contentDescription = null,
            placeholder = previewBg,
            error = previewBg,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(if (extras.isDark) 0.55f else 0.14f),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.background.copy(alpha = 0.5f),
                            MaterialTheme.colorScheme.background.copy(alpha = 0.85f),
                            MaterialTheme.colorScheme.background,
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            SubwooferPulseRing(
                modifier = Modifier.size(156.dp),
                color = extras.glowPrimary,
                secondaryColor = extras.glowSecondary,
            ) {
                AsyncImage(
                    model = R.drawable.ic_boston_logo,
                    contentDescription = "Boston Phonk logo",
                    placeholder = previewLogo,
                    error = previewLogo,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(92.dp)
                        .clip(CircleShape),
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "BOSTON PHONK",
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Invite-Only Encrypted Chat · Voice · Gemini AI",
                    style = MaterialTheme.typography.labelMedium,
                    color = extras.glowCyan,
                    textAlign = TextAlign.Center,
                )
            }

            BassEqualizerBars(
                modifier = Modifier
                    .fillMaxWidth(0.7f)
                    .height(32.dp),
                barCount = 18,
                primaryColor = extras.glowPrimary,
                secondaryColor = extras.glowSecondary,
            )

            NeonGlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentColor = extras.glowPrimary,
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "Enter the encrypted underground with Google identity verification, then redeem your host passkey code (e.g. BOSTON_1234).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )

                    if (!errorMsg.isNullOrBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            SelectionContainer {
                                Text(
                                    text = errorMsg.orEmpty(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            isLoading = true
                            errorMsg = null
                            statusMsg = "Opening Google Sign-In…"
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                scope = scope,
                                onAuthSuccess = {
                                    isLoading = false
                                    statusMsg = null
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    statusMsg = null
                                    errorMsg = msg
                                },
                                onAuthCancelled = { detail ->
                                    isLoading = false
                                    statusMsg = null
                                    if (!detail.isNullOrBlank()) {
                                        errorMsg = "Sign-in cancelled: $detail"
                                    }
                                },
                                onStatusChange = { statusMsg = it },
                            )
                        },
                        enabled = !isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("google_sign_in_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = extras.glowPrimary),
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.dp,
                            )
                            Spacer(modifier = Modifier.size(10.dp))
                            Text(
                                text = statusMsg ?: "SIGNING IN…",
                                style = MaterialTheme.typography.labelLarge,
                            )
                        } else {
                            Icon(Icons.Rounded.Security, contentDescription = null)
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(
                                text = "SIGN IN WITH GOOGLE",
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }

            Text(
                text = "AES-256-GCM E2EE · PBKDF2 Vault Keys · Adaptive Laptop & Mobile",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultOnboardingScreen(
    isVerifiedOwnerEmail: Boolean,
    busy: Boolean,
    bannerMessage: String?,
    isErrorBanner: Boolean,
    onSubmitMember: (displayName: String, inviteCode: String, password: String, dob: String, accent: AccentTheme, preset: Long, bio: String) -> Unit,
    onSubmitOwner: (ownerName: String, password: String, dob: String, accent: AccentTheme) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isSignUpMode by remember { mutableStateOf(true) }
    var ownerMode by remember { mutableStateOf(isVerifiedOwnerEmail) }
    var displayName by remember { mutableStateOf(if (isVerifiedOwnerEmail) "shreyansh (who_ap)" else "") }
    var inviteCode by remember { mutableStateOf("") }
    var dob by remember { mutableStateOf("") }
    var showDobPicker by remember { mutableStateOf(false) }
    var password by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var localHint by remember { mutableStateOf<String?>(null) }
    var selectedAccent by remember { mutableStateOf(AccentTheme.CRIMSON) }
    var selectedPreset by remember { mutableLongStateOf(0L) }
    val extras = LocalPhonkExtras.current

    if (showDobPicker) {
        val nowMillis = remember { System.currentTimeMillis() }
        val pickerState = rememberDatePickerState(
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis <= nowMillis
            }
        )
        DatePickerDialog(
            onDismissRequest = { showDobPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val millis = pickerState.selectedDateMillis
                        if (millis != null) {
                            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                                timeZone = TimeZone.getTimeZone("UTC")
                            }
                            dob = fmt.format(Date(millis))
                        }
                        showDobPicker = false
                    },
                    modifier = Modifier.testTag("dob_confirm_button"),
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDobPicker = false }) { Text("Cancel") }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = if (isSignUpMode) "CREATE VAULT ACCOUNT" else "VAULT SIGN IN",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            BassEqualizerBars(
                modifier = Modifier
                    .fillMaxWidth(0.55f)
                    .height(24.dp),
                barCount = 14,
            )

            // Sign Up / Sign In Switcher
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                FilterChip(
                    selected = isSignUpMode,
                    onClick = {
                        isSignUpMode = true
                        localHint = null
                    },
                    label = { Text("SIGN UP") },
                    leadingIcon = { Icon(Icons.Rounded.Person, null, Modifier.size(18.dp)) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("auth_mode_signup_chip"),
                )
                FilterChip(
                    selected = !isSignUpMode,
                    onClick = {
                        isSignUpMode = false
                        localHint = null
                    },
                    label = { Text("SIGN IN") },
                    leadingIcon = { Icon(Icons.Rounded.LockOpen, null, Modifier.size(18.dp)) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("auth_mode_signin_chip"),
                )
            }

            if (isSignUpMode && isVerifiedOwnerEmail) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    FilterChip(
                        selected = ownerMode,
                        onClick = { ownerMode = true },
                        label = { Text("HOST / OWNER") },
                        leadingIcon = { Icon(Icons.Rounded.AdminPanelSettings, null, Modifier.size(18.dp)) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("owner_mode_chip"),
                    )
                    FilterChip(
                        selected = !ownerMode,
                        onClick = { ownerMode = false },
                        label = { Text("INVITE CODE") },
                        leadingIcon = { Icon(Icons.Rounded.Key, null, Modifier.size(18.dp)) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("member_mode_chip"),
                    )
                }
            }

            val shownBanner = localHint ?: bannerMessage
            val shownIsError = if (localHint != null) true else isErrorBanner
            if (!shownBanner.isNullOrBlank()) {
                val color = if (shownIsError) MaterialTheme.colorScheme.error else extras.glowCyan
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = color.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, color.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(
                        text = shownBanner,
                        color = color,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            NeonGlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentColor = if (isSignUpMode && ownerMode) extras.glowPrimary else extras.glowSecondary,
            ) {
                AnimatedContent(
                    targetState = Pair(isSignUpMode, ownerMode),
                    label = "onboarding_mode",
                ) { (signUp, isOwnerTab) ->
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (!signUp) {
                            Text(
                                text = "Sign In with Username",
                                style = MaterialTheme.typography.titleLarge,
                                color = extras.glowCyan,
                            )
                            Text(
                                text = "Returning members sign in with their permanent username and vault password. No Boston profile is linked to this Google account yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            OutlinedTextField(
                                value = displayName,
                                onValueChange = { displayName = it },
                                label = { Text("Username") },
                                leadingIcon = { Icon(Icons.Rounded.Person, null) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("signin_username_input"),
                            )
                            OutlinedTextField(
                                value = password,
                                onValueChange = { password = it },
                                label = { Text("Password") },
                                leadingIcon = { Icon(Icons.Rounded.Lock, null) },
                                trailingIcon = {
                                    IconButton(onClick = { showPassword = !showPassword }) {
                                        Icon(
                                            if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = "Toggle password visibility"
                                        )
                                    }
                                },
                                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("signin_password_input"),
                            )
                            Button(
                                onClick = {
                                    localHint = "No vault account is linked to this Google login yet. Tap Sign Up to create your username, DOB & password, or switch Google account below."
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("onboarding_signin_button"),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Icon(Icons.Rounded.LockOpen, null)
                                Spacer(Modifier.size(8.dp))
                                Text("SIGN IN", style = MaterialTheme.typography.labelLarge)
                            }
                            TextButton(
                                onClick = {
                                    isSignUpMode = true
                                    localHint = null
                                },
                                modifier = Modifier.align(Alignment.CenterHorizontally),
                            ) {
                                Text("New here? Go to Sign Up")
                            }
                        } else {
                            if (isOwnerTab) {
                                Text(
                                    text = "Host Command Sign Up",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = extras.glowPrimary,
                                )
                                Text(
                                    text = "Set your Owner username, Date of Birth, and password to unlock unlimited BOSTON code generation and global room/member control.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                OutlinedTextField(
                                    value = displayName,
                                    onValueChange = { displayName = it },
                                    label = { Text("Owner Username") },
                                    leadingIcon = { Icon(Icons.Rounded.AdminPanelSettings, null) },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("owner_name_input"),
                                )
                            } else {
                                Text(
                                    text = "Member Sign Up",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = extras.glowSecondary,
                                )
                                Text(
                                    text = "Create your account with your host invite code, username, Date of Birth, and password. Your username is locked after sign up.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                OutlinedTextField(
                                    value = inviteCode,
                                    onValueChange = { inviteCode = it.uppercase() },
                                    label = { Text("Host Invite Code (e.g. BOSTON_1234)") },
                                    leadingIcon = { Icon(Icons.Rounded.Key, null) },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("invite_code_input"),
                                )
                                OutlinedTextField(
                                    value = displayName,
                                    onValueChange = { displayName = it },
                                    label = { Text("Username (permanent)") },
                                    leadingIcon = { Icon(Icons.Rounded.Person, null) },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("member_name_input"),
                                )
                            }

                            // Date of Birth picker field (stored privately in secrets/{uid})
                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = dob,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Date of Birth (YYYY-MM-DD)") },
                                    placeholder = { Text("Tap to pick your DOB") },
                                    leadingIcon = { Icon(Icons.Rounded.CalendarMonth, null) },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("dob_input"),
                                )
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .clickable { showDobPicker = true }
                                )
                            }

                            if (!isOwnerTab) {
                                OutlinedTextField(
                                    value = bio,
                                    onValueChange = { bio = it },
                                    label = { Text("Short Status / Bio (optional)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }

                            OutlinedTextField(
                                value = password,
                                onValueChange = { password = it },
                                label = { Text("Password (min 4 chars)") },
                                leadingIcon = { Icon(Icons.Rounded.Lock, null) },
                                trailingIcon = {
                                    IconButton(onClick = { showPassword = !showPassword }) {
                                        Icon(
                                            if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = "Toggle password visibility"
                                        )
                                    }
                                },
                                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("vault_password_input"),
                            )

                            Text(
                                text = "NEON ACCENT",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                AccentTheme.entries.forEach { accent ->
                                    val selected = accent == selectedAccent
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .clickable { selectedAccent = accent },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(if (selected) 34.dp else 24.dp)
                                                .clip(CircleShape)
                                                .background(accent.primary),
                                        )
                                    }
                                }
                            }

                            if (!isOwnerTab) {
                                Text(
                                    text = "AVATAR EMBLEM",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    (0L..5L).forEach { idx ->
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .clickable { selectedPreset = idx },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            PhonkAvatar(
                                                name = "P$idx",
                                                presetIndex = idx,
                                                accentTheme = selectedAccent.name,
                                                size = if (selectedPreset == idx) 40.dp else 32.dp,
                                            )
                                        }
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    if (dob.isBlank()) {
                                        localHint = "Please select your Date of Birth before continuing."
                                    } else {
                                        localHint = null
                                        if (isOwnerTab) {
                                            onSubmitOwner(displayName, password, dob, selectedAccent)
                                        } else {
                                            onSubmitMember(displayName, inviteCode, password, dob, selectedAccent, selectedPreset, bio)
                                        }
                                    }
                                },
                                enabled = !busy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("onboarding_submit_button"),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                if (busy) {
                                    CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Rounded.LockOpen, null)
                                    Spacer(Modifier.size(8.dp))
                                    Text(
                                        text = if (isOwnerTab) "CREATE OWNER VAULT" else "SIGN UP & ENTER",
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            TextButton(
                onClick = onSignOut,
                modifier = Modifier.testTag("onboarding_sign_out_button"),
            ) {
                Text("Switch Google Account")
            }
        }
    }
}

@Composable
fun VaultLockScreen(
    displayName: String,
    accentTheme: String,
    errorMessage: String?,
    onUnlock: (username: String, password: String) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var username by remember(displayName) { mutableStateOf(displayName) }
    var password by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SubwooferPulseRing(modifier = Modifier.size(120.dp)) {
                PhonkAvatar(name = displayName, accentTheme = accentTheme, size = 72.dp)
            }
            Text(
                text = "VAULT SIGN IN",
                style = MaterialTheme.typography.headlineMedium,
            )
            Text(
                text = "Enter your username and password to unlock live cloud chat.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (!errorMessage.isNullOrBlank()) {
                Text(
                    text = errorMessage,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                )
            }
            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                label = { Text("Username") },
                leadingIcon = { Icon(Icons.Rounded.Person, null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("unlock_username_input"),
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password") },
                leadingIcon = { Icon(Icons.Rounded.Lock, null) },
                trailingIcon = {
                    IconButton(onClick = { visible = !visible }) {
                        Icon(if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, "Toggle password")
                    }
                },
                visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("unlock_password_input"),
            )
            Button(
                onClick = { onUnlock(username, password) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("unlock_vault_button"),
            ) {
                Text("SIGN IN TO VAULT", style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Switch Google Account")
            }
        }
    }
}
