package com.example.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import com.example.data.ai.ExtractedTemplateStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.StringReader
import java.util.zip.ZipInputStream

data class ImportedTemplateResult(
    val fileName: String,
    val savedTemplatePath: String?,
    val extractedText: String,
    val style: ExtractedTemplateStyle
)

object FileImportHelper {

    fun queryDisplayName(context: Context, uri: Uri): String {
        var name = "dokumen"
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) {
                name = cursor.getString(idx) ?: name
            }
        }
        return name
    }

    suspend fun saveCampusLogo(context: Context, uri: Uri, docKey: String): String? = withContext(Dispatchers.IO) {
        try {
            val bitmap = decodeScaledBitmap(context, uri, 600) ?: return@withContext null
            val dir = File(context.filesDir, "logos").apply { mkdirs() }
            val outFile = File(dir, "logo_${docKey}_${System.currentTimeMillis()}.png")
            FileOutputStream(outFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
            }
            outFile.absolutePath
        } catch (e: Exception) {
            Log.e("FileImportHelper", "Failed saving logo", e)
            null
        }
    }

    suspend fun decodeCoverVisualOrText(
        context: Context,
        uri: Uri
    ): Pair<String, Bitmap?> = withContext(Dispatchers.IO) {
        val name = queryDisplayName(context, uri).lowercase()
        val mime = context.contentResolver.getType(uri).orEmpty().lowercase()

        when {
            mime.startsWith("image/") || name.endsWith(".png") || name.endsWith(".jpg") || name.endsWith(".jpeg") || name.endsWith(".webp") -> {
                "" to decodeScaledBitmap(context, uri, 1280)
            }
            mime == "application/pdf" || name.endsWith(".pdf") -> {
                "" to renderFirstPdfPage(context, uri)
            }
            name.endsWith(".docx") || mime.contains("wordprocessingml") -> {
                extractDocxPlainText(context, uri) to null
            }
            else -> {
                val txt = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                txt.take(8000) to null
            }
        }
    }

    suspend fun importTemplateFile(
        context: Context,
        uri: Uri,
        templateKey: String
    ): ImportedTemplateResult = withContext(Dispatchers.IO) {
        val fileName = queryDisplayName(context, uri)
        val lower = fileName.lowercase()
        val dir = File(context.filesDir, "templates").apply { mkdirs() }

        if (lower.endsWith(".docx")) {
            val dest = File(dir, "tpl_${templateKey}.docx")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { output -> input.copyTo(output) }
            }
            val style = inspectDocxTemplateStyle(dest)
            val text = extractDocxPlainTextFromFile(dest)
            ImportedTemplateResult(
                fileName = fileName,
                savedTemplatePath = dest.absolutePath,
                extractedText = text,
                style = style
            )
        } else {
            val (text, _) = decodeCoverVisualOrText(context, uri)
            ImportedTemplateResult(
                fileName = fileName,
                savedTemplatePath = null,
                extractedText = text,
                style = ExtractedTemplateStyle()
            )
        }
    }

    fun getStoredTemplateFile(context: Context, templateKey: String): File? {
        val f = File(File(context.filesDir, "templates"), "tpl_${templateKey}.docx")
        return if (f.exists() && f.length() > 0) f else null
    }

    private fun decodeScaledBitmap(context: Context, uri: Uri, maxDim: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val largest = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
        var sample = 1
        while (largest / sample > maxDim) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
    }

    private fun renderFirstPdfPage(context: Context, uri: Uri): Bitmap? {
        return try {
            val pfd = context.contentResolver.openFileDescriptor(uri, "r") ?: return null
            pfd.use { fd ->
                PdfRenderer(fd).use { renderer ->
                    if (renderer.pageCount <= 0) return null
                    renderer.openPage(0).use { page ->
                        val bmp = Bitmap.createBitmap(
                            (page.width * 2).coerceAtMost(1400),
                            (page.height * 2).coerceAtMost(2000),
                            Bitmap.Config.ARGB_8888
                        )
                        bmp.eraseColor(android.graphics.Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bmp
                    }
                }
            }
        } catch (e: Exception) {
            Log.w("FileImportHelper", "PDF render fallback: ${e.message}")
            null
        }
    }

    private fun extractDocxPlainText(context: Context, uri: Uri): String {
        val temp = File(context.cacheDir, "tmp_cover_${System.currentTimeMillis()}.docx")
        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(temp).use { output -> input.copyTo(output) }
            }
            extractDocxPlainTextFromFile(temp)
        } catch (e: Exception) {
            Log.w("FileImportHelper", "Docx read error: ${e.message}")
            ""
        } finally {
            temp.delete()
        }
    }

    private fun extractDocxPlainTextFromFile(file: File): String {
        val sb = StringBuilder()
        try {
            ZipInputStream(file.inputStream()).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (entry.name == "word/document.xml") {
                        val xml = zis.readBytes().toString(Charsets.UTF_8)
                        val factory = XmlPullParserFactory.newInstance()
                        val parser = factory.newPullParser()
                        parser.setInput(StringReader(xml))
                        var event = parser.eventType
                        while (event != XmlPullParser.END_DOCUMENT) {
                            when (event) {
                                XmlPullParser.START_TAG -> {
                                    if (parser.name == "w:p" || parser.name == "p") {
                                        if (sb.isNotEmpty() && !sb.endsWith("\n")) sb.append("\n")
                                    }
                                }
                                XmlPullParser.TEXT -> {
                                    sb.append(parser.text)
                                }
                            }
                            event = parser.next()
                        }
                        break
                    }
                    entry = zis.nextEntry
                }
            }
        } catch (e: Exception) {
            Log.w("FileImportHelper", "extractDocxPlainTextFromFile failed: ${e.message}")
        }
        return sb.toString().trim().take(8000)
    }

    private fun inspectDocxTemplateStyle(file: File): ExtractedTemplateStyle {
        var fontName = "Times New Roman"
        var fontSizePt = 12
        var lineSpacing = 1.5
        var cols = 1
        var topCm = 3.0
        var leftCm = 3.0
        var rightCm = 3.0
        var bottomCm = 3.0

        try {
            ZipInputStream(file.inputStream()).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (entry.name == "word/document.xml" || entry.name == "word/styles.xml") {
                        val xml = zis.readBytes().toString(Charsets.UTF_8)
                        Regex("""w:ascii="([^"]+)"""").find(xml)?.let { fontName = it.groupValues[1] }
                        Regex("""w:sz w:val="(\d+)"""").find(xml)?.let {
                            val halfPt = it.groupValues[1].toIntOrNull() ?: 24
                            fontSizePt = (halfPt / 2).coerceIn(10, 14)
                        }
                        Regex("""w:cols[^>]*w:num="(\d+)"""").find(xml)?.let {
                            cols = (it.groupValues[1].toIntOrNull() ?: 1).coerceIn(1, 2)
                        }
                        Regex("""w:line="(\d+)"""").find(xml)?.let {
                            val twipLine = it.groupValues[1].toIntOrNull() ?: 360
                            lineSpacing = (twipLine / 240.0).coerceIn(1.0, 2.5)
                        }
                        Regex("""w:pgMar[^>]*w:top="(\d+)"""").find(xml)?.let {
                            topCm = ((it.groupValues[1].toIntOrNull() ?: 1701) / 567.0).coerceIn(1.0, 6.0)
                        }
                        Regex("""w:pgMar[^>]*w:left="(\d+)"""").find(xml)?.let {
                            leftCm = ((it.groupValues[1].toIntOrNull() ?: 1701) / 567.0).coerceIn(1.0, 6.0)
                        }
                        Regex("""w:pgMar[^>]*w:right="(\d+)"""").find(xml)?.let {
                            rightCm = ((it.groupValues[1].toIntOrNull() ?: 1701) / 567.0).coerceIn(1.0, 6.0)
                        }
                        Regex("""w:pgMar[^>]*w:bottom="(\d+)"""").find(xml)?.let {
                            bottomCm = ((it.groupValues[1].toIntOrNull() ?: 1701) / 567.0).coerceIn(1.0, 6.0)
                        }
                    }
                    entry = zis.nextEntry
                }
            }
        } catch (e: Exception) {
            Log.w("FileImportHelper", "Template inspect warning: ${e.message}")
        }
        return ExtractedTemplateStyle(
            fontName = fontName,
            fontSizePt = fontSizePt,
            lineSpacing = lineSpacing,
            journalColumns = cols,
            marginTopCm = topCm,
            marginLeftCm = leftCm,
            marginRightCm = rightCm,
            marginBottomCm = bottomCm
        )
    }
}
