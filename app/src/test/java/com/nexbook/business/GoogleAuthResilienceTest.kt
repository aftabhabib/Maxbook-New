package com.nexbook.business

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.nexbook.business.data.local.CachedBusinessUserEntity
import com.nexbook.business.data.local.NexbookDatabase
import com.nexbook.business.data.prefs.AppPreferencesStore
import com.nexbook.business.data.remote.BusinessAuthManager
import com.nexbook.business.data.remote.BusinessSignInOutcome
import com.nexbook.business.data.remote.FirestoreSyncManager
import com.nexbook.business.domain.model.BusinessAccountStatus
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GoogleAuthResilienceTest {

    private lateinit var context: Context
    private lateinit var db: NexbookDatabase
    private lateinit var prefs: AppPreferencesStore
    private lateinit var firebaseApp: FirebaseApp
    private lateinit var firestore: FirebaseFirestore
    private lateinit var auth: FirebaseAuth
    private lateinit var authManager: BusinessAuthManager

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, NexbookDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        prefs = AppPreferencesStore(context)

        val appName = "test-google-auth-${System.nanoTime()}"
        firebaseApp = FirebaseApp.initializeApp(
            context,
            FirebaseOptions.Builder()
                .setProjectId("test-project-offline")
                .setApplicationId("1:1234567890:android:abcdef123456")
                .setApiKey("AIzaSyTestKeyForRobolectric123456789")
                .build(),
            appName
        )
        firestore = FirebaseFirestore.getInstance(firebaseApp, "test-db")
        runBlocking {
            prefs.clearBusinessSession()
            runCatching { firestore.disableNetwork() }
        }
        auth = FirebaseAuth.getInstance(firebaseApp)
        val syncManager = FirestoreSyncManager(firestore, db, prefs, auth)
        authManager = BusinessAuthManager(firestore, db, prefs, syncManager)
    }

    @After
    fun tearDown() {
        runBlocking { prefs.clearBusinessSession() }
        db.close()
        NexbookDatabase.clearInstance()
        runCatching { firebaseApp.delete() }
    }

    @Test
    fun `resolveGoogleTenantAndSignIn falls back to cached tenant when Firestore is offline`() = runBlocking {
        db.businessAuthCacheDao().upsertBusinessUser(
            CachedBusinessUserEntity(
                id = "al_noor",
                username = "al_noor",
                displayName = "Owner",
                businessName = "Al Noor Traders",
                contactEmail = "owner@alnoor.pk",
                tenantUid = "biz_0123456789abcdef",
                planId = "PRO",
                status = BusinessAccountStatus.ACTIVE.name,
                passwordSalt = "salt",
                passwordHash = "hash",
                expiresAtEpochMs = 0L,
                updatedAtEpochMs = 1000L
            )
        )

        var cleared = false
        val outcome = authManager.resolveGoogleTenantAndSignIn(
            verifiedEmail = "Owner@AlNoor.pk",
            onClearAuth = { cleared = true }
        )

        assertFalse(cleared)
        assertTrue("Expected Success from offline Room cache, got $outcome", outcome is BusinessSignInOutcome.Success)
        val session = (outcome as BusinessSignInOutcome.Success).session
        assertEquals("al_noor", session.username)
        assertEquals("biz_0123456789abcdef", session.tenantUid)
        assertEquals("PRO", session.planId)
    }

    @Test
    fun `resolveGoogleTenantAndSignIn returns clear non-raw offline message and clears session when uncached`() = runBlocking {
        var cleared = false
        val outcome = authManager.resolveGoogleTenantAndSignIn(
            verifiedEmail = "newuser@example.com",
            onClearAuth = { cleared = true }
        )

        assertTrue(cleared)
        assertTrue(outcome is BusinessSignInOutcome.Error)
        val msg = (outcome as BusinessSignInOutcome.Error).message
        assertFalse("Should not leak raw Firestore SDK error: $msg", msg.equals("Failed to get document because the client is offline.", ignoreCase = true))
        assertTrue("Expected clear guidance in error message, got: $msg", msg.contains("MAXBOOK Cloud Server", ignoreCase = true))
    }
}
