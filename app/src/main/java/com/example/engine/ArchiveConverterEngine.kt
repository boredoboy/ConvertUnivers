package com.example.engine

import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.DeflaterOutputStream
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class ArchiveConverterEngine {

    fun singleToZip(input: File, entryName: String, output: File, onProgress: (Float, String) -> Unit) {
        onProgress(0.35f, "Сжатие в ZIP...")
        ZipOutputStream(BufferedOutputStream(FileOutputStream(output), 32 * 1024)).use { zos ->
            zos.putNextEntry(ZipEntry(sanitizeEntry(entryName)))
            input.inputStream().use { it.copyTo(zos, 32 * 1024) }
            zos.closeEntry()
        }
    }

    fun batchToZip(
        items: List<Pair<File, String>>,
        output: File,
        onProgress: (Float, String) -> Unit
    ) {
        val used = mutableSetOf<String>()
        ZipOutputStream(BufferedOutputStream(FileOutputStream(output), 32 * 1024)).use { zos ->
            items.forEachIndexed { idx, (file, rawName) ->
                var name = sanitizeEntry(rawName)
                if (!used.add(name)) {
                    val base = name.substringBeforeLast('.')
                    val ext = name.substringAfterLast('.', "")
                    name = if (ext.isNotEmpty() && ext != base) "${base}_${idx + 1}.$ext" else "${base}_${idx + 1}"
                    used.add(name)
                }
                zos.putNextEntry(ZipEntry(name))
                file.inputStream().use { it.copyTo(zos, 32 * 1024) }
                zos.closeEntry()
                onProgress((idx + 1).toFloat() / items.size.coerceAtLeast(1), "Архивация: $name")
            }
        }
    }

    fun toGzip(input: File, output: File, onProgress: (Float, String) -> Unit) {
        onProgress(0.35f, "Сжатие GZIP...")
        GZIPOutputStream(BufferedOutputStream(FileOutputStream(output), 32 * 1024)).use { gzos ->
            input.inputStream().use { it.copyTo(gzos, 32 * 1024) }
        }
    }

    fun fromGzip(input: File, output: File, onProgress: (Float, String) -> Unit) {
        onProgress(0.35f, "Распаковка GZIP...")
        GZIPInputStream(input.inputStream().buffered(32 * 1024)).use { gzis ->
            FileOutputStream(output).buffered(32 * 1024).use { out ->
                gzis.copyTo(out, 32 * 1024)
            }
        }
    }

    fun toZlib(input: File, output: File, onProgress: (Float, String) -> Unit) {
        onProgress(0.35f, "Сжатие ZLIB (Deflate)...")
        DeflaterOutputStream(BufferedOutputStream(FileOutputStream(output), 32 * 1024)).use { dos ->
            input.inputStream().use { it.copyTo(dos, 32 * 1024) }
        }
    }

    fun singleToTar(input: File, entryName: String, output: File, onProgress: (Float, String) -> Unit) {
        onProgress(0.4f, "Упаковка в TAR...")
        BufferedOutputStream(FileOutputStream(output), 32 * 1024).use { out ->
            writeTarHeader(out, sanitizeEntry(entryName), input.length())
            input.inputStream().use { it.copyTo(out, 32 * 1024) }
            writeTarPadding(out, input.length())
            out.write(ByteArray(1024)) // end-of-archive blocks
        }
    }

    fun singleToTgz(input: File, entryName: String, output: File, onProgress: (Float, String) -> Unit) {
        onProgress(0.4f, "Создание TAR.GZ...")
        GZIPOutputStream(BufferedOutputStream(FileOutputStream(output), 32 * 1024)).use { gzos ->
            writeTarHeader(gzos, sanitizeEntry(entryName), input.length())
            input.inputStream().use { it.copyTo(gzos, 32 * 1024) }
            writeTarPadding(gzos, input.length())
            gzos.write(ByteArray(1024))
        }
    }

    fun zipToTar(input: File, output: File, onProgress: (Float, String) -> Unit) {
        onProgress(0.3f, "Перепаковка ZIP → TAR...")
        BufferedOutputStream(FileOutputStream(output), 32 * 1024).use { out ->
            ZipInputStream(input.inputStream().buffered(32 * 1024)).use { zis ->
                while (true) {
                    val entry = zis.nextEntry ?: break
                    if (!entry.isDirectory) {
                        val bytes = zis.readBytes()
                        writeTarHeader(out, sanitizeEntry(entry.name), bytes.size.toLong())
                        out.write(bytes)
                        writeTarPadding(out, bytes.size.toLong())
                    }
                    zis.closeEntry()
                }
            }
            out.write(ByteArray(1024))
        }
    }

    fun tarToZip(input: File, output: File, onProgress: (Float, String) -> Unit) {
        onProgress(0.3f, "Перепаковка TAR → ZIP...")
        ZipOutputStream(BufferedOutputStream(FileOutputStream(output), 32 * 1024)).use { zos ->
            input.inputStream().buffered(32 * 1024).use { inp ->
                val header = ByteArray(512)
                while (true) {
                    val read = readFully(inp, header)
                    if (read < 512 || header.all { it == 0.toByte() }) break
                    val name = header.copyOfRange(0, 100).takeWhile { it != 0.toByte() }.toByteArray().toString(Charsets.UTF_8)
                    val sizeOct = header.copyOfRange(124, 136).takeWhile { it != 0.toByte() }.toByteArray().toString(Charsets.US_ASCII).trim()
                    val size = sizeOct.toLongOrNull(8) ?: 0L
                    val typeFlag = header[156].toInt().toChar()
                    val isFile = typeFlag == '0' || typeFlag == '\u0000'
                    if (isFile && name.isNotBlank()) {
                        zos.putNextEntry(ZipEntry(sanitizeEntry(name)))
                        copyExact(inp, zos, size)
                        zos.closeEntry()
                    } else {
                        skipExact(inp, size)
                    }
                    val pad = ((512L - (size % 512L)) % 512L)
                    skipExact(inp, pad)
                }
            }
        }
    }

    private fun writeTarHeader(out: java.io.OutputStream, name: String, size: Long) {
        val header = ByteArray(512)
        val nameBytes = name.toByteArray(Charsets.UTF_8)
        System.arraycopy(nameBytes, 0, header, 0, nameBytes.size.coerceAtMost(100))
        "0000644\u0000".toByteArray(Charsets.US_ASCII).copyInto(header, 100)
        "0000000\u0000".toByteArray(Charsets.US_ASCII).copyInto(header, 108)
        "0000000\u0000".toByteArray(Charsets.US_ASCII).copyInto(header, 116)
        "%011o\u0000".format(size).toByteArray(Charsets.US_ASCII).copyInto(header, 124)
        "%011o\u0000".format(System.currentTimeMillis() / 1000L).toByteArray(Charsets.US_ASCII).copyInto(header, 136)
        for (i in 148 until 156) header[i] = ' '.code.toByte()
        header[156] = '0'.code.toByte()
        "ustar\u000000".toByteArray(Charsets.US_ASCII).copyInto(header, 257)
        val checksum = header.sumOf { it.toInt() and 0xFF }
        "%06o\u0000 ".format(checksum).toByteArray(Charsets.US_ASCII).copyInto(header, 148)
        out.write(header)
    }

    private fun writeTarPadding(out: java.io.OutputStream, size: Long) {
        val pad = ((512L - (size % 512L)) % 512L).toInt()
        if (pad > 0) out.write(ByteArray(pad))
    }

    private fun sanitizeEntry(name: String): String =
        name.replace("\\", "/").substringAfterLast('/').ifBlank { "file.bin" }

    private fun readFully(inp: java.io.InputStream, buf: ByteArray): Int {
        var total = 0
        while (total < buf.size) {
            val r = inp.read(buf, total, buf.size - total)
            if (r < 0) break
            total += r
        }
        return total
    }

    private fun copyExact(inp: java.io.InputStream, out: java.io.OutputStream, bytes: Long) {
        var rem = bytes
        val buf = ByteArray(16 * 1024)
        while (rem > 0) {
            val r = inp.read(buf, 0, minOf(rem, buf.size.toLong()).toInt())
            if (r <= 0) break
            out.write(buf, 0, r)
            rem -= r
        }
    }

    private fun skipExact(inp: java.io.InputStream, bytes: Long) {
        var rem = bytes
        while (rem > 0) {
            val s = inp.skip(rem)
            if (s <= 0) {
                if (inp.read() < 0) break
                rem--
            } else {
                rem -= s
            }
        }
    }
}
