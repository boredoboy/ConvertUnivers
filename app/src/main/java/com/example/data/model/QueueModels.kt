package com.example.data.model

import java.util.Locale

enum class QueueStatus {
    PENDING,
    PROCESSING,
    COMPLETED,
    FAILED,
    CANCELLED
}

enum class ThemeMode(val titleRu: String) {
    DARK("Тёмная"),
    LIGHT("Светлая"),
    SYSTEM("Системная")
}

enum class PdfPageSize(val titleRu: String, val widthPt: Int, val heightPt: Int) {
    A4("A4", 595, 842),
    LETTER("Letter", 612, 792)
}

data class ConversionOptions(
    val imageQuality: Int = 88,
    val gifFps: Int = 8,
    val gifWidthPx: Int = 360,
    val pdfPageSize: PdfPageSize = PdfPageSize.A4,
    val audioBitrateKbps: Int = 192,
    val resizeImageMaxPx: Int = 0
)

data class QueueItem(
    val id: String,
    val sourceUri: String,
    val displayName: String,
    val sourceExt: String,
    val sizeBytes: Long,
    val specId: String,
    val status: QueueStatus = QueueStatus.PENDING,
    val progress: Float = 0f,
    val statusText: String = "В очереди",
    val errorMessage: String? = null,
    val outputPath: String? = null,
    val outputFileName: String? = null,
    val outputSizeBytes: Long = 0L
)

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val imageQuality: Int = 88,
    val gifFps: Int = 8,
    val pdfPageSize: PdfPageSize = PdfPageSize.A4,
    val audioBitrateKbps: Int = 192,
    val notificationsEnabled: Boolean = true
)

data class BatchState(
    val isRunning: Boolean = false,
    val currentFileName: String = "",
    val completedCount: Int = 0,
    val totalCount: Int = 0,
    val failedCount: Int = 0,
    val overallProgress: Float = 0f
)

fun formatBytesRu(bytes: Long): String {
    if (bytes <= 0L) return "0 Б"
    val kb = 1024.0
    val mb = kb * 1024.0
    val gb = mb * 1024.0
    val locale = Locale("ru", "RU")
    return when {
        bytes < 1024L -> "$bytes Б"
        bytes < 1024L * 1024L -> String.format(locale, "%.1f КБ", bytes / kb)
        bytes < 1024L * 1024L * 1024L -> String.format(locale, "%.1f МБ", bytes / mb)
        else -> String.format(locale, "%.2f ГБ", bytes / gb)
    }
}

fun formatDurationRu(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return if (min > 0L) "${min} мин ${sec} сек" else "${sec} сек"
}
