package com.nexbook.business.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nexbook.business.data.remote.BusinessAuthManager
import com.nexbook.business.data.remote.BusinessSignInOutcome
import com.nexbook.business.ui.components.NexbookFullBrandLogo
import com.nexbook.business.ui.theme.LocalNexbookColors
import com.nexbook.business.ui.theme.PureWhite
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(
    authManager: BusinessAuthManager? = null,
    onSubmitCredentials: (suspend (username: String, password: String) -> BusinessSignInOutcome)? = null,
    onGoogleSignIn: (suspend () -> BusinessSignInOutcome)? = null,
    onExploreDemo: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val sem = LocalNexbookColors.current

    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var googleBusy by remember { mutableStateOf(false) }
    var demoBusy by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf("") }
    var showRecoveryDialog by remember { mutableStateOf(false) }

    val anyBusy = busy || googleBusy || demoBusy

    fun submitLogin() {
        if (anyBusy) return
        focusManager.clearFocus()
        scope.launch {
            busy = true
            statusMessage = ""
            val outcome = when {
                onSubmitCredentials != null -> onSubmitCredentials(username, password)
                authManager != null -> authManager.signIn(username, password)
                else -> BusinessSignInOutcome.Error("Authentication service unavailable.")
            }
            if (outcome is BusinessSignInOutcome.Error) {
                statusMessage = outcome.message
            }
            busy = false
        }
    }

    fun triggerGoogleSignIn() {
        if (anyBusy) return
        focusManager.clearFocus()
        scope.launch {
            googleBusy = true
            statusMessage = ""
            val outcome = when {
                onGoogleSignIn != null -> onGoogleSignIn()
                authManager != null -> authManager.signInWithGoogle(context)
                else -> BusinessSignInOutcome.Error("Google Sign-In is unavailable right now.")
            }
            if (outcome is BusinessSignInOutcome.Error) {
                statusMessage = outcome.message
            }
            googleBusy = false
        }
    }

    if (showRecoveryDialog) {
        AccountRecoveryDialog(
            initialIdentifier = username,
            authManager = authManager,
            onDismiss = { showRecoveryDialog = false }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(sem.heroStart, sem.heroEnd, MaterialTheme.colorScheme.background))
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 22.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.Center)
        ) {
            Spacer(Modifier.height(4.dp))

            Surface(
                color = Color(0xFF1A0608),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, sem.heroAccent.copy(alpha = 0.55f)),
                shadowElevation = 8.dp
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp)
                ) {
                    NexbookFullBrandLogo(height = 128.dp)
                }
            }

            Surface(
                color = sem.heroAccent.copy(alpha = 0.22f),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, sem.heroAccent.copy(alpha = 0.6f))
            ) {
                Text(
                    text = "BUSINESS ACCOUNTING • POS • LEDGERS",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = PureWhite,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }

            Text(
                text = "MAXBOOK Business",
                style = MaterialTheme.typography.titleLarge,
                color = PureWhite,
                textAlign = TextAlign.Center
            )

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, sem.cardBorder),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(13.dp),
                    modifier = Modifier.padding(20.dp)
                ) {
                    Text(
                        text = "Sign In with Business Credentials",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = "Sign in with your MAXBOOK username, registered email, or linked Google account.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = username,
                        onValueChange = {
                            username = it
                            if (statusMessage.isNotEmpty()) statusMessage = ""
                        },
                        label = { Text("Username or Email") },
                        placeholder = { Text("e.g. al_noor_traders or owner@store.com") },
                        leadingIcon = { Icon(Icons.Filled.Person, contentDescription = "Username or Email") },
                        singleLine = true,
                        enabled = !anyBusy,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_username_input")
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            if (statusMessage.isNotEmpty()) statusMessage = ""
                        },
                        label = { Text("Password") },
                        placeholder = { Text("Enter password") },
                        leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = "Password") },
                        trailingIcon = {
                            IconButton(
                                onClick = { showPassword = !showPassword },
                                modifier = Modifier.testTag("login_toggle_password_visibility")
                            ) {
                                Icon(
                                    if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (showPassword) "Hide password" else "Show password"
                                )
                            }
                        },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        enabled = !anyBusy,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { submitLogin() }),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_password_input")
                    )

                    Row(
                        horizontalArrangement = Arrangement.End,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        TextButton(
                            onClick = { showRecoveryDialog = true },
                            enabled = !anyBusy,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("forgot_password_button")
                        ) {
                            Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Forgot Password / Recover Account")
                        }
                    }

                    if (statusMessage.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("login_error_banner")
                        ) {
                            Text(
                                text = statusMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Button(
                        onClick = { submitLogin() },
                        enabled = !anyBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("username_sign_in_button")
                    ) {
                        if (busy) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("Signing in...")
                        } else {
                            Icon(Icons.AutoMirrored.Filled.Login, contentDescription = "Sign In")
                            Spacer(Modifier.width(10.dp))
                            Text("Sign In to MAXBOOK", style = MaterialTheme.typography.titleSmall)
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        HorizontalDivider(modifier = Modifier.weight(1f), color = sem.cardBorder)
                        Text(
                            text = "OR",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        HorizontalDivider(modifier = Modifier.weight(1f), color = sem.cardBorder)
                    }

                    OutlinedButton(
                        onClick = { triggerGoogleSignIn() },
                        enabled = !anyBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("google_sign_in_button")
                    ) {
                        if (googleBusy) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text("Connecting Google Account...")
                        } else {
                            Icon(Icons.Filled.AccountCircle, contentDescription = "Continue with Google")
                            Spacer(Modifier.width(10.dp))
                            Text("Continue with Google")
                        }
                    }

                    FilledTonalButton(
                        onClick = {
                            if (!anyBusy && onExploreDemo != null) {
                                demoBusy = true
                                onExploreDemo()
                            }
                        },
                        enabled = !anyBusy && onExploreDemo != null,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("explore_demo_button")
                    ) {
                        if (demoBusy) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text("Preparing Demo Sandbox...")
                        } else {
                            Icon(Icons.Filled.Science, contentDescription = "Explore Demo Mode")
                            Spacer(Modifier.width(10.dp))
                            Text("Explore Interactive Demo (MAXBOOK DEMO)")
                        }
                    }

                    HorizontalDivider(color = sem.cardBorder)

                    FeatureBullet(
                        Icons.Filled.Layers,
                        "Custom Subscription Plans",
                        "Features and quotas sync live from MAXBOOK CONSOLE."
                    )
                    FeatureBullet(
                        Icons.Filled.CloudSync,
                        "Offline-First Room + Cloud Sync",
                        "Work offline anytime after initial sign-in; cloud changes sync automatically."
                    )
                }
            }

            Text(
                text = "Demo mode runs in an isolated sandbox with sample vouchers, POS & inventory. No account required.",
                style = MaterialTheme.typography.labelSmall,
                color = PureWhite.copy(alpha = 0.85f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
        }
    }
}

