package com.example.engine

import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import kotlinx.coroutines.ensureActive
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.coroutines.coroutineContext
import kotlin.math.sqrt

class AudioConverterEngine {

    private data class PcmSpec(val sampleRate: Int, val channels: Int, val totalBytes: Long)

    suspend fun convertToWav(input: File, output: File, onProgress: (Float, String) -> Unit) {
        val tmpPcm = File(output.parentFile, ".tmp_${System.nanoTime()}.pcm")
        try {
            val spec = decodeAudioToPcm(input, tmpPcm, 0.1f, 0.8f, onProgress)
            onProgress(0.85f, "Запись заголовка WAV...")
            BufferedOutputStream(FileOutputStream(output), 32 * 1024).use { out ->
                out.write(buildWavHeader(spec.totalBytes, spec.sampleRate, spec.channels))
                tmpPcm.inputStream().use { it.copyTo(out, 32 * 1024) }
            }
        } finally {
            runCatching { tmpPcm.delete() }
        }
    }

    suspend fun convertToRawPcm(input: File, output: File, onProgress: (Float, String) -> Unit) {
        decodeAudioToPcm(input, output, 0.1f, 0.95f, onProgress)
    }

    suspend fun convertToAiff(input: File, output: File, onProgress: (Float, String) -> Unit) {
        val tmpPcm = File(output.parentFile, ".tmp_${System.nanoTime()}.pcm")
        try {
            val spec = decodeAudioToPcm(input, tmpPcm, 0.1f, 0.78f, onProgress)
            onProgress(0.82f, "Конвертация в AIFF (Big-Endian)...")
            val numFrames = (spec.totalBytes / (spec.channels * 2L)).toInt()
            val dataChunkSize = numFrames * spec.channels * 2
            val formSize = 4 + (8 + 18) + (8 + 8 + dataChunkSize)

            BufferedOutputStream(FileOutputStream(output), 32 * 1024).use { out ->
                val hdr = ByteBuffer.allocate(54).order(ByteOrder.BIG_ENDIAN)
                hdr.put("FORM".toByteArray(Charsets.US_ASCII))
                hdr.putInt(formSize)
                hdr.put("AIFF".toByteArray(Charsets.US_ASCII))
                // COMM chunk
                hdr.put("COMM".toByteArray(Charsets.US_ASCII))
                hdr.putInt(18)
                hdr.putShort(spec.channels.toShort())
                hdr.putInt(numFrames)
                hdr.putShort(16)
                hdr.put(toExtended80(spec.sampleRate.toDouble()))
                // SSND chunk
                hdr.put("SSND".toByteArray(Charsets.US_ASCII))
                hdr.putInt(8 + dataChunkSize)
                hdr.putInt(0)
                hdr.putInt(0)
                out.write(hdr.array())

                val buf = ByteArray(16 * 1024)
                tmpPcm.inputStream().use { inp ->
                    while (true) {
                        val read = inp.read(buf)
                        if (read <= 0) break
                        // Swap LE -> BE per 16-bit sample
                        var i = 0
                        while (i + 1 < read) {
                            val b = buf[i]
                            buf[i] = buf[i + 1]
                            buf[i + 1] = b
                            i += 2
                        }
                        out.write(buf, 0, read)
                    }
                }
            }
        } finally {
            runCatching { tmpPcm.delete() }
        }
    }

    suspend fun convertToAu(input: File, output: File, onProgress: (Float, String) -> Unit) {
        val tmpPcm = File(output.parentFile, ".tmp_${System.nanoTime()}.pcm")
        try {
            val spec = decodeAudioToPcm(input, tmpPcm, 0.1f, 0.8f, onProgress)
            onProgress(0.84f, "Запись формата Sun AU...")
            BufferedOutputStream(FileOutputStream(output), 32 * 1024).use { out ->
                val hdr = ByteBuffer.allocate(24).order(ByteOrder.BIG_ENDIAN)
                hdr.put(".snd".toByteArray(Charsets.US_ASCII))
                hdr.putInt(24) // data offset
                hdr.putInt(spec.totalBytes.toInt())
                hdr.putInt(3)  // 16-bit linear PCM
                hdr.putInt(spec.sampleRate)
                hdr.putInt(spec.channels)
                out.write(hdr.array())

                val buf = ByteArray(16 * 1024)
                tmpPcm.inputStream().use { inp ->
                    while (true) {
                        val read = inp.read(buf)
                        if (read <= 0) break
                        var i = 0
                        while (i + 1 < read) {
                            val b = buf[i]
                            buf[i] = buf[i + 1]
                            buf[i + 1] = b
                            i += 2
                        }
                        out.write(buf, 0, read)
                    }
                }
            }
        } finally {
            runCatching { tmpPcm.delete() }
        }
    }

