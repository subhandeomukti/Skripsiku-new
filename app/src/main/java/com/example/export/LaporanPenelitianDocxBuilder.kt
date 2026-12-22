package com.example.export

import android.content.Context
import com.example.data.model.AcademicDocument
import com.example.data.model.BaitulHikmahJournalHelper
import com.example.data.model.CitationStyle
import com.example.data.model.DocumentSection
import com.example.data.model.FigureHelper
import com.example.data.model.IazMakalahLogoProvider
import com.example.data.model.LaporanPenelitianHelper
import com.example.data.model.ReferenceItem
import com.example.data.network.CitationFormatter
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.roundToInt

/**
 * Builder DOCX native untuk Template Laporan Penelitian (STIS Abu Zairi / LP2M):
 * - Sampul Depan (LAPORAN PENELITIAN, Judul, Logo, Tabel TIM PENELITI, Institusi & Tahun)
 * - HALAMAN PENGESAHAN (Tabel 13 baris + Kolom tanda tangan Ketua LP2M & Ketua Peneliti)
 * - KATA PENGANTAR
 * - DAFTAR ISI (pemimpin titik)
 * - ABSTRAK & ABSTRACT
 * - BAB I PENDAHULUAN .. BAB VI PENUTUP (termasuk Tabel 1.1 & Bagan Kerangka Berfikir)
 * - DAFTAR PUSTAKA (APA 7th Edition)
 * - LAMPIRAN 1 DOKUMENTASI PENELITIAN
 */
object LaporanPenelitianDocxBuilder {

