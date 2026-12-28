package com.example.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object NotificationHelper {

    const val CHANNEL_PROGRESS = "formatpro_progress"
    const val CHANNEL_DONE = "formatpro_done"
    const val NOTIF_ID_PROGRESS = 4001
    const val NOTIF_ID_DONE = 4002
    const val EXTRA_OPEN_TAB = "open_tab"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        val progressChannel = NotificationChannel(
            CHANNEL_PROGRESS,
            context.getString(R.string.notif_channel_progress_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.notif_channel_progress_desc)
            setShowBadge(false)
            enableVibration(false)
        }

        val doneChannel = NotificationChannel(
            CHANNEL_DONE,
            context.getString(R.string.notif_channel_done_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.notif_channel_done_desc)
            setShowBadge(true)
        }

        manager.createNotificationChannel(progressChannel)
        manager.createNotificationChannel(doneChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else true
    }

    fun buildProgressNotification(
        context: Context,
        currentFile: String,
        completed: Int,
        total: Int,
        percent: Int
    ): Notification {
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_TAB, "queue")
        }
        val openPending = PendingIntent.getActivity(
            context, 10, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(context, ConversionForegroundService::class.java).apply {
            action = ConversionForegroundService.ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            context, 11, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (total > 1) {
            "Конвертация ($completed/$total)"
        } else {
            context.getString(R.string.notif_converting_title)
        }
        val text = if (currentFile.isNotBlank()) "$currentFile • $percent%" else "$percent%"

        return NotificationCompat.Builder(context, CHANNEL_PROGRESS)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(title)
            .setContentText(text)
            .setProgress(100, percent.coerceIn(0, 100), false)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openPending)
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                context.getString(R.string.notif_converting_stop),
                stopPending
            )
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    fun showCompletionNotification(
        context: Context,
        successCount: Int,
        failedCount: Int,
        cancelled: Boolean
    ) {
        if (!hasNotificationPermission(context)) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_TAB, if (successCount > 0) "history" else "queue")
        }
        val openPending = PendingIntent.getActivity(
            context, 12, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = when {
            cancelled -> context.getString(R.string.notif_cancelled_title)
            failedCount > 0 -> context.getString(R.string.notif_done_with_errors_title)
            else -> context.getString(R.string.notif_done_title)
        }
        val body = when {
            cancelled -> "Обработано до остановки: $successCount"
            failedCount > 0 -> "Готово: $successCount • Ошибок: $failedCount"
            successCount == 1 -> "1 файл успешно конвертирован и готов к экспорту"
            else -> "Успешно обработано файлов: $successCount"
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_DONE)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        manager.notify(NOTIF_ID_DONE, notification)
    }
}