    suspend fun convertToImaAdpcmWav(
        input: File,
        output: File,
        onProgress: (Float, String) -> Unit
    ) {
        val tmpPcm = File(output.parentFile, ".tmp_${System.nanoTime()}.pcm")
        try {
            val spec = decodeAudioToPcm(input, tmpPcm, 0.1f, 0.72f, onProgress)
            onProgress(0.76f, "Сжатие IMA-ADPCM 4-бит...")
            // Downmix to mono 16-bit for compact, broadly compatible IMA-ADPCM WAV
            val totalSamples = (spec.totalBytes / (spec.channels * 2L)).toInt()
            val adpcmPayload = ByteArray((totalSamples + 1) / 2 + 64)
            var outPos = 0
            var predictor = 0
            var stepIndex = 0
            var pendingNibble = -1

            val buf = ByteArray(16 * 1024)
            val bb = ByteBuffer.wrap(buf).order(ByteOrder.LITTLE_ENDIAN)
            tmpPcm.inputStream().use { inp ->
                while (true) {
                    val read = inp.read(buf)
                    if (read <= 0) break
                    val frames = read / (spec.channels * 2)
                    bb.position(0)
                    for (f in 0 until frames) {
                        var sum = 0
                        for (ch in 0 until spec.channels) {
                            sum += bb.short.toInt()
                        }
                        val sample = sum / spec.channels
                        val (nibble, newPred, newIdx) = encodeImaSample(sample, predictor, stepIndex)
                        predictor = newPred
                        stepIndex = newIdx
                        if (pendingNibble < 0) {
                            pendingNibble = nibble
                        } else {
                            if (outPos < adpcmPayload.size) {
                                adpcmPayload[outPos++] = ((nibble shl 4) or pendingNibble).toByte()
                            }
                            pendingNibble = -1
                        }
                    }
                }
            }
            if (pendingNibble >= 0 && outPos < adpcmPayload.size) {
                adpcmPayload[outPos++] = pendingNibble.toByte()
            }

            val dataSize = outPos
            val fmtSize = 20
            val riffSize = 4 + (8 + fmtSize) + (8 + 4) + (8 + dataSize)
            FileOutputStream(output).use { out ->
                val hdr = ByteBuffer.allocate(56).order(ByteOrder.LITTLE_ENDIAN)
                hdr.put("RIFF".toByteArray(Charsets.US_ASCII))
                hdr.putInt(riffSize)
                hdr.put("WAVE".toByteArray(Charsets.US_ASCII))
                hdr.put("fmt ".toByteArray(Charsets.US_ASCII))
                hdr.putInt(fmtSize)
                hdr.putShort(0x0011.toShort()) // IMA ADPCM
                hdr.putShort(1)
                hdr.putInt(spec.sampleRate)
                hdr.putInt(spec.sampleRate / 2)
                hdr.putShort(1)
                hdr.putShort(4)
                hdr.putShort(2) // extra bytes
                hdr.putShort(1) // samples per block hint
                hdr.put("fact".toByteArray(Charsets.US_ASCII))
                hdr.putInt(4)
                hdr.putInt(totalSamples)
                hdr.put("data".toByteArray(Charsets.US_ASCII))
                hdr.putInt(dataSize)
                out.write(hdr.array())
                out.write(adpcmPayload, 0, dataSize)
            }
        } finally {
            runCatching { tmpPcm.delete() }
        }
    }

    suspend fun convertToM4a(
        input: File,
        output: File,
        bitrateKbps: Int,
        onProgress: (Float, String) -> Unit
    ) {
        val tmpPcm = File(output.parentFile, ".tmp_${System.nanoTime()}.pcm")
        try {
            val spec = decodeAudioToPcm(input, tmpPcm, 0.08f, 0.55f, onProgress)
            coroutineContext.ensureActive()
            onProgress(0.6f, "Кодирование AAC ($bitrateKbps кбит/с)...")
            encodePcmToM4a(tmpPcm, spec, output, bitrateKbps * 1000, onProgress)
        } finally {
            runCatching { tmpPcm.delete() }
        }
    }

