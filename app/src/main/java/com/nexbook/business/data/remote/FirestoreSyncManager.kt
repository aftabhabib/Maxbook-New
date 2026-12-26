package com.nexbook.business.data.remote

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.firestoreSettings
import com.nexbook.business.data.local.*
import com.nexbook.business.data.prefs.AppPreferencesStore
import com.nexbook.business.data.tools.ConnectivityObserver
import com.nexbook.business.domain.model.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

class FirestoreSyncManager(
    private val firestore: FirebaseFirestore,
    private val db: NexbookDatabase,
    private val prefs: AppPreferencesStore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val syncMutex = Mutex()
    private val listeners = mutableListOf<ListenerRegistration>()
    private var listeningUid: String? = null
    private var connectivityJob: Job? = null

    private val _syncBannerState = MutableStateFlow(SyncBannerState())
    val syncBannerState: StateFlow<SyncBannerState> = _syncBannerState.asStateFlow()

    fun attachConnectivity(observer: ConnectivityObserver) {
        connectivityJob?.cancel()
        connectivityJob = scope.launch {
            observer.isOnline.collectLatest { online ->
                val cur = _syncBannerState.value
                val nextStatus = when {
                    !online -> SyncStatus.OFFLINE
                    cur.status == SyncStatus.OFFLINE -> if (cur.pendingCount > 0) SyncStatus.PENDING else SyncStatus.SYNCED
                    else -> cur.status
                }
                _syncBannerState.value = cur.copy(isOnline = online, status = nextStatus)
                val uid = listeningUid
                if (online && uid != null && !DemoConstants.isDemoUid(uid)) {
                    pushPendingOperations(uid)
                }
            }
        }
    }

    init {
        runCatching {
            firestore.firestoreSettings = firestoreSettings {
                setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
            }
        }
    }

    private fun userRoot(uid: String) =
        firestore.collection(FirestoreCollections.USERS).document(uid)

    private suspend fun isAuthorizedTenant(uid: String): Boolean {
        if (uid.isBlank()) return false
        if (auth.currentUser?.uid == uid) return true
        val session = prefs.currentSession()
        return session != null && session.tenantUid == uid && !session.isSuspended && !session.isExpired
    }

    private fun isValidTenantUidFormat(uid: String): Boolean =
        uid.matches(Regex("^biz_[a-f0-9]{16}$"))

    suspend fun ensureUserProfile(uid: String, email: String?, displayName: String?): Result<Unit> =
        try {
            if (DemoConstants.isDemoUid(uid)) {
                Result.success(Unit)
            } else {
                check(isAuthorizedTenant(uid) || isValidTenantUidFormat(uid)) {
                    "Business tenant session is required before syncing."
                }
                val docRef = userRoot(uid)
                withTimeout(8_000L) {
                    val snap = docRef.get().await()
                    if (!snap.exists()) {
                        val payload = mapOf(
                            "userId" to uid,
                            "email" to (email ?: ""),
                            "displayName" to (displayName ?: ""),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                        docRef.set(payload).await()
                    } else {
                        docRef.update(
                            mapOf(
                                "email" to (email ?: ""),
                                "displayName" to (displayName ?: ""),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
                Result.success(Unit)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            Result.failure(e)
        }

    fun startListeners(uid: String) {
        if (DemoConstants.isDemoUid(uid)) return
        if (uid.isBlank() || (!isValidTenantUidFormat(uid) && auth.currentUser?.uid != uid)) return
        if (listeningUid == uid && listeners.isNotEmpty()) return
        stopListenersSync()
        listeningUid = uid

        val root = userRoot(uid)

        fun attach(collection: String, onSnapshot: suspend (List<DocumentSnapshot>, List<String>) -> Unit) {
            val path = "users/$uid/$collection"
            val reg = root.collection(collection).addSnapshotListener { snap, error ->
                if (error != null) {
                    if (listeningUid == uid) {
                        handleFirestoreError(error, OperationType.LIST, path)
                    }
                    return@addSnapshotListener
                }
                if (snap == null) return@addSnapshotListener
                val removedIds = snap.documentChanges
                    .filter { it.type == DocumentChange.Type.REMOVED }
                    .map { it.document.id }
                scope.launch {
                    onSnapshot(snap.documents, removedIds)
                }
            }
            listeners += reg
        }

        attach(FirestoreCollections.COMPANIES) { docs, _ ->
            val entities = docs.mapNotNull { it.toCompanyEntity(uid) }
            if (entities.isNotEmpty()) db.companyDao().upsertAll(entities)
        }
        attach(FirestoreCollections.ACCOUNTS) { docs, removed ->
            val entities = docs.mapNotNull { it.toAccountEntity(uid) }
            if (entities.isNotEmpty()) db.accountDao().upsertAll(entities)
            removed.forEach { db.accountDao().deleteById(it, uid) }
        }
        attach(FirestoreCollections.PARTIES) { docs, removed ->
            val entities = docs.mapNotNull { it.toPartyEntity(uid) }
            if (entities.isNotEmpty()) db.partyDao().upsertAll(entities)
            removed.forEach { db.partyDao().deleteById(it, uid) }
        }
        attach(FirestoreCollections.WAREHOUSES) { docs, removed ->
            val entities = docs.mapNotNull { it.toWarehouseEntity(uid) }
            if (entities.isNotEmpty()) db.warehouseDao().upsertAll(entities)
            removed.forEach { db.warehouseDao().deleteById(it, uid) }
        }
        attach(FirestoreCollections.ITEMS) { docs, removed ->
            val entities = docs.mapNotNull { it.toItemEntity(uid) }
            if (entities.isNotEmpty()) db.itemDao().upsertAll(entities)
            removed.forEach { db.itemDao().deleteById(it, uid) }
        }
        attach(FirestoreCollections.VOUCHERS) { docs, removed ->
            val entities = docs.mapNotNull { it.toVoucherEntity(uid) }
            if (entities.isNotEmpty()) db.voucherDao().upsertVouchers(entities)
            removed.forEach { db.voucherDao().deleteVoucher(it, uid) }
        }
        attach(FirestoreCollections.VOUCHER_LINES) { docs, removed ->
            val entities = docs.mapNotNull { it.toVoucherLineEntity(uid) }
            if (entities.isNotEmpty()) db.voucherDao().upsertLines(entities)
            removed.forEach { db.voucherDao().deleteLineById(it, uid) }
        }
        attach(FirestoreCollections.JOURNAL_ENTRIES) { docs, _ ->
            val entities = docs.mapNotNull { it.toJournalEntryEntity(uid) }
            if (entities.isNotEmpty()) db.ledgerDao().upsertJournalEntries(entities)
        }
        attach(FirestoreCollections.JOURNAL_LINES) { docs, _ ->
            val entities = docs.mapNotNull { it.toJournalLineEntity(uid) }
            if (entities.isNotEmpty()) db.ledgerDao().upsertJournalLines(entities)
        }
        attach(FirestoreCollections.STOCK_MOVEMENTS) { docs, _ ->
            val entities = docs.mapNotNull { it.toStockMovementEntity(uid) }
            if (entities.isNotEmpty()) db.ledgerDao().upsertStockMovements(entities)
        }
        attach(FirestoreCollections.TEAM_MEMBERS) { docs, removed ->
            val entities = docs.mapNotNull { it.toTeamMemberEntity(uid) }
            if (entities.isNotEmpty()) db.adminDao().upsertTeamMembers(entities)
            removed.forEach { db.adminDao().deleteTeamMember(it, uid) }
        }
        attach(FirestoreCollections.AUDIT_LOGS) { docs, _ ->
            val entities = docs.mapNotNull { it.toAuditEventEntity(uid) }
            if (entities.isNotEmpty()) db.adminDao().upsertAuditEvents(entities)
        }
        attach(FirestoreCollections.POS_REGISTERS) { docs, removed ->
            val entities = docs.mapNotNull { it.toPosRegisterEntity(uid) }
            if (entities.isNotEmpty()) db.posDao().upsertRegisters(entities)
            removed.forEach { db.posDao().deleteRegisterById(it, uid) }
        }
        attach(FirestoreCollections.POS_SHIFTS) { docs, _ ->
            val entities = docs.mapNotNull { it.toPosShiftEntity(uid) }
            if (entities.isNotEmpty()) db.posDao().upsertShifts(entities)
        }
        attach(FirestoreCollections.REGISTER_CASH_MOVEMENTS) { docs, _ ->
            val entities = docs.mapNotNull { it.toCashMovementEntity(uid) }
            if (entities.isNotEmpty()) db.posDao().upsertCashMovements(entities)
        }
        attach(FirestoreCollections.SUSPENDED_CARTS) { docs, removed ->
            val entities = docs.mapNotNull { it.toSuspendedCartEntity(uid) }
            if (entities.isNotEmpty()) db.posDao().upsertSuspendedCarts(entities)
            removed.forEach { db.posDao().deleteSuspendedCart(it, uid) }
        }
        attach(FirestoreCollections.WHATSAPP_TEMPLATES) { docs, removed ->
            val entities = docs.mapNotNull { it.toWhatsAppTemplateEntity(uid) }
            if (entities.isNotEmpty()) db.whatsAppTemplateDao().upsertAll(entities)
            removed.forEach { db.whatsAppTemplateDao().deleteById(it, uid) }
        }
        attach(FirestoreCollections.BUSINESS_MASTERS) { docs, removed ->
            val json = FirestoreMapper.json
            val partyGroups = mutableListOf<PartyGroupEntity>()
            val categories = mutableListOf<ItemCategoryEntity>()
            val units = mutableListOf<UnitOfMeasureEntity>()
            val brands = mutableListOf<BrandEntity>()
            val taxRates = mutableListOf<TaxRateEntity>()
            val priceLists = mutableListOf<PriceListEntity>()
            val paymentModes = mutableListOf<PaymentModeEntity>()
            val voucherSeries = mutableListOf<VoucherSeriesEntity>()
            val regions = mutableListOf<RegionalLocationEntity>()

            docs.forEach { doc ->
                val kind = doc.getString("masterKind") ?: return@forEach
                val payload = doc.getString("payloadJson") ?: return@forEach
                runCatching {
                    when (kind) {
                        MasterKind.PARTY_GROUP -> partyGroups += json.decodeFromString<PartyGroup>(payload).copy(userId = uid).toEntity()
                        MasterKind.ITEM_CATEGORY -> categories += json.decodeFromString<ItemCategory>(payload).copy(userId = uid).toEntity()
                        MasterKind.UNIT -> units += json.decodeFromString<UnitOfMeasure>(payload).copy(userId = uid).toEntity()
                        MasterKind.BRAND -> brands += json.decodeFromString<Brand>(payload).copy(userId = uid).toEntity()
                        MasterKind.TAX_RATE -> taxRates += json.decodeFromString<TaxRate>(payload).copy(userId = uid).toEntity()
                        MasterKind.PRICE_LIST -> priceLists += json.decodeFromString<PriceList>(payload).copy(userId = uid).toEntity()
                        MasterKind.PAYMENT_MODE -> paymentModes += json.decodeFromString<PaymentMode>(payload).copy(userId = uid).toEntity()
                        MasterKind.VOUCHER_SERIES -> voucherSeries += json.decodeFromString<VoucherSeries>(payload).copy(userId = uid).toEntity()
                        MasterKind.REGIONAL_LOCATION -> regions += json.decodeFromString<RegionalLocation>(payload).copy(userId = uid).toEntity()
                    }
                }
            }
            if (partyGroups.isNotEmpty()) db.masterDao().upsertPartyGroups(partyGroups)
            if (categories.isNotEmpty()) db.masterDao().upsertItemCategories(categories)
            if (units.isNotEmpty()) db.masterDao().upsertUnits(units)
            if (brands.isNotEmpty()) db.masterDao().upsertBrands(brands)
            if (taxRates.isNotEmpty()) db.masterDao().upsertTaxRates(taxRates)
            if (priceLists.isNotEmpty()) db.masterDao().upsertPriceLists(priceLists)
            if (paymentModes.isNotEmpty()) db.masterDao().upsertPaymentModes(paymentModes)
            if (voucherSeries.isNotEmpty()) db.masterDao().upsertVoucherSeriesList(voucherSeries)
            if (regions.isNotEmpty()) db.masterDao().upsertRegionalLocations(regions)

            removed.forEach { id ->
                db.masterDao().deletePartyGroup(id, uid)
                db.masterDao().deleteItemCategory(id, uid)
                db.masterDao().deleteUnit(id, uid)
                db.masterDao().deleteBrand(id, uid)
                db.masterDao().deleteTaxRate(id, uid)
                db.masterDao().deletePriceList(id, uid)
                db.masterDao().deletePaymentMode(id, uid)
                db.masterDao().deleteVoucherSeries(id, uid)
                db.masterDao().deleteRegionalLocation(id, uid)
            }
        }
        attach(FirestoreCollections.ERP_RECORDS) { docs, removed ->
            val entities = docs.mapNotNull { doc ->
                val companyId = doc.getString("companyId") ?: return@mapNotNull null
                val recordKind = doc.getString("recordKind") ?: return@mapNotNull null
                val payload = doc.getString("payloadJson") ?: return@mapNotNull null
                ErpRecordEntity(
                    id = doc.id,
                    userId = doc.str("userId", uid),
                    companyId = companyId,
                    branchId = doc.str("branchId"),
                    recordKind = recordKind,
                    title = doc.str("title"),
                    code = doc.str("code"),
                    status = doc.str("status", "ACTIVE"),
                    payloadJson = payload,
                    updatedAtEpochMs = doc.lng("updatedAtEpochMs", System.currentTimeMillis())
                )
            }
            if (entities.isNotEmpty()) db.erpRecordDao().upsertAll(entities)
            removed.forEach { db.erpRecordDao().deleteById(it, uid) }
        }
    }

    suspend fun stopListeners() {
        withContext(NonCancellable) {
            stopListenersSync()
        }
    }

    private fun stopListenersSync() {
        listeners.forEach { runCatching { it.remove() } }
        listeners.clear()
        listeningUid = null
    }

    suspend fun pushPendingOperations(uid: String): Result<Int> = syncMutex.withLock {
        if (DemoConstants.isDemoUid(uid) || !isAuthorizedTenant(uid)) {
            return Result.success(0)
        }
        val isOnlineNow = _syncBannerState.value.isOnline
        val pending = db.syncOperationDao().getPendingForUser(uid)
        if (!isOnlineNow) {
            _syncBannerState.value = _syncBannerState.value.copy(
                status = SyncStatus.OFFLINE,
                pendingCount = pending.size,
                isOnline = false
            )
            return Result.failure(IllegalStateException("Device is offline"))
        }
        if (pending.isEmpty()) {
            _syncBannerState.value = _syncBannerState.value.copy(
                status = SyncStatus.SYNCED,
                pendingCount = 0,
                lastError = "",
                isOnline = true
            )
            return Result.success(0)
        }

        _syncBannerState.value = _syncBannerState.value.copy(
            status = SyncStatus.SYNCING,
            pendingCount = pending.size
        )

        var pushed = 0
        var lastErr = ""
        for (op in pending) {
            val docPath = "users/$uid/${op.collectionName}/${op.documentId}"
            try {
                val docRef = userRoot(uid).collection(op.collectionName).document(op.documentId)
                when (op.operation) {
                    "DELETE" -> {
                        if (docRef.get().await().exists()) {
                            docRef.delete().await()
                        }
                    }
                    else -> {
                        val exists = docRef.get().await().exists()
                        if (!exists) {
                            val createMap = FirestoreMapper.toCreateMap(op.collectionName, op.payloadJson)
                            docRef.set(createMap).await()
                        } else {
                            // Immutable collections cannot be updated in rules; skip silently if already written
                            if (op.collectionName in setOf(
                                    FirestoreCollections.JOURNAL_LINES,
                                    FirestoreCollections.STOCK_MOVEMENTS,
                                    FirestoreCollections.REGISTER_CASH_MOVEMENTS,
                                    FirestoreCollections.AUDIT_LOGS
                                )
                            ) {
                                db.syncOperationDao().deleteById(op.id)
                                pushed++
                                continue
                            }
                            val updateMap = FirestoreMapper.toUpdateMap(op.collectionName, op.payloadJson)
                            docRef.update(updateMap).await()
                        }
                    }
                }
                db.syncOperationDao().deleteById(op.id)
                pushed++
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val errMsg = handleFirestoreError(e, OperationType.WRITE, docPath)
                lastErr = "${op.collectionName}/${op.documentId}: ${e.localizedMessage ?: "Sync error"}"
                Log.w("FirestoreSync", "Sync op failed ($docPath): $errMsg")
                db.syncOperationDao().upsert(
                    op.copy(
                        status = SyncStatus.ERROR.name,
                        retryCount = op.retryCount + 1,
                        lastError = lastErr
                    )
                )
            }
        }

        val remaining = db.syncOperationDao().getPendingForUser(uid)
        val now = System.currentTimeMillis()
        if (remaining.isEmpty()) {
            prefs.setLastSyncEpochMs(now)
        }
        val online = _syncBannerState.value.isOnline
        _syncBannerState.value = SyncBannerState(
            status = when {
                !online -> SyncStatus.OFFLINE
                remaining.isEmpty() -> SyncStatus.SYNCED
                else -> SyncStatus.ERROR
            },
            pendingCount = remaining.size,
            lastSyncedEpochMs = if (remaining.isEmpty()) now else _syncBannerState.value.lastSyncedEpochMs,
            lastError = lastErr,
            isOnline = online
        )
        return if (remaining.isEmpty()) Result.success(pushed) else Result.failure(IllegalStateException(lastErr))
    }

    suspend fun refreshPendingCount(uid: String) {
        if (uid.isBlank() || DemoConstants.isDemoUid(uid)) {
            _syncBannerState.value = SyncBannerState(
                status = if (_syncBannerState.value.isOnline) SyncStatus.SYNCED else SyncStatus.OFFLINE,
                pendingCount = 0,
                isOnline = _syncBannerState.value.isOnline
            )
            return
        }
        val pending = db.syncOperationDao().getPendingForUser(uid)
        val online = _syncBannerState.value.isOnline
        _syncBannerState.value = _syncBannerState.value.copy(
            pendingCount = pending.size,
            status = when {
                !online -> SyncStatus.OFFLINE
                pending.isEmpty() -> SyncStatus.SYNCED
                else -> SyncStatus.PENDING
            }
        )
    }

    // --- Safe Snapshot Mapping Helpers ---

    private fun DocumentSnapshot.str(key: String, def: String = ""): String = getString(key) ?: def
    private fun DocumentSnapshot.bool(key: String, def: Boolean = false): Boolean = getBoolean(key) ?: def
    private fun DocumentSnapshot.lng(key: String, def: Long = 0L): Long = (get(key) as? Number)?.toLong() ?: def
    private fun DocumentSnapshot.intVal(key: String, def: Int = 0): Int = (get(key) as? Number)?.toInt() ?: def

    private fun DocumentSnapshot.toCompanyEntity(uid: String): CompanyEntity? {
        val name = getString("name") ?: return null
        return CompanyEntity(
            id = id,
            userId = str("userId", uid),
            name = name,
            legalName = str("legalName"),
            businessType = str("businessType", "General Trading"),
            taxId = str("taxId"),
            registrationNo = str("registrationNo"),
            phoneE164 = str("phoneE164"),
            email = str("email"),
            website = str("website"),
            address = str("address"),
            city = str("city"),
            country = str("country", "Pakistan"),
            currencyCode = str("currencyCode", "PKR"),
            timezone = str("timezone", "Asia/Karachi"),
            fyStartDate = str("fyStartDate", "2026-07-01"),
            fyEndDate = str("fyEndDate", "2027-06-30"),
            logoBase64 = str("logoBase64"),
            archived = bool("archived", false),
            createdAtEpochMs = lng("createdAtEpochMs", System.currentTimeMillis()),
            updatedAtEpochMs = lng("updatedAtEpochMs", System.currentTimeMillis())
        )
    }

    private fun DocumentSnapshot.toAccountEntity(uid: String): AccountEntity? {
        val companyId = getString("companyId") ?: return null
        val tStr = str("type", AccountType.ASSET.name)
        val stStr = str("subType", AccountSubType.GENERAL.name)
        val defaultGroup = when (stStr) {
            AccountSubType.CASH.name -> AccountGroup.CASH.name
            AccountSubType.BANK.name -> AccountGroup.BANK.name
            AccountSubType.RECEIVABLE.name -> AccountGroup.CUSTOMER_CONTROL.name
            AccountSubType.PAYABLE.name -> AccountGroup.SUPPLIER_CONTROL.name
            else -> when (tStr) {
                AccountType.LIABILITY.name -> AccountGroup.LIABILITIES.name
                AccountType.EQUITY.name -> AccountGroup.CAPITAL_EQUITY.name
                AccountType.INCOME.name -> AccountGroup.INCOME.name
                AccountType.EXPENSE.name -> AccountGroup.EXPENSES.name
                else -> AccountGroup.ASSETS.name
            }
        }
        return AccountEntity(
            id = id,
            userId = str("userId", uid),
            companyId = companyId,
            code = str("code"),
            name = str("name"),
            type = tStr,
            subType = stStr,
            openingBalance = str("openingBalance", "0.00"),
            systemAccount = bool("systemAccount", false),
            archived = bool("archived", false),
            updatedAtEpochMs = lng("updatedAtEpochMs"),
            accountGroup = str("accountGroup", defaultGroup),
            parentAccountId = str("parentAccountId")
        )
    }

    private fun DocumentSnapshot.toPartyEntity(uid: String): PartyEntity? {
        val companyId = getString("companyId") ?: return null
        return PartyEntity(
            id = id,
            userId = str("userId", uid),
            companyId = companyId,
            name = str("name"),
            type = str("type", PartyType.CUSTOMER.name),
            phoneE164 = str("phoneE164"),
            email = str("email"),
            address = str("address"),
            city = str("city"),
            taxId = str("taxId"),
            creditLimit = str("creditLimit", "0.00"),
            paymentTermsDays = intVal("paymentTermsDays", 0),
            openingBalance = str("openingBalance", "0.00"),
            openingBalanceReceivable = bool("openingBalanceReceivable", true),
            notes = str("notes"),
            archived = bool("archived", false),
            updatedAtEpochMs = lng("updatedAtEpochMs"),
            groupId = str("groupId"),
            contactPerson = str("contactPerson"),
            whatsappE164 = str("whatsappE164"),
            shippingAddress = str("shippingAddress"),
            state = str("state"),
            country = str("country")
        )
    }

    private fun DocumentSnapshot.toWarehouseEntity(uid: String): WarehouseEntity? {
        val companyId = getString("companyId") ?: return null
        return WarehouseEntity(
            id = id,
            userId = str("userId", uid),
            companyId = companyId,
            name = str("name"),
            code = str("code", "WH-01"),
            address = str("address"),
            defaultWarehouse = bool("defaultWarehouse", false),
            archived = bool("archived", false),
            updatedAtEpochMs = lng("updatedAtEpochMs")
        )
    }

    private fun DocumentSnapshot.toItemEntity(uid: String): ItemEntity? {
        val companyId = getString("companyId") ?: return null
        return ItemEntity(
            id = id,
            userId = str("userId", uid),
            companyId = companyId,
            sku = str("sku"),
            barcode = str("barcode"),
            name = str("name"),
            category = str("category", "General"),
            unit = str("unit", "PCS"),
            salePrice = str("salePrice", "0.00"),
            costPrice = str("costPrice", "0.00"),
            taxRatePercent = str("taxRatePercent", "0.00"),
            reorderPoint = str("reorderPoint", "5.000"),
            openingQty = str("openingQty", "0.000"),
            valuationMethod = str("valuationMethod", ValuationMethod.WEIGHTED_AVG.name),
            trackBatch = bool("trackBatch", false),
            defaultWarehouseId = str("defaultWarehouseId"),
            imageBase64 = str("imageBase64"),
            archived = bool("archived", false),
            updatedAtEpochMs = lng("updatedAtEpochMs"),
            itemType = str("itemType", ItemType.GOODS.name),
            itemCode = str("itemCode"),
            subcategory = str("subcategory"),
            brandId = str("brandId"),
            brandName = str("brandName"),
            wholesalePrice = str("wholesalePrice", "0.00"),
            discountPercent = str("discountPercent", "0.00"),
            minStockLevel = str("minStockLevel", "0.000"),
            maxStockLevel = str("maxStockLevel", "0.000"),
            serialNumbersJson = str("serialNumbersJson", "[]"),
            imeiSupported = bool("imeiSupported", false),
            description = str("description")
        )
    }

    private fun DocumentSnapshot.toVoucherEntity(uid: String): VoucherEntity? {
        val companyId = getString("companyId") ?: return null
        return VoucherEntity(
            id = id,
            userId = str("userId", uid),
            companyId = companyId,
            voucherNumber = str("voucherNumber"),
            voucherType = str("voucherType", VoucherType.SALES_INVOICE.name),
            status = str("status", VoucherStatus.POSTED.name),
            dateIso = str("dateIso"),
            dueDateIso = str("dueDateIso"),
            partyId = str("partyId"),
            accountId = str("accountId"),
            targetAccountId = str("targetAccountId"),
            warehouseId = str("warehouseId"),
            targetWarehouseId = str("targetWarehouseId"),
            subtotalAmount = str("subtotalAmount", "0.00"),
            discountAmount = str("discountAmount", "0.00"),
            taxAmount = str("taxAmount", "0.00"),
            totalAmount = str("totalAmount", "0.00"),
            notes = str("notes"),
            referenceNo = str("referenceNo"),
            posTransaction = bool("posTransaction", false),
            registerId = str("registerId"),
            shiftId = str("shiftId"),
            cashierName = str("cashierName"),
            paymentBreakdownJson = str("paymentBreakdownJson", "[]"),
            paidAmount = str("paidAmount", "0.00"),
            changeAmount = str("changeAmount", "0.00"),
            invoiceDiscountAmount = str("invoiceDiscountAmount", "0.00"),
            returnSourceVoucherId = str("returnSourceVoucherId"),
            reprintCount = intVal("reprintCount", 0),
            createdByUid = str("createdByUid", uid),
            createdAtEpochMs = lng("createdAtEpochMs"),
            updatedAtEpochMs = lng("updatedAtEpochMs"),
            paymentModeId = str("paymentModeId"),
            priceListId = str("priceListId")
        )
    }

    private fun DocumentSnapshot.toVoucherLineEntity(uid: String): VoucherLineEntity? {
        val companyId = getString("companyId") ?: return null
        return VoucherLineEntity(
            id = id,
            userId = str("userId", uid),
            companyId = companyId,
            voucherId = str("voucherId"),
            lineIndex = intVal("lineIndex", 0),
            itemId = str("itemId"),
            accountId = str("accountId"),
            description = str("description"),
            quantity = str("quantity", "1.000"),
            unitPrice = str("unitPrice", "0.00"),
            discountAmount = str("discountAmount", "0.00"),
            taxRatePercent = str("taxRatePercent", "0.00"),
            taxAmount = str("taxAmount", "0.00"),
            lineTotal = str("lineTotal", "0.00"),
            debitAmount = str("debitAmount", "0.00"),
            creditAmount = str("creditAmount", "0.00"),
            batchCode = str("batchCode"),
            expiryIso = str("expiryIso")
        )
    }

    private fun DocumentSnapshot.toJournalEntryEntity(uid: String): JournalEntryEntity? {
        val companyId = getString("companyId") ?: return null
        return JournalEntryEntity(
            id = id,
            userId = str("userId", uid),
            companyId = companyId,
            voucherId = str("voucherId"),
            voucherNumber = str("voucherNumber"),
            voucherType = str("voucherType", VoucherType.JOURNAL.name),
            dateIso = str("dateIso"),
            description = str("description"),
            reversed = bool("reversed", false),
            createdAtEpochMs = lng("createdAtEpochMs")
        )
    }

    private fun DocumentSnapshot.toJournalLineEntity(uid: String): JournalLineEntity? {
        val companyId = getString("companyId") ?: return null
        return JournalLineEntity(
            id = id,
            userId = str("userId", uid),
            companyId = companyId,
            journalEntryId = str("journalEntryId"),
            voucherId = str("voucherId"),
            accountId = str("accountId"),
            partyId = str("partyId"),
            dateIso = str("dateIso"),
            debitAmount = str("debitAmount", "0.00"),
            creditAmount = str("creditAmount", "0.00"),
            memo = str("memo")
        )
    }

    private fun DocumentSnapshot.toStockMovementEntity(uid: String): StockMovementEntity? {
        val companyId = getString("companyId") ?: return null
        return StockMovementEntity(
            id = id,
            userId = str("userId", uid),
            companyId = companyId,
            voucherId = str("voucherId"),
            voucherNumber = str("voucherNumber"),
            itemId = str("itemId"),
            warehouseId = str("warehouseId"),
            dateIso = str("dateIso"),
            movementType = str("movementType", StockMovementType.IN.name),
            quantityDelta = str("quantityDelta", "0.000"),
            unitCost = str("unitCost", "0.00"),
            totalValue = str("totalValue", "0.00"),
            batchCode = str("batchCode"),
            expiryIso = str("expiryIso"),
            createdAtEpochMs = lng("createdAtEpochMs")
        )
    }

    private fun DocumentSnapshot.toTeamMemberEntity(uid: String): TeamMemberEntity? {
        val companyId = getString("companyId") ?: return null
        return TeamMemberEntity(
            id = id,
            userId = str("userId", uid),
            companyId = companyId,
            displayName = str("displayName"),
            email = str("email"),
            role = str("role", UserRole.VIEWER.name),
            active = bool("active", true),
            invitedAtEpochMs = lng("invitedAtEpochMs")
        )
    }

    private fun DocumentSnapshot.toAuditEventEntity(uid: String): AuditEventEntity? {
        val companyId = getString("companyId") ?: return null
        return AuditEventEntity(
            id = id,
            userId = str("userId", uid),
            companyId = companyId,
            actorUid = str("actorUid", uid),
            actorName = str("actorName"),
            action = str("action"),
            entityType = str("entityType"),
            entityId = str("entityId"),
            summary = str("summary"),
            createdAtEpochMs = lng("createdAtEpochMs")
        )
    }

    private fun DocumentSnapshot.toPosRegisterEntity(uid: String): PosRegisterEntity? {
        val companyId = getString("companyId") ?: return null
        return PosRegisterEntity(
            id = id,
            userId = str("userId", uid),
            companyId = companyId,
            name = str("name"),
            code = str("code", "REG-01"),
            warehouseId = str("warehouseId"),
            cashAccountId = str("cashAccountId"),
            bankAccountId = str("bankAccountId"),
            receiptHeader = str("receiptHeader"),
            receiptFooter = str("receiptFooter"),
            active = bool("active", true),
            updatedAtEpochMs = lng("updatedAtEpochMs")
        )
    }

    private fun DocumentSnapshot.toPosShiftEntity(uid: String): PosShiftEntity? {
        val companyId = getString("companyId") ?: return null
        return PosShiftEntity(
            id = id,
            userId = str("userId", uid),
            companyId = companyId,
            registerId = str("registerId"),
            cashierUid = str("cashierUid", uid),
            cashierName = str("cashierName"),
            status = str("status", PosShiftStatus.OPEN.name),
            openedAtEpochMs = lng("openedAtEpochMs"),
            closedAtEpochMs = lng("closedAtEpochMs"),
            openingFloat = str("openingFloat", "0.00"),
            cashSalesTotal = str("cashSalesTotal", "0.00"),
            bankSalesTotal = str("bankSalesTotal", "0.00"),
            cardSalesTotal = str("cardSalesTotal", "0.00"),
            creditSalesTotal = str("creditSalesTotal", "0.00"),
            cashRefundsTotal = str("cashRefundsTotal", "0.00"),
            cashInTotal = str("cashInTotal", "0.00"),
            cashOutTotal = str("cashOutTotal", "0.00"),
            expectedCash = str("expectedCash", "0.00"),
            actualCashCounted = str("actualCashCounted", "0.00"),
            cashVariance = str("cashVariance", "0.00"),
            notes = str("notes"),
            updatedAtEpochMs = lng("updatedAtEpochMs")
        )
    }

    private fun DocumentSnapshot.toCashMovementEntity(uid: String): RegisterCashMovementEntity? {
        val companyId = getString("companyId") ?: return null
        return RegisterCashMovementEntity(
            id = id,
            userId = str("userId", uid),
            companyId = companyId,
            registerId = str("registerId"),
            shiftId = str("shiftId"),
            movementType = str("movementType", RegisterCashMovementType.CASH_IN.name),
            amount = str("amount", "0.00"),
            reason = str("reason"),
            createdByName = str("createdByName"),
            createdAtEpochMs = lng("createdAtEpochMs")
        )
    }

    private fun DocumentSnapshot.toSuspendedCartEntity(uid: String): SuspendedCartEntity? {
        val companyId = getString("companyId") ?: return null
        return SuspendedCartEntity(
            id = id,
            userId = str("userId", uid),
            companyId = companyId,
            registerId = str("registerId"),
            label = str("label", "Held Cart"),
            partyId = str("partyId"),
            itemsJson = str("itemsJson", "[]"),
            invoiceDiscount = str("invoiceDiscount", "0.00"),
            notes = str("notes"),
            createdAtEpochMs = lng("createdAtEpochMs")
        )
    }

    private fun DocumentSnapshot.toWhatsAppTemplateEntity(uid: String): WhatsAppTemplateEntity? {
        val companyId = getString("companyId") ?: return null
        return WhatsAppTemplateEntity(
            id = id,
            userId = str("userId", uid),
            companyId = companyId,
            reportType = str("reportType", ReportType.PROFIT_AND_LOSS.name),
            title = str("title"),
            templateBody = str("templateBody"),
            custom = bool("custom", false),
            updatedAtEpochMs = lng("updatedAtEpochMs")
        )
    }
}
