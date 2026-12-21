package com.example.export

import android.content.Context
import com.example.data.model.AcademicDocument
import com.example.data.model.BaitulHikmahJournalHelper
import com.example.data.model.CitationStyle
import com.example.data.model.DocumentSection
import com.example.data.model.FigureHelper
import com.example.data.model.IchesJournalHelper
import com.example.data.model.ReferenceItem
import com.example.data.network.CitationFormatter
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Builder DOCX resmi sesuai template prosiding/jurnal
 * ICHES: International Conference on Humanity Education and Social.
 */
object IchesDocxBuilder {

    private const val FONT_MAIN = "Cambria"
    private const val ICHES_GREEN_HEX = "1B5E20"

    fun build(
        @Suppress("UNUSED_PARAMETER") context: Context,
        outFile: File,
        doc: AcademicDocument,
        sections: List<DocumentSection>,
        references: List<ReferenceItem>
    ) {
        val normalized = IchesJournalHelper.enforceDefaults(doc)
        val authorDisplay = normalized.authorName.trim().ifBlank { "Nama Penulis" }
        val affiliation = normalized.campusName.trim().ifBlank { IchesJournalHelper.AFFILIATION_DEFAULT }
        val email = normalized.authorEmail.trim().ifBlank { IchesJournalHelper.EMAIL_PLACEHOLDER }
        val titleText = normalized.title.trim().ifBlank { "JUDUL ARTIKEL ICHES" }.uppercase()

        val abstractSection = sections.firstOrNull { BaitulHikmahJournalHelper.isAbstractSection(it) }
        val absParts = BaitulHikmahJournalHelper.parseAbstractParts(
            rawContent = abstractSection?.content.orEmpty(),
            maxWords = IchesJournalHelper.ABSTRACT_MAX_WORDS
        )
        val bodySections = sections.filterNot { BaitulHikmahJournalHelper.isAbstractSection(it) }
        val figImages = mutableListOf<DocxEmbeddedImage>()

        val bodyXml = buildString {
            // Page 1 header table: Green-framed ICHES badge + Conference Title + horizontal rule
            appendLine(buildIchesHeaderTableXml())
            appendLine(spacerPara(200))

            // Title: ALL CAPS, Bold, Cambria 12 pt (sz=24), Centered
            appendLine(styledPara(titleText, "center", FONT_MAIN, 24, true, false, "000000", 0, 180, 260))

            // Author block without academic titles
            appendLine(styledPara("$authorDisplay\u00B9", "center", FONT_MAIN, 22, false, false, "000000", 0, 20, 240))
            appendLine(styledPara(affiliation, "center", FONT_MAIN, 22, false, false, "000000", 0, 20, 240))
            appendLine(styledPara("e-mail: \u00B9$email", "center", FONT_MAIN, 21, false, false, "000000", 0, 240, 240))

            // Bilingual Abstract/Abstrak (Cambria 12 pt, Italic, single spacing, max 200 words)
            if (absParts.abstractEn.isNotBlank() || absParts.abstractId.isNotBlank()) {
                appendLine(styledPara("Abstract/Abstrak", "center", FONT_MAIN, 24, true, false, "000000", 40, 100, 240))
            }
            if (absParts.abstractEn.isNotBlank()) {
                appendLine(labeledAbstractPara("Abstract: ", absParts.abstractEn))
                if (absParts.keywordsEn.isNotBlank()) {
                    appendLine(keywordPara("Keywords: ", absParts.keywordsEn, 120))
                }
            }
            if (absParts.abstractId.isNotBlank()) {
                appendLine(labeledAbstractPara("Abstrak: ", absParts.abstractId))
                if (absParts.keywordsId.isNotBlank()) {
                    appendLine(keywordPara("Kata Kunci: ", absParts.keywordsId, 180))
                }
            }

            // Body sections: A, B, C (1. Hasil, 2. Pembahasan), D
            var lastGroup = ""
            bodySections.forEach { sec ->
                val group = sec.chapterGroup.trim()
                val showGroupC = group.startsWith("C.", ignoreCase = true) && !group.equals(lastGroup, ignoreCase = true)
                if (showGroupC) {
                    appendLine(styledPara("C. Hasil dan Pembahasan/ Results And Discussion", "left", FONT_MAIN, 24, true, false, "000000", 160, 60, 240))
                }
                lastGroup = group

                val isSubUnderC = group.startsWith("C.", ignoreCase = true)
                appendLine(
                    styledPara(
                        text = sec.sectionTitle.trimEnd('.'),
                        align = "left",
                        font = FONT_MAIN,
                        halfPt = if (isSubUnderC) 23 else 24,
                        bold = true,
                        italic = false,
                        colorHex = "000000",
                        before = if (isSubUnderC) 100 else 160,
                        after = 60,
                        lineVal = 240,
                        leftIndent = if (isSubUnderC) 360 else 0
                    )
                )
                val blocks = AcademicTextFormatter.parseBlocks(sec.content)
                var bi = 0
                while (bi < blocks.size) {
                    when (val block = blocks[bi]) {
                        is AcademicBlock.Subheading ->
                            appendLine(styledPara(block.text.trimEnd('.'), "left", FONT_MAIN, 23, true, false, "000000", 100, 40, 240, leftIndent = if (isSubUnderC) 360 else 0))
                        is AcademicBlock.ListItem ->
                            appendLine(hangingPara("${block.marker} ${block.text}", FONT_MAIN, 23, 240, leftIndent = if (isSubUnderC) 720 else 540))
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
                                        captionHalfPt = 21,
                                        boldCaption = true
                                    )
                                )
                                bi = consumedFig.nextBlockIndex
                                continue
                            }
                            val isCaption = BaitulHikmahJournalHelper.isTableCaption(block.text)
                            val isSource = BaitulHikmahJournalHelper.isSourceLine(block.text)
                            when {
                                isCaption -> appendLine(styledPara(block.text, "center", FONT_MAIN, 21, false, false, "000000", 80, 40, 240))
                                isSource -> appendLine(styledPara(block.text, "left", FONT_MAIN, 20, false, false, "000000", 20, 100, 240))
                                else -> appendLine(bodyJustifyPara(block.text, FONT_MAIN, 23, 240))
                            }
                        }
                    }
                    bi++
                }
            }

            // Daftar Pustaka/ References (cited only, alphabetical A-Z)
            if (references.isNotEmpty()) {
                appendLine(styledPara("Daftar Pustaka/ References", "left", FONT_MAIN, 24, true, false, "000000", 180, 60, 240))
                val citedSorted = BaitulHikmahJournalHelper.filterCitedAndSortAlphabetically(sections, references)
                citedSorted.forEachIndexed { idx, ref ->
                    val entry = CitationFormatter.formatBibliography(ref, CitationStyle.APA7, idx + 1)
                    appendLine(hangingPara(entry, FONT_MAIN, 23, 240, leftIndent = 720))
                }
            }
        }

        val sectPr = """
            <w:sectPr>
              <w:headerReference w:type="default" r:id="rIdHdrDefault"/>
              <w:footerReference w:type="first" r:id="rIdFtrFirst"/>
              <w:footerReference w:type="default" r:id="rIdFtrDefault"/>
              <w:pgSz w:w="11906" w:h="16838"/>
              <w:pgMar w:top="1417" w:right="1417" w:bottom="1417" w:left="1417" w:header="708" w:footer="708" w:gutter="0"/>
              <w:titlePg/>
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
    <w:rPrDefault><w:rPr><w:rFonts w:ascii="$FONT_MAIN" w:hAnsi="$FONT_MAIN" w:cs="$FONT_MAIN"/><w:color w:val="000000"/><w:sz w:val="24"/><w:szCs w:val="24"/></w:rPr></w:rPrDefault>
    <w:pPrDefault><w:pPr><w:spacing w:after="80" w:line="240" w:lineRule="auto"/></w:pPr></w:pPrDefault>
  </w:docDefaults>
</w:styles>"""

        val headerDefaultXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:hdr xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:p>
    <w:pPr><w:jc w:val="left"/><w:spacing w:after="80"/></w:pPr>
    <w:r><w:rPr><w:rFonts w:ascii="$FONT_MAIN" w:hAnsi="$FONT_MAIN"/><w:i/><w:sz w:val="21"/><w:color w:val="000000"/></w:rPr><w:t xml:space="preserve">${esc(authorDisplay.take(72))}</w:t></w:r>
  </w:p>
