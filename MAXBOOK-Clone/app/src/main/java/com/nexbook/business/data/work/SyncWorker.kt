package com.nexbook.business.data.work

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.*
import com.example.NexbookApp
import com.example.R
import com.nexbook.business.domain.model.DemoConstants
import com.nexbook.business.domain.model.Money
import com.nexbook.business.domain.model.ReportCalculator
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

class SyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? NexbookApp ?: return Result.success()
        val uid = inputData.getString(KEY_USER_ID) ?: app.preferencesStore.currentSession()?.tenantUid
        if (uid.isNullOrBlank() || DemoConstants.isDemoUid(uid)) return Result.success()

        val syncResult = app.syncManager.pushPendingOperations(uid)

        // Check low-stock alerts if enabled
        val prefs = app.preferencesStore.preferencesFlow.first()
        if (prefs.lowStockAlertsEnabled) {
            val activeCompanyId = app.preferencesStore.observeActiveCompanyId(uid).first()
            if (activeCompanyId.isNotBlank()) {
                val items = app.database.itemDao().getItems(uid, activeCompanyId)
                val moves = app.database.ledgerDao().getStockMovements(uid, activeCompanyId)
                val byItem = moves.groupBy { it.itemId }
                val lowCount = items.count { entity ->
                    val itemType = com.nexbook.business.domain.model.enumValueOrDefault(
                        entity.itemType,
                        com.nexbook.business.domain.model.ItemType.GOODS
                    )
                    !entity.archived && itemType == com.nexbook.business.domain.model.ItemType.GOODS &&
                        ReportCalculator.computeItemQuantity(
                            com.nexbook.business.domain.model.Item(
                                id = entity.id,
                                userId = entity.userId,
                                companyId = entity.companyId,
                                sku = entity.sku,
                                name = entity.name,
                                itemType = itemType,
                                openingQty = entity.openingQty,
                                reorderPoint = entity.reorderPoint
                            ),
                            byItem[entity.id].orEmpty().map {
                                com.nexbook.business.domain.model.StockMovement(
                                    id = it.id,
                                    userId = it.userId,
                                    companyId = it.companyId,
                                    voucherId = it.voucherId,
                                    voucherNumber = it.voucherNumber,
                                    itemId = it.itemId,
                                    warehouseId = it.warehouseId,
                                    dateIso = it.dateIso,
                                    movementType = com.nexbook.business.domain.model.enumValueOrDefault(
                                        it.movementType,
                                        com.nexbook.business.domain.model.StockMovementType.IN
                                    ),
                                    quantityDelta = it.quantityDelta
                                )
                            }
                        ) <= Money.parseQty(entity.reorderPoint)
                }
                if (lowCount > 0) {
                    postLowStockNotification(applicationContext, lowCount)
                }
            }
        }

        return if (syncResult.isSuccess) Result.success() else Result.retry()
    }

    private fun postLowStockNotification(context: Context, lowCount: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val channelId = "nexbook_alerts"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val ch = NotificationChannel(channelId, "MAXBOOK Inventory Alerts", NotificationManager.IMPORTANCE_DEFAULT)
            nm.createNotificationChannel(ch)
        }
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.maxbook_icon_mark)
            .setContentTitle("Low Stock Alert")
            .setContentText("$lowCount item(s) are at or below their reorder level.")
            .setAutoCancel(true)
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(1042, notification)
        }
    }

    companion object {
        const val KEY_USER_ID = "user_id"
        private const val PERIODIC_WORK_NAME = "nexbook_periodic_sync"
        private const val IMMEDIATE_WORK_NAME = "nexbook_immediate_sync"

        fun schedulePeriodic(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val req = PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(context.applicationContext)
                .enqueueUniquePeriodicWork(PERIODIC_WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, req)
        }

        fun enqueueImmediate(context: Context, userId: String) {
            if (userId.isBlank() || DemoConstants.isDemoUid(userId)) return
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val req = OneTimeWorkRequestBuilder<SyncWorker>()
                .setConstraints(constraints)
                .setInputData(workDataOf(KEY_USER_ID to userId))
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(context.applicationContext)
                .enqueueUniqueWork(IMMEDIATE_WORK_NAME, ExistingWorkPolicy.REPLACE, req)
        }
    }
}
