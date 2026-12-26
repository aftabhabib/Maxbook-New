package com.nexbook.admin

import android.app.Application
import com.google.firebase.firestore.FirebaseFirestore
import com.nexbook.admin.data.local.AdminDatabase
import com.nexbook.admin.data.prefs.AdminPreferencesStore
import com.nexbook.admin.data.remote.AdminFirestoreManager
import com.nexbook.admin.data.remote.AdminSupportRemoteManager
import com.nexbook.admin.data.repository.AdminRepository
import com.nexbook.admin.data.repository.AdminSupportRepository
import com.nexbook.admin.data.tools.AdminConnectivityObserver
import com.nexbook.admin.data.tools.AdminSupportAttachmentManager
import com.nexbook.admin.data.work.AdminSyncWorker

class AdminApp : Application() {

    val database: AdminDatabase by lazy { AdminDatabase.getInstance(this) }
    val preferencesStore: AdminPreferencesStore by lazy { AdminPreferencesStore(this) }
    val firestore: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance(getString(R.string.firestore_database_id))
    }
    val connectivityObserver: AdminConnectivityObserver by lazy { AdminConnectivityObserver(this) }
    val supportAttachmentManager: AdminSupportAttachmentManager by lazy { AdminSupportAttachmentManager(this) }
    val syncManager: AdminFirestoreManager by lazy {
        AdminFirestoreManager(firestore, database, preferencesStore).also {
            it.attachConnectivity(connectivityObserver)
        }
    }
    val supportRemoteManager: AdminSupportRemoteManager by lazy {
        AdminSupportRemoteManager(this, firestore, database, preferencesStore)
    }
    val repository: AdminRepository by lazy {
        AdminRepository(this, database, preferencesStore, syncManager)
    }
    val supportRepository: AdminSupportRepository by lazy {
        AdminSupportRepository(database, supportRemoteManager, supportAttachmentManager)
    }

    override fun onCreate() {
        super.onCreate()
        runCatching { AdminSyncWorker.schedulePeriodic(this) }
    }
}
