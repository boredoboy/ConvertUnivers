package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BatchState
import com.example.data.model.ConversionCatalog
import com.example.data.model.QueueItem
import com.example.data.model.QueueStatus
import com.example.data.model.formatBytesRu
import com.example.service.NotificationHelper
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.EngineBadge
import com.example.ui.components.FormatDirectionBadge
import com.example.ui.components.StudioCard
import com.example.ui.components.categoryAccentColor
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.RoseError

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueScreen(
    items: List<QueueItem>,
    batchState: BatchState,
    notificationsEnabledInSettings: Boolean,
    onAddFiles: () -> Unit,
    onUpdateItemSpec: (String, String) -> Unit,
    onApplySpecToAll: (String) -> Unit,
    onRemoveItem: (String) -> Unit,
    onRetryItem: (String) -> Unit,
    onClearFinished: () -> Unit,
    onStartBatch: () -> Unit,
    onStopBatch: () -> Unit,
    onPackToZip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var hasNotifPerm by remember {
        mutableStateOf(NotificationHelper.hasNotificationPermission(context))
    }
    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasNotifPerm = granted }

    var editingItem by remember { mutableStateOf<QueueItem?>(null) }
    val pendingCount = items.count {
        it.status == QueueStatus.PENDING || it.status == QueueStatus.FAILED || it.status == QueueStatus.CANCELLED
    }
    val completedCount = items.count { it.status == QueueStatus.COMPLETED }

    Column(modifier = modifier.fillMaxSize()) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = stringResource(R.string.nav_queue),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = if (items.isEmpty()) "Добавьте файлы для пакета"
                    else "Файлов: ${items.size} • Готово: $completedCount",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row {
                if (completedCount > 0 && !batchState.isRunning) {
                    IconButton(
                        onClick = onClearFinished,
                        modifier = Modifier.testTag("clear_finished_queue_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = "Очистить готовые",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onAddFiles,
                    modifier = Modifier.testTag("queue_add_files_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.action_pick_files),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Notification Permission Banner on API 33+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            notificationsEnabledInSettings && !hasNotifPerm
        ) {
            StudioCard(
                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.queue_notif_banner_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.queue_notif_banner_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(
                        onClick = { notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                        modifier = Modifier.testTag("request_notif_permission_button")
                    ) {
                        Text("Да")
                    }
                }
            }
        }

        // Overall Running Progress Card
        if (batchState.isRunning) {
            StudioCard(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Фоновая обработка...",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${(batchState.overallProgress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { batchState.overallProgress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(99.dp)),
                        color = CyanPrimary
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = batchState.currentFileName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Main list or empty state
        if (items.isEmpty()) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                EmptyStatePanel(
                    icon = Icons.Rounded.Layers,
                    title = stringResource(R.string.queue_empty_title),
                    description = stringResource(R.string.queue_empty_desc),
                    action = {
                        Button(
                            onClick = onAddFiles,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyanPrimary,
                                contentColor = ObsidianBg
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("queue_empty_pick_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.action_pick_files))
                        }
                    }
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(items, key = { it.id }) { item ->
                    val spec = ConversionCatalog.findById(item.specId)
                    val accent = spec?.let { categoryAccentColor(it.category) } ?: CyanPrimary
                    StudioCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = buildString {
                                            append(formatBytesRu(item.sizeBytes))
                                            if (item.status == QueueStatus.COMPLETED && item.outputSizeBytes > 0L) {
                                                append(" → ${formatBytesRu(item.outputSizeBytes)}")
                                            }
                                            append(" • ${item.statusText}")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = when (item.status) {
                                            QueueStatus.COMPLETED -> EmeraldSuccess
                                            QueueStatus.FAILED -> RoseError
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }

                                when (item.status) {
                                    QueueStatus.COMPLETED -> Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Готово",
                                        tint = EmeraldSuccess,
                                        modifier = Modifier.padding(12.dp).size(22.dp)
                                    )
                                    QueueStatus.FAILED -> IconButton(
                                        onClick = { onRetryItem(item.id) }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = stringResource(R.string.cd_retry_item),
                                            tint = RoseError
                                        )
                                    }
                                    QueueStatus.PROCESSING -> Unit
                                    else -> IconButton(
                                        onClick = { onRemoveItem(item.id) }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = stringResource(R.string.cd_remove_item),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Surface(
                                    onClick = {
                                        if (item.status != QueueStatus.PROCESSING) editingItem = item
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color.Transparent,
                                    modifier = Modifier.testTag("queue_change_format_${item.id}")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                                    ) {
                                        if (spec != null) {
                                            FormatDirectionBadge(item.sourceExt, spec.targetExt, accent)
                                            Spacer(Modifier.width(6.dp))
                                            EngineBadge(spec.engineLabel)
                                        }
                                        Spacer(Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.Rounded.Tune,
                                            contentDescription = "Изменить формат",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }

                            if (item.status == QueueStatus.PROCESSING) {
                                Spacer(Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { item.progress.coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(99.dp)),
                                    color = accent
                                )
                            }

                            if (item.errorMessage != null) {
                                Spacer(Modifier.height(8.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = RoseError,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = item.errorMessage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = RoseError
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Sticky bottom batch controls
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (batchState.isRunning) {
                        Button(
                            onClick = onStopBatch,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RoseError,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("stop_batch_button")
                        ) {
                            Icon(Icons.Rounded.Stop, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.action_cancel))
                        }
                    } else {
                        if (items.size >= 2) {
                            OutlinedButton(
                                onClick = onPackToZip,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(50.dp)
                                    .testTag("pack_zip_button")
                            ) {
                                Icon(Icons.Rounded.FolderZip, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("ZIP")
                            }
                        }
                        Button(
                            onClick = onStartBatch,
                            enabled = pendingCount > 0,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyanPrimary,
                                contentColor = ObsidianBg
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("start_batch_button")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (pendingCount > 0) {
                                    "Запустить ($pendingCount)"
                                } else {
                                    "Всё готово"
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // Format Picker Modal Sheet for Queue Item
    editingItem?.let { current ->
        val compatible = remember(current.sourceExt) {
            ConversionCatalog.compatibleSpecsFor(current.sourceExt, null)
        }
        ModalBottomSheet(
            onDismissRequest = { editingItem = null },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Text(
                    text = stringResource(R.string.queue_target_format),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = current.displayName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(12.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(380.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(compatible, key = { it.id }) { spec ->
                        val accent = categoryAccentColor(spec.category)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onUpdateItemSpec(current.id, spec.id)
                                    editingItem = null
                                }
                                .padding(horizontal = 8.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FormatDirectionBadge(spec.sourceExt, spec.targetExt, accent)
                                    Text(
                                        text = spec.titleRu,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = spec.descriptionRu,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (items.size > 1) {
                                TextButton(onClick = {
                                    onApplySpecToAll(spec.id)
                                    editingItem = null
                                }) {
                                    Text("Всем", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
