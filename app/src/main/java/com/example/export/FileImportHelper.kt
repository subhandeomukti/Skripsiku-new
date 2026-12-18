package com.example.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipInputStream

data class ImportedTemplateResult(
    val displayName: String,
    val localPath: String,
    val extractedText: String
)

object FileImportHelper {

    fun queryDisplayName(context: Context, uri: Uri): String {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) return c.getString(idx).orEmpty()
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/').orEmpty().ifBlank { "berkas" }
    }

    fun copyLogoToInternal(context: Context, uri: Uri, key: String): String? = runCatching {
        val dir = File(context.filesDir, "logos").apply { mkdirs() }
        val safeKey = key.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val out = File(dir, "logo_$safeKey.png")
        context.contentResolver.openInputStream(uri)?.use { input ->
            val bmp = BitmapFactory.decodeStream(input) ?: return null
            FileOutputStream(out).use { fos ->
                bmp.compress(Bitmap.CompressFormat.PNG, 95, fos)
            }
        } ?: return null
        out.absolutePath
    }.getOrNull()

    fun copyTemplateAndExtractText(context: Context, uri: Uri, key: String): ImportedTemplateResult? = runCatching {
        val name = queryDisplayName(context, uri)
        val ext = name.substringAfterLast('.', "txt").lowercase()
        val dir = File(context.filesDir, "templates").apply { mkdirs() }
        val safeKey = key.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val out = File(dir, "tpl_$safeKey.$ext")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(out).use { fos -> input.copyTo(fos) }
        } ?: return null
        val text = if (ext == "docx") extractDocxPlainText(out) else out.readText(Charsets.UTF_8).take(4000)
        ImportedTemplateResult(name, out.absolutePath, text)
    }.getOrNull()

    fun decodeCoverBitmap(context: Context, uri: Uri): Bitmap? = runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input)
        }
    }.getOrNull()

    fun extractTextFromCoverUri(context: Context, uri: Uri): String = runCatching {
        val name = queryDisplayName(context, uri).lowercase()
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return ""
        if (name.endsWith(".docx")) {
            val tmp = File(context.cacheDir, "cover_tmp.docx").apply { writeBytes(bytes) }
            extractDocxPlainText(tmp).also { tmp.delete() }
        } else {
            String(bytes, Charsets.UTF_8).take(4000)
        }
    }.getOrDefault("")

    private fun extractDocxPlainText(file: File): String {
        val sb = StringBuilder()
        runCatching {
            ZipInputStream(file.inputStream()).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (entry.name == "word/document.xml") {
                        val xml = zis.bufferedReader(Charsets.UTF_8).readText()
                        val text = xml
                            .replace(Regex("</w:p>"), "\n")
                            .replace(Regex("<[^>]+>"), " ")
                            .replace(Regex("\\s+"), " ")
                            .trim()
                        sb.append(text.take(4000))
                        break
                    }
                    entry = zis.nextEntry
                }
            }
        }
        return sb.toString()
    }
}
