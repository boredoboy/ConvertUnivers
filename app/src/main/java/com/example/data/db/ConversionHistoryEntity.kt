package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "conversion_history")
data class ConversionHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sourceFileName: String,
    val outputFileName: String,
    val outputPath: String,
    val outputMime: String,
    val sourceExt: String,
    val targetExt: String,
    val categoryName: String,
    val specTitleRu: String,
    val sourceSizeBytes: Long,
    val outputSizeBytes: Long,
    val durationMs: Long,
    val timestamp: Long = System.currentTimeMillis()
)
