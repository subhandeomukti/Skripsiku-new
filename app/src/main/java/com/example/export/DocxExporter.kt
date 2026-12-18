package com.example.export

import android.content.Context
import android.graphics.BitmapFactory
import com.example.data.model.AcademicDocument
import com.example.data.model.CitationMode
import com.example.data.model.DocumentSection
import com.example.data.model.DocumentType
import com.example.data.model.LogoPosition
import com.example.data.model.ReferenceItem
import com.example.data.network.CitationFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlin.math.roundToInt

object DocxExporter {

    private fun cmToTwips(cm: Double): Int = (cm * 566.929).roundToInt()
    private fun cmToEmu(cm: Double): Long = (cm * 360000.0).toLong()

    suspend fun exportToDocx(
        context: Context,
        doc: AcademicDocument,
        sections: List<DocumentSection>,
        references: List<ReferenceItem>,
        templateFile: File? = null
    ): File = withContext(Dispatchers.IO) {
        val outDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = doc.title.replace(Regex("[^a-zA-Z0-9_\\-]+"), "_").take(40).ifBlank { "SkripsiKu" }
        val outFile = File(outDir, "${safeName}.docx")

        val logoBytes = doc.logoLocalPath?.let { path ->
            val f = File(path)
            if (f.exists()) f.readBytes() else null
        }

        val bodyXml = buildBodyParagraphsXml(doc, sections, references, hasLogo = logoBytes != null)

        if (templateFile != null && templateFile.exists()) {
            injectIntoTemplateDocx(templateFile, outFile, bodyXml)
        } else {
            createFreshDocx(outFile, doc, bodyXml, logoBytes)
        }
        outFile
    }