    fun build(
        context: Context,
        outFile: File,
        doc: AcademicDocument,
        sections: List<DocumentSection>,
        references: List<ReferenceItem>
    ): File {
        val norm = LaporanPenelitianHelper.enforceDefaults(doc)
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

    private fun buildBodyXml(
        doc: AcademicDocument,
        sections: List<DocumentSection>,
        references: List<ReferenceItem>,
        hasLogo: Boolean,
        logoAspectRatio: Double,
        figImages: MutableList<DocxEmbeddedImage>
    ): String = buildString {
        // ============ SAMPUL DEPAN ============
        appendLine(centeredPara("LAPORAN PENELITIAN", true, 26, 260, 420))
        val quotedTitle = "\"${doc.title.trim().ifBlank { "[TULIS JUDUL PENELITIAN ANDA DI SINI]" }.uppercase()}\""
        appendLine(centeredPara(quotedTitle, true, 28, 360, 0))
        if (hasLogo) {
            appendLine(buildLogoXml(logoAspectRatio))
        }
        appendLine(centeredPara("TIM PENELITI:", true, 24, 140, 160))
        val timRows = LaporanPenelitianHelper.parseTimPeneliti(doc)
        val timTable = AcademicBlock.Table(
            headers = listOf("NAMA", "NIDN / NIM / NPM", "JABATAN"),
            rows = timRows.map { listOf(it.nama, it.idNumber, it.jabatan) }
        )
        appendLine(buildTableXml(timTable, weightsOverride = floatArrayOf(0.46f, 0.34f, 0.20f), centerHeader = true))
        appendLine(centeredPara(doc.campusName.trim().ifBlank { LaporanPenelitianHelper.DEFAULT_INSTITUTION }.uppercase(), true, 24, 80, 420))
        appendLine(centeredPara(doc.year.trim().ifBlank { LaporanPenelitianHelper.DEFAULT_YEAR }, true, 24, 0, 0))

        // ============ HALAMAN PENGESAHAN ============
        appendLine(pageBreak())
        appendLine(heading1Para("HALAMAN PENGESAHAN", 260))
        val meta = LaporanPenelitianHelper.parsePengesahanMetadata(doc)
        appendLine(buildPengesahanMetadataTableXml(meta))
        appendLine(buildPengesahanSignaturesXml(meta))

        // ============ KATA PENGANTAR ============
        val kpSec = sections.firstOrNull { LaporanPenelitianHelper.isKataPengantarSection(it) }
        appendLine(pageBreak())
        appendLine(heading1Para("KATA PENGANTAR", 240))
        val kpParts = LaporanPenelitianHelper.splitKataPengantar(kpSec?.content.orEmpty(), doc)
        renderBlocks(
            sectionTitle = "Kata Pengantar",
            raw = kpParts.bodyParagraphs,
            sb = this,
            firstIndent = true,
            figImages = figImages
        )
        appendLine(rightPara(kpParts.placeDateLine, 24, 720, 280))
        appendLine(rightPara(kpParts.authorLine, 24, 40, 0, bold = true))

        // ============ DAFTAR ISI ============
        val bab1 = sections.filter { it.chapterGroup.equals(LaporanPenelitianHelper.GROUP_BAB_I, ignoreCase = true) }
        val bab2 = sections.filter { it.chapterGroup.equals(LaporanPenelitianHelper.GROUP_BAB_II, ignoreCase = true) }
        val bab3 = sections.filter { it.chapterGroup.equals(LaporanPenelitianHelper.GROUP_BAB_III, ignoreCase = true) }
        val bab4 = sections.filter { it.chapterGroup.equals(LaporanPenelitianHelper.GROUP_BAB_IV, ignoreCase = true) }
        val bab5 = sections.filter { it.chapterGroup.equals(LaporanPenelitianHelper.GROUP_BAB_V, ignoreCase = true) }
        val bab6 = sections.filter { it.chapterGroup.equals(LaporanPenelitianHelper.GROUP_BAB_VI, ignoreCase = true) }
        val lampiran = sections.filter { LaporanPenelitianHelper.isLampiranSection(it) }
        val sortedRefs = BaitulHikmahJournalHelper.filterCitedAndSortAlphabetically(sections, references)
            .ifEmpty { references }

        appendLine(pageBreak())
        appendLine(heading1Para("DAFTAR ISI", 240))
        appendLine(tocPara("LAPORAN PENELITIAN", false, 0, "i"))
        appendLine(tocPara("HALAMAN PENGESAHAN", false, 0, "ii"))
        appendLine(tocPara("KATA PENGANTAR", false, 0, "iii"))
        appendLine(tocPara("DAFTAR ISI", false, 0, "iv"))
        appendLine(tocPara("ABSTRAK / ABSTRACT", false, 0, "v"))
        appendLine(tocPara("BAB I PENDAHULUAN", true, 0, "1"))
        bab1.forEach { appendLine(tocPara(it.sectionTitle.trimEnd('.'), false, 360, "[hal]")) }
        appendLine(tocPara("BAB II KAJIAN PUSTAKA", true, 0, "[hal]"))
        bab2.forEach { appendLine(tocPara(it.sectionTitle.trimEnd('.'), false, 360, "[hal]")) }
        appendLine(tocPara("BAB III METODOLOGI PENELITIAN", true, 0, "[hal]"))
        bab3.forEach { appendLine(tocPara(it.sectionTitle.trimEnd('.'), false, 360, "[hal]")) }
        appendLine(tocPara("BAB IV HASIL DAN PEMBAHASAN", true, 0, "[hal]"))
        appendLine(tocPara("BAB V PEMBAHASAN", true, 0, "[hal]"))
        appendLine(tocPara("BAB VI PENUTUP", true, 0, "[hal]"))
        bab6.forEach { appendLine(tocPara(it.sectionTitle.trimEnd('.'), false, 360, "[hal]")) }
        if (sortedRefs.isNotEmpty()) appendLine(tocPara("DAFTAR PUSTAKA", false, 0, "[hal]"))
        appendLine(tocPara("LAMPIRAN", false, 0, "[hal]"))

        // ============ ABSTRAK & ABSTRACT ============
        val abstrakSec = sections.firstOrNull { LaporanPenelitianHelper.isAbstrakSection(it) }
        val absParts = LaporanPenelitianHelper.splitAbstrakAndAbstract(abstrakSec?.content.orEmpty(), doc)
        appendLine(pageBreak())
        appendLine(heading1Para("ABSTRAK", 200))
        appendLine(leftBoldPara(absParts.idHeader, 120))
        appendLine(bodyPara(absParts.idBody, firstIndent = true))
        appendLine(labeledPara("Kata Kunci:", absParts.idKeywords))
        appendLine(heading1Para("ABSTRACT", 200, before = 280))
        appendLine(leftBoldPara(absParts.enHeader, 120))
        appendLine(bodyPara(absParts.enBody, firstIndent = true))
        appendLine(labeledPara("Keywords:", absParts.enKeywords))

        // ============ BAB I .. BAB VI ============
        fun appendChapter(headLines: List<String>, list: List<DocumentSection>) {
            appendLine(pageBreak())
            headLines.forEachIndexed { idx, hl ->
                appendLine(heading1Para(hl, if (idx == headLines.lastIndex) 220 else 40))
            }
            list.forEach { sec ->
                appendLine(subheadingPara(sec.sectionTitle.trimEnd('.')))
                val stripped = LaporanPenelitianHelper.stripLeadingDuplicateTitle(sec.sectionTitle, sec.content)
                renderBlocks(
                    sectionTitle = sec.sectionTitle,
                    raw = stripped,
                    sb = this,
                    firstIndent = true,
                    figImages = figImages
                )
            }
        }

        appendChapter(listOf("BAB I", "PENDAHULUAN"), bab1)
        appendChapter(listOf("BAB II", "KAJIAN PUSTAKA"), bab2)
        appendChapter(listOf("BAB III", "METODOLOGI PENELITIAN"), bab3)
        appendChapter(listOf("BAB IV", "HASIL DAN PEMBAHASAN"), bab4)
        appendChapter(listOf("BAB V", "PEMBAHASAN"), bab5)
        appendChapter(listOf("BAB VI", "PENUTUP"), bab6)

        // ============ DAFTAR PUSTAKA (APA 7) ============
        if (sortedRefs.isNotEmpty()) {
            appendLine(pageBreak())
            appendLine(heading1Para("DAFTAR PUSTAKA", 240))
            sortedRefs.forEachIndexed { idx, ref ->
                val spans = CitationFormatter.formatBibliographySpans(ref, CitationStyle.APA7, idx + 1)
                appendLine(apa7BibliographyPara(spans))
            }
        }

        // ============ LAMPIRAN 1 DOKUMENTASI PENELITIAN ============
        appendLine(pageBreak())
        appendLine(heading1Para("LAMPIRAN 1", 40))
        appendLine(heading1Para("DOKUMENTASI PENELITIAN", 240))
        val nonEmptyLampiran = lampiran.filter { it.content.isNotBlank() }
        if (nonEmptyLampiran.isNotEmpty()) {
            nonEmptyLampiran.forEach { sec ->
                renderBlocks(sec.sectionTitle, sec.content, this, firstIndent = false, figImages = figImages)
            }
        } else {
            appendLine(centeredPara("[Tempel Foto / Dokumentasi Kegiatan Penelitian di Sini]", false, 22, 240, 240))
        }
    }

    private fun renderBlocks(
        sectionTitle: String,
        raw: String,
        sb: StringBuilder,
        firstIndent: Boolean,
        figImages: MutableList<DocxEmbeddedImage>
    ) {
        val rawBlocks = AcademicTextFormatter.parseBlocks(raw)
        val blocks = AcademicTextFormatter.filterOutDuplicateHeading(sectionTitle, rawBlocks)
        var bi = 0
        while (bi < blocks.size) {
            when (val b = blocks[bi]) {
                is AcademicBlock.Subheading -> {
                    if (b.text.startsWith("Tabel ", ignoreCase = true)) {
                        sb.appendLine(centeredPara(b.text, true, 22, 80, 120))
                    } else {
                        sb.appendLine(subheadingPara(b.text.trimEnd('.')))
                    }
                }
                is AcademicBlock.ListItem -> sb.appendLine(listItemPara(b.marker, b.text))
                is AcademicBlock.Table -> sb.appendLine(buildTableXml(b, centerHeader = true))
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
                    when {
                        t.startsWith("Tabel ", ignoreCase = true) && t.length < 140 ->
                            sb.appendLine(centeredPara(t, true, 22, 80, 120))
                        t.startsWith("Sumber:", ignoreCase = true) ->
                            sb.appendLine(italicPara(t))
                        t.startsWith("Assalamu", ignoreCase = true) ->
                            sb.appendLine(bodyPara(t, firstIndent = false, justify = false))
                        else ->
                            sb.appendLine(bodyPara(t, firstIndent = firstIndent))
                    }
                }
            }
            bi++
        }
    }

