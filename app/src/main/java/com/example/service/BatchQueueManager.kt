package com.example.service

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.ContextCompat
import com.example.data.db.ConversionHistoryEntity
import com.example.data.model.BatchState
import com.example.data.model.ConversionCatalog
import com.example.data.model.ConversionOptions
import com.example.data.model.QueueItem
import com.example.data.model.QueueStatus
import com.example.data.repository.HistoryRepository
import com.example.engine.ConversionEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

class BatchQueueManager(
    private val context: Context,
    private val engine: ConversionEngine,
    private val historyRepository: HistoryRepository
) {
    private val _items = MutableStateFlow<List<QueueItem>>(emptyList())
    val items: StateFlow<List<QueueItem>> = _items.asStateFlow()

    private val _batchState = MutableStateFlow(BatchState())
    val batchState: StateFlow<BatchState> = _batchState.asStateFlow()

    @Volatile
    var activeOptions: ConversionOptions = ConversionOptions()

    @Volatile
    var notificationsEnabled: Boolean = true

    fun addFiles(uris: List<Uri>, forcedSpecId: String? = null): Int {
        var added = 0
        val newItems = uris.mapNotNull { uri ->
            runCatching {
                val (name, size) = queryFileMeta(uri)
                val ext = name.substringAfterLast('.', "").uppercase().ifBlank { "FILE" }
                val mime = context.contentResolver.getType(uri)
                val specId = forcedSpecId ?: ConversionCatalog.suggestSpecForFile(ext, mime).id
                added++
                QueueItem(
                    id = UUID.randomUUID().toString(),
                    sourceUri = uri.toString(),
                    displayName = name,
                    sourceExt = ext,
                    sizeBytes = size,
                    specId = specId
                )
            }.getOrNull()
        }
        if (newItems.isNotEmpty()) {
            _items.update { it + newItems }
        }
        return added
    }

    fun updateItemSpec(itemId: String, specId: String) {
        _items.update { list ->
            list.map { item ->
                if (item.id == itemId && item.status != QueueStatus.PROCESSING) {
                    item.copy(
                        specId = specId,
                        status = QueueStatus.PENDING,
                        progress = 0f,
                        statusText = "В очереди",
                        errorMessage = null
                    )
                } else item
            }
        }
    }

    fun removeItem(itemId: String) {
        _items.update { list -> list.filterNot { it.id == itemId && it.status != QueueStatus.PROCESSING } }
    }

    fun retryItem(itemId: String) {
        _items.update { list ->
            list.map {
                if (it.id == itemId) it.copy(
                    status = QueueStatus.PENDING,
                    progress = 0f,
                    statusText = "В очереди",
                    errorMessage = null
                ) else it
            }
        }
    }

    fun applySpecToAllPending(specId: String) {
        _items.update { list ->
            list.map {
                if (it.status == QueueStatus.PENDING || it.status == QueueStatus.FAILED) {
                    it.copy(specId = specId, status = QueueStatus.PENDING, errorMessage = null, progress = 0f)
                } else it
            }
        }
    }

    fun clearFinished() {
        _items.update { list ->
            list.filter { it.status == QueueStatus.PENDING || it.status == QueueStatus.PROCESSING }
        }
    }

    fun clearAllIfIdle() {
        if (!_batchState.value.isRunning) {
            _items.value = emptyList()
            _batchState.value = BatchState()
        }
    }

    fun startBackgroundBatch(options: ConversionOptions, notificationsOn: Boolean) {
        activeOptions = options
        notificationsEnabled = notificationsOn
        val hasPending = _items.value.any {
            it.status == QueueStatus.PENDING || it.status == QueueStatus.FAILED || it.status == QueueStatus.CANCELLED
        }
        if (!hasPending || _batchState.value.isRunning) return

        // Reset failed/cancelled to pending for fresh run
        _items.update { list ->
            list.map {
                if (it.status == QueueStatus.FAILED || it.status == QueueStatus.CANCELLED) {
                    it.copy(status = QueueStatus.PENDING, progress = 0f, errorMessage = null, statusText = "В очереди")
                } else it
            }
        }

        val intent = Intent(context, ConversionForegroundService::class.java).apply {
            action = ConversionForegroundService.ACTION_START_BATCH
        }
        ContextCompat.startForegroundService(context, intent)
    }

    fun startPackToZip(notificationsOn: Boolean) {
        notificationsEnabled = notificationsOn
        if (_items.value.isEmpty() || _batchState.value.isRunning) return
        val intent = Intent(context, ConversionForegroundService::class.java).apply {
            action = ConversionForegroundService.ACTION_PACK_ZIP
        }
        ContextCompat.startForegroundService(context, intent)
    }

    fun stopBatch() {
        val intent = Intent(context, ConversionForegroundService::class.java).apply {
            action = ConversionForegroundService.ACTION_STOP
        }
        context.startService(intent)
    }

    internal fun markItemProcessing(itemId: String, progress: Float, text: String) {
        _items.update { list ->
            list.map {
                if (it.id == itemId) it.copy(
                    status = QueueStatus.PROCESSING,
                    progress = progress.coerceIn(0f, 1f),
                    statusText = text
                ) else it
            }
        }
    }

    internal fun markItemDone(
        itemId: String,
        outputPath: String,
        outputFileName: String,
        outputSize: Long
    ) {
        _items.update { list ->
            list.map {
                if (it.id == itemId) it.copy(
                    status = QueueStatus.COMPLETED,
                    progress = 1f,
                    statusText = "Готово",
                    outputPath = outputPath,
                    outputFileName = outputFileName,
                    outputSizeBytes = outputSize,
                    errorMessage = null
                ) else it
            }
        }
    }

    internal fun markItemFailed(itemId: String, error: String) {
        _items.update { list ->
            list.map {
                if (it.id == itemId) it.copy(
                    status = QueueStatus.FAILED,
                    statusText = "Ошибка",
                    errorMessage = error
                ) else it
            }
        }
    }

    internal fun markItemCancelled(itemId: String) {
        _items.update { list ->
            list.map {
                if (it.id == itemId && it.status == QueueStatus.PROCESSING) {
                    it.copy(status = QueueStatus.CANCELLED, statusText = "Остановлено")
                } else it
            }
        }
    }

    internal fun updateBatchState(state: BatchState) {
        _batchState.value = state
    }

    internal suspend fun recordHistory(entity: ConversionHistoryEntity) {
        historyRepository.record(entity)
    }

    internal fun getEngine(): ConversionEngine = engine

    private fun queryFileMeta(uri: Uri): Pair<String, Long> {
        var name = uri.lastPathSegment?.substringAfterLast('/') ?: "file"
        var size = 0L
        context.contentResolver.query(
            uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nIdx >= 0 && !cursor.isNull(nIdx)) name = cursor.getString(nIdx)
                val sIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (sIdx >= 0 && !cursor.isNull(sIdx)) size = cursor.getLong(sIdx)
            }
        }
        return name to size
    }
}
