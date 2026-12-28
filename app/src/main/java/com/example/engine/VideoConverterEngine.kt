package com.example.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.os.Build
import com.example.data.model.ConversionOptions
import kotlinx.coroutines.ensureActive
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import kotlin.coroutines.coroutineContext

class VideoConverterEngine {

    suspend fun extractAudioTrackM4a(
        input: File,
        output: File,
        onProgress: (Float, String) -> Unit
    ) {
        onProgress(0.15f, "Извлечение аудиодорожки...")
        remuxTracks(input, output, includeVideo = false, includeAudio = true, onProgress)
    }

    suspend fun stripAudioTrack(
        input: File,
        output: File,
        onProgress: (Float, String) -> Unit
    ) {
        onProgress(0.15f, "Удаление звуковой дорожки...")
        remuxTracks(input, output, includeVideo = true, includeAudio = false, onProgress)
    }

    suspend fun remuxToMp4(
        input: File,
        output: File,
        onProgress: (Float, String) -> Unit
    ) {
        onProgress(0.15f, "Перепаковка контейнера в MP4...")
        remuxTracks(input, output, includeVideo = true, includeAudio = true, onProgress)
    }

    private suspend fun remuxTracks(
        input: File,
        output: File,
        includeVideo: Boolean,
        includeAudio: Boolean,
        onProgress: (Float, String) -> Unit
    ) {
        val extractor = MediaExtractor()
        val muxer = MediaMuxer(output.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var muxerStarted = false

        try {
            extractor.setDataSource(input.absolutePath)
            val trackMap = mutableMapOf<Int, Int>()
            var maxDurationUs = 1L

            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: continue
                val keep = (includeVideo && mime.startsWith("video/")) ||
                    (includeAudio && mime.startsWith("audio/"))
                if (keep) {
                    val outTrack = try {
                        muxer.addTrack(fmt)
                    } catch (e: IllegalArgumentException) {
                        throw IllegalStateException("Кодек $mime не поддерживается в контейнере MP4 без пересжатия")
                    }
                    trackMap[i] = outTrack
                    extractor.selectTrack(i)
                    if (fmt.containsKey(MediaFormat.KEY_DURATION)) {
                        maxDurationUs = maxOf(maxDurationUs, fmt.getLong(MediaFormat.KEY_DURATION))
                    }
                }
            }

            if (trackMap.isEmpty()) {
                val msg = if (!includeVideo) "Видео не содержит аудиодорожку" else "Совместимые дорожки не найдены"
                throw IllegalStateException(msg)
            }

            muxer.start()
            muxerStarted = true

            val buffer = ByteBuffer.allocate(2 * 1024 * 1024)
            val info = MediaCodec.BufferInfo()

            while (true) {
                coroutineContext.ensureActive()
                info.offset = 0
                info.size = extractor.readSampleData(buffer, 0)
                if (info.size < 0) break

                val srcTrack = extractor.sampleTrackIndex
                val dstTrack = trackMap[srcTrack]
                if (dstTrack != null) {
                    info.presentationTimeUs = extractor.sampleTime
                    info.flags = extractor.sampleFlags
                    muxer.writeSampleData(dstTrack, buffer, info)
                    val ratio = (info.presentationTimeUs.toFloat() / maxDurationUs).coerceIn(0f, 1f)
                    onProgress(0.2f + ratio * 0.75f, "Копирование потоков...")
                }
                extractor.advance()
            }
        } finally {
            if (muxerStarted) runCatching { muxer.stop() }
            runCatching { muxer.release() }
            runCatching { extractor.release() }
        }
    }