    private fun buildPengesahanMetadataTableXml(meta: com.example.data.model.PengesahanMetadata): String {
        val rows = listOf(
            "Judul Penelitian" to meta.judulPenelitian,
            "Peneliti" to meta.peneliti,
            "Tempat, Tanggal Lahir" to meta.tempatTanggalLahir,
            "NIDN / NUPTK / NIM" to meta.nidnOrNim,
            "Jabatan Fungsional" to meta.jabatanFungsional,
            "Institusi / Prodi" to meta.institusiProdi,
            "Alamat" to meta.alamat,
            "Nomor HP" to meta.nomorHp,
            "E-mail" to meta.email,
            "Lama Penelitian" to meta.lamaPenelitian,
            "Biaya yang diperlukan" to meta.biayaDiperlukan,
            "Sumber dari luar PT" to meta.sumberLuarPt,
            "Sumber dari PT" to meta.sumberPt
        )
        val noBorders = """
            <w:tblBorders>
              <w:top w:val="none"/><w:left w:val="none"/><w:bottom w:val="none"/><w:right w:val="none"/>
              <w:insideH w:val="none"/><w:insideV w:val="none"/>
            </w:tblBorders>
        """.trimIndent()
        return buildString {
            appendLine("""<w:tbl><w:tblPr><w:tblW w:w="8600" w:type="dxa"/>$noBorders</w:tblPr>""")
            appendLine("""<w:tblGrid><w:gridCol w:w="2800"/><w:gridCol w:w="300"/><w:gridCol w:w="5500"/></w:tblGrid>""")
            rows.forEach { (k, v) ->
                appendLine("""<w:tr>""")
                appendLine("""<w:tc><w:tcPr><w:tcW w:w="2800" w:type="dxa"/></w:tcPr><w:p><w:pPr><w:spacing w:after="40" w:line="300" w:lineRule="auto"/></w:pPr><w:r><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:sz w:val="24"/></w:rPr><w:t xml:space="preserve">${esc(k)}</w:t></w:r></w:p></w:tc>""")
                appendLine("""<w:tc><w:tcPr><w:tcW w:w="300" w:type="dxa"/></w:tcPr><w:p><w:pPr><w:spacing w:after="40" w:line="300" w:lineRule="auto"/></w:pPr><w:r><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:sz w:val="24"/></w:rPr><w:t>:</w:t></w:r></w:p></w:tc>""")
                appendLine("""<w:tc><w:tcPr><w:tcW w:w="5500" w:type="dxa"/></w:tcPr><w:p><w:pPr><w:spacing w:after="40" w:line="300" w:lineRule="auto"/></w:pPr><w:r><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:sz w:val="24"/></w:rPr><w:t xml:space="preserve">${esc(v)}</w:t></w:r></w:p></w:tc>""")
                appendLine("""</w:tr>""")
            }
            appendLine("""</w:tbl><w:p><w:pPr><w:spacing w:after="240"/></w:pPr></w:p>""")
        }
    }

