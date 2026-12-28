package com.example.engine

import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.Base64
import android.util.Xml
import com.example.data.model.ConversionOptions
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

class DocumentDataEngine {

    // ==================== DOCUMENTS & SUBTITLES ====================

    fun textToPdf(
        input: File,
        output: File,
        options: ConversionOptions,
        stripMarkdown: Boolean,
        onProgress: (Float, String) -> Unit
    ) {
        onProgress(0.25f, "Верстка PDF-страниц...")
        val raw = input.readText(Charsets.UTF_8)
        val text = if (stripMarkdown) stripMarkdownSyntax(raw) else raw
        writePaginatedPdf(text, output, options, onProgress)
    }

    fun htmlToPdf(
        input: File,
        output: File,
        options: ConversionOptions,
        onProgress: (Float, String) -> Unit
    ) {
        onProgress(0.25f, "Извлечение текста HTML...")
        val plain = stripHtmlToText(input.readText(Charsets.UTF_8))
        writePaginatedPdf(plain, output, options, onProgress)
    }

    private fun writePaginatedPdf(
        text: String,
        output: File,
        options: ConversionOptions,
        onProgress: (Float, String) -> Unit
    ) {
        val pdf = PdfDocument()
        val pageW = options.pdfPageSize.widthPt
        val pageH = options.pdfPageSize.heightPt
        val margin = 40f
        val contentW = (pageW - margin * 2).toInt()
        val contentH = (pageH - margin * 2).toInt()

        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111827")
            textSize = 11f
        }
        val safeText = text.ifBlank { " " }
        val layout = StaticLayout.Builder.obtain(safeText, 0, safeText.length, paint, contentW)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(2f, 1.15f)
            .build()

        var lineIdx = 0
        var pageNum = 1
        while (lineIdx < layout.lineCount) {
            val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create()
            val page = pdf.startPage(pageInfo)
            val canvas = page.canvas
            canvas.drawColor(Color.WHITE)

            val startY = layout.getLineTop(lineIdx)
            var endLine = lineIdx
            while (endLine < layout.lineCount && layout.getLineBottom(endLine) - startY <= contentH) {
                endLine++
            }
            if (endLine == lineIdx) endLine++

            canvas.save()
            canvas.translate(margin, margin - startY)
            canvas.clipRect(0f, startY.toFloat(), contentW.toFloat(), layout.getLineBottom(endLine - 1).toFloat())
            layout.draw(canvas)
            canvas.restore()

            pdf.finishPage(page)
            lineIdx = endLine
            pageNum++
            onProgress(0.3f + (lineIdx.toFloat() / layout.lineCount.coerceAtLeast(1)) * 0.6f, "Страница $pageNum...")
        }

