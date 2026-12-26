package com.nexbook.admin.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexbook.admin.R
import com.nexbook.admin.data.remote.AdminFirestoreManager
import com.nexbook.admin.ui.theme.LocalAdminColors
import kotlinx.coroutines.launch

@Composable
fun AdminAuthScreen(
    syncManager: AdminFirestoreManager,
    autoAttemptOneTap: Boolean = true,
    externalErrorMessage: String? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sem = LocalAdminColors.current

    var busy by remember { mutableStateOf(false) }
    var statusMessage by remember(externalErrorMessage) { mutableStateOf(externalErrorMessage.orEmpty()) }

    LaunchedEffect(autoAttemptOneTap) {
        if (autoAttemptOneTap) {
            when (val res = AdminAuthHelper.attemptAutoSignIn(context, syncManager)) {
                is AdminSignInOutcome.Error -> statusMessage = res.message
                else -> Unit
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(sem.heroStart, sem.heroEnd, MaterialTheme.colorScheme.background)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 28.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.Center)
        ) {
            Spacer(Modifier.height(6.dp))

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF1A070A),
                border = BorderStroke(1.dp, sem.crimsonAccent.copy(alpha = 0.55f)),
                shadowElevation = 12.dp
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                ) {
                    Surface(
                        color = Color(0xFF28060B),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                        modifier = Modifier.size(56.dp)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.maxbook_icon_mark),
                            contentDescription = "MAXBOOK CONSOLE Logo",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize().padding(4.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "MAXBOOK CONSOLE",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Command Center • Tenants • Plans • Billing",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                            color = Color(0xFFE7DADB),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Surface(
                color = sem.crimsonAccent.copy(alpha = 0.22f),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, sem.crimsonAccent.copy(alpha = 0.60f))
            ) {
                Text(
                    text = "AUTHORIZED PLATFORM OPERATORS ONLY",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, sem.cardBorder),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.padding(20.dp)
                ) {
                    Text(
                        text = "Sign in to MAXBOOK CONSOLE",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    AdminFeatureRow(
                        icon = Icons.Filled.Key,
                        title = "Provision & Govern Tenants",
                        subtitle = "Create business credentials, manage subscription status, and log audit history."
                    )
                    AdminFeatureRow(
                        icon = Icons.Filled.Layers,
                        title = "Unlimited Custom Plans Designer",
                        subtitle = "Craft custom billing cycles, currencies, trial periods, quotas, and live plan previews."
                    )
                    AdminFeatureRow(
                        icon = Icons.Filled.AccountBalance,
                        title = "Platform Accounting & Billing",
                        subtitle = "Double-entry ledger, branded PDF invoices & receipts, Excel/CSV & date-range reports."
                    )

                    if (statusMessage.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = statusMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (busy) return@Button
                            scope.launch {
                                busy = true
                                statusMessage = ""
                                when (val out = AdminAuthHelper.signInWithGoogle(context, syncManager)) {
                                    is AdminSignInOutcome.Success -> Unit
                                    is AdminSignInOutcome.Cancelled -> statusMessage = "Sign-in cancelled."
                                    is AdminSignInOutcome.NoAuthorizedAccount -> statusMessage = "No Google account found on device."
                                    is AdminSignInOutcome.Error -> statusMessage = out.message
                                }
                                busy = false
                            }
                        },
                        enabled = !busy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("admin_google_sign_in_button")
                    ) {
                        if (busy) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("Verifying administrator privileges...")
                        } else {
                            Icon(Icons.AutoMirrored.Filled.Login, contentDescription = "Sign in with Google")
                            Spacer(Modifier.width(10.dp))
                            Text("Continue with Google", style = MaterialTheme.typography.titleSmall)
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            Icons.Filled.AdminPanelSettings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Email-verified Co-Admin & zero-trust Firestore enforcement",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminFeatureRow(icon: ImageVector, title: String, subtitle: String) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.size(36.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.labelLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
