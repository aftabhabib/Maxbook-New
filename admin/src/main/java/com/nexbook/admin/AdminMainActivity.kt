package com.nexbook.admin

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.nexbook.admin.data.prefs.AdminPreferences
import com.nexbook.admin.data.tools.AdminLocalNotifier
import com.nexbook.admin.ui.auth.AdminAuthHelper
import com.nexbook.admin.ui.auth.AdminAuthScreen
import com.nexbook.admin.ui.auth.adminAuthStateFlow
import com.nexbook.admin.ui.navigation.AdminAppShell
import com.nexbook.admin.ui.state.AdminViewModel
import com.nexbook.admin.ui.theme.AdminTheme
import com.nexbook.admin.ui.theme.LocalAdminColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class AdminMainActivity : FragmentActivity() {

    private var deepLinkTicketIdState = mutableStateOf<String?>(null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra(AdminLocalNotifier.EXTRA_TICKET_ID)?.takeIf { it.isNotBlank() }?.let {
            deepLinkTicketIdState.value = it
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        deepLinkTicketIdState.value = intent?.getStringExtra(AdminLocalNotifier.EXTRA_TICKET_ID)

        val app = application as AdminApp

        setContent {
            val prefs by app.preferencesStore.preferencesFlow
                .collectAsStateWithLifecycle(initialValue = AdminPreferences())
            val user by remember { adminAuthStateFlow() }
                .collectAsStateWithLifecycle(
                    initialValue = runCatching { Firebase.auth.currentUser }.getOrNull()
                )
            val scope = rememberCoroutineScope()

            var showSplash by remember { mutableStateOf(true) }
            var verifiedAdminUid by remember { mutableStateOf<String?>(null) }
            var accessDeniedMsg by remember { mutableStateOf<String?>(null) }
            var suppressAutoOneTap by remember { mutableStateOf(false) }

            LaunchedEffect(Unit) {
                delay(950L)
                showSplash = false
            }

            LaunchedEffect(user?.uid) {
                val active = user
                if (active == null) {
                    verifiedAdminUid = null
                } else if (verifiedAdminUid != active.uid) {
                    accessDeniedMsg = null
                    val verified = app.syncManager.verifyAndRegisterAdmin(active)
                    if (verified.isSuccess) {
                        verifiedAdminUid = active.uid
                        suppressAutoOneTap = false
                    } else {
                        accessDeniedMsg = verified.exceptionOrNull()?.localizedMessage
                            ?: "Unauthorized administrator account."
                        suppressAutoOneTap = true
                        AdminAuthHelper.signOut(this@AdminMainActivity, app.syncManager)
                        verifiedAdminUid = null
                    }
                }
            }

            AdminTheme(themeMode = prefs.themeMode) {
                com.nexbook.admin.ui.i18n.ProvideAdminLocale(languageCode = prefs.languageCode) {
                Box(modifier = Modifier.fillMaxSize()) {
                    val activeUser = user
                    when {
                        activeUser == null -> {
                            AdminAuthScreen(
                                syncManager = app.syncManager,
                                autoAttemptOneTap = !suppressAutoOneTap,
                                externalErrorMessage = accessDeniedMsg
                            )
                        }
                        verifiedAdminUid != activeUser.uid -> {
                            Surface(modifier = Modifier.fillMaxSize()) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        CircularProgressIndicator()
                                        Spacer(Modifier.height(12.dp))
                                        Text("Verifying platform administrator privileges...")
                                        Spacer(Modifier.height(16.dp))
                                        Button(
                                            onClick = {
                                                suppressAutoOneTap = true
                                                scope.launch {
                                                    AdminAuthHelper.signOut(this@AdminMainActivity, app.syncManager)
                                                }
                                            }
                                        ) { Text("Cancel") }
                                    }
                                }
                            }
                        }
                        else -> {
                            key(activeUser.uid) {
                                val vm: AdminViewModel = viewModel(
                                    key = activeUser.uid,
                                    factory = viewModelFactory {
                                        initializer {
                                            AdminViewModel(
                                                adminUid = activeUser.uid,
                                                adminEmail = activeUser.email.orEmpty(),
                                                adminDisplayName = activeUser.displayName.orEmpty(),
                                                repository = app.repository,
                                                preferencesStore = app.preferencesStore,
                                                syncManager = app.syncManager,
                                                supportRepository = app.supportRepository,
                                                attachmentManager = app.supportAttachmentManager
                                            )
                                        }
                                    }
                                )
                                val uiState by vm.uiState.collectAsStateWithLifecycle()
                                AdminAppShell(
                                    state = uiState,
                                    viewModel = vm,
                                    deepLinkTicketId = deepLinkTicketIdState.value,
                                    onConsumeDeepLinkTicket = { deepLinkTicketIdState.value = null },
                                    onSignOut = {
                                        scope.launch {
                                            verifiedAdminUid = null
                                            AdminAuthHelper.signOut(this@AdminMainActivity, app.syncManager)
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
                        AdminAnimatedSplashOverlay()
                    }
                }
                }
            }
        }
    }
}

@Composable
private fun AdminAnimatedSplashOverlay() {
    val sem = LocalAdminColors.current
    val scale = remember { Animatable(0.84f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch { alpha.animateTo(1f, tween(380, easing = FastOutSlowInEasing)) }
        scale.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(sem.heroStart, sem.heroEnd)))
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .scale(scale.value)
                .alpha(alpha.value)
                .padding(32.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.splash_screen),
                contentDescription = "MAXBOOK CONSOLE",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .height(190.dp)
                    .widthIn(max = 280.dp)
            )
            Surface(
                color = Color.White.copy(alpha = 0.14f),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
            ) {
                Text(
                    text = "MAXBOOK CONSOLE",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
            Text(
                text = "Platform Governance, Billing & Subscriptions",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFE7DADB),
                textAlign = TextAlign.Center
            )
        }
    }
}
