package com.nexbook.business

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.nexbook.business.data.prefs.AppPreferencesStore
import com.nexbook.business.data.remote.BusinessSignInOutcome
import com.nexbook.business.domain.model.BusinessAccountStatus
import com.nexbook.business.domain.model.BusinessPasswordVerifier
import com.nexbook.business.domain.model.BusinessSession
import com.nexbook.business.domain.model.PlanDefaults
import com.nexbook.business.domain.model.SubscriptionPlanTier
import com.nexbook.business.domain.model.ThemeMode
import com.nexbook.business.ui.auth.AuthScreen
import com.nexbook.business.ui.theme.NexbookTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.security.MessageDigest
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BusinessAuthAndPlanTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `BusinessPasswordVerifier validates PBKDF2 and SHA256 hashes and rejects invalid inputs`() {
        val saltBytes = "nexbook-test-salt".toByteArray(Charsets.UTF_8)
        val saltBase64 = Base64.getEncoder().encodeToString(saltBytes)
        val password = "Store@2026"

        val spec = PBEKeySpec(password.toCharArray(), saltBytes, 10_000, 256)
        val pbkdf2Bytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        val pbkdf2Hash = "pbkdf2$" + Base64.getEncoder().encodeToString(pbkdf2Bytes)

        assertTrue(BusinessPasswordVerifier.verifyPassword(password, saltBase64, pbkdf2Hash))
        assertFalse(BusinessPasswordVerifier.verifyPassword("WrongPass!", saltBase64, pbkdf2Hash))

        val digest = MessageDigest.getInstance("SHA-256")
        var current = digest.digest("$saltBase64:$password".toByteArray(Charsets.UTF_8))
        repeat(10_000) { current = digest.digest(current) }
        val sha256Hash = "sha256$" + Base64.getEncoder().encodeToString(current)

        assertTrue(BusinessPasswordVerifier.verifyPassword(password, saltBase64, sha256Hash))
        assertFalse(BusinessPasswordVerifier.verifyPassword("", saltBase64, sha256Hash))
        assertEquals("al_noor_traders", BusinessPasswordVerifier.normalizeUsernameKey("  Al_Noor_Traders "))
    }

    @Test
    fun `PlanDefaults exposes expected Lite Pro Max quotas and feature flags`() {
        val lite = PlanDefaults.forTier(SubscriptionPlanTier.LITE)
        val pro = PlanDefaults.forTier(SubscriptionPlanTier.PRO)
        val max = PlanDefaults.forTier(SubscriptionPlanTier.MAX)

        assertFalse(lite.posEnabled)
        assertEquals(1, lite.maxCompanies)
        assertEquals(100, lite.maxItems)

        assertTrue(pro.posEnabled)
        assertTrue(pro.customWhatsappTemplates)
        assertEquals(3, pro.maxCompanies)
        assertEquals(-1, pro.maxMonthlyVouchers)

        assertTrue(max.backupRestoreEnabled)
        assertTrue(max.auditTrailEnabled)
        assertEquals("Unlimited", max.formatLimit(max.maxCompanies))
    }

    @Test
    fun `AppPreferencesStore persists and clears BusinessSession cleanly`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = AppPreferencesStore(context)
        val session = BusinessSession(
            username = "al_noor",
            usernameLower = "al_noor",
            displayName = "Al Noor Admin",
            businessName = "Al Noor Traders",
            tenantUid = "biz_0123456789abcdef",
            planId = "PRO",
            status = BusinessAccountStatus.ACTIVE,
            expiresAtEpochMs = 0L,
            contactEmail = "owner@alnoor.pk"
        )
        store.saveBusinessSession(session)
        assertEquals(session, store.sessionFlow.first())
        assertEquals(session, store.currentSession())

        store.clearBusinessSession()
        assertNull(store.sessionFlow.first())
    }

    @Test
    fun `AuthScreen renders username and password login without Google Sign-In and displays errors`() {
        var submittedUsername = ""
        var submittedPassword = ""
        composeRule.setContent {
            NexbookTheme(themeMode = ThemeMode.LIGHT) {
                AuthScreen(
                    onSubmitCredentials = { user, pass ->
                        submittedUsername = user
                        submittedPassword = pass
                        BusinessSignInOutcome.Error("Invalid username or password.")
                    }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Sign In with Business Credentials").assertIsDisplayed()
        composeRule.onNodeWithTag("login_username_input").performScrollTo().performTextInput("karachi_mart")
        composeRule.onNodeWithTag("login_password_input").performScrollTo().performTextInput("Pass@1234")
        composeRule.onNodeWithTag("username_sign_in_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals("karachi_mart", submittedUsername)
        assertEquals("Pass@1234", submittedPassword)
        composeRule.onNodeWithTag("login_error_banner").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Invalid username or password.").assertIsDisplayed()
    }

    @Test
    fun `AuthScreen exposes Google Sign-In Forgot Password dialog and Interactive Demo actions`() {
        var demoClicked = 0
        var googleClicked = 0
        composeRule.setContent {
            NexbookTheme(themeMode = ThemeMode.DARK) {
                AuthScreen(
                    onGoogleSignIn = {
                        googleClicked++
                        BusinessSignInOutcome.Error("Google test callback")
                    },
                    onExploreDemo = { demoClicked++ }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("google_sign_in_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(1, googleClicked)

        composeRule.onNodeWithTag("forgot_password_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("recovery_identifier_input").assertIsDisplayed()
        composeRule.onNodeWithText("Close").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("explore_demo_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(1, demoClicked)
    }

    @Test
    fun `BusinessPasswordVerifier emailSha256Hex PlanDefaults custom fallback and DemoSession work cleanly`() = runBlocking {
        val hash = BusinessPasswordVerifier.emailSha256Hex("  Owner@Store.PK ")
        assertEquals(64, hash.length)
        assertEquals(hash, BusinessPasswordVerifier.emailSha256Hex("owner@store.pk"))
        assertEquals("", BusinessPasswordVerifier.emailSha256Hex("not-an-email"))

        val customPlan = PlanDefaults.forPlanId("Enterprise Plus 2026")
        assertEquals("ENTERPRISE_PLUS_2026", customPlan.id)
        assertFalse(customPlan.isSystemPlan)

        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = AppPreferencesStore(context)
        val demoSession = BusinessSession.demoSession()
        assertTrue(demoSession.isDemo)
        assertFalse(demoSession.isSuspended)
        assertFalse(demoSession.isExpired)
        store.saveBusinessSession(demoSession)
        assertEquals(true, store.currentSession()?.isDemo)
        store.clearBusinessSession()
    }
}
