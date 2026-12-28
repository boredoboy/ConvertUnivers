package com.example.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.ConversionSpec
import com.example.ui.screens.FormatsScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.QueueScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.viewmodel.AppTab
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch

private data class NavDestination(
    val tab: AppTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val Destinations = listOf(
    NavDestination(AppTab.HOME, R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home),
    NavDestination(AppTab.FORMATS, R.string.nav_formats, Icons.Rounded.GridView, Icons.Outlined.GridView),
    NavDestination(AppTab.QUEUE, R.string.nav_queue, Icons.Rounded.Layers, Icons.Outlined.Layers),
    NavDestination(AppTab.HISTORY, R.string.nav_history, Icons.Rounded.History, Icons.Outlined.History)
)

@Composable
fun FormatProAppRoot(viewModel: MainViewModel) {
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val showSettings by viewModel.showSettings.collectAsStateWithLifecycle()
    val queueItems by viewModel.queueItems.collectAsStateWithLifecycle()
    val batchState by viewModel.batchState.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val historyStats by viewModel.historyStats.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategoryFilter.collectAsStateWithLifecycle()
    val formatSearch by viewModel.formatSearchQuery.collectAsStateWithLifecycle()
    val historySearch by viewModel.historySearchQuery.collectAsStateWithLifecycle()
    val pendingSpecId by viewModel.pendingSpecIdForPicker.collectAsStateWithLifecycle()
    val cacheSizeBytes by viewModel.cacheSizeBytes.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            val count = viewModel.onFilesPicked(uris, pendingSpecId)
            if (count > 0) {
                scope.launch {
                    snackbarHostState.showSnackbar("Добавлено файлов в очередь: $count")
                }
            }
        } else {
            viewModel.setPendingSpecForPicker(null)
        }
    }

    fun launchPickerForAll() {
        viewModel.setPendingSpecForPicker(null)
        filePickerLauncher.launch(arrayOf("*/*"))
    }

    fun launchPickerForSpec(spec: ConversionSpec) {
        viewModel.setPendingSpecForPicker(spec.id)
        val mimeArray = if (spec.pickerMimeTypes.isEmpty()) arrayOf("*/*")
        else spec.pickerMimeTypes.toTypedArray()
        filePickerLauncher.launch(mimeArray)
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxSize()
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    if (!useRail && !showSettings) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp
                        ) {
                            Destinations.forEach { dest ->
                                val selected = activeTab == dest.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(dest.tab) },
                                    icon = {
                                        if (dest.tab == AppTab.QUEUE && queueItems.isNotEmpty()) {
                                            BadgedBox(badge = {
                                                Badge { Text(queueItems.size.toString()) }
                                            }) {
                                                Icon(
                                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                    contentDescription = stringResource(dest.labelRes)
                                                )
                                            }
                                        } else {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = stringResource(dest.labelRes)
                                            )
                                        }
                                    },
                                    label = { Text(stringResource(dest.labelRes)) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    ),
                                    modifier = Modifier.testTag("nav_${dest.tab.route}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail && !showSettings) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            Spacer(Modifier.weight(0.2f))
                            Destinations.forEach { dest ->
                                val selected = activeTab == dest.tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(dest.tab) },
                                    icon = {
                                        if (dest.tab == AppTab.QUEUE && queueItems.isNotEmpty()) {
                                            BadgedBox(badge = {
                                                Badge { Text(queueItems.size.toString()) }
                                            }) {
                                                Icon(
                                                    if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                    contentDescription = stringResource(dest.labelRes)
                                                )
                                            }
                                        } else {
                                            Icon(
                                                if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = stringResource(dest.labelRes)
                                            )
                                        }
                                    },
                                    label = { Text(stringResource(dest.labelRes)) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    )
                                )
                            }
                            Spacer(Modifier.weight(1f))
                        }
                    }

                    AnimatedContent(
                        targetState = if (showSettings) "settings" else activeTab.route,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "screen_transition",
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(max = 900.dp)
                            .align(Alignment.Top)
                    ) { key ->
                        when (key) {
                            "settings" -> SettingsScreen(
                                settings = settings,
                                cacheSizeBytes = cacheSizeBytes,
                                onBack = { viewModel.setShowSettings(false) },
                                onThemeChange = viewModel::setThemeMode,
                                onImageQualityChange = viewModel::setImageQuality,
                                onGifFpsChange = viewModel::setGifFps,
                                onPdfSizeChange = viewModel::setPdfPageSize,
                                onAudioBitrateChange = viewModel::setAudioBitrate,
                                onNotificationsToggle = viewModel::setNotificationsEnabled,
                                onClearCache = {
                                    viewModel.clearTempCache()
                                    scope.launch { snackbarHostState.showSnackbar("Кэш очищен") }
                                }
                            )
                            AppTab.HOME.route -> HomeScreen(
                                batchState = batchState,
                                queueCount = queueItems.size,
                                historyStats = historyStats,
                                onPickFiles = ::launchPickerForAll,
                                onPickForSpec = ::launchPickerForSpec,
                                onOpenCategory = viewModel::selectCategoryAndOpenFormats,
                                onOpenQueue = { viewModel.selectTab(AppTab.QUEUE) },
                                onOpenFormats = { viewModel.selectCategoryAndOpenFormats(null) },
                                onOpenSettings = { viewModel.setShowSettings(true) }
                            )
                            AppTab.FORMATS.route -> FormatsScreen(
                                searchQuery = formatSearch,
                                selectedCategory = selectedCategory,
                                onSearchChange = viewModel::setFormatSearch,
                                onCategoryChange = viewModel::setCategoryFilter,
                                onSelectSpec = ::launchPickerForSpec
                            )
                            AppTab.QUEUE.route -> QueueScreen(
                                items = queueItems,
                                batchState = batchState,
                                notificationsEnabledInSettings = settings.notificationsEnabled,
                                onAddFiles = ::launchPickerForAll,
                                onUpdateItemSpec = viewModel::updateItemSpec,
                                onApplySpecToAll = viewModel::applySpecToAllPending,
                                onRemoveItem = viewModel::removeQueueItem,
                                onRetryItem = viewModel::retryQueueItem,
                                onClearFinished = viewModel::clearFinishedQueue,
                                onStartBatch = viewModel::startBackgroundBatch,
                                onStopBatch = viewModel::stopBatch,
                                onPackToZip = viewModel::packQueueToZip
                            )
                            AppTab.HISTORY.route -> HistoryScreen(
                                history = history,
                                searchQuery = historySearch,
                                onSearchChange = viewModel::setHistorySearch,
                                onDeleteItem = viewModel::deleteHistoryItem,
                                onClearAll = {
                                    viewModel.clearAllHistory()
                                    scope.launch { snackbarHostState.showSnackbar("История очищена") }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
