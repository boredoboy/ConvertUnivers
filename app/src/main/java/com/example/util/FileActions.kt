package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileInputStream

object FileActions {

    fun shareFile(context: Context, path: String, mime: String, fileName: String) {
        val file = File(path)
        if (!file.exists()) {
            Toast.makeText(context, "Файл не найден на устройстве", Toast.LENGTH_SHORT).show()
            return
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TITLE, fileName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Поделиться: $fileName"))
    }

    fun openFile(context: Context, path: String, mime: String) {
        val file = File(path)
        if (!file.exists()) {
            Toast.makeText(context, "Файл не найден на устройстве", Toast.LENGTH_SHORT).show()
            return
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, "Открыть с помощью"))
        }.onFailure {
            Toast.makeText(context, "Нет приложения для открытия этого формата", Toast.LENGTH_SHORT).show()
        }
    }

    fun exportToUri(context: Context, sourcePath: String, destUri: Uri): Boolean {
        return runCatching {
            val src = File(sourcePath)
            if (!src.exists()) return false
            context.contentResolver.openOutputStream(destUri)?.use { out ->
                FileInputStream(src).use { inp -> inp.copyTo(out, 32 * 1024) }
            } ?: return false
            true
        }.getOrDefault(false)
    }
}