    private fun buildPengesahanSignaturesXml(meta: com.example.data.model.PengesahanMetadata): String {
        val noBorders = """
            <w:tblBorders>
              <w:top w:val="none"/><w:left w:val="none"/><w:bottom w:val="none"/><w:right w:val="none"/>
              <w:insideH w:val="none"/><w:insideV w:val="none"/>
            </w:tblBorders>
        """.trimIndent()
        return """
            <w:tbl><w:tblPr><w:tblW w:w="8600" w:type="dxa"/>$noBorders</w:tblPr>
              <w:tblGrid><w:gridCol w:w="4300"/><w:gridCol w:w="4300"/></w:tblGrid>
              <w:tr>
                <w:tc><w:tcPr><w:tcW w:w="4300" w:type="dxa"/></w:tcPr>
                  <w:p><w:pPr><w:spacing w:after="20" w:line="300"/></w:pPr><w:r><w:t>Mengetahui,</w:t></w:r></w:p>
                  <w:p><w:pPr><w:spacing w:after="840" w:line="300"/></w:pPr><w:r><w:t>Ketua LP2M</w:t></w:r></w:p>
                  <w:p><w:pPr><w:spacing w:after="20" w:line="300"/></w:pPr><w:r><w:rPr><w:b/></w:rPr><w:t xml:space="preserve">${esc(meta.namaKetuaLp2m)}</w:t></w:r></w:p>
                  <w:p><w:pPr><w:spacing w:after="0" w:line="300"/></w:pPr><w:r><w:t xml:space="preserve">NIDN. ${esc(meta.nidnKetuaLp2m)}</w:t></w:r></w:p>
                </w:tc>
                <w:tc><w:tcPr><w:tcW w:w="4300" w:type="dxa"/></w:tcPr>
                  <w:p><w:pPr><w:spacing w:after="20" w:line="300"/></w:pPr><w:r><w:t xml:space="preserve">${esc("${meta.kota}, ${meta.bulanTahun}")}</w:t></w:r></w:p>
                  <w:p><w:pPr><w:spacing w:after="840" w:line="300"/></w:pPr><w:r><w:t>Ketua Peneliti</w:t></w:r></w:p>
                  <w:p><w:pPr><w:spacing w:after="20" w:line="300"/></w:pPr><w:r><w:rPr><w:b/></w:rPr><w:t xml:space="preserve">${esc(meta.peneliti)}</w:t></w:r></w:p>
                  <w:p><w:pPr><w:spacing w:after="0" w:line="300"/></w:pPr><w:r><w:t xml:space="preserve">NIDN. ${esc(meta.nidnOrNim)}</w:t></w:r></w:p>
                </w:tc>
              </w:tr>
            </w:tbl>
        """.trimIndent()
    }

