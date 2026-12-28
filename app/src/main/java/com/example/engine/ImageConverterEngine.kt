package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.Build
import android.os.ParcelFileDescriptor
import com.example.data.model.ConversionOptions
import kotlinx.coroutines.ensureActive
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.coroutines.coroutineContext
import kotlin.math.max
import kotlin.math.min

class ImageConverterEngine(private val context: Context) {

    suspend fun convertRaster(
        input: File,
        output: File,
        format: String,
        options: ConversionOptions,
        grayscale: Boolean,
        onProgress: (Float, String) -> Unit
    ) {
        onProgress(0.25f, "Декодирование изображения...")
        val source = decodeScaledBitmap(input, maxDim = 4096)
        coroutineContext.ensureActive()

        val bitmap = if (grayscale) toGrayscale(source) else source
        if (bitmap !== source) source.recycle()

        try {
            onProgress(0.65f, "Сжатие в ${format.uppercase()}...")
            FileOutputStream(output).use { out ->
                val ok = when (format.lowercase()) {
                    "png" -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                    "webp" -> {
                        val fmt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            Bitmap.CompressFormat.WEBP_LOSSY
                        } else {
                            @Suppress("DEPRECATION")
                            Bitmap.CompressFormat.WEBP
                        }
                        bitmap.compress(fmt, options.imageQuality.coerceIn(30, 100), out)
                    }
                    else -> {
                        val flattened = flattenAlphaForJpeg(bitmap)
                        val res = flattened.compress(
                            Bitmap.CompressFormat.JPEG,
                            options.imageQuality.coerceIn(30, 100),
                            out
                        )
                        if (flattened !== bitmap) flattened.recycle()
                        res
                    }
                }
                if (!ok) throw IllegalStateException("Ошибка кодирования изображения")
            }
        } finally {
            bitmap.recycle()
        }
    }

    suspend fun writeBmp24(
        input: File,
        output: File,
        options: ConversionOptions,
        onProgress: (Float, String) -> Unit
    ) {
        onProgress(0.25f, "Подготовка растра BMP...")
        val bmp = decodeScaledBitmap(input, maxDim = 2048)
        coroutineContext.ensureActive()
        try {
            val w = bmp.width
            val h = bmp.height
            val rowSize = ((w * 3 + 3) / 4) * 4
            val pixelDataSize = rowSize * h
            val fileSize = 54 + pixelDataSize

            val header = ByteBuffer.allocate(54).order(ByteOrder.LITTLE_ENDIAN)
            header.put('B'.code.toByte()).put('M'.code.toByte())
            header.putInt(fileSize)
            header.putInt(0)
            header.putInt(54)
            header.putInt(40) // BITMAPINFOHEADER
            header.putInt(w)
            header.putInt(h) // bottom-up
            header.putShort(1)
            header.putShort(24)
            header.putInt(0)
            header.putInt(pixelDataSize)
            header.putInt(2835)
            header.putInt(2835)
            header.putInt(0)
            header.putInt(0)

            onProgress(0.6f, "Запись 24-битного BMP...")
            val pixels = IntArray(w)
            val rowBuf = ByteArray(rowSize)
            FileOutputStream(output).use { out ->
                out.write(header.array())
                for (y in h - 1 downTo 0) {
                    bmp.getPixels(pixels, 0, w, 0, y, w, 1)
                    var pos = 0
                    for (x in 0 until w) {
                        val c = pixels[x]
                        rowBuf[pos++] = (c and 0xFF).toByte()         // B
                        rowBuf[pos++] = ((c shr 8) and 0xFF).toByte() // G
                        rowBuf[pos++] = ((c shr 16) and 0xFF).toByte()// R
                    }
                    out.write(rowBuf)
                }
            }
        } finally {
            bmp.recycle()
        }
    }

    suspend fun writeTiffRgb(
        input: File,
        output: File,
        options: ConversionOptions,
        onProgress: (Float, String) -> Unit
    ) {
        onProgress(0.25f, "Подготовка TIFF...")
        val bmp = decodeScaledBitmap(input, maxDim = 2048)
        coroutineContext.ensureActive()
        try {
            val w = bmp.width
            val h = bmp.height
            val stripSize = w * h * 3
            val headerSize = 8
            val ifdOffset = headerSize + stripSize
            val numEntries = 10
            val bitsOffset = ifdOffset + 2 + numEntries * 12 + 4

            onProgress(0.55f, "Запись несжатого RGB TIFF...")
            FileOutputStream(output).use { out ->
                val hdr = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN)
                hdr.put('I'.code.toByte()).put('I'.code.toByte())
                hdr.putShort(42)
                hdr.putInt(ifdOffset)
                out.write(hdr.array())

                val rowPixels = IntArray(w)
                val rowRgb = ByteArray(w * 3)
                for (y in 0 until h) {
                    bmp.getPixels(rowPixels, 0, w, 0, y, w, 1)
                    var p = 0
                    for (x in 0 until w) {
                        val c = rowPixels[x]
                        rowRgb[p++] = ((c shr 16) and 0xFF).toByte()
                        rowRgb[p++] = ((c shr 8) and 0xFF).toByte()
                        rowRgb[p++] = (c and 0xFF).toByte()
                    }
                    out.write(rowRgb)
                }

                fun putEntry(buf: ByteBuffer, tag: Int, type: Int, count: Int, value: Int) {
                    buf.putShort(tag.toShort())
                    buf.putShort(type.toShort())
                    buf.putInt(count)
                    buf.putInt(value)
                }

                val ifd = ByteBuffer.allocate(2 + numEntries * 12 + 4 + 6)
                    .order(ByteOrder.LITTLE_ENDIAN)
                ifd.putShort(numEntries.toShort())
                putEntry(ifd, 256, 4, 1, w)         // ImageWidth
                putEntry(ifd, 257, 4, 1, h)         // ImageLength
                putEntry(ifd, 258, 3, 3, bitsOffset)// BitsPerSample (8,8,8)
                putEntry(ifd, 259, 3, 1, 1)         // Compression = None
                putEntry(ifd, 262, 3, 1, 2)         // Photometric = RGB
                putEntry(ifd, 273, 4, 1, headerSize)// StripOffsets
                putEntry(ifd, 277, 3, 1, 3)         // SamplesPerPixel
                putEntry(ifd, 278, 4, 1, h)         // RowsPerStrip
                putEntry(ifd, 279, 4, 1, stripSize) // StripByteCounts
                putEntry(ifd, 284, 3, 1, 1)         // PlanarConfiguration = Chunky
                ifd.putInt(0)                       // Next IFD
                ifd.putShort(8).putShort(8).putShort(8)
                out.write(ifd.array())
            }
        } finally {
            bmp.recycle()
        }
    }

    suspend fun writeIco(
        input: File,
        output: File,
        onProgress: (Float, String) -> Unit
    ) {
        onProgress(0.3f, "Создание значка ICO 64×64...")
        val src = decodeScaledBitmap(input, maxDim = 512)
        val iconSize = 64
        val scaled = Bitmap.createScaledBitmap(src, iconSize, iconSize, true)
        if (scaled !== src) src.recycle()

        try {
            val pngStream = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.PNG, 100, pngStream)
            val pngBytes = pngStream.toByteArray()

            // Modern Vista+ ICO container wrapping a valid PNG payload
            val buf = ByteBuffer.allocate(6 + 16 + pngBytes.size).order(ByteOrder.LITTLE_ENDIAN)
            buf.putShort(0)             // Reserved
            buf.putShort(1)             // Type: ICO
            buf.putShort(1)             // Image count
            buf.put(iconSize.toByte())  // Width
            buf.put(iconSize.toByte())  // Height
            buf.put(0)                  // Color palette
            buf.put(0)                  // Reserved
            buf.putShort(1)             // Planes
            buf.putShort(32)            // Bits per pixel
            buf.putInt(pngBytes.size)   // Payload size
            buf.putInt(22)              // Offset
            buf.put(pngBytes)

            onProgress(0.8f, "Сохранение ICO...")
            output.writeBytes(buf.array())
        } finally {
            scaled.recycle()
        }
    }

    suspend fun imageToPdf(
        input: File,
        output: File,
        options: ConversionOptions,
        onProgress: (Float, String) -> Unit
    ) {
        onProgress(0.25f, "Формирование страницы PDF...")
        val bmp = decodeScaledBitmap(input, maxDim = 2400)
        coroutineContext.ensureActive()
        try {
            val pdfDoc = PdfDocument()
            val pageW = options.pdfPageSize.widthPt
            val pageH = options.pdfPageSize.heightPt
            val margin = 24f
            val availW = pageW - margin * 2
            val availH = pageH - margin * 2
            val scale = min(availW / bmp.width.toFloat(), availH / bmp.height.toFloat())
            val drawW = bmp.width * scale
            val drawH = bmp.height * scale
            val left = (pageW - drawW) / 2f
            val top = (pageH - drawH) / 2f

            val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, 1).create()
            val page = pdfDoc.startPage(pageInfo)
            val canvas = page.canvas
            canvas.drawColor(Color.WHITE)
            val dest = android.graphics.RectF(left, top, left + drawW, top + drawH)
            canvas.drawBitmap(bmp, null, dest, Paint(Paint.FILTER_BITMAP_FLAG))
            pdfDoc.finishPage(page)

            onProgress(0.75f, "Запись PDF...")
            FileOutputStream(output).use { pdfDoc.writeTo(it) }
            pdfDoc.close()
        } finally {
            bmp.recycle()
        }
    }

    suspend fun imageToSvg(
        input: File,
        output: File,
        onProgress: (Float, String) -> Unit
    ) {
        onProgress(0.3f, "Кодирование в SVG...")
        val bmp = decodeScaledBitmap(input, maxDim = 1600)
        try {
            val stream = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.PNG, 100, stream)
            val b64 = encodeBase64NoWrap(stream.toByteArray())
            val svg = """<?xml version="1.0" encoding="UTF-8"?>
<svg xmlns="http://www.w3.org/2000/svg" width="${bmp.width}" height="${bmp.height}" viewBox="0 0 ${bmp.width} ${bmp.height}">
  <image width="${bmp.width}" height="${bmp.height}" href="data:image/png;base64,$b64" />
</svg>
"""
            output.writeText(svg, Charsets.UTF_8)
        } finally {
            bmp.recycle()
        }
    }

    suspend fun pdfFirstPageToRaster(
        input: File,
        output: File,
        format: String,
        options: ConversionOptions,
        onProgress: (Float, String) -> Unit
    ) {
        onProgress(0.25f, "Рендеринг страницы PDF...")
        val pfd = ParcelFileDescriptor.open(input, ParcelFileDescriptor.MODE_READ_ONLY)
        pfd.use {
            val renderer = PdfRenderer(it)
            renderer.use { r ->
                if (r.pageCount <= 0) throw IllegalStateException("PDF не содержит страниц")
                val page = r.openPage(0)
                page.use { p ->
                    val scale = 2.0f
                    val w = (p.width * scale).toInt().coerceAtLeast(1).coerceAtMost(2400)
                    val h = (p.height * scale).toInt().coerceAtLeast(1).coerceAtMost(3200)
                    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    try {
                        bmp.eraseColor(Color.WHITE)
                        p.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        coroutineContext.ensureActive()
                        onProgress(0.75f, "Сохранение в ${format.uppercase()}...")
                        FileOutputStream(output).use { out ->
                            when (format.lowercase()) {
                                "png" -> bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                                "webp" -> {
                                    val fmt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                        Bitmap.CompressFormat.WEBP_LOSSY
                                    } else {
                                        @Suppress("DEPRECATION")
                                        Bitmap.CompressFormat.WEBP
                                    }
                                    bmp.compress(fmt, options.imageQuality.coerceIn(30, 100), out)
                                }
                                else -> bmp.compress(
                                    Bitmap.CompressFormat.JPEG,
                                    options.imageQuality.coerceIn(30, 100),
                                    out
                                )
                            }
                        }
                    } finally {
                        bmp.recycle()
                    }
                }
            }
        }
    }

    private fun decodeScaledBitmap(file: File, maxDim: Int): Bitmap {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw IllegalStateException("Не удалось прочитать изображение. Проверьте формат файла.")
        }
        var sample = 1
        while (max(bounds.outWidth / sample, bounds.outHeight / sample) > maxDim * 1.5) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeFile(file.absolutePath, opts)
            ?: throw IllegalStateException("Ошибка декодирования изображения")
    }

    private fun toGrayscale(src: Bitmap): Bitmap {
        val result = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        val paint = Paint().apply {
            colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
        }
        canvas.drawBitmap(src, 0f, 0f, paint)
        return result
    }

    private fun flattenAlphaForJpeg(src: Bitmap): Bitmap {
        if (!src.hasAlpha()) return src
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(Color.WHITE)
        canvas.drawBitmap(src, 0f, 0f, null)
        return out
    }
}