    suspend fun extractWaveformJson(
        input: File,
        output: File,
        displayName: String,
        onProgress: (Float, String) -> Unit
    ) {
        val tmpPcm = File(output.parentFile, ".tmp_${System.nanoTime()}.pcm")
        try {
            val spec = decodeAudioToPcm(input, tmpPcm, 0.1f, 0.8f, onProgress)
            onProgress(0.85f, "Расчёт огибающей RMS...")
            val buckets = 128
            val totalFrames = (spec.totalBytes / (spec.channels * 2L)).coerceAtLeast(1L)
            val framesPerBucket = (totalFrames / buckets).coerceAtLeast(1L)
            val rmsValues = mutableListOf<Double>()

            val buf = ByteArray(16 * 1024)
            var frameIdx = 0L
            var accSq = 0.0
            var accCount = 0L

            tmpPcm.inputStream().use { inp ->
                while (true) {
                    val read = inp.read(buf)
                    if (read <= 0) break
                    val bb = ByteBuffer.wrap(buf, 0, read).order(ByteOrder.LITTLE_ENDIAN)
                    val frames = read / (spec.channels * 2)
                    for (f in 0 until frames) {
                        val s = bb.short / 32768.0
                        for (c in 1 until spec.channels) bb.short
                        accSq += s * s
                        accCount++
                        frameIdx++
                        if (accCount >= framesPerBucket && rmsValues.size < buckets) {
                            rmsValues.add(sqrt(accSq / accCount))
                            accSq = 0.0
                            accCount = 0L
                        }
                    }
                }
            }
            if (accCount > 0L && rmsValues.size < buckets) {
                rmsValues.add(sqrt(accSq / accCount))
            }
            val durationSec = totalFrames.toDouble() / spec.sampleRate
            val peak = (rmsValues.maxOrNull() ?: 1.0).coerceAtLeast(0.0001)
            val jsonSamples = rmsValues.joinToString(",") {
                String.format(java.util.Locale.US, "%.4f", it / peak)
            }
            val json = """{
  "file": "${displayName.replace("\"", "\\\"")}",
  "sampleRate": ${spec.sampleRate},
  "channels": ${spec.channels},
  "durationSeconds": ${String.format(java.util.Locale.US, "%.2f", durationSec)},
  "buckets": ${rmsValues.size},
  "waveform": [$jsonSamples]
}"""
            output.writeText(json, Charsets.UTF_8)
        } finally {
            runCatching { tmpPcm.delete() }
        }
    }

    private suspend fun decodeAudioToPcm(
        input: File,
        pcmOut: File,
        progressStart: Float,
        progressEnd: Float,
        onProgress: (Float, String) -> Unit
    ): PcmSpec {
        val extractor = MediaExtractor()
        extractor.setDataSource(input.absolutePath)
        val audioTrack = findTrack(extractor, "audio/")
            ?: throw IllegalStateException("Аудиодорожка в файле не найдена")
        extractor.selectTrack(audioTrack)
        val format = extractor.getTrackFormat(audioTrack)
        val mime = format.getString(MediaFormat.KEY_MIME)
            ?: throw IllegalStateException("Неизвестный аудиокодек")
        val durationUs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
            format.getLong(MediaFormat.KEY_DURATION).coerceAtLeast(1L)
        } else 1L

