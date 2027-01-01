package com.example

import android.app.Application
import com.google.firebase.firestore.FirebaseFirestore
import com.nexbook.business.data.local.NexbookDatabase
import com.nexbook.business.data.prefs.AppPreferencesStore
import com.nexbook.business.data.remote.BusinessAuthManager
import com.nexbook.business.data.remote.FirestoreSupportSync
import com.nexbook.business.data.remote.FirestoreSyncManager
import com.nexbook.business.data.repository.NexbookRepository
import com.nexbook.business.data.repository.SupportRepository
import com.nexbook.business.data.tools.ConnectivityObserver
import com.nexbook.business.data.tools.SupportAttachmentManager
import com.nexbook.business.data.work.SyncWorker

class NexbookApp : Application() {

    val database: NexbookDatabase by lazy { NexbookDatabase.getInstance(this) }
    val demoDatabase: NexbookDatabase by lazy { NexbookDatabase.getDemoInstance(this) }
    val preferencesStore: AppPreferencesStore by lazy { AppPreferencesStore(this) }
    val firestore: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance(getString(R.string.firestore_database_id))
    }
    val connectivityObserver: ConnectivityObserver by lazy { ConnectivityObserver(this) }
    val supportAttachmentManager: SupportAttachmentManager by lazy { SupportAttachmentManager(this) }
    val syncManager: FirestoreSyncManager by lazy {
        FirestoreSyncManager(firestore, database, preferencesStore).also {
            it.attachConnectivity(connectivityObserver)
        }
    }
    val demoSyncManager: FirestoreSyncManager by lazy {
        FirestoreSyncManager(firestore, demoDatabase, preferencesStore).also {
            it.attachConnectivity(connectivityObserver)
        }
    }
    val supportSync: FirestoreSupportSync by lazy {
        FirestoreSupportSync(this, firestore, database, preferencesStore)
    }
    val demoSupportSync: FirestoreSupportSync by lazy {
        FirestoreSupportSync(this, firestore, demoDatabase, preferencesStore)
    }
    val businessAuthManager: BusinessAuthManager by lazy {
        BusinessAuthManager(firestore, database, preferencesStore, syncManager)
    }
    val repository: NexbookRepository by lazy {
        NexbookRepository(this, database, preferencesStore, syncManager)
    }
    val demoRepository: NexbookRepository by lazy {
        NexbookRepository(this, demoDatabase, preferencesStore, demoSyncManager)
    }
    val supportRepository: SupportRepository by lazy {
        SupportRepository(database, preferencesStore, supportSync, supportAttachmentManager)
    }
    val demoSupportRepository: SupportRepository by lazy {
        SupportRepository(demoDatabase, preferencesStore, demoSupportSync, supportAttachmentManager)
    }

    override fun onCreate() {
        super.onCreate()
        runCatching { SyncWorker.schedulePeriodic(this) }
    }
}