        FileOutputStream(output).use { pdf.writeTo(it) }
        pdf.close()
    }

    fun txtToHtml(input: File, output: File, title: String, onProgress: (Float, String) -> Unit) {
        onProgress(0.4f, "Генерация HTML5...")
        val body = input.readLines(Charsets.UTF_8)
            .joinToString("\n") { line ->
                if (line.isBlank()) "<br/>" else "<p>${escapeHtml(line)}</p>"
            }
        output.writeText(wrapDarkHtml(title, body), Charsets.UTF_8)
    }

    fun txtToMd(input: File, output: File, title: String, onProgress: (Float, String) -> Unit) {
        onProgress(0.5f, "Форматирование Markdown...")
        val lines = input.readLines(Charsets.UTF_8)
        val sb = StringBuilder("# ${title.substringBeforeLast('.')}\n\n")
        for (line in lines) {
            sb.appendLine(line)
        }
        output.writeText(sb.toString(), Charsets.UTF_8)
    }

    fun mdToHtml(input: File, output: File, title: String, onProgress: (Float, String) -> Unit) {
        onProgress(0.4f, "Парсинг Markdown...")
        val htmlBody = renderMarkdownToHtml(input.readText(Charsets.UTF_8))
        output.writeText(wrapDarkHtml(title, htmlBody), Charsets.UTF_8)
    }

    fun mdToTxt(input: File, output: File, onProgress: (Float, String) -> Unit) {
        onProgress(0.5f, "Очистка разметки Markdown...")
        output.writeText(stripMarkdownSyntax(input.readText(Charsets.UTF_8)), Charsets.UTF_8)
    }

    fun htmlToTxt(input: File, output: File, onProgress: (Float, String) -> Unit) {
        onProgress(0.5f, "Удаление тегов HTML...")
        output.writeText(stripHtmlToText(input.readText(Charsets.UTF_8)), Charsets.UTF_8)
    }

    fun htmlToMd(input: File, output: File, onProgress: (Float, String) -> Unit) {
        onProgress(0.5f, "Преобразование HTML → Markdown...")
        var s = input.readText(Charsets.UTF_8)
        s = s.replace(Regex("(?is)<(script|style)[^>]*>.*?</\\1>"), "")
        s = s.replace(Regex("(?i)<h1[^>]*>(.*?)</h1>")) { "# ${stripTags(it.groupValues[1])}\n\n" }
        s = s.replace(Regex("(?i)<h2[^>]*>(.*?)</h2>")) { "## ${stripTags(it.groupValues[1])}\n\n" }
        s = s.replace(Regex("(?i)<h3[^>]*>(.*?)</h3>")) { "### ${stripTags(it.groupValues[1])}\n\n" }
        s = s.replace(Regex("(?i)<(strong|b)[^>]*>(.*?)</\\1>")) { "**${stripTags(it.groupValues[2])}**" }
        s = s.replace(Regex("(?i)<(em|i)[^>]*>(.*?)</\\1>")) { "*${stripTags(it.groupValues[2])}*" }
        s = s.replace(Regex("(?i)<code[^>]*>(.*?)</code>")) { "`${stripTags(it.groupValues[1])}`" }
        s = s.replace(Regex("(?i)<a[^>]*href=\"([^\"]+)\"[^>]*>(.*?)</a>")) { "[${stripTags(it.groupValues[2])}](${it.groupValues[1]})" }
        s = s.replace(Regex("(?i)<li[^>]*>(.*?)</li>")) { "- ${stripTags(it.groupValues[1])}\n" }
        s = s.replace(Regex("(?i)<br\\s*/?>"), "\n")
        s = s.replace(Regex("(?i)</p>"), "\n\n")
        output.writeText(unescapeHtml(stripTags(s)).trim(), Charsets.UTF_8)
    }

    fun srtToVtt(input: File, output: File, onProgress: (Float, String) -> Unit) {
        onProgress(0.5f, "Конвертация субтитров в WebVTT...")
        val srt = input.readText(Charsets.UTF_8).replace("\r\n", "\n").removePrefix("\uFEFF")
        val timeRegex = Regex("(\\d{2}:\\d{2}:\\d{2}),(\\d{3})\\s*-->\\s*(\\d{2}:\\d{2}:\\d{2}),(\\d{3})")
        val vttBody = timeRegex.replace(srt) { m ->
            "${m.groupValues[1]}.${m.groupValues[2]} --> ${m.groupValues[3]}.${m.groupValues[4]}"
        }
        output.writeText("WEBVTT\n\n$vttBody", Charsets.UTF_8)
    }

    fun vttToSrt(input: File, output: File, onProgress: (Float, String) -> Unit) {
        onProgress(0.5f, "Конвертация субтитров в SRT...")
        val vtt = input.readText(Charsets.UTF_8).replace("\r\n", "\n").removePrefix("\uFEFF")
            .replace(Regex("^WEBVTT.*?\n\n", RegexOption.DOT_MATCHES_ALL), "")
        val blocks = vtt.trim().split(Regex("\n{2,}"))
        val timeRegex = Regex("(\\d{2}:\\d{2}:\\d{2})\\.(\\d{3})\\s*-->\\s*(\\d{2}:\\d{2}:\\d{2})\\.(\\d{3})")
        val out = StringBuilder()
        var idx = 1
        for (block in blocks) {
            if (block.isBlank()) continue
            val converted = timeRegex.replace(block) { m ->
                "${m.groupValues[1]},${m.groupValues[2]} --> ${m.groupValues[3]},${m.groupValues[4]}"
            }
            out.appendLine(idx++)
            out.appendLine(converted.trim())
            out.appendLine()
        }
        output.writeText(out.toString(), Charsets.UTF_8)
    }

    // ==================== DATA & CODE ====================

    fun jsonPretty(input: File, output: File, onProgress: (Float, String) -> Unit) {
        onProgress(0.5f, "Форматирование JSON...")
        val parsed = JSONTokener(input.readText(Charsets.UTF_8)).nextValue()
        val pretty = when (parsed) {
            is JSONObject -> parsed.toString(2)
            is JSONArray -> parsed.toString(2)
            else -> throw IllegalStateException("Файл не является корректным JSON")
        }
        output.writeText(pretty, Charsets.UTF_8)
    }

    fun jsonToCsv(input: File, output: File, onProgress: (Float, String) -> Unit) {
        onProgress(0.4f, "Преобразование JSON → CSV...")
        val raw = input.readText(Charsets.UTF_8)
        val parsed = JSONTokener(raw).nextValue()
        val arr = when (parsed) {
            is JSONArray -> parsed
            is JSONObject -> JSONArray().put(parsed)
            else -> throw IllegalStateException("Ожидается JSON-массив или объект")
        }
        val headers = linkedSetOf<String>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            obj.keys().forEach { headers.add(it) }
        }
        if (headers.isEmpty()) throw IllegalStateException("JSON не содержит полей для таблицы CSV")

        val sb = StringBuilder()
        sb.appendLine(headers.joinToString(",") { csvEscape(it) })
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            sb.appendLine(headers.joinToString(",") { k -> csvEscape(obj.opt(k)?.toString().orEmpty()) })
        }
        output.writeText(sb.toString(), Charsets.UTF_8)
    }

    fun jsonToXml(input: File, output: File, onProgress: (Float, String) -> Unit) {
        onProgress(0.4f, "Генерация XML...")
        val parsed = JSONTokener(input.readText(Charsets.UTF_8)).nextValue()
        val sb = StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
        sb.append(jsonValueToXml("root", parsed, 0))
        output.writeText(sb.toString(), Charsets.UTF_8)
    }

    fun jsonToYaml(input: File, output: File, onProgress: (Float, String) -> Unit) {
        onProgress(0.4f, "Генерация YAML...")
        val parsed = JSONTokener(input.readText(Charsets.UTF_8)).nextValue()
        output.writeText(jsonValueToYaml(parsed, 0), Charsets.UTF_8)
    }

    fun csvToJson(input: File, output: File, onProgress: (Float, String) -> Unit) {
        onProgress(0.4f, "Парсинг CSV → JSON...")
        val rows = parseCsv(input.readText(Charsets.UTF_8))
        if (rows.isEmpty()) throw IllegalStateException("CSV-файл пуст")
        val headers = rows.first()
        val arr = JSONArray()
        for (r in 1 until rows.size) {
            val row = rows[r]
            val obj = JSONObject()
            for (c in headers.indices) {
                obj.put(headers[c].ifBlank { "col_$c" }, row.getOrElse(c) { "" })
            }
            arr.put(obj)
        }
        output.writeText(arr.toString(2), Charsets.UTF_8)
    }

    fun csvToXml(input: File, output: File, onProgress: (Float, String) -> Unit) {
        onProgress(0.4f, "Парсинг CSV → XML...")
        val rows = parseCsv(input.readText(Charsets.UTF_8))
        if (rows.isEmpty()) throw IllegalStateException("CSV-файл пуст")
        val headers = rows.first().map { sanitizeXmlTag(it) }
        val sb = StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<rows>\n")
        for (r in 1 until rows.size) {
            sb.appendLine("  <row>")
            for (c in headers.indices) {
                val tag = headers[c]
                val valStr = escapeHtml(rows[r].getOrElse(c) { "" })
                sb.appendLine("    <$tag>$valStr</$tag>")
            }
            sb.appendLine("  </row>")
        }
        sb.appendLine("</rows>")
        output.writeText(sb.toString(), Charsets.UTF_8)
    }

    fun csvToTsv(input: File, output: File, onProgress: (Float, String) -> Unit) {
        onProgress(0.4f, "Конвертация CSV → TSV...")
        val rows = parseCsv(input.readText(Charsets.UTF_8))
        val out = rows.joinToString("\n") { row ->
            row.joinToString("\t") { it.replace("\t", " ").replace("\n", " ") }
        }
        output.writeText(out, Charsets.UTF_8)
    }

    fun csvToHtml(input: File, output: File, title: String, onProgress: (Float, String) -> Unit) {
        onProgress(0.4f, "Создание HTML-таблицы...")
        val rows = parseCsv(input.readText(Charsets.UTF_8))
        if (rows.isEmpty()) throw IllegalStateException("CSV-файл пуст")
        val sb = StringBuilder("<table><thead><tr>")
        rows.first().forEach { sb.append("<th>${escapeHtml(it)}</th>") }
        sb.append("</tr></thead><tbody>")
        for (r in 1 until rows.size) {
            sb.append("<tr>")
            rows[r].forEach { sb.append("<td>${escapeHtml(it)}</td>") }
            sb.append("</tr>")
        }
        sb.append("</tbody></table>")
        output.writeText(wrapDarkHtml(title, sb.toString()), Charsets.UTF_8)
    }

    fun xmlToJson(input: File, output: File, onProgress: (Float, String) -> Unit) {
        onProgress(0.4f, "Разбор XML через XmlPullParser...")
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        input.inputStream().use { inp ->
            parser.setInput(inp, "UTF-8")
            val root = JSONObject()
            val stack = ArrayDeque<Pair<String, JSONObject>>()
            var textBuf = StringBuilder()
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> {
                        val node = JSONObject()
                        for (i in 0 until parser.attributeCount) {
                            node.put("@${parser.getAttributeName(i)}", parser.getAttributeValue(i))
                        }
                        stack.addLast(parser.name to node)
                        textBuf = StringBuilder()
                    }
                    XmlPullParser.TEXT -> textBuf.append(parser.text)
                    XmlPullParser.END_TAG -> {
                        val (tag, node) = stack.removeLast()
                        val txt = textBuf.toString().trim()
                        if (txt.isNotEmpty()) {
                            if (node.length() == 0) {
                                val parent = stack.lastOrNull()?.second ?: root
                                appendJsonChild(parent, tag, txt)
                                textBuf = StringBuilder()
                                event = parser.next()
                                continue
                            } else {
                                node.put("#text", txt)
                            }
                        }
                        val parent = stack.lastOrNull()?.second ?: root
                        appendJsonChild(parent, tag, node)
                        textBuf = StringBuilder()
                    }
                }
                event = parser.next()
            }
            output.writeText(root.toString(2), Charsets.UTF_8)
        }
    }

    fun fileToBase64(input: File, output: File, onProgress: (Float, String) -> Unit) {
        onProgress(0.4f, "Кодирование Base64...")
        val bytes = input.readBytes()
        output.writeText(Base64.encodeToString(bytes, Base64.DEFAULT), Charsets.UTF_8)
    }

    fun base64ToBinary(input: File, output: File, onProgress: (Float, String) -> Unit) {
        onProgress(0.4f, "Декодирование Base64...")
        val cleaned = input.readText(Charsets.UTF_8).substringAfter("base64,").trim()
        val decoded = try {
            Base64.decode(cleaned, Base64.DEFAULT)
        } catch (e: IllegalArgumentException) {
            throw IllegalStateException("Файл не содержит валидную строку Base64")
        }
        output.writeBytes(decoded)
    }

    fun fileToChecksums(input: File, output: File, displayName: String, onProgress: (Float, String) -> Unit) {
        onProgress(0.3f, "Вычисление SHA-256 и MD5...")
        val sha256 = MessageDigest.getInstance("SHA-256")
        val sha1 = MessageDigest.getInstance("SHA-1")
        val md5 = MessageDigest.getInstance("MD5")
        val buf = ByteArray(32 * 1024)
        input.inputStream().use { inp ->
            while (true) {
                val read = inp.read(buf)
                if (read <= 0) break
                sha256.update(buf, 0, read)
                sha1.update(buf, 0, read)
                md5.update(buf, 0, read)
            }
        }
        val report = """Отчёт контрольных сумм (ФорматПро)
Файл: $displayName
Размер: ${input.length()} байт

SHA-256: ${sha256.digest().toHex()}
SHA-1:   ${sha1.digest().toHex()}
MD5:     ${md5.digest().toHex()}
"""
        output.writeText(report, Charsets.UTF_8)
    }

    // ==================== HELPERS ====================

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private fun appendJsonChild(parent: JSONObject, key: String, value: Any) {
        if (!parent.has(key)) {
            parent.put(key, value)
        } else {
            val existing = parent.get(key)
            if (existing is JSONArray) {
                existing.put(value)
            } else {
                parent.put(key, JSONArray().put(existing).put(value))
            }
        }
    }

    private fun jsonValueToXml(tag: String, value: Any?, indent: Int): String {
        val pad = "  ".repeat(indent)
        val safeTag = sanitizeXmlTag(tag)
        return when (value) {
            is JSONObject -> {
                val sb = StringBuilder("$pad<$safeTag>\n")
                value.keys().forEach { k -> sb.append(jsonValueToXml(k, value.opt(k), indent + 1)) }
                sb.append("$pad</$safeTag>\n").toString()
            }
            is JSONArray -> {
                val sb = StringBuilder()
                for (i in 0 until value.length()) {
                    sb.append(jsonValueToXml(safeTag, value.opt(i), indent))
                }
                sb.toString()
            }
            else -> "$pad<$safeTag>${escapeHtml(value?.toString().orEmpty())}</$safeTag>\n"
        }
    }

    private fun jsonValueToYaml(value: Any?, indent: Int): String {
        val pad = "  ".repeat(indent)
        return when (value) {
            is JSONObject -> buildString {
                value.keys().forEach { k ->
                    val v = value.opt(k)
                    if (v is JSONObject || v is JSONArray) {
                        appendLine("$pad$k:")
                        append(jsonValueToYaml(v, indent + 1))
                    } else {
                        appendLine("$pad$k: ${yamlScalar(v)}")
                    }
                }
            }
            is JSONArray -> buildString {
                for (i in 0 until value.length()) {
                    val v = value.opt(i)
                    if (v is JSONObject || v is JSONArray) {
                        appendLine("$pad-")
                        append(jsonValueToYaml(v, indent + 1))
                    } else {
                        appendLine("$pad- ${yamlScalar(v)}")
                    }
                }
            }
            else -> "$pad${yamlScalar(value)}\n"
        }
    }

    private fun yamlScalar(v: Any?): String {
        if (v == null || v === JSONObject.NULL) return "null"
        if (v is Number || v is Boolean) return v.toString()
        val s = v.toString()
        return if (s.any { it in ":{}[],&*#?|-<>=!%@`\"\n" } || s.isEmpty()) {
            "\"${s.replace("\\", "\\\\").replace("\"", "\\\"")}\""
        } else s
    }

    private fun parseCsv(input: String): List<List<String>> {
        val text = input.removePrefix("\uFEFF")
        val delimiter = if (text.lineSequence().firstOrNull()?.count { it == ';' } ?: 0 >
            text.lineSequence().firstOrNull()?.count { it == ',' } ?: 0
        ) ';' else ','

        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < text.length) {
            val c = text[i]
            when {
                c == '"' -> {
                    if (inQuotes && i + 1 < text.length && text[i + 1] == '"') {
                        field.append('"'); i++
                    } else inQuotes = !inQuotes
                }
                c == delimiter && !inQuotes -> {
                    currentRow.add(field.toString()); field.clear()
                }
                (c == '\n' || c == '\r') && !inQuotes -> {
                    if (c == '\r' && i + 1 < text.length && text[i + 1] == '\n') i++
                    currentRow.add(field.toString()); field.clear()
                    if (currentRow.any { it.isNotEmpty() }) rows.add(currentRow.toList())
                    currentRow.clear()
                }
                else -> field.append(c)
            }
            i++
        }
        if (field.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(field.toString())
            if (currentRow.any { it.isNotEmpty() }) rows.add(currentRow.toList())
        }
        return rows
    }

    private fun csvEscape(s: String): String {
        return if (s.contains(',') || s.contains('"') || s.contains('\n')) {
            "\"${s.replace("\"", "\"\"")}\""
        } else s
    }

    private fun sanitizeXmlTag(name: String): String {
        val cleaned = name.replace(Regex("[^a-zA-Z0-9_-]"), "_").trim('_')
        return if (cleaned.isEmpty() || cleaned.first().isDigit()) "item_$cleaned" else cleaned
    }

    private fun renderMarkdownToHtml(md: String): String {
        val sb = StringBuilder()
        var inCode = false
        for (rawLine in md.lines()) {
            val line = rawLine.trimEnd()
            if (line.startsWith("```")) {
                inCode = !inCode
                sb.append(if (inCode) "<pre><code>" else "</code></pre>\n")
                continue
            }
            if (inCode) {
                sb.appendLine(escapeHtml(line))
                continue
            }
            when {
                line.startsWith("### ") -> sb.appendLine("<h3>${inlineMd(line.drop(4))}</h3>")
                line.startsWith("## ") -> sb.appendLine("<h2>${inlineMd(line.drop(3))}</h2>")
                line.startsWith("# ") -> sb.appendLine("<h1>${inlineMd(line.drop(2))}</h1>")
                line.startsWith("> ") -> sb.appendLine("<blockquote>${inlineMd(line.drop(2))}</blockquote>")
                line.startsWith("- ") || line.startsWith("* ") -> sb.appendLine("<li>${inlineMd(line.drop(2))}</li>")
                line.isBlank() -> sb.appendLine("<br/>")
                else -> sb.appendLine("<p>${inlineMd(line)}</p>")
            }
        }
        return sb.toString()
    }

    private fun inlineMd(text: String): String {
        var s = escapeHtml(text)
        s = s.replace(Regex("`([^`]+)`")) { "<code>${it.groupValues[1]}</code>" }
        s = s.replace(Regex("\\*\\*([^*]+)\\*\\*")) { "<strong>${it.groupValues[1]}</strong>" }
        s = s.replace(Regex("\\*([^*]+)\\*")) { "<em>${it.groupValues[1]}</em>" }
        s = s.replace(Regex("\\[([^\\]]+)]\\(([^)]+)\\)")) { "<a href=\"${it.groupValues[2]}\">${it.groupValues[1]}</a>" }
        return s
    }

    private fun stripMarkdownSyntax(md: String): String {
        return md.lines().joinToString("\n") { line ->
            line.replace(Regex("^#{1,6}\\s+"), "")
                .replace(Regex("^[-*]\\s+"), "• ")
                .replace(Regex("\\*\\*([^*]+)\\*\\*"), "$1")
                .replace(Regex("\\*([^*]+)\\*"), "$1")
                .replace(Regex("`([^`]+)`"), "$1")
                .replace(Regex("\\[([^\\]]+)]\\([^)]+\\)"), "$1")
        }
    }

    private fun stripHtmlToText(html: String): String {
        val noScripts = html.replace(Regex("(?is)<(script|style)[^>]*>.*?</\\1>"), "")
        val withBreaks = noScripts
            .replace(Regex("(?i)<br\\s*/?>"), "\n")
            .replace(Regex("(?i)</(p|div|li|h[1-6]|tr)>"), "\n")
        return unescapeHtml(stripTags(withBreaks)).trim()
    }

    private fun stripTags(s: String): String = s.replace(Regex("<[^>]+>"), "")

    private fun escapeHtml(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")

    private fun unescapeHtml(s: String): String = s
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&nbsp;", " ")

    private fun wrapDarkHtml(title: String, body: String): String = """<!DOCTYPE html>
<html lang="ru">
<head>
<meta charset="UTF-8"/>
<meta name="viewport" content="width=device-width,initial-scale=1"/>
<title>${escapeHtml(title)}</title>
<style>
body{background:#0a0e17;color:#e5e7eb;font-family:system-ui,-apple-system,sans-serif;max-width:860px;margin:2rem auto;padding:0 1.25rem;line-height:1.6}
h1,h2,h3{color:#22d3ee}
code,pre{background:#182235;border-radius:8px;padding:0.15rem 0.4rem}
pre{padding:1rem;overflow:auto}
table{border-collapse:collapse;width:100%}
th,td{border:1px solid #283650;padding:0.5rem 0.75rem;text-align:left}
th{background:#182235;color:#22d3ee}
blockquote{border-left:3px solid #a78bfa;margin:0;padding-left:1rem;color:#cbd5e1}
a{color:#22d3ee}
</style>
</head>
<body>
$body
</body>
</html>"""
}
