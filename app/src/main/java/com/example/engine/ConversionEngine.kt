package com.example.engine

import android.content.Context
import android.net.Uri
import android.util.Base64
import com.example.data.model.ConversionOptions
import com.example.data.model.ConversionSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.coroutines.coroutineContext

data class ConversionOutput(
    val outputFile: File,
    val outputFileName: String,
    val outputMime: String,
    val outputSizeBytes: Long
)

class ConversionEngine(private val context: Context) {

    val outputDir: File
        get() = File(context.filesDir, "converted").apply { mkdirs() }

    private val tempDir: File
        get() = File(context.cacheDir, "conv_tmp").apply { mkdirs() }

    private val imageEngine = ImageConverterEngine(context)
    private val audioEngine = AudioConverterEngine()
    private val videoEngine = VideoConverterEngine()
    private val docDataEngine = DocumentDataEngine()
    private val archiveEngine = ArchiveConverterEngine()

    suspend fun convert(
        sourceUri: Uri,
        displayName: String,
        spec: ConversionSpec,
        options: ConversionOptions,
        onProgress: (Float, String) -> Unit
    ): ConversionOutput = withContext(Dispatchers.IO) {
        coroutineContext.ensureActive()
        onProgress(0.05f, "Чтение файла...")

        val baseName = displayName.substringBeforeLast('.').ifBlank { "file" }
            .replace(Regex("[^a-zA-Z0-9а-яА-ЯёЁ._-]"), "_")
            .take(48)
        val suffix = System.currentTimeMillis().toString().takeLast(5)
        val outExt = targetExtensionFor(spec, displayName)
        val outFileName = "${baseName}_${suffix}.${outExt}"
        val outFile = File(outputDir, outFileName)

        val tempInput = File(tempDir, "in_${System.nanoTime()}_${baseName.take(24)}")
        try {
            copyUriToFile(sourceUri, tempInput)
            coroutineContext.ensureActive()

            when (spec.id) {
                // Images
                "jpg_to_png", "webp_to_png", "bmp_to_png" ->
                    imageEngine.convertRaster(tempInput, outFile, "png", options, false, onProgress)
                "jpg_to_webp", "png_to_webp" ->
                    imageEngine.convertRaster(tempInput, outFile, "webp", options, false, onProgress)
                "png_to_jpg", "webp_to_jpg", "bmp_to_jpg", "heic_to_jpg" ->
                    imageEngine.convertRaster(tempInput, outFile, "jpg", options, false, onProgress)
                "img_to_gray_png" ->
                    imageEngine.convertRaster(tempInput, outFile, "png", options, true, onProgress)
                "jpg_to_bmp", "png_to_bmp" ->
                    imageEngine.writeBmp24(tempInput, outFile, options, onProgress)
                "jpg_to_tiff", "png_to_tiff" ->
                    imageEngine.writeTiffRgb(tempInput, outFile, options, onProgress)
                "jpg_to_ico", "png_to_ico" ->
                    imageEngine.writeIco(tempInput, outFile, onProgress)
                "jpg_to_pdf", "png_to_pdf", "webp_to_pdf" ->
                    imageEngine.imageToPdf(tempInput, outFile, options, onProgress)
                "img_to_svg" ->
                    imageEngine.imageToSvg(tempInput, outFile, onProgress)

                // PDF -> Images
                "pdf_to_png" -> imageEngine.pdfFirstPageToRaster(tempInput, outFile, "png", options, onProgress)
                "pdf_to_jpg" -> imageEngine.pdfFirstPageToRaster(tempInput, outFile, "jpg", options, onProgress)
                "pdf_to_webp" -> imageEngine.pdfFirstPageToRaster(tempInput, outFile, "webp", options, onProgress)

                // Audio
                "mp3_to_wav", "m4a_to_wav", "ogg_to_wav", "flac_to_wav", "mp4_to_wav" ->
                    audioEngine.convertToWav(tempInput, outFile, onProgress)
                "mp3_to_aiff", "wav_to_aiff", "mp4_to_aiff" ->
                    audioEngine.convertToAiff(tempInput, outFile, onProgress)
                "mp3_to_au" ->
                    audioEngine.convertToAu(tempInput, outFile, onProgress)
                "mp3_to_adpcm" ->
                    audioEngine.convertToImaAdpcmWav(tempInput, outFile, onProgress)
                "wav_to_pcm" ->
                    audioEngine.convertToRawPcm(tempInput, outFile, onProgress)
                "mp3_to_m4a", "wav_to_m4a", "ogg_to_m4a", "flac_to_m4a" ->
                    audioEngine.convertToM4a(tempInput, outFile, options.audioBitrateKbps, onProgress)
                "audio_to_waveform" ->
                    audioEngine.extractWaveformJson(tempInput, outFile, displayName, onProgress)

                // Video
                "mp4_to_m4a" -> videoEngine.extractAudioTrackM4a(tempInput, outFile, onProgress)
                "mp4_mute" -> videoEngine.stripAudioTrack(tempInput, outFile, onProgress)
                "mov_to_mp4", "mkv_to_mp4", "3gp_to_mp4" -> videoEngine.remuxToMp4(tempInput, outFile, onProgress)
                "video_to_png" -> videoEngine.extractFrame(tempInput, outFile, "png", options, onProgress)
                "video_to_jpg" -> videoEngine.extractFrame(tempInput, outFile, "jpg", options, onProgress)
                "video_to_webp" -> videoEngine.extractFrame(tempInput, outFile, "webp", options, onProgress)
                "video_to_sheet" -> videoEngine.createContactSheet(tempInput, outFile, options, onProgress)
                "mp4_to_gif" -> videoEngine.videoToAnimatedGif(tempInput, outFile, options, onProgress)

                // Documents & Subtitles
                "txt_to_pdf" -> docDataEngine.textToPdf(tempInput, outFile, options, false, onProgress)
                "md_to_pdf" -> docDataEngine.textToPdf(tempInput, outFile, options, true, onProgress)
                "html_to_pdf" -> docDataEngine.htmlToPdf(tempInput, outFile, options, onProgress)
                "txt_to_html" -> docDataEngine.txtToHtml(tempInput, outFile, displayName, onProgress)
                "txt_to_md" -> docDataEngine.txtToMd(tempInput, outFile, displayName, onProgress)
                "md_to_html" -> docDataEngine.mdToHtml(tempInput, outFile, displayName, onProgress)
                "md_to_txt" -> docDataEngine.mdToTxt(tempInput, outFile, onProgress)
                "html_to_txt" -> docDataEngine.htmlToTxt(tempInput, outFile, onProgress)
                "html_to_md" -> docDataEngine.htmlToMd(tempInput, outFile, onProgress)
                "srt_to_vtt" -> docDataEngine.srtToVtt(tempInput, outFile, onProgress)
                "vtt_to_srt" -> docDataEngine.vttToSrt(tempInput, outFile, onProgress)

                // Data & Code
                "json_to_csv" -> docDataEngine.jsonToCsv(tempInput, outFile, onProgress)
                "json_to_xml" -> docDataEngine.jsonToXml(tempInput, outFile, onProgress)
                "json_to_yaml" -> docDataEngine.jsonToYaml(tempInput, outFile, onProgress)
                "json_to_pretty" -> docDataEngine.jsonPretty(tempInput, outFile, onProgress)
                "csv_to_json" -> docDataEngine.csvToJson(tempInput, outFile, onProgress)
                "csv_to_xml" -> docDataEngine.csvToXml(tempInput, outFile, onProgress)
                "csv_to_tsv" -> docDataEngine.csvToTsv(tempInput, outFile, onProgress)
                "csv_to_html" -> docDataEngine.csvToHtml(tempInput, outFile, displayName, onProgress)
                "xml_to_json" -> docDataEngine.xmlToJson(tempInput, outFile, onProgress)
                "any_to_base64" -> docDataEngine.fileToBase64(tempInput, outFile, onProgress)
                "base64_to_bin" -> docDataEngine.base64ToBinary(tempInput, outFile, onProgress)
                "any_to_sha256" -> docDataEngine.fileToChecksums(tempInput, outFile, displayName, onProgress)

                // Archives
                "any_to_zip" -> archiveEngine.singleToZip(tempInput, displayName, outFile, onProgress)
                "any_to_gz" -> archiveEngine.toGzip(tempInput, outFile, onProgress)
                "gz_extract" -> archiveEngine.fromGzip(tempInput, outFile, onProgress)
                "any_to_tar" -> archiveEngine.singleToTar(tempInput, displayName, outFile, onProgress)
                "any_to_tgz" -> archiveEngine.singleToTgz(tempInput, displayName, outFile, onProgress)
                "zip_to_tar" -> archiveEngine.zipToTar(tempInput, outFile, onProgress)
                "tar_to_zip" -> archiveEngine.tarToZip(tempInput, outFile, onProgress)
                "any_to_zlib" -> archiveEngine.toZlib(tempInput, outFile, onProgress)

                else -> throw IllegalStateException("Неизвестный формат: ${spec.id}")
            }

            if (!outFile.exists() || outFile.length() == 0L) {
                throw IllegalStateException("Результирующий файл оказался пустым")
            }

            onProgress(1.0f, "Готово")
            ConversionOutput(
                outputFile = outFile,
                outputFileName = outFileName,
                outputMime = spec.outputMime,
                outputSizeBytes = outFile.length()
            )
        } catch (e: Exception) {
            runCatching { outFile.delete() }
            throw e
        } finally {
            runCatching { tempInput.delete() }
        }
    }