</w:hdr>"""

        val footerFirstXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:ftr xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:p>
    <w:pPr><w:jc w:val="center"/></w:pPr>
    <w:r><w:rPr><w:rFonts w:ascii="$FONT_MAIN" w:hAnsi="$FONT_MAIN"/><w:sz w:val="20"/><w:color w:val="000000"/></w:rPr><w:t xml:space="preserve">${esc(IchesJournalHelper.FOOTER_LINE)}</w:t></w:r>
  </w:p>
</w:ftr>"""

        val footerDefaultXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:ftr xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:p>
    <w:pPr><w:jc w:val="right"/></w:pPr>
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
            appendLine("""  <Override PartName="/word/footer2.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.footer+xml"/>""")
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
            appendLine("""  <Relationship Id="rIdFtrFirst" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/footer" Target="footer1.xml"/>""")
            appendLine("""  <Relationship Id="rIdFtrDefault" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/footer" Target="footer2.xml"/>""")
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
            writeZip(zos, "word/header1.xml", headerDefaultXml.toByteArray(Charsets.UTF_8))
            writeZip(zos, "word/footer1.xml", footerFirstXml.toByteArray(Charsets.UTF_8))
            writeZip(zos, "word/footer2.xml", footerDefaultXml.toByteArray(Charsets.UTF_8))
            writeZip(zos, "word/document.xml", documentXml.toByteArray(Charsets.UTF_8))
            figImages.forEach { img -> writeZip(zos, "word/media/${img.fileName}", img.pngBytes) }
        }
    }

    private fun buildIchesHeaderTableXml(): String = """
        <w:tbl>
          <w:tblPr>
            <w:tblW w:w="9072" w:type="dxa"/>
            <w:tblBorders>
              <w:top w:val="none"/><w:left w:val="none"/>
              <w:bottom w:val="single" w:sz="10" w:space="6" w:color="000000"/>
              <w:right w:val="none"/><w:insideH w:val="none"/><w:insideV w:val="none"/>
            </w:tblBorders>
          </w:tblPr>
          <w:tblGrid><w:gridCol w:w="1350"/><w:gridCol w:w="7722"/></w:tblGrid>
          <w:tr>
            <w:tc>
              <w:tcPr>
                <w:tcW w:w="1350" w:type="dxa"/>
                <w:tcBorders>
                  <w:top w:val="single" w:sz="8" w:space="0" w:color="$ICHES_GREEN_HEX"/>
                  <w:left w:val="single" w:sz="8" w:space="0" w:color="$ICHES_GREEN_HEX"/>
                  <w:bottom w:val="single" w:sz="16" w:space="0" w:color="$ICHES_GREEN_HEX"/>
                  <w:right w:val="single" w:sz="8" w:space="0" w:color="$ICHES_GREEN_HEX"/>
                </w:tcBorders>
                <w:vAlign w:val="center"/>
                <w:tcMar><w:top w:w="120" w:type="dxa"/><w:bottom w:w="100" w:type="dxa"/><w:left w:w="80" w:type="dxa"/><w:right w:w="80" w:type="dxa"/></w:tcMar>
              </w:tcPr>
              ${styledPara("ICHES", "center", FONT_MAIN, 22, true, false, ICHES_GREEN_HEX, 0, 0, 220)}
            </w:tc>
            <w:tc>
              <w:tcPr>
                <w:tcW w:w="7722" w:type="dxa"/>
                <w:vAlign w:val="center"/>
                <w:tcMar><w:left w:w="220" w:type="dxa"/><w:bottom w:w="100" w:type="dxa"/></w:tcMar>
              </w:tcPr>
              ${styledPara(IchesJournalHelper.HEADER_TITLE, "left", FONT_MAIN, 22, false, false, "000000", 0, 0, 240)}
            </w:tc>
          </w:tr>
        </w:tbl>
    """.trimIndent()

    private fun buildBooktabsTableXml(table: AcademicBlock.Table): String {
        val totalDxa = 9072
        val weights = AcademicTextFormatter.computeColumnWeights(table)
        val colWidths = IntArray(weights.size) { i -> (totalDxa * weights[i]).toInt().coerceAtLeast(600) }
        val borders = """
            <w:tblBorders>
              <w:top w:val="single" w:sz="10" w:space="0" w:color="000000"/>
              <w:left w:val="none"/>
              <w:bottom w:val="single" w:sz="10" w:space="0" w:color="000000"/>
              <w:right w:val="none"/>
              <w:insideH w:val="single" w:sz="4" w:space="0" w:color="999999"/>
              <w:insideV w:val="none"/>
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
        lineVal: Int,
        leftIndent: Int = 0
    ): String {
        val indTag = if (leftIndent > 0) """<w:ind w:left="$leftIndent"/>""" else ""
        return """<w:p><w:pPr><w:jc w:val="$align"/>$indTag<w:spacing w:before="$before" w:after="$after" w:line="$lineVal" w:lineRule="auto"/></w:pPr>""" +
            """<w:r><w:rPr><w:rFonts w:ascii="$font" w:hAnsi="$font"/><w:color w:val="$colorHex"/><w:sz w:val="$halfPt"/>""" +
            """${if (bold) "<w:b/>" else ""}${if (italic) "<w:i/>" else ""}</w:rPr>""" +
            """<w:t xml:space="preserve">${esc(text)}</w:t></w:r></w:p>"""
    }

    private fun labeledAbstractPara(label: String, body: String): String =
        """<w:p><w:pPr><w:jc w:val="both"/><w:spacing w:after="80" w:line="240" w:lineRule="auto"/></w:pPr>""" +
            """<w:r><w:rPr><w:rFonts w:ascii="$FONT_MAIN" w:hAnsi="$FONT_MAIN"/><w:color w:val="000000"/><w:sz w:val="24"/><w:b/><w:i/></w:rPr><w:t xml:space="preserve">${esc(label)}</w:t></w:r>""" +
            """<w:r><w:rPr><w:rFonts w:ascii="$FONT_MAIN" w:hAnsi="$FONT_MAIN"/><w:color w:val="000000"/><w:sz w:val="24"/><w:i/></w:rPr><w:t xml:space="preserve">${esc(body)}</w:t></w:r></w:p>"""

    private fun keywordPara(label: String, terms: String, after: Int): String =
        """<w:p><w:pPr><w:jc w:val="both"/><w:spacing w:after="$after" w:line="240" w:lineRule="auto"/></w:pPr>""" +
            """<w:r><w:rPr><w:rFonts w:ascii="$FONT_MAIN" w:hAnsi="$FONT_MAIN"/><w:color w:val="000000"/><w:sz w:val="23"/><w:b/></w:rPr><w:t xml:space="preserve">${esc(label)}</w:t></w:r>""" +
            """<w:r><w:rPr><w:rFonts w:ascii="$FONT_MAIN" w:hAnsi="$FONT_MAIN"/><w:color w:val="000000"/><w:sz w:val="23"/></w:rPr><w:t xml:space="preserve">${esc(terms)}</w:t></w:r></w:p>"""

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