@Composable
private fun AccountRecoveryDialog(
    initialIdentifier: String,
    authManager: BusinessAuthManager?,
    onDismiss: () -> Unit
) {
    var identifier by remember { mutableStateOf(initialIdentifier) }
    var loading by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = { if (!loading) onDismiss() },
        icon = { Icon(Icons.Filled.Key, contentDescription = null) },
        title = { Text("Recover Business Account", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Enter your MAXBOOK username or registered email address to verify your account status and recovery options.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = identifier,
                    onValueChange = {
                        identifier = it
                        feedback = null
                    },
                    label = { Text("Username or Email") },
                    singleLine = true,
                    enabled = !loading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("recovery_identifier_input")
                )
                val msg = feedback
                if (!msg.isNullOrBlank()) {
                    Surface(
                        color = if (isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (loading) return@Button
                    if (authManager == null) {
                        isError = true
                        feedback = "Account lookup service unavailable."
                        return@Button
                    }
                    scope.launch {
                        loading = true
                        authManager.requestAccountRecovery(identifier)
                            .onSuccess {
                                isError = false
                                feedback = it
                            }
                            .onFailure {
                                isError = true
                                feedback = it.localizedMessage ?: "Account lookup failed."
                            }
                        loading = false
                    }
                },
                enabled = !loading,
                modifier = Modifier.heightIn(min = 48.dp).testTag("recovery_lookup_button")
            ) {
                Text(if (loading) "Checking..." else "Check Account")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !loading,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("Close") }
        }
    )
}

@Composable
private fun FeatureBullet(icon: ImageVector, title: String, subtitle: String) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.size(34.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
