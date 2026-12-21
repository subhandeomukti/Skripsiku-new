package com.example.export

import android.content.Context
import com.example.data.model.AcademicDocument
import com.example.data.model.BaitulHikmahJournalHelper
import com.example.data.model.CitationStyle
import com.example.data.model.DocumentSection
import com.example.data.model.FigureHelper
import com.example.data.model.IazMakalahHelper
import com.example.data.model.IazMakalahLogoProvider
import com.example.data.model.ReferenceItem
import com.example.data.network.CitationFormatter
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.roundToInt

/**
 * Builder DOCX native untuk Template Makalah Wajib Institut KH. Abu Zairi (Bondowoso).
 * Termasuk logo resmi Institut Kiai Haji Abu Zairi, halaman Kata Pengantar (ttd Bondowoso),
 * Daftar Isi pemimpin titik, BAB I–III, Daftar Pustaka APA 7, Lampiran opsional,
 * serta nomor halaman di tengah bawah setiap halaman.
 */
object IazMakalahDocxBuilder {

    fun build(
        context: Context,
        outFile: File,
        doc: AcademicDocument,
        sections: List<DocumentSection>,
        references: List<ReferenceItem>
    ): File {
        val norm = IazMakalahHelper.enforceDefaults(doc)
        val logoBytes = doc.logoLocalPath.takeIf { it.isNotBlank() && File(it).exists() }
            ?.let { runCatching { File(it).readBytes() }.getOrNull() }
            ?: runCatching { IazMakalahLogoProvider.loadPngBytes(context) }.getOrNull()

        val logoAspectRatio = logoBytes?.let { bytes ->
            runCatching {
                val opts = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                if (opts.outWidth > 0 && opts.outHeight > 0) {
                    opts.outWidth.toDouble() / opts.outHeight.toDouble()
                } else null
            }.getOrNull()
        } ?: (402.0 / 483.0)

        val figImages = mutableListOf<DocxEmbeddedImage>()
        val bodyXml = buildBodyXml(
            doc = norm,
            sections = sections,
            references = references,
            hasLogo = logoBytes != null,
            logoAspectRatio = logoAspectRatio,
            figImages = figImages
        )

        val topTwips = cmToTwips(norm.marginTopCm)
        val leftTwips = cmToTwips(norm.marginLeftCm)
        val rightTwips = cmToTwips(norm.marginRightCm)
        val bottomTwips = cmToTwips(norm.marginBottomCm)

        val sectPr = """
            <w:sectPr>
              <w:footerReference w:type="default" r:id="rIdFooter"/>
              <w:pgSz w:w="11906" w:h="16838"/>
              <w:pgMar w:top="$topTwips" w:right="$rightTwips" w:bottom="$bottomTwips" w:left="$leftTwips" w:header="708" w:footer="708" w:gutter="0"/>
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

        val stylesXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:styles xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:docDefaults>
    <w:rPrDefault><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:color w:val="000000"/><w:sz w:val="24"/><w:szCs w:val="24"/></w:rPr></w:rPrDefault>
    <w:pPrDefault><w:pPr><w:spacing w:after="100" w:line="360" w:lineRule="auto"/></w:pPr></w:pPrDefault>
  </w:docDefaults>
  <w:style w:type="paragraph" w:styleId="Normal" w:default="1">
    <w:name w:val="Normal"/>
    <w:qFormat/>
  </w:style>
  <w:style w:type="paragraph" w:styleId="Heading1">
    <w:name w:val="heading 1"/>
    <w:basedOn w:val="Normal"/>
    <w:next w:val="Normal"/>
    <w:qFormat/>
    <w:pPr><w:keepNext/><w:jc w:val="center"/><w:outlineLvl w:val="0"/></w:pPr>
    <w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:color w:val="000000"/><w:sz w:val="26"/><w:szCs w:val="26"/><w:b/></w:rPr>
  </w:style>
  <w:style w:type="paragraph" w:styleId="Heading2">
    <w:name w:val="heading 2"/>
    <w:basedOn w:val="Normal"/>
    <w:next w:val="Normal"/>
    <w:qFormat/>
    <w:pPr><w:keepNext/><w:jc w:val="left"/><w:outlineLvl w:val="1"/></w:pPr>
    <w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:color w:val="000000"/><w:sz w:val="24"/><w:szCs w:val="24"/><w:b/></w:rPr>
  </w:style>
</w:styles>"""

        val footerXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:ftr xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:p><w:pPr><w:jc w:val="center"/></w:pPr>
    <w:r><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman"/><w:color w:val="000000"/><w:sz w:val="20"/></w:rPr><w:fldChar w:fldCharType="begin"/></w:r>
    <w:r><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman"/><w:color w:val="000000"/><w:sz w:val="20"/></w:rPr><w:instrText xml:space="preserve"> PAGE </w:instrText></w:r>
    <w:r><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman"/><w:color w:val="000000"/><w:sz w:val="20"/></w:rPr><w:fldChar w:fldCharType="separate"/></w:r>
    <w:r><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman"/><w:color w:val="000000"/><w:sz w:val="20"/></w:rPr><w:t>1</w:t></w:r>
    <w:r><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman"/><w:color w:val="000000"/><w:sz w:val="20"/></w:rPr><w:fldChar w:fldCharType="end"/></w:r>
  </w:p>
</w:ftr>"""

        val contentTypes = buildString {
            appendLine("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            appendLine("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
            appendLine("""  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
            appendLine("""  <Default Extension="xml" ContentType="application/xml"/>""")
            if (logoBytes != null || figImages.isNotEmpty()) appendLine("""  <Default Extension="png" ContentType="image/png"/>""")
            appendLine("""  <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>""")
            appendLine("""  <Override PartName="/word/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml"/>""")
            appendLine("""  <Override PartName="/word/footer1.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.footer+xml"/>""")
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
            appendLine("""  <Relationship Id="rIdFooter" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/footer" Target="footer1.xml"/>""")
            if (logoBytes != null) {
                appendLine("""  <Relationship Id="rIdLogo" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/image" Target="media/iaz_logo.png"/>""")
            }
            figImages.forEach { img ->
                appendLine("""  <Relationship Id="${img.relId}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/image" Target="media/${img.fileName}"/>""")
            }
            appendLine("""</Relationships>""")
        }

