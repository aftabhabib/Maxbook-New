package com.nexbook.admin

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.nexbook.admin.data.local.AdminDatabase
import com.nexbook.admin.data.local.AdminSyncOutboxEntity
import com.nexbook.admin.data.local.toEntity
import com.nexbook.admin.data.prefs.AdminPreferencesStore
import com.nexbook.admin.data.remote.AdminFirestoreCollections
import com.nexbook.admin.data.remote.AdminFirestoreManager
import com.nexbook.admin.domain.AdminSyncStatus
import com.nexbook.admin.domain.AdminThemeMode
import com.nexbook.admin.domain.PlatformAdminMember
import com.nexbook.admin.ui.auth.AdminAuthScreen
import com.nexbook.admin.ui.theme.AdminTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AdminAuthVerificationTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: AdminDatabase
    private lateinit var firebaseApp: FirebaseApp
    private lateinit var syncManager: AdminFirestoreManager

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AdminDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val prefs = AdminPreferencesStore(context)
        val appName = "test-admin-auth-${System.nanoTime()}"
        firebaseApp = FirebaseApp.initializeApp(
            context,
            FirebaseOptions.Builder()
                .setProjectId("test-admin-project")
                .setApplicationId("1:1234567890:android:fedcba654321")
                .setApiKey("AIzaSyTestKeyForAdminRobolectric123456")
                .build(),
            appName
        )
        val firestore = FirebaseFirestore.getInstance(firebaseApp, "test-db")
        val auth = FirebaseAuth.getInstance(firebaseApp)
        syncManager = AdminFirestoreManager(firestore, db, prefs, auth)
    }

    @After
    fun tearDown() {
        db.close()
        AdminDatabase.clearInstance()
        runCatching { firebaseApp.delete() }
    }

    @Test
    fun `AdminAuthScreen renders external verification errors inside card and exposes Google button`() {
        val err = "Cannot reach Cloud Firestore to verify administrator privileges."
        composeRule.setContent {
            AdminTheme(themeMode = AdminThemeMode.DARK) {
                AdminAuthScreen(
                    syncManager = syncManager,
                    autoAttemptOneTap = false,
                    externalErrorMessage = err
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(err).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("admin_google_sign_in_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `AdminDatabase caches verified platform admin and pending outbox sync cleanly`() = runBlocking {
        val admin = PlatformAdminMember(
            uid = "uid_primary_1",
            email = AdminFirestoreCollections.PRIMARY_ADMIN_EMAIL,
            displayName = "Primary Platform Admin",
            roleLabel = "Super Admin",
            active = true,
            addedAtEpochMs = 12345L
        )
        db.platformAdminDao().upsert(admin.toEntity())
        val loaded = db.platformAdminDao().getByUid("uid_primary_1")?.toDomain()
        assertNotNull(loaded)
        assertEquals(AdminFirestoreCollections.PRIMARY_ADMIN_EMAIL, loaded!!.email)

        db.syncOutboxDao().upsert(
            AdminSyncOutboxEntity(
                id = "${AdminFirestoreCollections.PLATFORM_ADMINS}_uid_primary_1",
                collectionName = AdminFirestoreCollections.PLATFORM_ADMINS,
                documentId = "uid_primary_1",
                operation = "UPSERT",
                payloadJson = "{}",
                status = AdminSyncStatus.PENDING.name,
                retryCount = 0,
                lastError = "",
                createdAtEpochMs = 12345L
            )
        )
        assertEquals(1, db.syncOutboxDao().getPending().size)
    }
}