        val sampleRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
            format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
        } else 44100
        val channels = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
            format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
        } else 2

        val codec = MediaCodec.createDecoderByType(mime)
        var totalWritten = 0L
        var actualRate = sampleRate
        var actualChannels = channels

        try {
            codec.configure(format, null, null, 0)
            codec.start()
            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false

            BufferedOutputStream(FileOutputStream(pcmOut), 32 * 1024).use { out ->
                while (!outputDone) {
                    coroutineContext.ensureActive()
                    if (!inputDone) {
                        val inIdx = codec.dequeueInputBuffer(10_000)
                        if (inIdx >= 0) {
                            val inBuf = codec.getInputBuffer(inIdx)!!
                            val sampleSize = extractor.readSampleData(inBuf, 0)
                            if (sampleSize < 0) {
                                codec.queueInputBuffer(
                                    inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM
                                )
                                inputDone = true
                            } else {
                                codec.queueInputBuffer(
                                    inIdx, 0, sampleSize, extractor.sampleTime, 0
                                )
                                extractor.advance()
                            }
                        }
                    }

                    val outIdx = codec.dequeueOutputBuffer(info, 10_000)
                    when {
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            val outFmt = codec.outputFormat
                            if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                                actualRate = outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                            }
                            if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                                actualChannels = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                            }
                        }
                        outIdx >= 0 -> {
                            val outBuf = codec.getOutputBuffer(outIdx)
                            if (outBuf != null && info.size > 0) {
                                val chunk = ByteArray(info.size)
                                outBuf.position(info.offset)
                                outBuf.limit(info.offset + info.size)
                                outBuf.get(chunk)
                                out.write(chunk)
                                totalWritten += chunk.size

                                val ratio = (info.presentationTimeUs.toFloat() / durationUs).coerceIn(0f, 1f)
                                onProgress(
                                    progressStart + ratio * (progressEnd - progressStart),
                                    "Декодирование аудио..."
                                )
                            }
                            codec.releaseOutputBuffer(outIdx, false)
                            if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
                                outputDone = true
                            }
                        }
                    }
                }
            }
        } finally {
            runCatching { codec.stop() }
            runCatching { codec.release() }
            runCatching { extractor.release() }
        }

        if (totalWritten <= 0L) throw IllegalStateException("Не удалось декодировать аудиопоток")
        return PcmSpec(actualRate, actualChannels, totalWritten)
    }

    private suspend fun encodePcmToM4a(
        pcmFile: File,
        spec: PcmSpec,
        output: File,
        bitrateBps: Int,
        onProgress: (Float, String) -> Unit
    ) {
        val outFormat = MediaFormat.createAudioFormat(
            MediaFormat.MIMETYPE_AUDIO_AAC, spec.sampleRate, spec.channels
        ).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, bitrateBps)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
        }

        val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
        val muxer = MediaMuxer(output.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var muxerTrack = -1
        var muxerStarted = false

        try {
            encoder.configure(outFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            encoder.start()

            val info = MediaCodec.BufferInfo()
            val bytesPerSec = (spec.sampleRate * spec.channels * 2L).coerceAtLeast(1L)
            var bytesReadTotal = 0L
            var inputDone = false
            var outputDone = false
            val readBuf = ByteArray(8192)

            RandomAccessFile(pcmFile, "r").use { raf ->
                while (!outputDone) {
                    coroutineContext.ensureActive()
                    if (!inputDone) {
                        val inIdx = encoder.dequeueInputBuffer(10_000)
                        if (inIdx >= 0) {
                            val inBuf = encoder.getInputBuffer(inIdx)!!
                            inBuf.clear()
                            val toRead = minOf(readBuf.size, inBuf.remaining())
                            val read = raf.read(readBuf, 0, toRead)
                            if (read <= 0) {
                                val ptsUs = (bytesReadTotal * 1_000_000L) / bytesPerSec
                                encoder.queueInputBuffer(
                                    inIdx, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM
                                )
                                inputDone = true
                            } else {
                                inBuf.put(readBuf, 0, read)
                                val ptsUs = (bytesReadTotal * 1_000_000L) / bytesPerSec
                                bytesReadTotal += read
                                encoder.queueInputBuffer(inIdx, 0, read, ptsUs, 0)
                                val ratio = (bytesReadTotal.toFloat() / spec.totalBytes.coerceAtLeast(1L)).coerceIn(0f, 1f)
                                onProgress(0.6f + ratio * 0.35f, "Кодирование M4A...")
                            }
                        }
                    }

                    val outIdx = encoder.dequeueOutputBuffer(info, 10_000)
                    when {
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            muxerTrack = muxer.addTrack(encoder.outputFormat)
                            muxer.start()
                            muxerStarted = true
                        }
                        outIdx >= 0 -> {
                            val outBuf = encoder.getOutputBuffer(outIdx)
                            if ((info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 &&
                                info.size > 0 && muxerStarted && outBuf != null
                            ) {
                                outBuf.position(info.offset)
                                outBuf.limit(info.offset + info.size)
                                muxer.writeSampleData(muxerTrack, outBuf, info)
                            }
                            encoder.releaseOutputBuffer(outIdx, false)
                            if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
                                outputDone = true
                            }
                        }
                    }
                }
            }
        } finally {
            runCatching { encoder.stop() }
            runCatching { encoder.release() }
            if (muxerStarted) runCatching { muxer.stop() }
            runCatching { muxer.release() }
        }
    }

    private fun findTrack(extractor: MediaExtractor, mimePrefix: String): Int? {
        for (i in 0 until extractor.trackCount) {
            val fmt = extractor.getTrackFormat(i)
            val mime = fmt.getString(MediaFormat.KEY_MIME) ?: continue
            if (mime.startsWith(mimePrefix)) return i
        }
        return null
    }

    private fun buildWavHeader(dataSize: Long, sampleRate: Int, channels: Int): ByteArray {
        val byteRate = sampleRate * channels * 2
        val blockAlign = channels * 2
        val buf = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        buf.put("RIFF".toByteArray(Charsets.US_ASCII))
        buf.putInt((36 + dataSize).toInt())
        buf.put("WAVE".toByteArray(Charsets.US_ASCII))
        buf.put("fmt ".toByteArray(Charsets.US_ASCII))
        buf.putInt(16)
        buf.putShort(1) // PCM
        buf.putShort(channels.toShort())
        buf.putInt(sampleRate)
        buf.putInt(byteRate)
        buf.putShort(blockAlign.toShort())
        buf.putShort(16)
        buf.put("data".toByteArray(Charsets.US_ASCII))
        buf.putInt(dataSize.toInt())
        return buf.array()
    }

    private fun toExtended80(value: Double): ByteArray {
        val out = ByteArray(10)
        var v = value
        var exp = 16383
        while (v >= 2.0) { v /= 2.0; exp++ }
        while (v < 1.0 && v > 0.0) { v *= 2.0; exp-- }
        val mantissa = (v * (1L shl 31)).toLong()
        out[0] = ((exp shr 8) and 0x7F).toByte()
        out[1] = (exp and 0xFF).toByte()
        out[2] = ((mantissa shr 24) and 0xFF).toByte()
        out[3] = ((mantissa shr 16) and 0xFF).toByte()
        out[4] = ((mantissa shr 8) and 0xFF).toByte()
        out[5] = (mantissa and 0xFF).toByte()
        return out
    }

    private fun encodeImaSample(sample: Int, predictorIn: Int, indexIn: Int): Triple<Int, Int, Int> {
        val stepTable = intArrayOf(
            7, 8, 9, 10, 11, 12, 13, 14, 16, 17, 19, 21, 23, 25, 28, 31, 34, 37, 41, 45,
            50, 55, 60, 66, 73, 80, 88, 97, 107, 118, 130, 143, 157, 173, 190, 209, 230, 253, 279, 307,
            337, 371, 408, 449, 494, 544, 598, 658, 724, 796, 876, 963, 1060, 1166, 1282, 1411, 1552, 1707, 1878, 2066,
            2272, 2499, 2749, 3024, 3327, 3660, 4026, 4428, 4871, 5358, 5894, 6484, 7132, 7845, 8630, 9493, 10442, 11487, 12635, 13899,
            15289, 16818, 18500, 20350, 22385, 24623, 27086, 29794, 32767
        )
        val indexTable = intArrayOf(-1, -1, -1, -1, 2, 4, 6, 8, -1, -1, -1, -1, 2, 4, 6, 8)
        var step = stepTable[indexIn]
        var diff = sample - predictorIn
        var nibble = 0
        if (diff < 0) {
            nibble = 8
            diff = -diff
        }
        var vpDiff = step shr 3
        if (diff >= step) { nibble = nibble or 4; diff -= step; vpDiff += step }
        step = step shr 1
        if (diff >= step) { nibble = nibble or 2; diff -= step; vpDiff += step }
        step = step shr 1
        if (diff >= step) { nibble = nibble or 1; vpDiff += step }

        var predictor = if ((nibble and 8) != 0) predictorIn - vpDiff else predictorIn + vpDiff
        predictor = predictor.coerceIn(-32768, 32767)
        val newIndex = (indexIn + indexTable[nibble]).coerceIn(0, 88)
        return Triple(nibble, predictor, newIndex)
    }
}
