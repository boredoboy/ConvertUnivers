package com.example.data.repository

import com.example.data.db.ConversionHistoryDao
import com.example.data.db.ConversionHistoryEntity
import kotlinx.coroutines.flow.Flow
import java.io.File

class HistoryRepository(private val dao: ConversionHistoryDao) {
    val allHistory: Flow<List<ConversionHistoryEntity>> = dao.observeAll()

    suspend fun record(entity: ConversionHistoryEntity): Long = dao.insert(entity)

    suspend fun delete(item: ConversionHistoryEntity) {
        runCatching { File(item.outputPath).delete() }
        dao.deleteById(item.id)
    }

    suspend fun clearAll(outputDir: File) {
        runCatching {
            outputDir.listFiles()?.forEach { it.deleteRecursively() }
        }
        dao.clearAll()
    }
}
