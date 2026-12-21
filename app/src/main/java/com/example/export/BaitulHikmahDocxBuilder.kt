package com.example.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.example.R
import com.example.data.model.AcademicDocument
import com.example.data.model.BaitulHikmahJournalHelper
import com.example.data.model.CitationStyle
import com.example.data.model.DocumentSection
import com.example.data.model.FigureHelper
import com.example.data.model.ReferenceItem
import com.example.data.network.CitationFormatter
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Builder DOCX resmi & wajib untuk template Jurnal Baitul Hikmah
 * Abu Zairi College of Sharia Sciences (Institut KH Abu Zairi, Bondowoso).
 */
object BaitulHikmahDocxBuilder {

    private const val GREEN_HEX = "006B00"
    private const val GREEN_DARK_HEX = "005C00"
    private const val FONT_BODY = "Book Antiqua"
    private const val FONT_ABSTRACT = "Georgia"

    fun build(
        context: Context,
        outFile: File,
        doc: AcademicDocument,
        sections: List<DocumentSection>,
        references: List<ReferenceItem>
    ) {
        val normalized = BaitulHikmahJournalHelper.enforceDefaults(doc)
        val logoBytes = loadDrawablePngBytes(context, R.drawable.img_baitul_hikmah_logo)
        val ccBytes = loadDrawablePngBytes(context, R.drawable.img_cc_by_nc_nd)

        val authorDisplay = normalized.authorName.trim().ifBlank { "Nama Penulis" }
        val affiliation = normalized.campusName.trim().ifBlank { BaitulHikmahJournalHelper.AFFILIATION_DEFAULT }
        val email = normalized.authorEmail.trim().ifBlank { BaitulHikmahJournalHelper.EMAIL_PLACEHOLDER }
        val titleText = normalized.title.trim().ifBlank { "JUDUL ARTIKEL JURNAL BAITUL HIKMAH" }

        val abstractSection = sections.firstOrNull { BaitulHikmahJournalHelper.isAbstractSection(it) }
        val absParts = BaitulHikmahJournalHelper.parseAbstractParts(abstractSection?.content.orEmpty())
        val bodySections = sections.filterNot { BaitulHikmahJournalHelper.isAbstractSection(it) }

        val figImages = mutableListOf<DocxEmbeddedImage>()

        val bodyXml = buildString {
            // 3-column borderless official header table (Logo | Identity | Green ISSN Box)
            appendLine(buildHeaderTableXml(normalized.year, hasLogo = logoBytes != null))
            appendLine(spacerPara(160))

            // Title (14pt Book Antiqua Bold Centered Green)
            appendLine(centeredTitlePara(titleText.uppercase(), 28, GREEN_DARK_HEX, FONT_BODY, 180))

            // Author block (11pt Bold + 10pt Italic)
            appendLine(styledPara("$authorDisplay\u00B9", "center", FONT_BODY, 22, true, false, "000000", 0, 40, 240))
            appendLine(styledPara(affiliation, "center", FONT_BODY, 20, false, true, "000000", 0, 20, 240))
            appendLine(styledPara("email: $email", "center", FONT_BODY, 20, false, true, "000000", 0, 200, 240))

            // Bilingual Abstracts (Georgia 10pt Italic, Single Spacing)
            if (absParts.abstractEn.isNotBlank()) {
                appendLine(styledPara("Abstract:", "center", FONT_ABSTRACT, 20, true, false, "000000", 40, 40, 240))
                appendLine(indentedAbstractPara(absParts.abstractEn, FONT_ABSTRACT, 20, true))
                if (absParts.keywordsEn.isNotBlank()) {
                    appendLine(keywordPara("Keywords: ", absParts.keywordsEn, FONT_ABSTRACT, 20, 140))
                }
            }

            if (absParts.abstractId.isNotBlank()) {
                appendLine(styledPara("Abstrak:", "center", FONT_ABSTRACT, 20, true, false, "000000", 40, 40, 240))
                appendLine(indentedAbstractPara(absParts.abstractId, FONT_ABSTRACT, 20, true))
                if (absParts.keywordsId.isNotBlank()) {
                    appendLine(keywordPara("Kata Kunci: ", absParts.keywordsId, FONT_ABSTRACT, 20, 220))
                }
            }

            // Correspondence & CC BY-NC-ND table at bottom of Page 1
            appendLine(spacerPara(240))
            appendLine(buildCorrespondenceTableXml(email, hasCc = ccBytes != null))
            appendLine(pageBreakPara())

            // Main Body Sections (Pages 2+)
            bodySections.forEach { sec ->
                appendLine(sectionHeadingPara(sec.sectionTitle.trimEnd('.')))
                val blocks = AcademicTextFormatter.parseBlocks(sec.content)
                var bi = 0
                while (bi < blocks.size) {
                    when (val block = blocks[bi]) {
                        is AcademicBlock.Subheading ->
                            appendLine(styledPara(block.text.trimEnd('.'), "left", FONT_BODY, 22, true, false, "000000", 120, 60, 260))
                        is AcademicBlock.ListItem ->
                            appendLine(hangingPara("${block.marker} ${block.text}", FONT_BODY, 22, 276))
                        is AcademicBlock.Table ->
                            appendLine(buildAcademicTableXml(block))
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
                                        fontName = FONT_BODY,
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
                                isCaption -> appendLine(styledPara(block.text, "center", FONT_BODY, 21, true, false, "000000", 80, 60, 240))
                                isSource -> appendLine(styledPara(block.text, "left", FONT_BODY, 19, false, true, "000000", 20, 100, 240))
                                else -> appendLine(bodyJustifyPara(block.text, FONT_BODY, 22, 276))
                            }
                        }
                    }
                    bi++
                }
            }

