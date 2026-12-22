/*
 * 灵犀 Lingxi
 * 衍生自 Lingxi (https://github.com/xiaosui-source/rikkagu)，原作者 xiaosui-source
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package me.rerere.rikkahub.data.ai.transformers

import android.net.Uri
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessagePart
import me.rerere.document.DocxParser
import me.rerere.document.EpubParser
import me.rerere.document.PdfParser
import me.rerere.document.PptxParser
import org.jsoup.Jsoup
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.File
import java.util.zip.ZipFile

/**
 * Universal attachment-to-text bridge for models that cannot consume a file natively.
 *
 * No application can guarantee semantic decoding of every proprietary/encrypted format.
 * This transformer detects common formats by extension/MIME/signature, extracts textual
 * payloads where possible, and always reports unsupported/binary formats explicitly.
 */
object DocumentAsPromptTransformer : InputMessageTransformer {
    private const val MAX_TEXT_CHARS = 180_000
    private const val MAX_ARCHIVE_ENTRIES = 250
    private const val MAX_ENTRY_BYTES = 8 * 1024 * 1024

    override suspend fun transform(
        ctx: TransformerContext,
        messages: List<UIMessage>,
    ): List<UIMessage> = withContext(Dispatchers.IO) {
        messages.map { message ->
            val documents = message.parts.filterIsInstance<UIMessagePart.Document>()
            if (documents.isEmpty()) return@map message
            val prompts = documents.map { document ->
                val content = readDocumentContent(ctx.context, document)
                """
                    ## 用户上传的文件：${document.fileName}
                    文件类型：${document.mime}
                    以下是自动解析结果；若内容不完整，请明确告知用户，不要猜测缺失内容。
                    <file_content>
                    $content
                    </file_content>
                """.trimIndent()
            }
            message.copy(parts = prompts.map { UIMessagePart.Text(it) } + message.parts)
        }
    }

    private fun readDocumentContent(context: android.content.Context, document: UIMessagePart.Document): String {
        val uri = runCatching { document.url.toUri() }.getOrNull()
            ?: return "[无法解析：文件地址无效]"
        val file = materialize(context, uri, document.fileName)
            ?: return "[无法读取文件：无法打开附件流]"
        return try {
            val name = document.fileName.lowercase()
            val mime = document.mime.lowercase()
            val ext = name.substringAfterLast('.', "")
            val parsed = when {
                mime == "application/pdf" || ext == "pdf" -> PdfParser.parserPdf(file)
                mime == "application/vnd.openxmlformats-officedocument.wordprocessingml.document" || ext == "docx" -> DocxParser.parse(file)
                mime == "application/vnd.openxmlformats-officedocument.presentationml.presentation" || ext == "pptx" -> PptxParser.parse(file)
                mime == "application/epub+zip" || ext == "epub" -> EpubParser.parse(file)
                ext in setOf("html", "htm", "xhtml") || mime.contains("html") ->
                    Jsoup.parse(file, "UTF-8").wholeText()
                ext == "rtf" || mime == "application/rtf" || mime == "text/rtf" ->
                    decodeText(file).replace(Regex("\\\\'[0-9a-fA-F]{2}"), " ")
                        .replace(Regex("\\\\\\[a-zA-Z]+-?\\d* ?"), " ")
                        .replace(Regex("[{}]"), " ")
                ext in setOf("xlsx", "xlsm", "ods", "odt", "odp", "pptm", "docm") ->
                    extractOfficeArchive(file)
                ext in setOf("zip", "jar", "apk", "aar", "cbz", "epub") ->
                    extractArchive(file)
                isTextLike(ext, mime, file) -> decodeText(file)
                else -> describeBinary(file, mime, ext)
            }
            parsed.ifBlank { "[文件已读取，但未提取到可识别的文本内容；可能是扫描件、纯媒体或二进制格式。]" }
                .take(MAX_TEXT_CHARS)
                .let { if (it.length >= MAX_TEXT_CHARS) "$it\n[内容过长，已截断]" else it }
        } catch (e: Exception) {
            "[文件解析失败：${e.javaClass.simpleName}: ${e.message ?: "未知错误"}]"
        } finally {
            if (file.parentFile == context.cacheDir) file.delete()
        }
    }

    private fun materialize(context: android.content.Context, uri: Uri, name: String): File? = runCatching {
        
        val suffix = name.substringAfterLast('.', "bin").take(12).let { ".$it" }
        val target = File.createTempFile("attachment_", suffix, context.cacheDir)
        val input = if (uri.scheme == "file") File(requireNotNull(uri.path)).inputStream() else context.contentResolver.openInputStream(uri)
        input?.use { source -> target.outputStream().use { output -> source.copyTo(output) } } ?: return@runCatching null
        target
    }.getOrNull()

