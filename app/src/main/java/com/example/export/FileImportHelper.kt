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

data class ImportedDocBundle(
    val displayName: String,
    val mimeType: String,
    val extension: String,
    val extractedText: String,
    val rawBytes: ByteArray? = null,
    val fontName: String = "",
    val fontSizePt: Long = 0L,
    val lineSpacing: Double = 0.0,
    val marginTopCm: Double = 0.0,
    val marginLeftCm: Double = 0.0,
    val marginRightCm: Double = 0.0,
    val marginBottomCm: Double = 0.0,
    val journalColumns: Long = 0L
) {
    fun formatSpecsSummary(): String {
        val parts = mutableListOf<String>()
        if (fontName.isNotBlank()) {
            parts += if (fontSizePt > 0L) "$fontName ${fontSizePt}pt" else fontName
        }
        if (lineSpacing > 0.0) parts += "Spasi ${"%.2f".format(lineSpacing).trimEnd('0').trimEnd('.')}"
        if (marginTopCm > 0.0 && marginLeftCm > 0.0) {
            parts += "Margin ${"%.1f".format(marginTopCm)}/${"%.1f".format(marginLeftCm)}/${"%.1f".format(marginRightCm)}/${"%.1f".format(marginBottomCm)} cm"
        }
        if (journalColumns >= 2L) parts += "$journalColumns kolom"
        return parts.joinToString(" · ")
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ImportedDocBundle) return false
        return displayName == other.displayName &&
            mimeType == other.mimeType &&
            extension == other.extension &&
            extractedText == other.extractedText &&
            ((rawBytes == null && other.rawBytes == null) ||
                (rawBytes != null && other.rawBytes != null && rawBytes.contentEquals(other.rawBytes))) &&
            fontName == other.fontName &&
            fontSizePt == other.fontSizePt &&
            lineSpacing == other.lineSpacing &&
            marginTopCm == other.marginTopCm &&
            marginLeftCm == other.marginLeftCm &&
            marginRightCm == other.marginRightCm &&
            marginBottomCm == other.marginBottomCm &&
            journalColumns == other.journalColumns
    }

    override fun hashCode(): Int {
        var result = displayName.hashCode()
        result = 31 * result + extension.hashCode()
        result = 31 * result + extractedText.hashCode()
        result = 31 * result + fontName.hashCode()
        result = 31 * result + fontSizePt.hashCode()
        return result
    }
}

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
        val text = if (ext == "docx") extractDocxPlainText(out, maxChars = 4000, preserveLines = false) else out.readText(Charsets.UTF_8).take(4000)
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
            extractDocxPlainText(tmp, maxChars = 4000, preserveLines = false).also { tmp.delete() }
        } else {
            String(bytes, Charsets.UTF_8).take(4000)
        }
    }.getOrDefault("")

    fun readDocumentBundle(context: Context, uri: Uri, maxChars: Int = 24_000): ImportedDocBundle? = runCatching {
        val name = queryDisplayName(context, uri)
        val ext = name.substringAfterLast('.', "txt").lowercase()
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
        when (ext) {
            "docx" -> {
                val tmp = File(context.cacheDir, "bundle_tmp_${System.nanoTime()}.docx")
                try {
                    tmp.writeBytes(bytes)
                    parseDocxBundle(name, tmp, maxChars).copy(rawBytes = bytes)
                } finally {
                    tmp.delete()
                }
            }
            "pdf" -> {
                ImportedDocBundle(
                    displayName = name,
                    mimeType = "application/pdf",
                    extension = "pdf",
                    extractedText = "",
                    rawBytes = if (bytes.size <= 10 * 1024 * 1024) bytes else null
                )
            }
            else -> {
                val mime = context.contentResolver.getType(uri).orEmpty().ifBlank { "text/plain" }
                val text = String(bytes, Charsets.UTF_8).replace("\r\n", "\n").trim().take(maxChars)
                ImportedDocBundle(
                    displayName = name,
                    mimeType = mime,
                    extension = ext,
                    extractedText = text,
                    rawBytes = null
                )
            }
        }
    }.getOrNull()

    private fun parseDocxBundle(name: String, file: File, maxChars: Int): ImportedDocBundle {
        var docXml = ""
        var stylesXml = ""
        runCatching {
            ZipInputStream(file.inputStream()).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    when (entry.name) {
                        "word/document.xml" -> docXml = zis.readBytes().toString(Charsets.UTF_8)
                        "word/styles.xml" -> stylesXml = zis.readBytes().toString(Charsets.UTF_8)
                    }
                    entry = zis.nextEntry
                }
            }
        }

        val text = if (docXml.isNotBlank()) xmlToParagraphText(docXml, maxChars, preserveLines = true) else ""

        // Extract formatting metadata from document.xml & styles.xml
        val pgMarMatch = Regex("""<w:pgMar\b([^>]*)/?>""").find(docXml)
        val pgMarAttrs = pgMarMatch?.groupValues?.get(1).orEmpty()
        fun twipsAttrToCm(attr: String): Double {
            val raw = Regex("""w:$attr="(\d+)"""").find(pgMarAttrs)?.groupValues?.get(1)?.toDoubleOrNull() ?: return 0.0
            return ((raw / 566.929) * 10.0).toInt() / 10.0
        }
        val colsVal = Regex("""<w:cols[^>]*w:num="(\d+)"""").find(docXml)?.groupValues?.get(1)?.toLongOrNull() ?: 0L

        val styleSource = stylesXml.ifBlank { docXml }
        val fontName = Regex("""w:rFonts[^>]*w:ascii="([^"]+)"""").find(styleSource)?.groupValues?.get(1).orEmpty()
            .ifBlank { Regex("""w:rFonts[^>]*w:ascii="([^"]+)"""").find(docXml)?.groupValues?.get(1).orEmpty() }
        val szHalfPt = Regex("""<w:sz\s+w:val="(\d+)"""").find(styleSource)?.groupValues?.get(1)?.toLongOrNull()
            ?: Regex("""<w:sz\s+w:val="(\d+)"""").find(docXml)?.groupValues?.get(1)?.toLongOrNull()
            ?: 0L
        val fontSizePt = if (szHalfPt in 12L..40L) (szHalfPt / 2L) else 0L
        val lineRaw = Regex("""<w:spacing[^>]*w:line="(\d+)"""").find(styleSource)?.groupValues?.get(1)?.toDoubleOrNull()
            ?: Regex("""<w:spacing[^>]*w:line="(\d+)"""").find(docXml)?.groupValues?.get(1)?.toDoubleOrNull()
            ?: 0.0
        val lineSpacing = if (lineRaw in 200.0..600.0) ((lineRaw / 240.0) * 100.0).toInt() / 100.0 else 0.0

        return ImportedDocBundle(
            displayName = name,
            mimeType = "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            extension = "docx",
            extractedText = text,
            rawBytes = null,
            fontName = fontName.trim(),
            fontSizePt = fontSizePt,
            lineSpacing = lineSpacing,
            marginTopCm = twipsAttrToCm("top"),
            marginLeftCm = twipsAttrToCm("left"),
            marginRightCm = twipsAttrToCm("right"),
            marginBottomCm = twipsAttrToCm("bottom"),
            journalColumns = colsVal
        )
    }

    private fun extractDocxPlainText(file: File, maxChars: Int, preserveLines: Boolean): String {
        val sb = StringBuilder()
        runCatching {
            ZipInputStream(file.inputStream()).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (entry.name == "word/document.xml") {
                        val xml = zis.bufferedReader(Charsets.UTF_8).readText()
                        sb.append(xmlToParagraphText(xml, maxChars, preserveLines))
                        break
                    }
                    entry = zis.nextEntry
                }
            }
        }
        return sb.toString()
    }

    private fun xmlToParagraphText(xml: String, maxChars: Int, preserveLines: Boolean): String {
        val raw = xml
            .replace(Regex("</w:tr>"), "\n")
            .replace(Regex("</w:tc>"), " | ")
            .replace(Regex("<w:tab\\s*/>"), "\t")
            .replace(Regex("<w:br[^>]*/?>"), "\n")
            .replace(Regex("</w:p>"), "\n")
            .replace(Regex("<[^>]+>"), "")
        val unescaped = raw
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&apos;", "'")
        return if (preserveLines) {
            unescaped
                .lines()
                .map { it.replace(Regex("[ \\t]+"), " ").trim() }
                .filter { it.isNotBlank() }
                .joinToString("\n")
                .take(maxChars)
        } else {
            unescaped.replace(Regex("\\s+"), " ").trim().take(maxChars)
        }
    }
}