    private fun buildLogoXml(aspectRatio: Double): String {
        val heightEmu = (4.2 * 360000).roundToInt()
        val widthEmu = (heightEmu * aspectRatio.coerceIn(0.4, 2.5)).roundToInt()
        return """
            <w:p><w:pPr><w:jc w:val="center"/><w:spacing w:before="80" w:after="360"/></w:pPr>
            <w:r><w:drawing><wp:inline><wp:extent cx="$widthEmu" cy="$heightEmu"/><wp:docPr id="1" name="LogoSTIS"/>
            <a:graphic><a:graphicData uri="http://schemas.openxmlformats.org/drawingml/2006/picture">
            <pic:pic><pic:nvPicPr><pic:cNvPr id="0" name="iaz_logo.png"/><pic:cNvPicPr/></pic:nvPicPr>
            <pic:blipFill><a:blip r:embed="rIdLogo"/><a:stretch><a:fillRect/></a:stretch></pic:blipFill>
            <pic:spPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="$widthEmu" cy="$heightEmu"/></a:xfrm>
            <a:prstGeom prst="rect"><a:avLst/></a:prstGeom></pic:spPr></pic:pic>
            </a:graphicData></a:graphic></wp:inline></w:drawing></w:r></w:p>
        """.trimIndent()
    }