    private fun isTextLike(ext: String, mime: String, file: File): Boolean {
        if (mime.startsWith("text/") || mime.contains("json") || mime.contains("xml") ||
            mime.contains("yaml") || mime.contains("javascript") || mime.contains("sql")) return true
        if (ext in setOf(
                "txt", "md", "markdown", "csv", "tsv", "json", "jsonl", "xml", "yaml", "yml",
                "toml", "ini", "conf", "cfg", "log", "sql", "js", "ts", "jsx", "tsx", "html",
                "css", "scss", "less", "java", "kt", "kts", "py", "rb", "go", "rs", "c", "h",
                "cpp", "hpp", "cs", "php", "sh", "bash", "zsh", "bat", "ps1", " gradle",
                "properties", "env", "diff", "patch", "tex", "bib", "srt", "vtt", "ass", "lrc"
            )) return true
        val sample = file.inputStream().use { it.readBounded(4096) }
        return sample.isNotEmpty() && sample.none { it == 0.toByte() } &&
            sample.count { (it.toInt() and 0xff) < 9 || ((it.toInt() and 0xff) in 14..31) } < sample.size / 20
    }

    private fun java.io.InputStream.readBounded(limit: Int): ByteArray {
        val output = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (output.size() < limit) {
            val count = read(buffer, 0, minOf(buffer.size, limit - output.size()))
            if (count <= 0) break
            output.write(buffer, 0, count)
        }
        return output.toByteArray()
    }

    private fun decodeText(file: File): String {
        val bytes = file.inputStream().use { it.readBounded(MAX_ENTRY_BYTES) }
        val charset = when {
            bytes.size >= 3 && bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() -> Charsets.UTF_8
            bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte() -> Charsets.UTF_16LE
            bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte() -> Charsets.UTF_16BE
            else -> Charsets.UTF_8
        }
        return String(bytes, charset).removePrefix("\uFEFF")
    }

    private fun extractOfficeArchive(file: File): String = ZipFile(file).use { zip ->
        val entries = zip.entries().toList()
        val preferred = entries.filter { entry ->
            val n = entry.name.lowercase()
            !entry.isDirectory && (
                n == "xl/sharedstrings.xml" || n.matches(Regex("xl/worksheets/sheet\\d+\\.xml")) ||
                n == "content.xml" || n.matches(Regex("ppt/slides/slide\\d+\\.xml")) ||
                n == "word/document.xml" || n.endsWith(".xml")
            )
        }.take(MAX_ARCHIVE_ENTRIES)
        preferred.joinToString("\n\n") { entry ->
            val text = zip.getInputStream(entry).use { stream ->
                val bytes = stream.readNBytes(MAX_ENTRY_BYTES)
                xmlText(bytes)
            }
            if (text.isBlank()) "" else "### ${entry.name}\n$text"
        }
    }

    private fun extractArchive(file: File): String = ZipFile(file).use { zip ->
        val entries = zip.entries().toList().take(MAX_ARCHIVE_ENTRIES)
        buildString {
            appendLine("压缩包文件清单（最多显示 $MAX_ARCHIVE_ENTRIES 项）：")
            entries.forEach { appendLine("- ${it.name} (${it.size} bytes)") }
            entries.filter { !it.isDirectory && isTextArchiveEntry(it.name) }.forEach { entry ->
                if (entry.size in 0..MAX_ENTRY_BYTES.toLong()) {
                    val content = zip.getInputStream(entry).use { String(it.readNBytes(MAX_ENTRY_BYTES), Charsets.UTF_8) }
                    appendLine("\n### ${entry.name}\n$content")
                }
            }
        }
    }

    private fun isTextArchiveEntry(name: String): Boolean =
        name.substringAfterLast('.', "").lowercase() in setOf(
            "txt", "md", "csv", "json", "xml", "html", "htm", "yaml", "yml", "ini", "properties",
            "js", "ts", "css", "kt", "java", "py", "sql", "srt", "vtt"
        )

    private fun xmlText(bytes: ByteArray): String = runCatching {
        val parser = XmlPullParserFactory.newInstance().newPullParser()
        parser.setInput(bytes.inputStream(), "UTF-8")
        val out = StringBuilder()
        while (parser.eventType != XmlPullParser.END_DOCUMENT) {
            if (parser.eventType == XmlPullParser.TEXT) {
                val value = parser.text?.trim().orEmpty()
                if (value.isNotBlank()) out.appendLine(value)
            }
            parser.next()
        }
        out.toString()
    }.getOrElse { String(bytes, Charsets.UTF_8).replace(Regex("<[^>]+>"), " ") }

    private fun describeBinary(file: File, mime: String, ext: String): String {
        val header = file.inputStream().use { it.readNBytes(16) }
            .joinToString(" ") { "%02X".format(it) }
        return """
            [暂不支持该文件的语义解析]
            文件扩展名：${ext.ifBlank { "未知" }}
            MIME：${mime.ifBlank { "未知" }}
            文件大小：${file.length()} bytes
            文件头：$header
            这是二进制或专有格式。当前已识别文件本身，但未能可靠提取其语义内容；请勿根据文件名猜测内容。
        """.trimIndent()
    }
}