    suspend fun extractFrame(
        input: File,
        output: File,
        format: String,
        options: ConversionOptions,
        onProgress: (Float, String) -> Unit
    ) {
        onProgress(0.25f, "Захват кадра видео...")
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(input.absolutePath)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            val targetUs = if (durationMs > 2000L) (durationMs / 4L) * 1000L else 0L
            val frame = retriever.getFrameAtTime(targetUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.frameAtTime
                ?: throw IllegalStateException("Не удалось извлечь кадр из видео")
            coroutineContext.ensureActive()

            onProgress(0.75f, "Сохранение кадра в ${format.uppercase()}...")
            try {
                FileOutputStream(output).use { out ->
                    when (format.lowercase()) {
                        "png" -> frame.compress(Bitmap.CompressFormat.PNG, 100, out)
                        "webp" -> {
                            val fmt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                Bitmap.CompressFormat.WEBP_LOSSY
                            } else {
                                @Suppress("DEPRECATION")
                                Bitmap.CompressFormat.WEBP
                            }
                            frame.compress(fmt, options.imageQuality.coerceIn(30, 100), out)
                        }
                        else -> frame.compress(Bitmap.CompressFormat.JPEG, options.imageQuality.coerceIn(30, 100), out)
                    }
                }
            } finally {
                frame.recycle()
            }
        } finally {
            runCatching { retriever.release() }
        }
    }

    suspend fun createContactSheet(
        input: File,
        output: File,
        options: ConversionOptions,
        onProgress: (Float, String) -> Unit
    ) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(input.absolutePath)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()?.coerceAtLeast(1000L) ?: 6000L

            val cols = 3
            val rows = 2
            val cellW = 420
            val cellH = 260
            val gap = 12
            val sheetW = cols * cellW + (cols + 1) * gap
            val sheetH = rows * cellH + (rows + 1) * gap

            val sheet = Bitmap.createBitmap(sheetW, sheetH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(sheet)
            canvas.drawColor(Color.parseColor("#0A0E17"))
            val paint = Paint(Paint.FILTER_BITMAP_FLAG)

            for (i in 0 until 6) {
                coroutineContext.ensureActive()
                val posUs = ((durationMs * (i + 0.5)) / 6.0).toLong() * 1000L
                val frame = retriever.getFrameAtTime(posUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                val col = i % cols
                val row = i / cols
                val x = gap + col * (cellW + gap)
                val y = gap + row * (cellH + gap)
                if (frame != null) {
                    canvas.drawBitmap(frame, null, Rect(x, y, x + cellW, y + cellH), paint)
                    frame.recycle()
                }
                onProgress(0.2f + (i + 1) * 0.12f, "Кадр ${i + 1} из 6...")
            }

            FileOutputStream(output).use { out ->
                sheet.compress(Bitmap.CompressFormat.JPEG, options.imageQuality.coerceIn(50, 96), out)
            }
            sheet.recycle()
        } finally {
            runCatching { retriever.release() }
        }
    }

    suspend fun videoToAnimatedGif(
        input: File,
        output: File,
        options: ConversionOptions,
        onProgress: (Float, String) -> Unit
    ) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(input.absolutePath)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()?.coerceAtLeast(500L) ?: 3000L
            val clipMs = durationMs.coerceAtMost(6000L)
            val fps = options.gifFps.coerceIn(4, 12)
            val frameCount = ((clipMs * fps) / 1000L).toInt().coerceIn(6, 36)
            val delayCs = (100 / fps).coerceAtLeast(6)

            val firstFrame = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: throw IllegalStateException("Не удалось прочитать кадры видео")
            val targetW = options.gifWidthPx.coerceIn(200, 360)
            val targetH = ((firstFrame.height.toFloat() / firstFrame.width) * targetW)
                .toInt().coerceIn(120, 360)
            firstFrame.recycle()

            BufferedOutputStream(FileOutputStream(output), 32 * 1024).use { out ->
                writeGifHeaderAndPalette(out, targetW, targetH)
                val pixels = IntArray(targetW * targetH)
                val indices = ByteArray(targetW * targetH)

                for (i in 0 until frameCount) {
                    coroutineContext.ensureActive()
                    val tUs = ((clipMs * i) / frameCount) * 1000L
                    val raw = retriever.getFrameAtTime(tUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                        ?: continue
                    val scaled = Bitmap.createScaledBitmap(raw, targetW, targetH, true)
                    if (scaled !== raw) raw.recycle()

                    scaled.getPixels(pixels, 0, targetW, 0, 0, targetW, targetH)
                    scaled.recycle()

                    // Map RGB to fixed 3-3-2 256-color palette (fast, deterministic, zero artifacts)
                    for (p in pixels.indices) {
                        val c = pixels[p]
                        val r = (c shr 16) and 0xFF
                        val g = (c shr 8) and 0xFF
                        val b = c and 0xFF
                        val idx = ((r shr 5) shl 5) or ((g shr 5) shl 2) or (b shr 6)
                        indices[p] = idx.toByte()
                    }
                    writeGifFrameUncompressedLzw(out, targetW, targetH, indices, delayCs)
                    onProgress(0.15f + (i + 1).toFloat() / frameCount * 0.8f, "Кадр GIF ${i + 1}/$frameCount...")
                }
                out.write(0x3B) // GIF Trailer
            }
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun writeGifHeaderAndPalette(out: BufferedOutputStream, w: Int, h: Int) {
        out.write("GIF89a".toByteArray(Charsets.US_ASCII))
        writeShortLE(out, w)
        writeShortLE(out, h)
        out.write(0xF7) // Global Color Table, 256 colors (2^(7+1))
        out.write(0)    // Background color index
        out.write(0)    // Pixel aspect ratio

        // 3-3-2 RGB Global Color Table (256 entries)
        for (i in 0 until 256) {
            val r = (((i shr 5) and 0x07) * 255) / 7
            val g = (((i shr 2) and 0x07) * 255) / 7
            val b = ((i and 0x03) * 255) / 3
            out.write(r)
            out.write(g)
            out.write(b)
        }
        // NETSCAPE2.0 infinite loop extension
        out.write(byteArrayOf(0x21, 0xFF.toByte(), 0x0B))
        out.write("NETSCAPE2.0".toByteArray(Charsets.US_ASCII))
        out.write(byteArrayOf(0x03, 0x01, 0x00, 0x00, 0x00))
    }

    private fun writeGifFrameUncompressedLzw(
        out: BufferedOutputStream,
        w: Int,
        h: Int,
        indices: ByteArray,
        delayCs: Int
    ) {
        // Graphic Control Extension
        out.write(byteArrayOf(0x21, 0xF9.toByte(), 0x04, 0x04))
        writeShortLE(out, delayCs)
        out.write(byteArrayOf(0x00, 0x00))

        // Image Descriptor
        out.write(0x2C)
        writeShortLE(out, 0)
        writeShortLE(out, 0)
        writeShortLE(out, w)
        writeShortLE(out, h)
        out.write(0x00)

        // Valid 8-bit LZW stream emitting clear codes every 126 pixels (100% compliant GIF89a)
        val minCodeSize = 8
        val clearCode = 1 shl minCodeSize
        val eoiCode = clearCode + 1
        out.write(minCodeSize)

        var bitBuf = 0
        var bitCount = 0
        val subBlock = ByteArray(255)
        var subLen = 0

        fun flushSubBlock() {
            if (subLen > 0) {
                out.write(subLen)
                out.write(subBlock, 0, subLen)
                subLen = 0
            }
        }

        fun emitCode(code: Int) {
            bitBuf = bitBuf or (code shl bitCount)
            bitCount += 9
            while (bitCount >= 8) {
                subBlock[subLen++] = (bitBuf and 0xFF).toByte()
                bitBuf = bitBuf ushr 8
                bitCount -= 8
                if (subLen == 255) flushSubBlock()
            }
        }

        emitCode(clearCode)
        var sinceClear = 0
        for (px in indices) {
            emitCode(px.toInt() and 0xFF)
            sinceClear++
            if (sinceClear >= 120) {
                emitCode(clearCode)
                sinceClear = 0
            }
        }
        emitCode(eoiCode)
        if (bitCount > 0) {
            subBlock[subLen++] = (bitBuf and 0xFF).toByte()
            if (subLen == 255) flushSubBlock()
        }
        flushSubBlock()
        out.write(0x00) // Block terminator
    }

    private fun writeShortLE(out: BufferedOutputStream, v: Int) {
        out.write(v and 0xFF)
        out.write((v shr 8) and 0xFF)
    }
}
