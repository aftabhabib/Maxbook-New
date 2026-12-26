package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.nexbook.business.data.local.DemoDataSeeder
import com.nexbook.business.data.prefs.AppPreferences
import com.nexbook.business.data.tools.SupportLocalNotifier
import com.nexbook.business.domain.model.BusinessSession
import com.nexbook.business.domain.model.DemoConstants
import com.nexbook.business.ui.auth.AuthScreen
import com.nexbook.business.ui.navigation.NexbookAppShell
import com.nexbook.business.ui.state.NexbookViewModel
import com.nexbook.business.ui.theme.NexbookTheme
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {

    private var deepLinkTicketIdState = mutableStateOf<String?>(null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra(SupportLocalNotifier.EXTRA_TICKET_ID)?.takeIf { it.isNotBlank() }?.let {
            deepLinkTicketIdState.value = it
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        deepLinkTicketIdState.value = intent?.getStringExtra(SupportLocalNotifier.EXTRA_TICKET_ID)

        val app = application as NexbookApp

        setContent {
            val prefs by app.preferencesStore.preferencesFlow
                .collectAsStateWithLifecycle(initialValue = AppPreferences())
            val session by app.preferencesStore.sessionFlow
                .collectAsStateWithLifecycle(initialValue = null)
            val scope = rememberCoroutineScope()
            var showSplash by remember { mutableStateOf(true) }

            LaunchedEffect(Unit) {
                delay(850L)
                showSplash = false
            }

            LaunchedEffect(session?.usernameLower, session?.tenantUid) {
                val active = session
                if (active != null) {
                    val isDemo = active.isDemo || DemoConstants.isDemoUid(active.tenantUid)
                    if (isDemo) {
                        app.businessAuthManager.startSessionWatchers(active)
                        DemoDataSeeder.seedIfEmpty(app.demoDatabase, app.preferencesStore)
                    } else {
                        app.businessAuthManager.refreshSession(active)
                        app.businessAuthManager.startSessionWatchers(active)
                    }
                }
            }

            NexbookTheme(themeMode = prefs.themeMode) {
                com.nexbook.business.ui.i18n.ProvideAppLocale(languageCode = prefs.languageCode) {
                Box(modifier = Modifier.fillMaxSize()) {
                    val activeSession = session
                    when {
                        activeSession == null -> {
                            AuthScreen(
                                authManager = app.businessAuthManager,
                                onExploreDemo = {
                                    scope.launch {
                                        app.businessAuthManager.enterDemoMode(app.demoDatabase)
                                    }
                                }
                            )
                        }
                        activeSession.isSuspended || activeSession.isExpired -> {
                            BlockedBusinessGate(
                                session = activeSession,
                                onRefresh = {
                                    scope.launch { app.businessAuthManager.refreshSession(activeSession) }
                                },
                                onSignOut = {
                                    scope.launch { app.businessAuthManager.signOut(this@MainActivity) }
                                }
                            )
                        }
                        else -> {
                            val isDemo = activeSession.isDemo || DemoConstants.isDemoUid(activeSession.tenantUid)
                            key(activeSession.tenantUid) {
                                val vm: NexbookViewModel = viewModel(
                                    key = activeSession.tenantUid,
                                    factory = viewModelFactory {
                                        initializer {
                                            NexbookViewModel(
                                                initialSession = activeSession,
                                                repository = if (isDemo) app.demoRepository else app.repository,
                                                preferencesStore = app.preferencesStore,
                                                syncManager = if (isDemo) app.demoSyncManager else app.syncManager,
                                                demoDatabase = if (isDemo) app.demoDatabase else null,
                                                supportRepository = if (isDemo) app.demoSupportRepository else app.supportRepository,
                                                attachmentManager = app.supportAttachmentManager
                                            )
                                        }
                                    }
                                )
                                val uiState by vm.uiState.collectAsStateWithLifecycle()

                                NexbookAppShell(
                                    state = uiState,
                                    viewModel = vm,
                                    onRequestBiometric = { onUnlocked ->
                                        launchBiometricPrompt(onUnlocked)
                                    },
                                    onResetDemoData = { vm.resetDemoData() },
                                    deepLinkTicketId = deepLinkTicketIdState.value,
                                    onConsumeDeepLinkTicket = { deepLinkTicketIdState.value = null },
                                    onSignOut = {
                                        scope.launch {
                                            app.businessAuthManager.signOut(this@MainActivity)
                                        }
                                    }
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = showSplash,
                        exit = fadeOut(animationSpec = tween(320))
                    ) {
                        BusinessAnimatedSplashOverlay()
                    }
                }
                }
            }
        }
    }

    private fun launchBiometricPrompt(onUnlocked: () -> Unit) {
        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onUnlocked()
                }
            }
        )
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock MAXBOOK")
            .setSubtitle("Verify your identity to access business books")
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
            .build()
        runCatching { prompt.authenticate(promptInfo) }
    }
}

@Composable
private fun BlockedBusinessGate(
    session: BusinessSession,
    onRefresh: () -> Unit,
    onSignOut: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("account_blocked_gate")
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(24.dp)) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.widthIn(max = 460.dp)
            ) {
                Icon(
                    Icons.Filled.Block,
                    contentDescription = "Account access paused",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(56.dp)
                )
                Text(
                    text = if (session.isSuspended) "Business Account Suspended" else "Subscription Plan Expired",
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (session.isSuspended) {
                        "Access for @${session.username} (${session.businessName}) has been paused by MAXBOOK Admin."
                    } else {
                        "The ${session.planId} plan for @${session.username} has expired. Contact MAXBOOK Admin to renew."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = onRefresh, modifier = Modifier.heightIn(min = 48.dp)) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Check Status")
                    }
                    OutlinedButton(onClick = onSignOut, modifier = Modifier.heightIn(min = 48.dp)) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Sign Out")
                    }
                }
            }
        }
    }
}

@Composable
private fun BusinessAnimatedSplashOverlay() {
    val sem = com.nexbook.business.ui.theme.LocalNexbookColors.current
    val scale = remember { Animatable(0.84f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch { alpha.animateTo(1f, tween(360, easing = FastOutSlowInEasing)) }
        scale.animateTo(1f, tween(500, easing = FastOutSlowInEasing))
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(sem.heroStart, sem.heroEnd)))
    ) {
        Image(
            painter = painterResource(R.drawable.splash_screen),
            contentDescription = "MAXBOOK",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .scale(scale.value)
                .alpha(alpha.value)
                .padding(32.dp)
                .height(210.dp)
                .widthIn(max = 300.dp)
        )
    }
}