            // Daftar Pustaka (APA 7 alphabetical)
            if (references.isNotEmpty()) {
                appendLine(sectionHeadingPara("Daftar Pustaka"))
                val citedSorted = BaitulHikmahJournalHelper.filterCitedAndSortAlphabetically(sections, references)
                citedSorted.forEachIndexed { idx, ref ->
                    val entry = CitationFormatter.formatBibliography(ref, CitationStyle.APA7, idx + 1)
                    appendLine(hangingPara(entry, FONT_BODY, 22, 276))
                }
            }
        }

        val sectPr = """
            <w:sectPr>
              <w:headerReference w:type="default" r:id="rIdHdrOdd"/>
              <w:headerReference w:type="even" r:id="rIdHdrEven"/>
              <w:footerReference w:type="default" r:id="rIdFtrOdd"/>
              <w:footerReference w:type="even" r:id="rIdFtrEven"/>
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

        val settingsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:settings xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:evenAndOddHeaders/>
</w:settings>"""

        val stylesXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:styles xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:docDefaults>
    <w:rPrDefault><w:rPr><w:rFonts w:ascii="$FONT_BODY" w:hAnsi="$FONT_BODY" w:cs="$FONT_BODY"/><w:color w:val="000000"/><w:sz w:val="22"/><w:szCs w:val="22"/></w:rPr></w:rPrDefault>
    <w:pPrDefault><w:pPr><w:spacing w:after="100" w:line="276" w:lineRule="auto"/></w:pPr></w:pPrDefault>
  </w:docDefaults>
