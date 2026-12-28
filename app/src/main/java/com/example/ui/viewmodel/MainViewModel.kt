package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.FormatProApp
import com.example.data.db.ConversionHistoryEntity
import com.example.data.model.AppSettings
import com.example.data.model.BatchState
import com.example.data.model.ConversionCatalog
import com.example.data.model.ConversionCategory
import com.example.data.model.ConversionOptions
import com.example.data.model.PdfPageSize
import com.example.data.model.QueueItem
import com.example.data.model.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppTab(val route: String) {
    HOME("home"),
    FORMATS("formats"),
    QUEUE("queue"),
    HISTORY("history")
}

data class HistoryStats(
    val totalCount: Int = 0,
    val totalSavedBytes: Long = 0L
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as FormatProApp).container
    private val queueManager = container.queueManager
    private val historyRepo = container.historyRepository
    private val settingsRepo = container.settingsRepository
    private val engine = container.conversionEngine

    private val _activeTab = MutableStateFlow(AppTab.HOME)
    val activeTab: StateFlow<AppTab> = _activeTab.asStateFlow()

    private val _showSettings = MutableStateFlow(false)
    val showSettings: StateFlow<Boolean> = _showSettings.asStateFlow()

    private val _selectedCategoryFilter = MutableStateFlow<ConversionCategory?>(null)
    val selectedCategoryFilter: StateFlow<ConversionCategory?> = _selectedCategoryFilter.asStateFlow()

    private val _formatSearchQuery = MutableStateFlow("")
    val formatSearchQuery: StateFlow<String> = _formatSearchQuery.asStateFlow()

    private val _historySearchQuery = MutableStateFlow("")
    val historySearchQuery: StateFlow<String> = _historySearchQuery.asStateFlow()

    private val _pendingSpecIdForPicker = MutableStateFlow<String?>(null)
    val pendingSpecIdForPicker: StateFlow<String?> = _pendingSpecIdForPicker.asStateFlow()

    private val _cacheSizeBytes = MutableStateFlow(0L)
    val cacheSizeBytes: StateFlow<Long> = _cacheSizeBytes.asStateFlow()

    val queueItems: StateFlow<List<QueueItem>> = queueManager.items
    val batchState: StateFlow<BatchState> = queueManager.batchState

    val settings: StateFlow<AppSettings> = settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val history: StateFlow<List<ConversionHistoryEntity>> = historyRepo.allHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val historyStats: StateFlow<HistoryStats> = history.map { list ->
        val saved = list.sumOf { (it.sourceSizeBytes - it.outputSizeBytes).coerceAtLeast(0L) }
        HistoryStats(totalCount = list.size, totalSavedBytes = saved)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HistoryStats())

    init {
        refreshCacheSize()
    }

    fun selectTab(tab: AppTab) {
        _activeTab.value = tab
    }

    fun openTabFromIntent(tabKey: String?) {
        when (tabKey) {
            "queue" -> _activeTab.value = AppTab.QUEUE
            "history" -> _activeTab.value = AppTab.HISTORY
            "formats" -> _activeTab.value = AppTab.FORMATS
            "home" -> _activeTab.value = AppTab.HOME
        }
    }

    fun setShowSettings(show: Boolean) {
        _showSettings.value = show
        if (show) refreshCacheSize()
    }

    fun selectCategoryAndOpenFormats(category: ConversionCategory?) {
        _selectedCategoryFilter.value = category
        _activeTab.value = AppTab.FORMATS
    }

    fun setCategoryFilter(category: ConversionCategory?) {
        _selectedCategoryFilter.value = category
    }

    fun setFormatSearch(query: String) {
        _formatSearchQuery.value = query
    }

    fun setHistorySearch(query: String) {
        _historySearchQuery.value = query
    }

    fun setPendingSpecForPicker(specId: String?) {
        _pendingSpecIdForPicker.value = specId
    }

    fun onFilesPicked(uris: List<Uri>, forcedSpecId: String? = null): Int {
        if (uris.isEmpty()) return 0
        val count = queueManager.addFiles(uris, forcedSpecId)
        _pendingSpecIdForPicker.value = null
        if (count > 0) _activeTab.value = AppTab.QUEUE
        return count
    }

    fun updateItemSpec(itemId: String, specId: String) {
        queueManager.updateItemSpec(itemId, specId)
    }

    fun applySpecToAllPending(specId: String) {
        queueManager.applySpecToAllPending(specId)
    }

    fun removeQueueItem(itemId: String) = queueManager.removeItem(itemId)

    fun retryQueueItem(itemId: String) = queueManager.retryItem(itemId)

    fun clearFinishedQueue() = queueManager.clearFinished()

    fun clearAllQueue() = queueManager.clearAllIfIdle()

    fun startBackgroundBatch() {
        val s = settings.value
        val opts = ConversionOptions(
            imageQuality = s.imageQuality,
            gifFps = s.gifFps,
            pdfPageSize = s.pdfPageSize,
            audioBitrateKbps = s.audioBitrateKbps
        )
        queueManager.startBackgroundBatch(opts, s.notificationsEnabled)
    }

    fun packQueueToZip() {
        queueManager.startPackToZip(settings.value.notificationsEnabled)
    }

    fun stopBatch() = queueManager.stopBatch()

    fun deleteHistoryItem(item: ConversionHistoryEntity) {
        viewModelScope.launch { historyRepo.delete(item) }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            historyRepo.clearAll(engine.outputDir)
            refreshCacheSize()
        }
    }

    fun refreshCacheSize() {
        viewModelScope.launch(Dispatchers.IO) {
            _cacheSizeBytes.value = engine.getCacheSizeBytes()
        }
    }

    fun clearTempCache() {
        viewModelScope.launch(Dispatchers.IO) {
            engine.clearTempCache()
            _cacheSizeBytes.value = engine.getCacheSizeBytes()
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepo.setThemeMode(mode) }
    }

    fun setImageQuality(q: Int) {
        viewModelScope.launch { settingsRepo.setImageQuality(q) }
    }

    fun setGifFps(fps: Int) {
        viewModelScope.launch { settingsRepo.setGifFps(fps) }
    }

    fun setPdfPageSize(size: PdfPageSize) {
        viewModelScope.launch { settingsRepo.setPdfPageSize(size) }
    }

    fun setAudioBitrate(kbps: Int) {
        viewModelScope.launch { settingsRepo.setAudioBitrate(kbps) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setNotificationsEnabled(enabled) }
    }

    fun totalFormatsCount(): Int = ConversionCatalog.all.size
}