    private fun buildTableXml(
        table: AcademicBlock.Table,
        weightsOverride: FloatArray? = null,
        centerHeader: Boolean = false
    ): String {
        val totalDxa = 8600
        val weights = weightsOverride ?: AcademicTextFormatter.computeColumnWeights(table)
        val colW = IntArray(weights.size) { i -> (totalDxa * weights[i]).toInt().coerceAtLeast(600) }
        val borders = """
            <w:tblBorders>
              <w:top w:val="single" w:sz="8" w:space="0" w:color="000000"/>
              <w:left w:val="single" w:sz="8" w:space="0" w:color="000000"/>
              <w:bottom w:val="single" w:sz="8" w:space="0" w:color="000000"/>
              <w:right w:val="single" w:sz="8" w:space="0" w:color="000000"/>
              <w:insideH w:val="single" w:sz="6" w:space="0" w:color="000000"/>
              <w:insideV w:val="single" w:sz="6" w:space="0" w:color="000000"/>
            </w:tblBorders>
        """.trimIndent()
        val jcHdr = if (centerHeader) """<w:jc w:val="center"/>""" else ""
        return buildString {
            appendLine("""<w:tbl>""")
            appendLine("""  <w:tblPr><w:tblW w:w="$totalDxa" w:type="dxa"/>$borders</w:tblPr>""")
            appendLine("""  <w:tblGrid>${colW.joinToString("") { """<w:gridCol w:w="$it"/>""" }}</w:tblGrid>""")
            appendLine("""  <w:tr><w:trPr><w:tblHeader/></w:trPr>""")
            table.headers.forEachIndexed { i, c ->
                val cw = colW.getOrElse(i) { 1200 }
                appendLine("""    <w:tc><w:tcPr><w:tcW w:w="$cw" w:type="dxa"/><w:shd w:val="clear" w:color="auto" w:fill="F8FAFC"/></w:tcPr><w:p><w:pPr>$jcHdr<w:spacing w:after="0" w:line="240" w:lineRule="auto"/></w:pPr><w:r><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:color w:val="000000"/><w:sz w:val="22"/><w:b/></w:rPr><w:t xml:space="preserve">${esc(c)}</w:t></w:r></w:p></w:tc>""")
            }
            appendLine("""  </w:tr>""")
            table.rows.forEach { row ->
                appendLine("""  <w:tr>""")
                colW.indices.forEach { i ->
                    val cw = colW[i]
                    val c = row.getOrElse(i) { "" }
                    appendLine("""    <w:tc><w:tcPr><w:tcW w:w="$cw" w:type="dxa"/></w:tcPr><w:p><w:pPr><w:spacing w:after="0" w:line="240" w:lineRule="auto"/></w:pPr><w:r><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:color w:val="000000"/><w:sz w:val="22"/></w:rPr><w:t xml:space="preserve">${esc(c)}</w:t></w:r></w:p></w:tc>""")
                }
                appendLine("""  </w:tr>""")
            }
            appendLine("""</w:tbl><w:p><w:pPr><w:spacing w:after="100"/></w:pPr></w:p>""")
        }
    }

    private fun centeredPara(text: String, bold: Boolean, halfPt: Int, after: Int, before: Int): String =
        """<w:p><w:pPr><w:jc w:val="center"/><w:spacing w:before="$before" w:after="$after" w:line="300" w:lineRule="auto"/></w:pPr><w:r><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:color w:val="000000"/><w:sz w:val="$halfPt"/><w:szCs w:val="$halfPt"/>${if (bold) "<w:b/>" else ""}</w:rPr><w:t xml:space="preserve">${esc(text)}</w:t></w:r></w:p>"""

    private fun heading1Para(text: String, after: Int, before: Int = 0): String =
        """<w:p><w:pPr><w:pStyle w:val="Heading1"/><w:jc w:val="center"/><w:spacing w:before="$before" w:after="$after" w:line="300" w:lineRule="auto"/></w:pPr><w:r><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:color w:val="000000"/><w:sz w:val="26"/><w:szCs w:val="26"/><w:b/></w:rPr><w:t xml:space="preserve">${esc(text)}</w:t></w:r></w:p>"""

    private fun subheadingPara(text: String): String =
        """<w:p><w:pPr><w:pStyle w:val="Heading2"/><w:jc w:val="left"/><w:spacing w:before="180" w:after="60" w:line="360" w:lineRule="auto"/></w:pPr><w:r><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:color w:val="000000"/><w:sz w:val="24"/><w:szCs w:val="24"/><w:b/></w:rPr><w:t xml:space="preserve">${esc(text)}</w:t></w:r></w:p>"""

    private fun leftBoldPara(text: String, after: Int): String =
        """<w:p><w:pPr><w:jc w:val="left"/><w:spacing w:after="$after" w:line="300" w:lineRule="auto"/></w:pPr><w:r><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:color w:val="000000"/><w:sz w:val="24"/><w:szCs w:val="24"/><w:b/></w:rPr><w:t xml:space="preserve">${esc(text)}</w:t></w:r></w:p>"""

    private fun labeledPara(label: String, value: String): String =
        """<w:p><w:pPr><w:jc w:val="left"/><w:spacing w:before="80" w:after="120" w:line="300" w:lineRule="auto"/></w:pPr><w:r><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:color w:val="000000"/><w:sz w:val="24"/><w:b/></w:rPr><w:t xml:space="preserve">${esc(label)} </w:t></w:r><w:r><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:color w:val="000000"/><w:sz w:val="24"/></w:rPr><w:t xml:space="preserve">${esc(value)}</w:t></w:r></w:p>"""