</w:styles>"""

        val shortTitle = if (titleText.length > 52) titleText.take(49) + "..." else titleText
        val headerOddXml = buildRunningHeaderXml(shortTitle, alignRight = true)
        val headerEvenXml = buildRunningHeaderXml(authorDisplay.take(58), alignRight = false)
        val footerOddXml = buildPageNumFooterXml(alignRight = true)
        val footerEvenXml = buildPageNumFooterXml(alignRight = false)

        val contentTypes = buildString {
            appendLine("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            appendLine("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
            appendLine("""  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
            appendLine("""  <Default Extension="xml" ContentType="application/xml"/>""")
            if (logoBytes != null || ccBytes != null || figImages.isNotEmpty()) {
                appendLine("""  <Default Extension="png" ContentType="image/png"/>""")
            }
            appendLine("""  <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>""")
            appendLine("""  <Override PartName="/word/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml"/>""")
            appendLine("""  <Override PartName="/word/settings.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.settings+xml"/>""")
            appendLine("""  <Override PartName="/word/header1.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.header+xml"/>""")
            appendLine("""  <Override PartName="/word/header2.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.header+xml"/>""")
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
            appendLine("""  <Relationship Id="rIdSet" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/settings" Target="settings.xml"/>""")
            appendLine("""  <Relationship Id="rIdHdrOdd" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/header" Target="header1.xml"/>""")
            appendLine("""  <Relationship Id="rIdHdrEven" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/header" Target="header2.xml"/>""")
            appendLine("""  <Relationship Id="rIdFtrOdd" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/footer" Target="footer1.xml"/>""")
            appendLine("""  <Relationship Id="rIdFtrEven" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/footer" Target="footer2.xml"/>""")
            if (logoBytes != null) {
                appendLine("""  <Relationship Id="rIdLogoBh" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/image" Target="media/logo_baitul_hikmah.png"/>""")
            }
            if (ccBytes != null) {
                appendLine("""  <Relationship Id="rIdCcBadge" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/image" Target="media/cc_by_nc_nd.png"/>""")
            }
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
            writeZip(zos, "word/settings.xml", settingsXml.toByteArray(Charsets.UTF_8))
            writeZip(zos, "word/header1.xml", headerOddXml.toByteArray(Charsets.UTF_8))
            writeZip(zos, "word/header2.xml", headerEvenXml.toByteArray(Charsets.UTF_8))
            writeZip(zos, "word/footer1.xml", footerOddXml.toByteArray(Charsets.UTF_8))
            writeZip(zos, "word/footer2.xml", footerEvenXml.toByteArray(Charsets.UTF_8))
            writeZip(zos, "word/document.xml", documentXml.toByteArray(Charsets.UTF_8))
            if (logoBytes != null) writeZip(zos, "word/media/logo_baitul_hikmah.png", logoBytes)
            if (ccBytes != null) writeZip(zos, "word/media/cc_by_nc_nd.png", ccBytes)
            figImages.forEach { img -> writeZip(zos, "word/media/${img.fileName}", img.pngBytes) }
        }
    }

    private fun buildHeaderTableXml(year: String, hasLogo: Boolean): String {
        val noBorders = """
            <w:tblBorders>
              <w:top w:val="none"/><w:left w:val="none"/><w:bottom w:val="none"/>
              <w:right w:val="none"/><w:insideH w:val="none"/><w:insideV w:val="none"/>
            </w:tblBorders>
        """.trimIndent()
        val logoRun = if (hasLogo) inlineImageXml("rIdLogoBh", "logo_bh", 1, 792000, 850000) else ""
        return """
            <w:tbl>
              <w:tblPr><w:tblW w:w="9072" w:type="dxa"/>$noBorders</w:tblPr>
              <w:tblGrid><w:gridCol w:w="1550"/><w:gridCol w:w="5422"/><w:gridCol w:w="2100"/></w:tblGrid>
              <w:tr>
                <w:tc>
                  <w:tcPr><w:tcW w:w="1550" w:type="dxa"/><w:vAlign w:val="center"/></w:tcPr>
                  <w:p><w:pPr><w:jc w:val="center"/><w:spacing w:after="0"/></w:pPr>$logoRun</w:p>
                </w:tc>
                <w:tc>
                  <w:tcPr><w:tcW w:w="5422" w:type="dxa"/><w:vAlign w:val="center"/></w:tcPr>
                  ${styledPara(BaitulHikmahJournalHelper.JOURNAL_NAME, "left", FONT_BODY, 32, true, false, GREEN_DARK_HEX, 0, 20, 240)}
                  ${styledPara(BaitulHikmahJournalHelper.INSTITUTION_EN, "left", FONT_BODY, 22, true, false, GREEN_DARK_HEX, 0, 20, 240)}
                  ${styledPara(BaitulHikmahJournalHelper.volumeLine(year), "left", FONT_BODY, 19, true, true, GREEN_DARK_HEX, 0, 10, 240)}
                  ${styledPara(BaitulHikmahJournalHelper.DOI_LINE, "left", FONT_BODY, 18, false, true, GREEN_DARK_HEX, 0, 10, 240)}
                  ${styledPara(BaitulHikmahJournalHelper.ADDRESS_LINE, "left", FONT_BODY, 16, false, false, GREEN_DARK_HEX, 0, 10, 220)}
                  ${styledPara(BaitulHikmahJournalHelper.PHONE_LINE, "left", FONT_BODY, 16, false, false, GREEN_DARK_HEX, 0, 0, 220)}
                </w:tc>
                <w:tc>
                  <w:tcPr>
                    <w:tcW w:w="2100" w:type="dxa"/>
                    <w:shd w:val="clear" w:color="auto" w:fill="$GREEN_HEX"/>
                    <w:vAlign w:val="center"/>
                    <w:tcMar><w:top w:w="100" w:type="dxa"/><w:bottom w:w="100" w:type="dxa"/><w:left w:w="100" w:type="dxa"/><w:right w:w="80" w:type="dxa"/></w:tcMar>
                  </w:tcPr>
                  ${styledPara(BaitulHikmahJournalHelper.E_ISSN_LINE, "left", FONT_BODY, 17, false, false, "FFFFFF", 0, 20, 220)}
                  ${styledPara(BaitulHikmahJournalHelper.P_ISSN_LINE, "left", FONT_BODY, 17, false, false, "FFFFFF", 0, 0, 220)}
                </w:tc>
              </w:tr>
            </w:tbl>
        """.trimIndent()
    }

    private fun buildCorrespondenceTableXml(email: String, hasCc: Boolean): String {
        val noBorders = """
            <w:tblBorders>
              <w:top w:val="none"/><w:left w:val="none"/><w:bottom w:val="none"/>
              <w:right w:val="none"/><w:insideH w:val="none"/><w:insideV w:val="none"/>
            </w:tblBorders>
        """.trimIndent()
        val ccRun = if (hasCc) inlineImageXml("rIdCcBadge", "cc_badge", 2, 1000000, 392000) else ""
        return """
            <w:tbl>
              <w:tblPr><w:tblW w:w="9072" w:type="dxa"/>$noBorders</w:tblPr>
              <w:tblGrid><w:gridCol w:w="6972"/><w:gridCol w:w="2100"/></w:tblGrid>
              <w:tr>
                <w:tc>
                  <w:tcPr><w:tcW w:w="6972" w:type="dxa"/><w:vAlign w:val="center"/></w:tcPr>
                  <w:p><w:pPr><w:spacing w:after="0"/></w:pPr>
                    <w:r><w:rPr><w:rFonts w:ascii="$FONT_BODY" w:hAnsi="$FONT_BODY"/><w:color w:val="000000"/><w:sz w:val="18"/></w:rPr><w:t xml:space="preserve">Korespondensi Penulis email: </w:t></w:r>
                    <w:r><w:rPr><w:rFonts w:ascii="$FONT_BODY" w:hAnsi="$FONT_BODY"/><w:color w:val="1155CC"/><w:u w:val="single"/><w:sz w:val="18"/></w:rPr><w:t xml:space="preserve">${esc(email)}</w:t></w:r>
                  </w:p>
                </w:tc>
                <w:tc>
                  <w:tcPr><w:tcW w:w="2100" w:type="dxa"/><w:vAlign w:val="center"/></w:tcPr>
                  <w:p><w:pPr><w:jc w:val="right"/><w:spacing w:after="0"/></w:pPr>$ccRun</w:p>
                </w:tc>
              </w:tr>
            </w:tbl>
        """.trimIndent()
    }

    private fun buildRunningHeaderXml(text: String, alignRight: Boolean): String {
        val align = if (alignRight) "right" else "left"
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:hdr xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:p>
    <w:pPr>
      <w:jc w:val="$align"/>
      <w:pBdr><w:bottom w:val="double" w:sz="18" w:space="4" w:color="$GREEN_HEX"/></w:pBdr>
      <w:spacing w:after="80"/>
    </w:pPr>
    <w:r><w:rPr><w:rFonts w:ascii="$FONT_BODY" w:hAnsi="$FONT_BODY"/><w:i/><w:sz w:val="17"/><w:color w:val="000000"/></w:rPr><w:t xml:space="preserve">${esc(text)}</w:t></w:r>
  </w:p>
</w:hdr>"""
    }

    private fun buildPageNumFooterXml(alignRight: Boolean): String {
        val align = if (alignRight) "right" else "left"
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:ftr xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:p>
    <w:pPr><w:jc w:val="$align"/></w:pPr>
    <w:fldSimple w:instr="PAGE"/>
  </w:p>
</w:ftr>"""
    }

    private fun inlineImageXml(rId: String, name: String, docPrId: Int, cx: Int, cy: Int): String =
        """<w:r><w:drawing><wp:inline><wp:extent cx="$cx" cy="$cy"/><wp:docPr id="$docPrId" name="$name"/>""" +
            """<a:graphic><a:graphicData uri="http://schemas.openxmlformats.org/drawingml/2006/picture">""" +
            """<pic:pic><pic:nvPicPr><pic:cNvPr id="$docPrId" name="$name.png"/><pic:cNvPicPr/></pic:nvPicPr>""" +
            """<pic:blipFill><a:blip r:embed="$rId"/><a:stretch><a:fillRect/></a:stretch></pic:blipFill>""" +
            """<pic:spPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="$cx" cy="$cy"/></a:xfrm>""" +
            """<a:prstGeom prst="rect"><a:avLst/></a:prstGeom></pic:spPr></pic:pic>""" +
            """</a:graphicData></a:graphic></wp:inline></w:drawing></w:r>"""

    private fun centeredTitlePara(text: String, halfPt: Int, colorHex: String, font: String, after: Int): String =
        styledPara(text, "center", font, halfPt, true, false, colorHex, 0, after, 276)

    private fun sectionHeadingPara(text: String): String =
        styledPara(text, "left", FONT_BODY, 23, true, false, GREEN_DARK_HEX, 180, 60, 260)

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

    private fun indentedAbstractPara(text: String, font: String, halfPt: Int, italic: Boolean): String =
        """<w:p><w:pPr><w:jc w:val="both"/><w:ind w:left="480" w:right="480"/><w:spacing w:after="60" w:line="240" w:lineRule="auto"/></w:pPr>""" +
            """<w:r><w:rPr><w:rFonts w:ascii="$font" w:hAnsi="$font"/><w:color w:val="000000"/><w:sz w:val="$halfPt"/>${if (italic) "<w:i/>" else ""}</w:rPr>""" +
            """<w:t xml:space="preserve">${esc(text)}</w:t></w:r></w:p>"""

    private fun keywordPara(label: String, terms: String, font: String, halfPt: Int, after: Int): String =
        """<w:p><w:pPr><w:jc w:val="both"/><w:ind w:left="480" w:right="480"/><w:spacing w:after="$after" w:line="240" w:lineRule="auto"/></w:pPr>""" +
            """<w:r><w:rPr><w:rFonts w:ascii="$font" w:hAnsi="$font"/><w:color w:val="000000"/><w:sz w:val="$halfPt"/><w:b/></w:rPr><w:t xml:space="preserve">${esc(label)}</w:t></w:r>""" +
            """<w:r><w:rPr><w:rFonts w:ascii="$font" w:hAnsi="$font"/><w:color w:val="000000"/><w:sz w:val="$halfPt"/></w:rPr><w:t xml:space="preserve">${esc(terms)}</w:t></w:r></w:p>"""

    private fun bodyJustifyPara(text: String, font: String, halfPt: Int, lineVal: Int): String =
        """<w:p><w:pPr><w:jc w:val="both"/><w:ind w:firstLine="720"/><w:spacing w:after="80" w:line="$lineVal" w:lineRule="auto"/></w:pPr>""" +
            """<w:r><w:rPr><w:rFonts w:ascii="$font" w:hAnsi="$font"/><w:color w:val="000000"/><w:sz w:val="$halfPt"/></w:rPr><w:t xml:space="preserve">${esc(text)}</w:t></w:r></w:p>"""

    private fun hangingPara(text: String, font: String, halfPt: Int, lineVal: Int): String =
        """<w:p><w:pPr><w:jc w:val="both"/><w:ind w:left="720" w:hanging="360"/><w:spacing w:after="80" w:line="$lineVal" w:lineRule="auto"/></w:pPr>""" +
            """<w:r><w:rPr><w:rFonts w:ascii="$font" w:hAnsi="$font"/><w:color w:val="000000"/><w:sz w:val="$halfPt"/></w:rPr><w:t xml:space="preserve">${esc(text)}</w:t></w:r></w:p>"""

    private fun spacerPara(after: Int): String =
        """<w:p><w:pPr><w:spacing w:after="$after"/></w:pPr></w:p>"""

    private fun buildAcademicTableXml(table: AcademicBlock.Table): String {
        val totalDxa = 9072
        val weights = AcademicTextFormatter.computeColumnWeights(table)
        val colWidths = IntArray(weights.size) { i -> (totalDxa * weights[i]).toInt().coerceAtLeast(600) }
        val borders = """
            <w:tblBorders>
              <w:top w:val="single" w:sz="6" w:space="0" w:color="1F2937"/>
              <w:left w:val="single" w:sz="6" w:space="0" w:color="1F2937"/>
              <w:bottom w:val="single" w:sz="6" w:space="0" w:color="1F2937"/>
              <w:right w:val="single" w:sz="6" w:space="0" w:color="1F2937"/>
              <w:insideH w:val="single" w:sz="4" w:space="0" w:color="374151"/>
              <w:insideV w:val="single" w:sz="4" w:space="0" w:color="374151"/>
            </w:tblBorders>
        """.trimIndent()
        return buildString {
            appendLine("""<w:tbl>""")
            appendLine("""  <w:tblPr><w:tblW w:w="$totalDxa" w:type="dxa"/>$borders</w:tblPr>""")
            appendLine("""  <w:tblGrid>${colWidths.joinToString("") { """<w:gridCol w:w="$it"/>""" }}</w:tblGrid>""")
            // Header row
            appendLine("""  <w:tr><w:trPr><w:tblHeader/></w:trPr>""")
            table.headers.forEachIndexed { idx, cell ->
                val cw = colWidths.getOrElse(idx) { 1200 }
                appendLine(
                    """    <w:tc><w:tcPr><w:tcW w:w="$cw" w:type="dxa"/>""" +
                        """<w:shd w:val="clear" w:color="auto" w:fill="E9F2E9"/>""" +
                        """<w:tcMar><w:top w:w="80" w:type="dxa"/><w:bottom w:w="80" w:type="dxa"/><w:left w:w="90" w:type="dxa"/><w:right w:w="90" w:type="dxa"/></w:tcMar></w:tcPr>""" +
                        """${styledPara(cell, "left", FONT_BODY, 18, true, false, "000000", 0, 0, 220)}</w:tc>"""
                )
            }
            appendLine("""  </w:tr>""")
            // Data rows
            table.rows.forEach { row ->
                appendLine("""  <w:tr>""")
                colWidths.indices.forEach { idx ->
                    val cw = colWidths[idx]
                    val cell = row.getOrElse(idx) { "" }
                    appendLine(
                        """    <w:tc><w:tcPr><w:tcW w:w="$cw" w:type="dxa"/>""" +
                            """<w:tcMar><w:top w:w="70" w:type="dxa"/><w:bottom w:w="70" w:type="dxa"/><w:left w:w="90" w:type="dxa"/><w:right w:w="90" w:type="dxa"/></w:tcMar></w:tcPr>""" +
                            """${styledPara(cell, "left", FONT_BODY, 18, false, false, "000000", 0, 0, 220)}</w:tc>"""
                    )
                }
                appendLine("""  </w:tr>""")
            }
            appendLine("""</w:tbl>""")
            appendLine(spacerPara(100))
        }
    }

    private fun pageBreakPara(): String =
        """<w:p><w:r><w:br w:type="page"/></w:r></w:p>"""

    private fun loadDrawablePngBytes(context: Context, resId: Int): ByteArray? = runCatching {
        val bmp = BitmapFactory.decodeResource(context.resources, resId) ?: return null
        ByteArrayOutputStream().use { baos ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, baos)
            baos.toByteArray()
        }
    }.getOrNull()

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
