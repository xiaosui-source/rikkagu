/*
 * 灵犀 Lingxi
 * GNU AGPL v3 — see the repository LICENSE file.
 */
package me.rerere.rikkahub.utils

import android.content.Context
import android.net.Uri
import android.os.Build
import me.rerere.rikkahub.BuildConfig
import org.json.JSONObject
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Local-only, privacy-preserving diagnostics.
 *
 * Deliberately stores event codes and numeric metadata only: no URLs, host names,
 * request/response bodies, prompts, file names, tokens, or device identifiers.
 */
object DiagnosticRecorder {
    private const val DIRECTORY = "diagnostics"
    private const val EVENT_FILE = "events.jsonl"
    private const val MAX_BYTES = 256 * 1024
    @Volatile private var appContext: Context? = null

    fun initialize(context: Context) {
        appContext = context.applicationContext
    }

    @Synchronized
    fun record(
        category: String,
        event: String,
        httpCode: Int? = null,
        durationMs: Long? = null,
    ) {
        val context = appContext ?: return
        runCatching {
            val dir = File(context.filesDir, DIRECTORY).apply { mkdirs() }
            val file = File(dir, EVENT_FILE)
            if (file.exists() && file.length() >= MAX_BYTES) {
                file.delete()
            }
            val entry = JSONObject()
                .put("timestamp", System.currentTimeMillis())
                .put("category", safeCode(category))
                .put("event", safeCode(event))
            httpCode?.let { entry.put("http_code", it) }
            durationMs?.let { entry.put("duration_ms", it.coerceAtLeast(0)) }
            file.appendText(entry.toString() + "\n", Charsets.UTF_8)
        }
    }

    @Synchronized
    fun clear() {
        val context = appContext ?: return
        runCatching { File(context.filesDir, DIRECTORY).deleteRecursively() }
    }

    @Synchronized
    fun export(context: Context, destination: Uri) {
        val app = context.applicationContext
        val dir = File(app.filesDir, DIRECTORY)
        val events = File(dir, EVENT_FILE)
        val metadata = JSONObject()
            .put("app", "Lingxi")
            .put("version", BuildConfig.VERSION_NAME)
            .put("android_api", Build.VERSION.SDK_INT)
            .put("exported_at", System.currentTimeMillis())
            .put("privacy", "No chat content, prompts, request bodies, URLs, tokens, file names or device identifiers are included.")
        app.contentResolver.openOutputStream(destination)?.use { output ->
            ZipOutputStream(output).use { zip ->
                zip.putNextEntry(ZipEntry("diagnostics.json"))
                zip.write(metadata.toString(2).toByteArray(Charsets.UTF_8))
                zip.closeEntry()
                if (events.isFile) {
                    zip.putNextEntry(ZipEntry(EVENT_FILE))
                    events.inputStream().use { input -> input.copyTo(zip) }
                    zip.closeEntry()
                }
            }
        } ?: error("无法创建诊断包文件")
    }

    private fun safeCode(value: String): String =
        value.lowercase().filter { it in 'a'..'z' || it in '0'..'9' || it == '_' || it == '-' }
            .take(48)
            .ifBlank { "unknown" }
}