    private fun rightPara(text: String, halfPt: Int, after: Int, before: Int, bold: Boolean = false): String =
        """<w:p><w:pPr><w:jc w:val="right"/><w:spacing w:before="$before" w:after="$after" w:line="300" w:lineRule="auto"/></w:pPr><w:r><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:color w:val="000000"/><w:sz w:val="$halfPt"/><w:szCs w:val="$halfPt"/>${if (bold) "<w:b/>" else ""}</w:rPr><w:t xml:space="preserve">${esc(text)}</w:t></w:r></w:p>"""

    private fun bodyPara(text: String, firstIndent: Boolean, justify: Boolean = true): String {
        val indXml = if (firstIndent) """<w:ind w:firstLine="720"/>""" else ""
        val jc = if (justify) "both" else "left"
        return """<w:p><w:pPr><w:jc w:val="$jc"/>$indXml<w:spacing w:after="80" w:line="360" w:lineRule="auto"/></w:pPr><w:r><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:color w:val="000000"/><w:sz w:val="24"/><w:szCs w:val="24"/></w:rPr><w:t xml:space="preserve">${esc(text)}</w:t></w:r></w:p>"""
    }

    private fun italicPara(text: String): String =
        """<w:p><w:pPr><w:jc w:val="left"/><w:spacing w:before="20" w:after="100" w:line="280" w:lineRule="auto"/></w:pPr><w:r><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:color w:val="000000"/><w:sz w:val="20"/><w:i/></w:rPr><w:t xml:space="preserve">${esc(text)}</w:t></w:r></w:p>"""

    private fun listItemPara(marker: String, text: String): String {
        val totalLeft = 720
        return """<w:p><w:pPr><w:jc w:val="both"/><w:tabs><w:tab w:val="left" w:pos="$totalLeft"/></w:tabs><w:ind w:left="$totalLeft" w:hanging="360"/><w:spacing w:after="60" w:line="360" w:lineRule="auto"/></w:pPr><w:r><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:color w:val="000000"/><w:sz w:val="24"/><w:szCs w:val="24"/></w:rPr><w:t xml:space="preserve">${esc(marker)}</w:t></w:r><w:r><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:color w:val="000000"/><w:sz w:val="24"/><w:szCs w:val="24"/></w:rPr><w:tab/></w:r><w:r><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:color w:val="000000"/><w:sz w:val="24"/><w:szCs w:val="24"/></w:rPr><w:t xml:space="preserve">${esc(text)}</w:t></w:r></w:p>"""
    }

    private fun apa7BibliographyPara(spans: List<com.example.data.network.BibSpan>): String {
        val runsXml = spans.joinToString("") { span ->
            val italicXml = if (span.italic) "<w:i/>" else ""
            """<w:r><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:color w:val="000000"/><w:sz w:val="24"/><w:szCs w:val="24"/>$italicXml</w:rPr><w:t xml:space="preserve">${esc(span.text)}</w:t></w:r>"""
        }
        return """<w:p><w:pPr><w:jc w:val="left"/><w:ind w:left="720" w:hanging="720"/><w:spacing w:before="0" w:after="0" w:line="480" w:lineRule="auto"/></w:pPr>$runsXml</w:p>"""
    }

    private fun tocPara(label: String, bold: Boolean, leftIndent: Int, pageText: String): String =
        """<w:p><w:pPr><w:tabs><w:tab w:val="right" w:leader="dot" w:pos="8600"/></w:tabs><w:ind w:left="$leftIndent"/><w:spacing w:after="60" w:line="300" w:lineRule="auto"/></w:pPr><w:r><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:color w:val="000000"/><w:sz w:val="24"/><w:szCs w:val="24"/>${if (bold) "<w:b/>" else ""}</w:rPr><w:t xml:space="preserve">${esc(label)}</w:t></w:r><w:r><w:tab/></w:r><w:r><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:color w:val="000000"/><w:sz w:val="24"/><w:szCs w:val="24"/>${if (bold) "<w:b/>" else ""}</w:rPr><w:t xml:space="preserve">${esc(pageText)}</w:t></w:r></w:p>"""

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