    private fun injectIntoTemplateDocx(templateFile: File, outFile: File, bodyXml: String) {
        ZipInputStream(templateFile.inputStream()).use { zis ->
            ZipOutputStream(FileOutputStream(outFile)).use { zos ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val bytes = zis.readBytes()
                    zos.putNextEntry(ZipEntry(entry.name))
                    if (entry.name == "word/document.xml") {
                        val originalXml = bytes.toString(Charsets.UTF_8)
                        val updatedXml = mergeBodyIntoTemplateXml(originalXml, bodyXml)
                        zos.write(updatedXml.toByteArray(Charsets.UTF_8))
                    } else {
                        zos.write(bytes)
                    }
                    zos.closeEntry()
                    entry = zis.nextEntry
                }
            }
        }
    }

    private fun mergeBodyIntoTemplateXml(originalXml: String, generatedBodyXml: String): String {
        val bodyStart = originalXml.indexOf("<w:body")
        val bodyEnd = originalXml.indexOf("</w:body>")
        if (bodyStart == -1 || bodyEnd == -1) return originalXml

        val openTagEnd = originalXml.indexOf(">", bodyStart) + 1
        val insideBody = originalXml.substring(openTagEnd, bodyEnd)

        // Preserve template's final <w:sectPr> (margins, columns, headers, footers, page size)
        val sectPrRegex = Regex("<w:sectPr[\\s\\S]*?</w:sectPr>")
        val preservedSectPr = sectPrRegex.find(insideBody)?.value ?: ""

        // Preserve any template tables (e.g. header/metadata table in journal template)
        val tblRegex = Regex("<w:tbl[\\s\\S]*?</w:tbl>")
        val preservedTables = tblRegex.findAll(insideBody).take(1).joinToString("\n") { it.value }

        val prefix = originalXml.substring(0, openTagEnd)
        val suffix = originalXml.substring(bodyEnd)
        return "$prefix\n$preservedTables\n$generatedBodyXml\n$preservedSectPr\n$suffix"
    }

    private fun createFreshDocx(
        outFile: File,
        doc: AcademicDocument,
        bodyXml: String,
        logoBytes: ByteArray?
    ) {
        val topTwips = cmToTwips(doc.marginTopCm)
        val leftTwips = cmToTwips(doc.marginLeftCm)
        val rightTwips = cmToTwips(doc.marginRightCm)
        val bottomTwips = cmToTwips(doc.marginBottomCm)
        val colsXml = if (doc.parsedDocType == DocumentType.JURNAL && doc.journalColumns >= 2L) {
            """<w:cols w:num="2" w:space="567"/>"""
        } else {
            ""
        }

        val sectPr = """
            <w:sectPr>
              <w:pgSz w:w="11906" w:h="16838"/>
              <w:pgMar w:top="$topTwips" w:right="$rightTwips" w:bottom="$bottomTwips" w:left="$leftTwips" w:header="708" w:footer="708" w:gutter="0"/>
              $colsXml
            </w:sectPr>
        """.trimIndent()

        val documentXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"
            xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"
            xmlns:wp="http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing"
            xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main"
            xmlns:pic="http://schemas.openxmlformats.org/drawingml/2006/picture">
  <w:body>
    $bodyXml
    $sectPr
  </w:body>
</w:document>"""

        val halfPt = (doc.fontSizePt.toInt() * 2).coerceIn(20, 28)
        val lineVal = (doc.lineSpacing * 240).roundToInt().coerceIn(240, 600)
        val font = escapeXml(doc.fontName.ifBlank { "Times New Roman" })

        val stylesXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:styles xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:docDefaults>
    <w:rPrDefault>
      <w:rPr>
        <w:rFonts w:ascii="$font" w:hAnsi="$font" w:cs="$font"/>
        <w:sz w:val="$halfPt"/>
        <w:szCs w:val="$halfPt"/>
      </w:rPr>
    </w:rPrDefault>
    <w:pPrDefault>
      <w:pPr>
        <w:spacing w:after="120" w:line="$lineVal" w:lineRule="auto"/>
      </w:pPr>
    </w:pPrDefault>
  </w:docDefaults>
</w:styles>"""

        val contentTypes = buildString {
            appendLine("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            appendLine("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
            appendLine("""  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
            appendLine("""  <Default Extension="xml" ContentType="application/xml"/>""")
            if (logoBytes != null) {
                appendLine("""  <Default Extension="png" ContentType="image/png"/>""")
            }
            appendLine("""  <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>""")
            appendLine("""  <Override PartName="/word/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml"/>""")
            appendLine("""</Types>""")
        }

        val rootRels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
</Relationships>"""

        val docRels = buildString {
            appendLine("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            appendLine("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
            appendLine("""  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>""")
            if (logoBytes != null) {
                appendLine("""  <Relationship Id="rIdLogo" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/image" Target="media/logo.png"/>""")
            }
            appendLine("""</Relationships>""")
        }

        ZipOutputStream(FileOutputStream(outFile)).use { zos ->
            writeZipEntry(zos, "[Content_Types].xml", contentTypes.toByteArray(Charsets.UTF_8))
            writeZipEntry(zos, "_rels/.rels", rootRels.toByteArray(Charsets.UTF_8))
            writeZipEntry(zos, "word/_rels/document.xml.rels", docRels.toByteArray(Charsets.UTF_8))
            writeZipEntry(zos, "word/styles.xml", stylesXml.toByteArray(Charsets.UTF_8))
            writeZipEntry(zos, "word/document.xml", documentXml.toByteArray(Charsets.UTF_8))
            if (logoBytes != null) {
                writeZipEntry(zos, "word/media/logo.png", logoBytes)
            }
        }
    }

    private fun buildBodyParagraphsXml(
        doc: AcademicDocument,
        sections: List<DocumentSection>,
        references: List<ReferenceItem>,
        hasLogo: Boolean
    ): String {
        val sb = StringBuilder()
        val font = escapeXml(doc.fontName.ifBlank { "Times New Roman" })
        val halfPt = (doc.fontSizePt.toInt() * 2).coerceIn(20, 28)
        val lineVal = (doc.lineSpacing * 240).roundToInt().coerceIn(240, 600)

        // 1. Cover Page (for Makalah and Skripsi; Jurnal starts directly with title + author + Abstrak)
        val logoXml = if (hasLogo) buildLogoParagraphXml(doc) else ""
        if (doc.parsedDocType != DocumentType.JURNAL) {
            if (doc.parsedLogoPosition == LogoPosition.ABOVE_TITLE && hasLogo) {
                sb.appendLine(logoXml)
            }
            val typeHeading = if (doc.parsedDocType == DocumentType.MAKALAH) "MAKALAH" else "SKRIPSI"
            sb.appendLine(centeredPara(typeHeading, bold = true, halfPt = halfPt + 4, font = font, spaceAfter = 160))
            sb.appendLine(centeredPara(doc.title.uppercase(), bold = true, halfPt = halfPt + 4, font = font, spaceAfter = 120))
            if (doc.subtitle.isNotBlank()) {
                sb.appendLine(centeredPara(doc.subtitle, bold = false, halfPt = halfPt, font = font, spaceAfter = 180))
            }
            if (doc.parsedLogoPosition == LogoPosition.BELOW_TITLE && hasLogo) {
                sb.appendLine(logoXml)
            }
            if (doc.courseName.isNotBlank()) {
                sb.appendLine(centeredPara("Diajukan untuk memenuhi tugas mata kuliah ${doc.courseName}", bold = false, halfPt = halfPt, font = font, spaceAfter = 160))
            }
            if (doc.lecturerName.isNotBlank()) {
                sb.appendLine(centeredPara("Dosen Pengampu: ${doc.lecturerName}", bold = false, halfPt = halfPt, font = font, spaceAfter = 240))
            }
            sb.appendLine(centeredPara("Disusun oleh:", bold = true, halfPt = halfPt, font = font, spaceAfter = 80))
            if (doc.authorName.isNotBlank()) {
                sb.appendLine(centeredPara(doc.authorName, bold = false, halfPt = halfPt, font = font, spaceAfter = 40))
            }
            if (doc.nim.isNotBlank()) {
                sb.appendLine(centeredPara("NIM. ${doc.nim}", bold = false, halfPt = halfPt, font = font, spaceAfter = 220))
            }
            if (doc.parsedLogoPosition == LogoPosition.BELOW_AUTHOR && hasLogo) {
                sb.appendLine(logoXml)
            }
            if (doc.studyProgram.isNotBlank()) sb.appendLine(centeredPara(doc.studyProgram.uppercase(), bold = true, halfPt = halfPt, font = font, spaceAfter = 40))
            if (doc.faculty.isNotBlank()) sb.appendLine(centeredPara(doc.faculty.uppercase(), bold = true, halfPt = halfPt, font = font, spaceAfter = 40))
            if (doc.campusName.isNotBlank()) sb.appendLine(centeredPara(doc.campusName.uppercase(), bold = true, halfPt = halfPt, font = font, spaceAfter = 40))
            sb.appendLine(centeredPara(doc.year.ifBlank { "2026" }, bold = true, halfPt = halfPt, font = font, spaceAfter = 240))
            sb.appendLine(pageBreakPara())
        } else {
            // Jurnal Title Header
            sb.appendLine(centeredPara(doc.title, bold = true, halfPt = halfPt + 4, font = font, spaceAfter = 100))
            if (doc.authorName.isNotBlank()) {
                sb.appendLine(centeredPara("${doc.authorName} — ${doc.campusName}", bold = false, halfPt = halfPt - 2, font = font, spaceAfter = 180))
            }
        }

        // 2. Kata Pengantar + Daftar Isi for Makalah & Skripsi
        val sortedSections = sections.sortedBy { it.orderIndex }
        if (doc.parsedDocType != DocumentType.JURNAL) {
            val frontSections = sortedSections.filter {
                it.chapterGroup.equals("Kata Pengantar", true) || it.chapterGroup.equals("Abstrak", true)
            }
            frontSections.forEach { sec ->
                sb.appendLine(centeredPara(sec.chapterGroup.uppercase(), bold = true, halfPt = halfPt + 2, font = font, spaceAfter = 180))
                AcademicTextFormatter.parseSectionBlocks(sec.chapterGroup, sec.sectionTitle, sec.content).forEach { block ->
                    sb.appendLine(blockToWordXml(block, font, halfPt, lineVal))
                }
                sb.appendLine(pageBreakPara())
            }

            // Daftar Isi
            sb.appendLine(centeredPara("DAFTAR ISI", bold = true, halfPt = halfPt + 2, font = font, spaceAfter = 180))
            var lastGroup = ""
            sortedSections.forEach { sec ->
                if (sec.chapterGroup != lastGroup) {
                    lastGroup = sec.chapterGroup
                    sb.appendLine(tocLinePara(sec.chapterGroup, isMajor = true, font = font, halfPt = halfPt))
                }
                if (sec.sectionTitle != sec.chapterGroup) {
                    sb.appendLine(tocLinePara(AcademicTextFormatter.normalizeSubheading(sec.sectionTitle), isMajor = false, font = font, halfPt = halfPt))
                }
            }
            sb.appendLine(tocLinePara("DAFTAR PUSTAKA", isMajor = true, font = font, halfPt = halfPt))
            sb.appendLine(pageBreakPara())
        }

        // 3. Main Chapters & Sections
        var currentChapterGroup = ""
        val mainSections = if (doc.parsedDocType == DocumentType.JURNAL) {
            sortedSections
        } else {
            sortedSections.filterNot {
                it.chapterGroup.equals("Kata Pengantar", true) || it.chapterGroup.equals("Abstrak", true)
            }
        }

        mainSections.forEachIndexed { idx, sec ->
            if (sec.chapterGroup != currentChapterGroup) {
                if (idx > 0 && doc.parsedDocType != DocumentType.JURNAL) {
                    sb.appendLine(pageBreakPara())
                }
                currentChapterGroup = sec.chapterGroup
                if (doc.parsedDocType == DocumentType.JURNAL) {
                    sb.appendLine(leftBoldHeadingPara(sec.chapterGroup, font, halfPt + 2, lineVal))
                } else {
                    sb.appendLine(centeredPara(sec.chapterGroup.uppercase(), bold = true, halfPt = halfPt + 2, font = font, spaceAfter = 180))
                }
            }
            AcademicTextFormatter.parseSectionBlocks(sec.chapterGroup, sec.sectionTitle, sec.content).forEach { block ->
                sb.appendLine(blockToWordXml(block, font, halfPt, lineVal))
            }
        }

        // 4. Footnotes Section if mode == FOOTNOTE, plus Daftar Pustaka
        if (references.isNotEmpty() && doc.parsedCitationMode == CitationMode.FOOTNOTE) {
            sb.appendLine(leftBoldHeadingPara("Catatan Kaki Referensi", font, halfPt, lineVal))
            references.forEachIndexed { idx, ref ->
                val note = CitationFormatter.formatInTextOrFootnote(ref, doc.parsedCitationStyle, CitationMode.FOOTNOTE, idx + 1)
                sb.appendLine(hangingListPara("", note, font, halfPt, lineVal))
            }
        }

        if (doc.parsedDocType != DocumentType.JURNAL) {
            sb.appendLine(pageBreakPara())
        }
        sb.appendLine(centeredPara("DAFTAR PUSTAKA", bold = true, halfPt = halfPt + 2, font = font, spaceAfter = 180))
        if (references.isEmpty()) {
            sb.appendLine(bodyPara("(Belum ada referensi tersimpan.)", font, halfPt, lineVal, indent = false))
        } else {
            references.forEachIndexed { idx, ref ->
                val entry = CitationFormatter.formatBibliographyEntry(ref, doc.parsedCitationStyle, idx + 1)
                sb.appendLine(hangingListPara("", entry, font, halfPt, lineVal))
            }
        }

        return sb.toString()
    }

    private fun blockToWordXml(block: AcademicBlock, font: String, halfPt: Int, lineVal: Int): String =
        when (block) {
            is AcademicBlock.ChapterHeading -> centeredPara(block.text.uppercase(), true, halfPt + 2, font, 180)
            is AcademicBlock.SubHeading -> leftBoldHeadingPara(block.text, font, halfPt, lineVal)
            is AcademicBlock.NumberedItem -> hangingListPara(block.numberPrefix, block.text, font, halfPt, lineVal)
            is AcademicBlock.BodyParagraph -> bodyPara(block.text, font, halfPt, lineVal, indent = true)
            is AcademicBlock.TocLine -> tocLinePara(block.title, block.isMajor, font, halfPt)
        }

    private fun buildLogoParagraphXml(doc: AcademicDocument): String {
        val emu = cmToEmu(doc.logoSizeCm.coerceIn(1.5, 5.5))
        var aspect = 1.0
        doc.logoLocalPath?.let { path ->
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, opts)
            if (opts.outWidth > 0 && opts.outHeight > 0) {
                aspect = opts.outHeight.toDouble() / opts.outWidth.toDouble()
            }
        }
        val cx = emu
        val cy = (emu * aspect).toLong().coerceAtLeast(100000L)
        return """
        <w:p>
          <w:pPr><w:jc w:val="center"/><w:spacing w:after="180"/></w:pPr>
          <w:r>
            <w:drawing>
              <wp:inline distT="0" distB="0" distL="0" distR="0">
                <wp:extent cx="$cx" cy="$cy"/>
                <wp:docPr id="1" name="LogoKampus"/>
                <a:graphic>
                  <a:graphicData uri="http://schemas.openxmlformats.org/drawingml/2006/picture">
                    <pic:pic>
                      <pic:nvPicPr><pic:cNvPr id="0" name="logo.png"/><pic:cNvPicPr/></pic:nvPicPr>
                      <pic:blipFill><a:blip r:embed="rIdLogo"/><a:stretch><a:fillRect/></a:stretch></pic:blipFill>
                      <pic:spPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="$cx" cy="$cy"/></a:xfrm><a:prstGeom prst="rect"><a:avLst/></a:prstGeom></pic:spPr>
                    </pic:pic>
                  </a:graphicData>
                </a:graphic>
              </wp:inline>
            </w:drawing>
          </w:r>
        </w:p>
        """.trimIndent()
    }

    private fun centeredPara(text: String, bold: Boolean, halfPt: Int, font: String, spaceAfter: Int): String = """
        <w:p>
          <w:pPr><w:jc w:val="center"/><w:spacing w:after="$spaceAfter" w:line="360" w:lineRule="auto"/></w:pPr>
          <w:r><w:rPr><w:rFonts w:ascii="$font" w:hAnsi="$font"/><w:sz w:val="$halfPt"/>${if (bold) "<w:b/>" else ""}</w:rPr><w:t xml:space="preserve">${escapeXml(text)}</w:t></w:r>
        </w:p>
    """.trimIndent()

    private fun leftBoldHeadingPara(text: String, font: String, halfPt: Int, lineVal: Int): String = """
        <w:p>
          <w:pPr><w:jc w:val="left"/><w:ind w:firstLine="0"/><w:spacing w:before="180" w:after="100" w:line="$lineVal" w:lineRule="auto"/></w:pPr>
          <w:r><w:rPr><w:rFonts w:ascii="$font" w:hAnsi="$font"/><w:sz w:val="$halfPt"/><w:b/></w:rPr><w:t xml:space="preserve">${escapeXml(text)}</w:t></w:r>
        </w:p>
    """.trimIndent()

    private fun bodyPara(text: String, font: String, halfPt: Int, lineVal: Int, indent: Boolean): String = """
        <w:p>
          <w:pPr><w:jc w:val="both"/>${if (indent) """<w:ind w:firstLine="720"/>""" else ""}<w:spacing w:after="120" w:line="$lineVal" w:lineRule="auto"/></w:pPr>
          <w:r><w:rPr><w:rFonts w:ascii="$font" w:hAnsi="$font"/><w:sz w:val="$halfPt"/></w:rPr><w:t xml:space="preserve">${escapeXml(text)}</w:t></w:r>
        </w:p>
    """.trimIndent()

    private fun hangingListPara(prefix: String, text: String, font: String, halfPt: Int, lineVal: Int): String {
        val full = if (prefix.isNotBlank()) "$prefix $text" else text
        return """
        <w:p>
          <w:pPr><w:jc w:val="both"/><w:ind w:left="540" w:hanging="360"/><w:spacing w:after="100" w:line="$lineVal" w:lineRule="auto"/></w:pPr>
          <w:r><w:rPr><w:rFonts w:ascii="$font" w:hAnsi="$font"/><w:sz w:val="$halfPt"/></w:rPr><w:t xml:space="preserve">${escapeXml(full)}</w:t></w:r>
        </w:p>
        """.trimIndent()
    }

    private fun tocLinePara(title: String, isMajor: Boolean, font: String, halfPt: Int): String = """
        <w:p>
          <w:pPr><w:jc w:val="left"/>${if (!isMajor) """<w:ind w:left="480"/>""" else ""}<w:spacing w:after="80" w:line="300" w:lineRule="auto"/></w:pPr>
          <w:r><w:rPr><w:rFonts w:ascii="$font" w:hAnsi="$font"/><w:sz w:val="$halfPt"/>${if (isMajor) "<w:b/>" else ""}</w:rPr><w:t xml:space="preserve">${escapeXml(title)}</w:t></w:r>
        </w:p>
    """.trimIndent()

    private fun pageBreakPara(): String = """
        <w:p><w:r><w:br w:type="page"/></w:r></w:p>
    """.trimIndent()

    private fun writeZipEntry(zos: ZipOutputStream, name: String, data: ByteArray) {
        zos.putNextEntry(ZipEntry(name))
        zos.write(data)
        zos.closeEntry()
    }

    private fun escapeXml(s: String): String =
        s.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
}
