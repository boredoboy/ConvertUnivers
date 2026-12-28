package com.example.service

import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.Build
import android.os.IBinder
import com.example.FormatProApp
import com.example.data.db.ConversionHistoryEntity
import com.example.data.model.BatchState
import com.example.data.model.ConversionCatalog
import com.example.data.model.QueueStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class ConversionForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var activeJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        NotificationHelper.ensureChannels(this)
        val manager = (application as FormatProApp).container.queueManager

        when (intent?.action) {
            ACTION_STOP -> {
                activeJob?.cancel()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_PACK_ZIP -> {
                if (activeJob?.isActive == true) return START_NOT_STICKY
                startAsForeground("Упаковка в ZIP...", 0, 1, 0)
                activeJob = serviceScope.launch { runPackZip(manager) }
            }
            else -> {
                if (activeJob?.isActive == true) return START_NOT_STICKY
                startAsForeground("Подготовка очереди...", 0, 1, 0)
                activeJob = serviceScope.launch { runBatch(manager) }
            }
        }
        return START_NOT_STICKY
    }

    private fun startAsForeground(file: String, done: Int, total: Int, percent: Int) {
        val notification = NotificationHelper.buildProgressNotification(this, file, done, total, percent)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NotificationHelper.NOTIF_ID_PROGRESS,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(NotificationHelper.NOTIF_ID_PROGRESS, notification)
        }
    }

    private fun updateProgressNotification(file: String, done: Int, total: Int, percent: Int) {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        nm.notify(
            NotificationHelper.NOTIF_ID_PROGRESS,
            NotificationHelper.buildProgressNotification(this, file, done, total, percent)
        )
    }

    private suspend fun runBatch(manager: BatchQueueManager) {
        val engine = manager.getEngine()
        val options = manager.activeOptions
        val pending = manager.items.value.filter { it.status == QueueStatus.PENDING }
        val total = pending.size.coerceAtLeast(1)
        var successCount = 0
        var failedCount = 0
        var cancelled = false
        var lastNotifTime = 0L

        manager.updateBatchState(
            BatchState(isRunning = true, totalCount = total, completedCount = 0, overallProgress = 0f)
        )

        try {
            pending.forEachIndexed { index, item ->
                val spec = ConversionCatalog.findById(item.specId)
                if (spec == null) {
                    failedCount++
                    manager.markItemFailed(item.id, "Формат не найден")
                    return@forEachIndexed
                }

                val startMs = System.currentTimeMillis()
                try {
                    val out = engine.convert(
                        sourceUri = Uri.parse(item.sourceUri),
                        displayName = item.displayName,
                        spec = spec,
                        options = options
                    ) { itemProgress, statusText ->
                        manager.markItemProcessing(item.id, itemProgress, statusText)
                        val overall = (index + itemProgress) / total
                        val pct = (overall * 100).toInt().coerceIn(0, 100)
                        manager.updateBatchState(
                            BatchState(
                                isRunning = true,
                                currentFileName = item.displayName,
                                completedCount = index,
                                totalCount = total,
                                failedCount = failedCount,
                                overallProgress = overall
                            )
                        )
                        val now = System.currentTimeMillis()
                        if (now - lastNotifTime > 300L || itemProgress >= 0.99f) {
                            lastNotifTime = now
                            updateProgressNotification(item.displayName, index + 1, total, pct)
                        }
                    }

                    val elapsed = System.currentTimeMillis() - startMs
                    successCount++
                    manager.markItemDone(item.id, out.outputFile.absolutePath, out.outputFileName, out.outputSizeBytes)
                    manager.recordHistory(
                        ConversionHistoryEntity(
                            sourceFileName = item.displayName,
                            outputFileName = out.outputFileName,
                            outputPath = out.outputFile.absolutePath,
                            outputMime = out.outputMime,
                            sourceExt = item.sourceExt,
                            targetExt = spec.targetExt,
                            categoryName = spec.category.titleRu,
                            specTitleRu = spec.titleRu,
                            sourceSizeBytes = item.sizeBytes,
                            outputSizeBytes = out.outputSizeBytes,
                            durationMs = elapsed
                        )
                    )
                } catch (ce: CancellationException) {
                    manager.markItemCancelled(item.id)
                    throw ce
                } catch (e: Exception) {
                    failedCount++
                    manager.markItemFailed(item.id, e.message ?: "Ошибка обработки файла")
                }
            }
        } catch (_: CancellationException) {
            cancelled = true
        } finally {
            manager.updateBatchState(
                BatchState(
                    isRunning = false,
                    completedCount = successCount,
                    totalCount = total,
                    failedCount = failedCount,
                    overallProgress = if (cancelled) 0f else 1f
                )
            )
            if (manager.notificationsEnabled) {
                NotificationHelper.showCompletionNotification(this, successCount, failedCount, cancelled)
            }
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private suspend fun runPackZip(manager: BatchQueueManager) {
        val engine = manager.getEngine()
        val list = manager.items.value
        val pairs = list.map { Uri.parse(it.sourceUri) to it.displayName }
        val totalSize = list.sumOf { it.sizeBytes }
        val startMs = System.currentTimeMillis()
        var success = 0
        var failed = 0
        var cancelled = false

        manager.updateBatchState(BatchState(isRunning = true, currentFileName = "ZIP-архив", totalCount = list.size))
        try {
            val out = engine.packBatchToZip(pairs) { p, msg ->
                val pct = (p * 100).toInt().coerceIn(0, 100)
                manager.updateBatchState(
                    BatchState(isRunning = true, currentFileName = msg, totalCount = list.size, overallProgress = p)
                )
                updateProgressNotification(msg, 1, 1, pct)
            }
            success = 1
            manager.recordHistory(
                ConversionHistoryEntity(
                    sourceFileName = "Пакет (${list.size} ф.)",
                    outputFileName = out.outputFileName,
                    outputPath = out.outputFile.absolutePath,
                    outputMime = out.outputMime,
                    sourceExt = "BATCH",
                    targetExt = "ZIP",
                    categoryName = "Архивы и сжатие",
                    specTitleRu = "Пакет → ZIP",
                    sourceSizeBytes = totalSize,
                    outputSizeBytes = out.outputSizeBytes,
                    durationMs = System.currentTimeMillis() - startMs
                )
            )
        } catch (_: CancellationException) {
            cancelled = true
        } catch (_: Exception) {
            failed = 1
        } finally {
            manager.updateBatchState(BatchState(isRunning = false, completedCount = success, failedCount = failed))
            if (manager.notificationsEnabled) {
                NotificationHelper.showCompletionNotification(this, success, failed, cancelled)
            }
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    override fun onDestroy() {
        activeJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START_BATCH = "com.example.action.START_BATCH"
        const val ACTION_PACK_ZIP = "com.example.action.PACK_ZIP"
        const val ACTION_STOP = "com.example.action.STOP_BATCH"
    }
}