    suspend fun packBatchToZip(
        items: List<Pair<Uri, String>>,
        onProgress: (Float, String) -> Unit
    ): ConversionOutput = withContext(Dispatchers.IO) {
        val outFileName = "paket_${System.currentTimeMillis().toString().takeLast(6)}.zip"
        val outFile = File(outputDir, outFileName)
        val tempFiles = mutableListOf<Pair<File, String>>()
        try {
            items.forEachIndexed { idx, (uri, name) ->
                coroutineContext.ensureActive()
                val tmp = File(tempDir, "zip_in_${idx}_${System.nanoTime()}")
                copyUriToFile(uri, tmp)
                tempFiles.add(tmp to name)
                onProgress((idx + 1).toFloat() / (items.size * 2f), "Подготовка: $name")
            }
            archiveEngine.batchToZip(tempFiles, outFile) { p, msg ->
                onProgress(0.5f + p * 0.5f, msg)
            }
            ConversionOutput(
                outputFile = outFile,
                outputFileName = outFileName,
                outputMime = "application/zip",
                outputSizeBytes = outFile.length()
            )
        } catch (e: Exception) {
            runCatching { outFile.delete() }
            throw e
        } finally {
            tempFiles.forEach { (f, _) -> runCatching { f.delete() } }
        }
    }