        ZipOutputStream(FileOutputStream(outFile)).use { zos ->
            writeZipEntry(zos, "[Content_Types].xml", contentTypes.toByteArray(Charsets.UTF_8))
            writeZipEntry(zos, "_rels/.rels", rootRels.toByteArray(Charsets.UTF_8))
            writeZipEntry(zos, "word/_rels/document.xml.rels", docRels.toByteArray(Charsets.UTF_8))
            writeZipEntry(zos, "word/styles.xml", stylesXml.toByteArray(Charsets.UTF_8))
            writeZipEntry(zos, "word/footer1.xml", footerXml.toByteArray(Charsets.UTF_8))
            writeZipEntry(zos, "word/document.xml", documentXml.toByteArray(Charsets.UTF_8))
            if (logoBytes != null) writeZipEntry(zos, "word/media/iaz_logo.png", logoBytes)
            figImages.forEach { img -> writeZipEntry(zos, "word/media/${img.fileName}", img.pngBytes) }
        }
        return outFile
    }

    private const val SUBCHAPTER_BODY_INDENT_TWIPS = 454 // ~0.8 cm sejajar huruf pertama judul subbab
    private val numberedSubheadingRegex = Regex("^(\\d+\\.\\d+(?:\\.\\d+)*)\\.?\\s+(.+)$")

    private fun buildBodyXml(
        doc: AcademicDocument,
        sections: List<DocumentSection>,
        references: List<ReferenceItem>,
        hasLogo: Boolean,
        logoAspectRatio: Double,
        figImages: MutableList<DocxEmbeddedImage>
    ): String = buildString {
        // Page 1: Cover
        appendLine(centeredPara("MAKALAH", true, 28, 360, 480))
        appendLine(centeredPara(doc.title.ifBlank { "[JUDUL MAKALAH]" }.uppercase(), true, 28, 360, 0))
        appendLine(centeredPara("Makalah ini disusun untuk memenuhi tugas mata kuliah:", false, 24, 120, 0))
        appendLine(centeredPara(doc.courseName.ifBlank { "[NAMA MATA KULIAH]" }.uppercase(), true, 24, 80, 0))
        appendLine(centeredPara("Dosen Pengampu: ${doc.lecturerName.ifBlank { "[NAMA DOSEN]" }}", false, 24, 480, 0))
        if (hasLogo) {
            appendLine(buildLogoXml(logoAspectRatio))
        }
        appendLine(centeredPara("Disusun oleh:", false, 24, 100, 280))
        appendLine(centeredPara(doc.authorName.ifBlank { "Nama penulis" }, true, 24, 60, 0))
        appendLine(centeredPara(if (doc.nim.isNotBlank()) "NIM ${doc.nim.uppercase()}" else "NIM PENULIS", false, 24, 640, 0))
        appendLine(centeredPara(IazMakalahHelper.formatProdiCoverLine(doc.studyProgram), true, 24, 60, 0))
        appendLine(centeredPara(IazMakalahHelper.COVER_INSTITUTION, true, 24, 60, 0))
        appendLine(centeredPara(IazMakalahHelper.COVER_CITY, true, 24, 60, 0))
        appendLine(centeredPara(doc.year.ifBlank { IazMakalahHelper.DEFAULT_YEAR }, true, 24, 0, 0))

        // Page 2: Kata Pengantar (opsional sesuai kebutuhan)
        val kpSec = sections.firstOrNull { it.sectionTitle.contains("kata pengantar", ignoreCase = true) }
        val showKataPengantar = doc.includeKataPengantar && (kpSec != null || sections.isEmpty())
        if (showKataPengantar) {
            appendLine(pageBreak())
            val kpParts = IazMakalahHelper.splitKataPengantar(kpSec?.content.orEmpty(), doc.authorName, doc.nim)
            appendLine(heading1Para("KATA PENGANTAR", 260))
            val kpBody = kpParts.bodyParagraphs.ifBlank {
                "Puji syukur ke hadirat Tuhan Yang Maha Esa atas rahmat dan hidayah-Nya sehingga makalah ini dapat diselesaikan."
            }
            renderBlocks("Kata Pengantar", kpBody, this, bodyLeftTwips = 0, firstIndent = true, figImages = figImages)
            appendLine(rightPara(kpParts.placeDateLine, 24, 40, 480))
            appendLine(rightPara(kpParts.roleLine, 24, 840, 0))
            appendLine(rightPara(kpParts.authorLine, 24, 40, 0))
            if (kpParts.nimLine.isNotBlank()) appendLine(rightPara(kpParts.nimLine, 24, 0, 0))
        }

        // Page 3: Daftar Isi
        val bab1 = sections.filter { it.chapterGroup.equals(IazMakalahHelper.BAB_I_GROUP, ignoreCase = true) }
        val bab2 = sections.filter { it.chapterGroup.contains("PEMBAHASAN", ignoreCase = true) }
        val bab3 = sections.filter { it.chapterGroup.contains("PENUTUP", ignoreCase = true) }
        val lampiran = sections.filter { IazMakalahHelper.isLampiranSection(it) && it.content.isNotBlank() }
        val sortedRefs = BaitulHikmahJournalHelper.filterCitedAndSortAlphabetically(sections, references)
        val figures = FigureHelper.extractFigures(sections)

        appendLine(pageBreak())
        appendLine(heading1Para("DAFTAR ISI", 280))
        if (showKataPengantar) appendLine(tocPara("KATA PENGANTAR", true, 0))
        if (figures.isNotEmpty()) appendLine(tocPara("DAFTAR GAMBAR", true, 0))
        appendLine(tocPara("BAB I PENDAHULUAN", true, 0))
        bab1.forEach { appendLine(tocPara(it.sectionTitle.trimEnd('.'), false, 360)) }
        appendLine(tocPara("BAB II PEMBAHASAN", true, 0))
        bab2.forEach { appendLine(tocPara(it.sectionTitle.trimEnd('.'), false, 360)) }
        appendLine(tocPara("BAB III PENUTUP", true, 0))
        bab3.forEach { appendLine(tocPara(it.sectionTitle.trimEnd('.'), false, 360)) }
        if (sortedRefs.isNotEmpty()) appendLine(tocPara("DAFTAR PUSTAKA", true, 0))
        if (lampiran.isNotEmpty()) appendLine(tocPara("LAMPIRAN", true, 0))
        appendLine(notePara(IazMakalahHelper.TOC_NOTE))

        if (figures.isNotEmpty()) {
            appendLine(pageBreak())
            appendLine(heading1Para("DAFTAR GAMBAR", 240))
            figures.forEach { fig ->
                appendLine(tocPara(fig.rawCaption, false, 0))
            }
        }

        // Chapters I, II, III
        fun appendChapter(headLines: List<String>, list: List<DocumentSection>) {
            if (list.isEmpty()) return
            appendLine(pageBreak())
            headLines.forEachIndexed { i, h ->
                appendLine(heading1Para(h, if (i == headLines.lastIndex) 240 else 40))
            }
            list.forEach { sec ->
                var titleClean = sec.sectionTitle.trimEnd('.')
                if (titleClean.endsWith(" perguruan ti", ignoreCase = true)) {
                    titleClean += "nggi"
                } else if (titleClean.endsWith(" pergese", ignoreCase = true)) {
                    titleClean += "ran"
                }
                appendLine(subheadingPara(titleClean))
                val stripped = IazMakalahHelper.stripLeadingDuplicateTitle(sec.sectionTitle, sec.content)
                renderBlocks(titleClean, stripped, this, bodyLeftTwips = SUBCHAPTER_BODY_INDENT_TWIPS, firstIndent = false, figImages = figImages)
            }
        }

        appendChapter(listOf("BAB I", "PENDAHULUAN"), bab1)
        appendChapter(listOf("BAB II", "PEMBAHASAN"), bab2)
        appendChapter(listOf("BAB III", "PENUTUP"), bab3)

        // Daftar Pustaka (APA 7: hanging indent 1,27 cm = 720 twips, spasi ganda = 480, judul miring)
        if (sortedRefs.isNotEmpty()) {
            appendLine(pageBreak())
            appendLine(heading1Para("DAFTAR PUSTAKA", 240))
            sortedRefs.forEachIndexed { idx, ref ->
                val spans = CitationFormatter.formatBibliographySpans(ref, CitationStyle.APA7, idx + 1)
                appendLine(apa7BibliographyPara(spans))
            }
        }

        // Optional Lampiran
        if (lampiran.isNotEmpty()) {
            appendLine(pageBreak())
            appendLine(heading1Para("LAMPIRAN", 240))
            lampiran.forEach { sec -> renderBlocks(sec.sectionTitle, sec.content, this, bodyLeftTwips = 0, firstIndent = false, figImages = figImages) }
        }
    }

    private fun renderBlocks(
        sectionTitle: String,
        raw: String,
        sb: StringBuilder,
        bodyLeftTwips: Int,
        firstIndent: Boolean,
        figImages: MutableList<DocxEmbeddedImage>
    ) {
        val rawBlocks = AcademicTextFormatter.parseBlocks(raw)
        val blocks = AcademicTextFormatter.filterOutDuplicateHeading(sectionTitle, rawBlocks)
        var bi = 0
        while (bi < blocks.size) {
            when (val b = blocks[bi]) {
                is AcademicBlock.Subheading -> sb.appendLine(subheadingPara(b.text.trimEnd('.')))
                is AcademicBlock.ListItem -> sb.appendLine(listItemPara(b.marker, b.text, bodyLeftTwips))
                is AcademicBlock.Table -> sb.appendLine(buildTableXml(b))
                is AcademicBlock.Paragraph -> {
                    val consumedFig = FigureHelper.consumeFigureBlock(blocks, bi)
                    if (consumedFig != null) {
                        val (pngBytes, wPx, hPx) = FigureDiagramRenderer.renderFigurePngBytes(consumedFig.entry)
                        val imgIndex = figImages.size + 1
                        val relId = "rIdFig$imgIndex"
                        val docPrId = 10 + imgIndex
                        figImages += DocxEmbeddedImage(relId = relId, fileName = "fig_$docPrId.png", pngBytes = pngBytes)
                        sb.appendLine(
                            FigureDiagramRenderer.buildDocxFigureBlockXml(
                                entry = consumedFig.entry,
                                sourceLine = consumedFig.sourceLine,
                                relId = relId,
                                docPrId = docPrId,
                                widthPx = wPx,
                                heightPx = hPx,
                                fontName = "Times New Roman",
                                captionHalfPt = 22,
                                boldCaption = true
                            )
                        )
                        bi = consumedFig.nextBlockIndex
                        continue
                    }
                    val t = b.text.trim()
                    if (t.startsWith("---") || t.startsWith("–—") || t == "___") {
                        sb.appendLine(footnoteSeparatorPara(bodyLeftTwips))
                    } else if (t.startsWith("[") && Regex("^\\[\\d+]").containsMatchIn(t)) {
                        sb.appendLine(footnotePara(t, bodyLeftTwips))
                    } else {
                        sb.appendLine(bodyPara(b.text, bodyLeftTwips, firstIndent))
                    }
                }
            }
            bi++
        }
    }

    private fun buildLogoXml(aspectRatio: Double): String {
        val heightEmu = (4.8 * 360000).roundToInt()
        val widthEmu = (heightEmu * aspectRatio.coerceIn(0.4, 2.5)).roundToInt()
        return """
            <w:p><w:pPr><w:jc w:val="center"/><w:spacing w:before="80" w:after="420"/></w:pPr>
            <w:r><w:drawing><wp:inline><wp:extent cx="$widthEmu" cy="$heightEmu"/><wp:docPr id="1" name="LogoIAZ"/>
            <a:graphic><a:graphicData uri="http://schemas.openxmlformats.org/drawingml/2006/picture">
            <pic:pic><pic:nvPicPr><pic:cNvPr id="0" name="iaz_logo.png"/><pic:cNvPicPr/></pic:nvPicPr>
            <pic:blipFill><a:blip r:embed="rIdLogo"/><a:stretch><a:fillRect/></a:stretch></pic:blipFill>
            <pic:spPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="$widthEmu" cy="$heightEmu"/></a:xfrm>
            <a:prstGeom prst="rect"><a:avLst/></a:prstGeom></pic:spPr></pic:pic>
            </a:graphicData></a:graphic></wp:inline></w:drawing></w:r></w:p>
        """.trimIndent()
    }

    private fun buildTableXml(table: AcademicBlock.Table): String {
        val totalDxa = 8600
        val weights = AcademicTextFormatter.computeColumnWeights(table)
        val colW = IntArray(weights.size) { i -> (totalDxa * weights[i]).toInt().coerceAtLeast(600) }
        val borders = """
            <w:tblBorders>
              <w:top w:val="single" w:sz="6" w:space="0" w:color="334155"/>
              <w:left w:val="single" w:sz="6" w:space="0" w:color="334155"/>
              <w:bottom w:val="single" w:sz="6" w:space="0" w:color="334155"/>
              <w:right w:val="single" w:sz="6" w:space="0" w:color="334155"/>
              <w:insideH w:val="single" w:sz="4" w:space="0" w:color="475569"/>
              <w:insideV w:val="single" w:sz="4" w:space="0" w:color="475569"/>
            </w:tblBorders>
        """.trimIndent()
        return buildString {
            appendLine("""<w:tbl>""")
            appendLine("""  <w:tblPr><w:tblW w:w="$totalDxa" w:type="dxa"/>$borders</w:tblPr>""")
            appendLine("""  <w:tblGrid>${colW.joinToString("") { """<w:gridCol w:w="$it"/>""" }}</w:tblGrid>""")
            appendLine("""  <w:tr><w:trPr><w:tblHeader/></w:trPr>""")
            table.headers.forEachIndexed { i, c ->
                val cw = colW.getOrElse(i) { 1200 }
                appendLine("""    <w:tc><w:tcPr><w:tcW w:w="$cw" w:type="dxa"/><w:shd w:val="clear" w:color="auto" w:fill="F1F5F9"/></w:tcPr><w:p><w:pPr><w:spacing w:after="0" w:line="220" w:lineRule="auto"/></w:pPr><w:r><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:color w:val="000000"/><w:sz w:val="20"/><w:b/></w:rPr><w:t xml:space="preserve">${esc(c)}</w:t></w:r></w:p></w:tc>""")
            }
            appendLine("""  </w:tr>""")
            table.rows.forEach { row ->
                appendLine("""  <w:tr>""")
                colW.indices.forEach { i ->
                    val cw = colW[i]
                    val c = row.getOrElse(i) { "" }
                    appendLine("""    <w:tc><w:tcPr><w:tcW w:w="$cw" w:type="dxa"/></w:tcPr><w:p><w:pPr><w:spacing w:after="0" w:line="220" w:lineRule="auto"/></w:pPr><w:r><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:color w:val="000000"/><w:sz w:val="20"/></w:rPr><w:t xml:space="preserve">${esc(c)}</w:t></w:r></w:p></w:tc>""")
                }
                appendLine("""  </w:tr>""")
            }
            appendLine("""</w:tbl><w:p><w:pPr><w:spacing w:after="100"/></w:pPr></w:p>""")
        }
    }

    private fun centeredPara(text: String, bold: Boolean, halfPt: Int, after: Int, before: Int): String =
        """<w:p><w:pPr><w:jc w:val="center"/><w:spacing w:before="$before" w:after="$after" w:line="300" w:lineRule="auto"/></w:pPr><w:r><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:color w:val="000000"/><w:sz w:val="$halfPt"/><w:szCs w:val="$halfPt"/>${if (bold) "<w:b/>" else ""}</w:rPr><w:t xml:space="preserve">${esc(text)}</w:t></w:r></w:p>"""

    private fun heading1Para(text: String, after: Int): String =
        """<w:p><w:pPr><w:pStyle w:val="Heading1"/><w:jc w:val="center"/><w:spacing w:before="0" w:after="$after" w:line="300" w:lineRule="auto"/></w:pPr><w:r><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:color w:val="000000"/><w:sz w:val="26"/><w:szCs w:val="26"/><w:b/></w:rPr><w:t xml:space="preserve">${esc(text)}</w:t></w:r></w:p>"""

    private fun rightPara(text: String, halfPt: Int, after: Int, before: Int): String =
        """<w:p><w:pPr><w:jc w:val="right"/><w:spacing w:before="$before" w:after="$after" w:line="300" w:lineRule="auto"/></w:pPr><w:r><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:color w:val="000000"/><w:sz w:val="$halfPt"/><w:szCs w:val="$halfPt"/></w:rPr><w:t xml:space="preserve">${esc(text)}</w:t></w:r></w:p>"""

    private fun subheadingPara(text: String): String {
        val m = numberedSubheadingRegex.find(text.trim())
        return if (m != null) {
            val num = m.groupValues[1]
            val title = m.groupValues[2]
            """<w:p><w:pPr><w:pStyle w:val="Heading2"/><w:jc w:val="left"/><w:tabs><w:tab w:val="left" w:pos="$SUBCHAPTER_BODY_INDENT_TWIPS"/></w:tabs><w:ind w:left="$SUBCHAPTER_BODY_INDENT_TWIPS" w:hanging="$SUBCHAPTER_BODY_INDENT_TWIPS"/><w:spacing w:before="180" w:after="60" w:line="360" w:lineRule="auto"/></w:pPr><w:r><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:color w:val="000000"/><w:sz w:val="24"/><w:szCs w:val="24"/><w:b/></w:rPr><w:t xml:space="preserve">${esc(num)}</w:t></w:r><w:r><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:color w:val="000000"/><w:sz w:val="24"/><w:szCs w:val="24"/><w:b/></w:rPr><w:tab/></w:r><w:r><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:color w:val="000000"/><w:sz w:val="24"/><w:szCs w:val="24"/><w:b/></w:rPr><w:t xml:space="preserve">${esc(title)}</w:t></w:r></w:p>"""
        } else {
            """<w:p><w:pPr><w:pStyle w:val="Heading2"/><w:jc w:val="left"/><w:spacing w:before="180" w:after="60" w:line="360" w:lineRule="auto"/></w:pPr><w:r><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:color w:val="000000"/><w:sz w:val="24"/><w:szCs w:val="24"/><w:b/></w:rPr><w:t xml:space="preserve">${esc(text)}</w:t></w:r></w:p>"""
        }
    }

    private fun bodyPara(text: String, leftTwips: Int, firstIndent: Boolean): String {
        val indXml = when {
            leftTwips > 0 -> """<w:ind w:left="$leftTwips" w:firstLine="0"/>"""
            firstIndent -> """<w:ind w:firstLine="720"/>"""
            else -> ""
        }
        return """<w:p><w:pPr><w:jc w:val="both"/>$indXml<w:spacing w:after="80" w:line="360" w:lineRule="auto"/></w:pPr><w:r><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:color w:val="000000"/><w:sz w:val="24"/><w:szCs w:val="24"/></w:rPr><w:t xml:space="preserve">${esc(text)}</w:t></w:r></w:p>"""
    }

    private fun footnotePara(text: String, leftTwips: Int): String {
        val indXml = """<w:ind w:left="${leftTwips + 280}" w:hanging="280"/>"""
        return """<w:p><w:pPr><w:jc w:val="both"/>$indXml<w:spacing w:after="40" w:line="240" w:lineRule="auto"/></w:pPr><w:r><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:color w:val="000000"/><w:sz w:val="20"/><w:szCs w:val="20"/></w:rPr><w:t xml:space="preserve">${esc(text)}</w:t></w:r></w:p>"""
    }

    private fun footnoteSeparatorPara(leftTwips: Int): String {
        return """<w:p><w:pPr><w:ind w:left="$leftTwips"/><w:spacing w:before="120" w:after="40"/></w:pPr><w:r><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:color w:val="64748B"/><w:sz w:val="20"/><w:szCs w:val="20"/></w:rPr><w:t xml:space="preserve">____________________</w:t></w:r></w:p>"""
    }

    private fun listItemPara(marker: String, text: String, baseLeftTwips: Int): String {
        val totalLeft = baseLeftTwips + 360
        return """<w:p><w:pPr><w:jc w:val="both"/><w:tabs><w:tab w:val="left" w:pos="$totalLeft"/></w:tabs><w:ind w:left="$totalLeft" w:hanging="360"/><w:spacing w:after="60" w:line="360" w:lineRule="auto"/></w:pPr><w:r><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:color w:val="000000"/><w:sz w:val="24"/><w:szCs w:val="24"/></w:rPr><w:t xml:space="preserve">${esc(marker)}</w:t></w:r><w:r><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:color w:val="000000"/><w:sz w:val="24"/><w:szCs w:val="24"/></w:rPr><w:tab/></w:r><w:r><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:color w:val="000000"/><w:sz w:val="24"/><w:szCs w:val="24"/></w:rPr><w:t xml:space="preserve">${esc(text)}</w:t></w:r></w:p>"""
    }

    private fun apa7BibliographyPara(spans: List<com.example.data.network.BibSpan>): String {
        val runsXml = spans.joinToString("") { span ->
            val italicXml = if (span.italic) "<w:i/>" else ""
            """<w:r><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:color w:val="000000"/><w:sz w:val="24"/><w:szCs w:val="24"/>$italicXml</w:rPr><w:t xml:space="preserve">${esc(span.text)}</w:t></w:r>"""
        }
        return """<w:p><w:pPr><w:jc w:val="left"/><w:ind w:left="720" w:hanging="720"/><w:spacing w:before="0" w:after="0" w:line="480" w:lineRule="auto"/></w:pPr>$runsXml</w:p>"""
    }

    private fun tocPara(label: String, bold: Boolean, leftIndent: Int): String =
        """<w:p><w:pPr><w:tabs><w:tab w:val="right" w:leader="dot" w:pos="8600"/></w:tabs><w:ind w:left="$leftIndent"/><w:spacing w:after="60" w:line="300" w:lineRule="auto"/></w:pPr><w:r><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:color w:val="000000"/><w:sz w:val="24"/><w:szCs w:val="24"/>${if (bold) "<w:b/>" else ""}</w:rPr><w:t xml:space="preserve">${esc(label)}</w:t></w:r><w:r><w:tab/></w:r><w:r><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:color w:val="000000"/><w:sz w:val="24"/><w:szCs w:val="24"/></w:rPr><w:t xml:space="preserve">[ ]</w:t></w:r></w:p>"""

    private fun notePara(text: String): String =
        """<w:p><w:pPr><w:jc w:val="both"/><w:spacing w:before="280" w:after="60" w:line="300" w:lineRule="auto"/></w:pPr><w:r><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:color w:val="000000"/><w:sz w:val="22"/><w:szCs w:val="22"/></w:rPr><w:t xml:space="preserve">${esc(text)}</w:t></w:r></w:p>"""

    private fun pageBreak(): String = """<w:p><w:r><w:br w:type="page"/></w:r></w:p>"""

    private fun cmToTwips(cm: Double): Int = (cm * 566.929).roundToInt().coerceIn(567, 3402)

    private fun esc(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    private fun writeZipEntry(zos: ZipOutputStream, name: String, data: ByteArray) {
        zos.putNextEntry(ZipEntry(name))
        zos.write(data)
        zos.closeEntry()
    }
}
