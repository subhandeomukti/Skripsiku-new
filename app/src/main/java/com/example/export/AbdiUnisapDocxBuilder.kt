package com.example.export

import android.content.Context
import com.example.data.model.AbdiUnisapJournalHelper
import com.example.data.model.AcademicDocument
import com.example.data.model.BaitulHikmahJournalHelper
import com.example.data.model.CitationStyle
import com.example.data.model.DocumentSection
import com.example.data.model.FigureHelper
import com.example.data.model.ReferenceItem
import com.example.data.network.CitationFormatter
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Builder DOCX resmi sesuai template:
 * ABDI UNISAP: Jurnal Pengabdian Kepada Masyarakat.
 */
object AbdiUnisapDocxBuilder {

    private const val FONT_MAIN = "Times New Roman"

    fun build(
        @Suppress("UNUSED_PARAMETER") context: Context,
        outFile: File,
        doc: AcademicDocument,
        sections: List<DocumentSection>,
        references: List<ReferenceItem>
    ) {
        val normalized = AbdiUnisapJournalHelper.enforceDefaults(doc)
        val authorDisplay = normalized.authorName.trim().ifBlank { "Nama Penulis" }
        val affiliation = normalized.campusName.trim().ifBlank { AbdiUnisapJournalHelper.AFFILIATION_DEFAULT }
        val email = normalized.authorEmail.trim().ifBlank { AbdiUnisapJournalHelper.EMAIL_PLACEHOLDER }
        val titleText = normalized.title.trim().ifBlank { "JUDUL ARTIKEL PENGABDIAN KEPADA MASYARAKAT" }.uppercase()
        val volumeText = AbdiUnisapJournalHelper.volumeLine(normalized.year)

        val absSection = sections.firstOrNull { BaitulHikmahJournalHelper.isAbstractSection(it) }
        val absParts = AbdiUnisapJournalHelper.parseAbstractParts(absSection?.content.orEmpty())
        val bodySections = sections.filterNot { BaitulHikmahJournalHelper.isAbstractSection(it) }
        val figImages = mutableListOf<DocxEmbeddedImage>()

        val bodyXml = buildString {
            // Title (Times New Roman 14 pt Bold ALL CAPS Centered)
            appendLine(styledPara(titleText, "center", FONT_MAIN, 28, true, false, "000000", 60, 140, 260))

            // Authors
            appendLine(styledPara("$authorDisplay\u00B9*", "center", FONT_MAIN, 22, true, false, "000000", 0, 20, 240))
            appendLine(styledPara("$affiliation\u00B9", "center", FONT_MAIN, 20, false, false, "000000", 0, 20, 240))
            appendLine(styledPara(email, "center", FONT_MAIN, 20, false, false, "000000", 0, 20, 240))
            appendLine(styledPara("Nomor WA: [Mohon Diisi untuk Kepentingan Korespondensi]", "center", FONT_MAIN, 20, false, false, "000000", 0, 180, 240))

            // 2-Column Info Artikel | ABSTRAK table
            appendLine(buildInfoAndAbstractTableXml(normalized.year, absParts.abstractId, absParts.keywords))

            // Open-access CC BY-SA 4.0 line
            appendLine(styledPara("${AbdiUnisapJournalHelper.LICENSE_LINE}  [CC BY-SA]", "right", FONT_MAIN, 18, false, true, "000000", 60, 200, 240))

            // Body sections
            bodySections.forEach { sec ->
                appendLine(styledPara(sec.sectionTitle.trimEnd('.').uppercase(), "left", FONT_MAIN, 22, true, false, "000000", 160, 60, 276))
                val blocks = AcademicTextFormatter.parseBlocks(sec.content)
                var bi = 0
                while (bi < blocks.size) {
                    when (val block = blocks[bi]) {
                        is AcademicBlock.Subheading ->
                            appendLine(styledPara(block.text.trimEnd('.'), "left", FONT_MAIN, 22, true, false, "000000", 100, 40, 276))
                        is AcademicBlock.ListItem ->
                            appendLine(hangingPara("${block.marker} ${block.text}", FONT_MAIN, 22, 276, leftIndent = 540))
                        is AcademicBlock.Table ->
                            appendLine(buildBooktabsTableXml(block))
                        is AcademicBlock.Paragraph -> {
                            val consumedFig = FigureHelper.consumeFigureBlock(blocks, bi)
                            if (consumedFig != null) {
                                val (pngBytes, wPx, hPx) = FigureDiagramRenderer.renderFigurePngBytes(consumedFig.entry)
                                val imgIndex = figImages.size + 1
                                val relId = "rIdFig$imgIndex"
                                val docPrId = 10 + imgIndex
                                figImages += DocxEmbeddedImage(relId = relId, fileName = "fig_$docPrId.png", pngBytes = pngBytes)
                                appendLine(
                                    FigureDiagramRenderer.buildDocxFigureBlockXml(
                                        entry = consumedFig.entry,
                                        sourceLine = consumedFig.sourceLine,
                                        relId = relId,
                                        docPrId = docPrId,
                                        widthPx = wPx,
                                        heightPx = hPx,
                                        fontName = FONT_MAIN,
                                        captionHalfPt = 20,
                                        boldCaption = true
                                    )
                                )
                                bi = consumedFig.nextBlockIndex
                                continue
                            }
                            val isCaption = BaitulHikmahJournalHelper.isTableCaption(block.text)
                            val isSource = BaitulHikmahJournalHelper.isSourceLine(block.text)
                            when {
                                isCaption -> appendLine(styledPara(block.text, "center", FONT_MAIN, 20, false, false, "000000", 80, 40, 240))
                                isSource -> appendLine(styledPara(block.text, "left", FONT_MAIN, 18, false, true, "000000", 20, 80, 240))
                                else -> appendLine(bodyJustifyPara(block.text, FONT_MAIN, 22, 276))
                            }
                        }
                    }
                    bi++
                }
            }

            // DAFTAR PUSTAKA (APA 7th, alphabetical, cited-only)
            if (references.isNotEmpty()) {
                appendLine(styledPara("DAFTAR PUSTAKA", "left", FONT_MAIN, 22, true, false, "000000", 180, 60, 276))
                val citedSorted = BaitulHikmahJournalHelper.filterCitedAndSortAlphabetically(sections, references)
                citedSorted.forEachIndexed { idx, ref ->
                    val entry = CitationFormatter.formatBibliography(ref, CitationStyle.APA7, idx + 1)
                    appendLine(hangingPara(entry, FONT_MAIN, 22, 260, leftIndent = 720))
                }
            }
        }

        val sectPr = """
            <w:sectPr>
              <w:headerReference w:type="default" r:id="rIdHdrDefault"/>
              <w:footerReference w:type="default" r:id="rIdFtrDefault"/>
              <w:pgSz w:w="11906" w:h="16838"/>
              <w:pgMar w:top="1417" w:right="1417" w:bottom="1417" w:left="1417" w:header="567" w:footer="567" w:gutter="0"/>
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
    <w:rPrDefault><w:rPr><w:rFonts w:ascii="$FONT_MAIN" w:hAnsi="$FONT_MAIN" w:cs="$FONT_MAIN"/><w:color w:val="000000"/><w:sz w:val="22"/><w:szCs w:val="22"/></w:rPr></w:rPrDefault>
    <w:pPrDefault><w:pPr><w:spacing w:after="80" w:line="276" w:lineRule="auto"/></w:pPr></w:pPrDefault>
  </w:docDefaults>
</w:styles>"""

        val headerXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:hdr xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:tbl>
    <w:tblPr>
      <w:tblW w:w="9072" w:type="dxa"/>
      <w:tblBorders>
        <w:top w:val="none"/><w:left w:val="none"/>
        <w:bottom w:val="single" w:sz="10" w:space="0" w:color="212529"/>
        <w:right w:val="none"/><w:insideH w:val="none"/><w:insideV w:val="none"/>
      </w:tblBorders>
    </w:tblPr>
    <w:tblGrid><w:gridCol w:w="1300"/><w:gridCol w:w="7772"/></w:tblGrid>
    <w:tr>
      <w:tc>
        <w:tcPr>
          <w:tcW w:w="1300" w:type="dxa"/>
          <w:tcBorders>
            <w:top w:val="single" w:sz="6" w:space="0" w:color="424949"/>
            <w:left w:val="single" w:sz="6" w:space="0" w:color="424949"/>
            <w:bottom w:val="single" w:sz="12" w:space="0" w:color="D4A017"/>
            <w:right w:val="single" w:sz="6" w:space="0" w:color="00798C"/>
          </w:tcBorders>
          <w:vAlign w:val="center"/>
        </w:tcPr>
        ${styledPara("ABDI UNISAP", "center", FONT_MAIN, 14, true, false, "00798C", 40, 40, 200)}
      </w:tc>
      <w:tc>
        <w:tcPr><w:tcW w:w="7772" w:type="dxa"/><w:tcMar><w:left w:w="180" w:type="dxa"/><w:bottom w:w="60" w:type="dxa"/></w:tcMar></w:tcPr>
        ${styledPara(AbdiUnisapJournalHelper.JOURNAL_TITLE, "left", FONT_MAIN, 22, true, false, "000000", 0, 10, 220)}
        ${styledPara(volumeText, "left", FONT_MAIN, 18, false, false, "000000", 0, 10, 210)}
        ${styledPara(AbdiUnisapJournalHelper.ISSN_LINE, "left", FONT_MAIN, 17, false, false, "000000", 0, 10, 210)}
        ${styledPara(AbdiUnisapJournalHelper.WEBSITE_LINE, "left", FONT_MAIN, 17, false, false, "000000", 0, 10, 210)}
        ${styledPara(AbdiUnisapJournalHelper.EMAIL_LINE, "left", FONT_MAIN, 17, false, false, "000000", 0, 0, 210)}
      </w:tc>
    </w:tr>
  </w:tbl>
</w:hdr>"""

        val footerXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:ftr xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:p>
    <w:pPr><w:jc w:val="right"/></w:pPr>
    <w:r><w:rPr><w:rFonts w:ascii="$FONT_MAIN" w:hAnsi="$FONT_MAIN"/><w:sz w:val="17"/><w:color w:val="4B5563"/></w:rPr><w:t xml:space="preserve">${esc("${AbdiUnisapJournalHelper.JOURNAL_TITLE} | $volumeText  |  ")}</w:t></w:r>
    <w:fldSimple w:instr="PAGE"/>
  </w:p>
</w:ftr>"""

        val contentTypes = buildString {
            appendLine("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            appendLine("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
            appendLine("""  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
            appendLine("""  <Default Extension="xml" ContentType="application/xml"/>""")
            if (figImages.isNotEmpty()) {
                appendLine("""  <Default Extension="png" ContentType="image/png"/>""")
            }
            appendLine("""  <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>""")
            appendLine("""  <Override PartName="/word/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml"/>""")
            appendLine("""  <Override PartName="/word/header1.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.header+xml"/>""")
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
            appendLine("""  <Relationship Id="rIdHdrDefault" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/header" Target="header1.xml"/>""")
            appendLine("""  <Relationship Id="rIdFtrDefault" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/footer" Target="footer1.xml"/>""")
            figImages.forEach { img ->
                appendLine("""  <Relationship Id="${img.relId}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/image" Target="media/${img.fileName}"/>""")
            }
            appendLine("""</Relationships>""")
        }

        ZipOutputStream(FileOutputStream(outFile)).use { zos ->
            writeZip(zos, "[Content_Types].xml", contentTypes.toByteArray(Charsets.UTF_8))
            writeZip(zos, "_rels/.rels", rootRels.toByteArray(Charsets.UTF_8))
            writeZip(zos, "word/_rels/document.xml.rels", docRels.toByteArray(Charsets.UTF_8))
            writeZip(zos, "word/styles.xml", stylesXml.toByteArray(Charsets.UTF_8))
            writeZip(zos, "word/header1.xml", headerXml.toByteArray(Charsets.UTF_8))
            writeZip(zos, "word/footer1.xml", footerXml.toByteArray(Charsets.UTF_8))
            writeZip(zos, "word/document.xml", documentXml.toByteArray(Charsets.UTF_8))
            figImages.forEach { img -> writeZip(zos, "word/media/${img.fileName}", img.pngBytes) }
        }
    }

    private fun buildInfoAndAbstractTableXml(year: String, abstractId: String, keywords: List<String>): String {
        val cleanYear = year.trim().ifBlank { "2026" }
        val kwList = keywords.ifEmpty { listOf("Pengabdian", "Mitra", "Pemberdayaan") }
        val kwLines = kwList.mapIndexed { idx, kw ->
            val end = if (idx == kwList.lastIndex) "." else ";"
            styledPara("$kw$end", "left", FONT_MAIN, 19, false, false, "000000", 0, 10, 220)
        }.joinToString("")

        return """
            <w:tbl>
              <w:tblPr>
                <w:tblW w:w="9072" w:type="dxa"/>
                <w:tblBorders>
                  <w:top w:val="single" w:sz="10" w:space="0" w:color="000000"/>
                  <w:left w:val="none"/>
                  <w:bottom w:val="single" w:sz="10" w:space="0" w:color="000000"/>
                  <w:right w:val="none"/><w:insideH w:val="none"/><w:insideV w:val="none"/>
                </w:tblBorders>
              </w:tblPr>
              <w:tblGrid><w:gridCol w:w="2300"/><w:gridCol w:w="300"/><w:gridCol w:w="6472"/></w:tblGrid>
              <w:tr>
                <w:tc>
                  <w:tcPr><w:tcW w:w="2300" w:type="dxa"/><w:tcBorders><w:bottom w:val="single" w:sz="4" w:space="0" w:color="666666"/></w:tcBorders><w:tcMar><w:top w:w="80" w:type="dxa"/><w:bottom w:w="60" w:type="dxa"/></w:tcMar></w:tcPr>
                  ${styledPara("Info Artikel", "center", FONT_MAIN, 20, true, false, "000000", 0, 0, 220)}
                </w:tc>
                <w:tc><w:tcPr><w:tcW w:w="300" w:type="dxa"/></w:tcPr><w:p/></w:tc>
                <w:tc>
                  <w:tcPr><w:tcW w:w="6472" w:type="dxa"/><w:tcBorders><w:bottom w:val="single" w:sz="4" w:space="0" w:color="666666"/></w:tcBorders><w:tcMar><w:top w:w="80" w:type="dxa"/><w:bottom w:w="60" w:type="dxa"/></w:tcMar></w:tcPr>
                  ${styledPara("ABSTRAK", "center", FONT_MAIN, 20, true, false, "000000", 0, 0, 220)}
                </w:tc>
              </w:tr>
              <w:tr>
                <w:tc>
                  <w:tcPr><w:tcW w:w="2300" w:type="dxa"/><w:tcMar><w:top w:w="80" w:type="dxa"/><w:bottom w:w="100" w:type="dxa"/></w:tcMar></w:tcPr>
                  ${styledPara("Histori Artikel:", "left", FONT_MAIN, 19, true, false, "000000", 0, 40, 220)}
                  ${styledPara("Masuk:", "left", FONT_MAIN, 19, true, false, "000000", 0, 0, 210)}
                  ${styledPara("-- Desember $cleanYear", "left", FONT_MAIN, 19, false, false, "000000", 0, 30, 210)}
                  ${styledPara("Diterima:", "left", FONT_MAIN, 19, true, false, "000000", 0, 0, 210)}
                  ${styledPara("-- Desember $cleanYear", "left", FONT_MAIN, 19, false, false, "000000", 0, 30, 210)}
                  ${styledPara("Diterbitkan:", "left", FONT_MAIN, 19, true, false, "000000", 0, 0, 210)}
                  ${styledPara("-- Desember $cleanYear", "left", FONT_MAIN, 19, false, false, "000000", 0, 80, 210)}
                  ${styledPara("Kata Kunci:", "left", FONT_MAIN, 19, true, false, "000000", 0, 20, 210)}
                  $kwLines
                </w:tc>
                <w:tc><w:tcPr><w:tcW w:w="300" w:type="dxa"/></w:tcPr><w:p/></w:tc>
                <w:tc>
                  <w:tcPr><w:tcW w:w="6472" w:type="dxa"/><w:tcMar><w:top w:w="80" w:type="dxa"/><w:bottom w:w="100" w:type="dxa"/></w:tcMar></w:tcPr>
                  ${styledPara(abstractId, "both", FONT_MAIN, 20, false, false, "000000", 0, 0, 240)}
                </w:tc>
              </w:tr>
            </w:tbl>
        """.trimIndent()
    }

    private fun buildBooktabsTableXml(table: AcademicBlock.Table): String {
        val totalDxa = 9072
        val weights = AcademicTextFormatter.computeColumnWeights(table)
        val colWidths = IntArray(weights.size) { i -> (totalDxa * weights[i]).toInt().coerceAtLeast(600) }
        val borders = """
            <w:tblBorders>
              <w:top w:val="single" w:sz="10" w:space="0" w:color="000000"/>
              <w:left w:val="none"/>
              <w:bottom w:val="single" w:sz="10" w:space="0" w:color="000000"/>
              <w:right w:val="none"/><w:insideH w:val="none"/><w:insideV w:val="none"/>
            </w:tblBorders>
        """.trimIndent()
        return buildString {
            appendLine("""<w:tbl>""")
            appendLine("""  <w:tblPr><w:tblW w:w="$totalDxa" w:type="dxa"/>$borders</w:tblPr>""")
            appendLine("""  <w:tblGrid>${colWidths.joinToString("") { """<w:gridCol w:w="$it"/>""" }}</w:tblGrid>""")
            appendLine("""  <w:tr><w:trPr><w:tblHeader/></w:trPr>""")
            table.headers.forEachIndexed { idx, cell ->
                val cw = colWidths.getOrElse(idx) { 1200 }
                appendLine(
                    """    <w:tc><w:tcPr><w:tcW w:w="$cw" w:type="dxa"/>""" +
                        """<w:tcBorders><w:bottom w:val="single" w:sz="6" w:space="0" w:color="000000"/></w:tcBorders>""" +
                        """<w:tcMar><w:top w:w="70" w:type="dxa"/><w:bottom w:w="70" w:type="dxa"/><w:left w:w="80" w:type="dxa"/><w:right w:w="80" w:type="dxa"/></w:tcMar></w:tcPr>""" +
                        """${styledPara(cell, "left", FONT_MAIN, 19, true, false, "000000", 0, 0, 220)}</w:tc>"""
                )
            }
            appendLine("""  </w:tr>""")
            table.rows.forEach { row ->
                appendLine("""  <w:tr>""")
                colWidths.indices.forEach { idx ->
                    val cw = colWidths[idx]
                    val cell = row.getOrElse(idx) { "" }
                    appendLine(
                        """    <w:tc><w:tcPr><w:tcW w:w="$cw" w:type="dxa"/>""" +
                            """<w:tcMar><w:top w:w="60" w:type="dxa"/><w:bottom w:w="60" w:type="dxa"/><w:left w:w="80" w:type="dxa"/><w:right w:w="80" w:type="dxa"/></w:tcMar></w:tcPr>""" +
                            """${styledPara(cell, "left", FONT_MAIN, 19, false, false, "000000", 0, 0, 220)}</w:tc>"""
                    )
                }
                appendLine("""  </w:tr>""")
            }
            appendLine("""</w:tbl>""")
            appendLine(spacerPara(80))
        }
    }

    private fun styledPara(
        text: String,
        align: String,
        font: String,
        halfPt: Int,
        bold: Boolean,
        italic: Boolean,
        colorHex: String,
        before: Int,
        after: Int,
        lineVal: Int
    ): String =
        """<w:p><w:pPr><w:jc w:val="$align"/><w:spacing w:before="$before" w:after="$after" w:line="$lineVal" w:lineRule="auto"/></w:pPr>""" +
            """<w:r><w:rPr><w:rFonts w:ascii="$font" w:hAnsi="$font"/><w:color w:val="$colorHex"/><w:sz w:val="$halfPt"/>""" +
            """${if (bold) "<w:b/>" else ""}${if (italic) "<w:i/>" else ""}</w:rPr>""" +
            """<w:t xml:space="preserve">${esc(text)}</w:t></w:r></w:p>"""

    private fun bodyJustifyPara(text: String, font: String, halfPt: Int, lineVal: Int): String =
        """<w:p><w:pPr><w:jc w:val="both"/><w:ind w:firstLine="540"/><w:spacing w:after="60" w:line="$lineVal" w:lineRule="auto"/></w:pPr>""" +
            """<w:r><w:rPr><w:rFonts w:ascii="$font" w:hAnsi="$font"/><w:color w:val="000000"/><w:sz w:val="$halfPt"/></w:rPr><w:t xml:space="preserve">${esc(text)}</w:t></w:r></w:p>"""

    private fun hangingPara(text: String, font: String, halfPt: Int, lineVal: Int, leftIndent: Int = 720): String =
        """<w:p><w:pPr><w:jc w:val="both"/><w:ind w:left="$leftIndent" w:hanging="360"/><w:spacing w:after="60" w:line="$lineVal" w:lineRule="auto"/></w:pPr>""" +
            """<w:r><w:rPr><w:rFonts w:ascii="$font" w:hAnsi="$font"/><w:color w:val="000000"/><w:sz w:val="$halfPt"/></w:rPr><w:t xml:space="preserve">${esc(text)}</w:t></w:r></w:p>"""

    private fun spacerPara(after: Int): String =
        """<w:p><w:pPr><w:spacing w:after="$after"/></w:pPr></w:p>"""

    private fun esc(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    private fun writeZip(zos: ZipOutputStream, name: String, data: ByteArray) {
        zos.putNextEntry(ZipEntry(name))
        zos.write(data)
        zos.closeEntry()
    }
}