    private fun copyUriToFile(uri: Uri, dest: File) {
        val resolver = context.contentResolver
        resolver.openInputStream(uri)?.use { input ->
            FileOutputStream(dest).use { output ->
                val buf = ByteArray(16 * 1024)
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    output.write(buf, 0, read)
                }
            }
        } ?: throw IllegalStateException("Не удалось открыть выбранный файл")
    }

    private fun targetExtensionFor(spec: ConversionSpec, originalName: String): String {
        if (spec.id == "gz_extract") {
            val stripped = originalName.removeSuffix(".gz").removeSuffix(".GZ")
            val ext = stripped.substringAfterLast('.', "")
            return if (ext.isNotBlank() && ext.length <= 6) ext.lowercase() else "bin"
        }
        return when (spec.id) {
            "mp3_to_adpcm" -> "adpcm.wav"
            "mp4_mute" -> "mute.mp4"
            "video_to_sheet" -> "sheet.jpg"
            "img_to_gray_png" -> "gray.png"
            "audio_to_waveform" -> "waveform.json"
            "any_to_sha256" -> "checksums.txt"
            "any_to_tgz" -> "tar.gz"
            else -> spec.targetExt.lowercase()
        }
    }

    fun getCacheSizeBytes(): Long {
        val tmp = tempDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        return tmp
    }

    fun clearTempCache() {
        runCatching { tempDir.listFiles()?.forEach { it.deleteRecursively() } }
    }
}

internal fun encodeBase64NoWrap(bytes: ByteArray): String =
    Base64.encodeToString(bytes, Base64.NO_WRAP)
