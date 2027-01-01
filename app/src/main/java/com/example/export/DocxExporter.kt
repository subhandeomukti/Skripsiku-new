package com.example.export

import android.content.Context
import com.example.data.model.AcademicDocument
import com.example.data.model.AcademicTemplateCatalogHelper
import com.example.data.model.BaitulHikmahJournalHelper
import com.example.data.model.CitationStyle
import com.example.data.model.DocumentSection
import com.example.data.model.DocumentType
import com.example.data.model.FigureHelper
import com.example.data.model.IazMakalahHelper
import com.example.data.model.IazMakalahLogoProvider
import com.example.data.model.LogoPosition
import com.example.data.model.MakalahStructureHelper
import com.example.data.model.ReferenceItem
import com.example.data.network.BibSpan
import com.example.data.network.CitationFormatter
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlin.math.roundToInt

private data class TemplateFormatHints(
    val fontName: String = "Times New Roman",
    val halfPt: Int = 24,
    val lineVal: Int = 360
)

object DocxExporter {

    fun export(
        context: Context,
        rawDoc: AcademicDocument,
        sections: List<DocumentSection>,
        references: List<ReferenceItem>
    ): File {
        val doc = when {
            AcademicTemplateCatalogHelper.isInstitutionalCatalogId(rawDoc.campusTemplate) ->
                AcademicTemplateCatalogHelper.enforceDefaults(rawDoc.campusTemplate, rawDoc)
            com.example.data.model.LaporanPenelitianHelper.isLaporanTemplateId(rawDoc.campusTemplate) ->
                com.example.data.model.LaporanPenelitianHelper.enforceDefaults(rawDoc)
            IazMakalahHelper.isIazMakalahTemplateId(rawDoc.campusTemplate) ->
                IazMakalahHelper.enforceDefaults(rawDoc)
            else -> rawDoc
        }
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = doc.title.replace(Regex("[^a-zA-Z0-9_\\-]+"), "_").take(36).ifBlank { "KALAM" }
        val outFile = File(dir, "$safeName.docx")
        val logoFile = doc.logoLocalPath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
        val logoBytes = logoFile?.readBytes() ?: if (AcademicTemplateCatalogHelper.isIazBranded(doc)) {
            runCatching { IazMakalahLogoProvider.loadPngBytes(context) }.getOrNull()
        } else null
        val logoAspectRatio = logoBytes?.let { bytes ->
            runCatching {
                val opts = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                if (opts.outWidth > 0 && opts.outHeight > 0) opts.outWidth.toDouble() / opts.outHeight.toDouble() else null
            }.getOrNull()
        } ?: 0.85

        when {
            com.example.data.model.LaporanPenelitianHelper.isLaporanPenelitian(doc) ->
                LaporanPenelitianDocxBuilder.build(context, outFile, doc, sections, references)
            IazMakalahHelper.isIazMakalah(doc) ->
                IazMakalahDocxBuilder.build(context, outFile, doc, sections, references)
            com.example.data.model.AbdiUnisapJournalHelper.isAbdiUnisap(doc) ->
                AbdiUnisapDocxBuilder.build(context, outFile, doc, sections, references)
            com.example.data.model.IchesJournalHelper.isIches(doc) ->
                IchesDocxBuilder.build(context, outFile, doc, sections, references)
            BaitulHikmahJournalHelper.isBaitulHikmahTemplate(doc) ->
                BaitulHikmahDocxBuilder.build(context, outFile, doc, sections, references)
            else -> {
                val tplFile = findTemplateFileForDoc(context, doc)
                val injected = if (tplFile != null) {
                    runCatching {
                        injectIntoTemplate(tplFile, outFile, doc, sections, references)
                        outFile.exists() && outFile.length() > 0L
                    }.getOrDefault(false)
                } else false
                if (!injected) {
                    val figImages = mutableListOf<DocxEmbeddedImage>()
                    val bodyXml = buildBodyParagraphsXml(
                        doc = doc,
                        sections = sections,
                        references = references,
                        hasLogo = logoBytes != null,
                        logoAspectRatio = logoAspectRatio,
                        figImages = figImages
                    )
                    createFreshDocx(outFile, doc, bodyXml, logoBytes, figImages)
                }
            }
        }
        return outFile
    }

    private fun isValidDocxZip(file: File): Boolean {
        if (!file.exists() || file.length() < 64L) return false
        return runCatching {
            ZipInputStream(file.inputStream()).use { zis ->
                var hasDocXml = false
                var entry = zis.nextEntry
                while (entry != null) {
                    if (entry.name == "word/document.xml") {
                        hasDocXml = true
                        break
                    }
                    entry = zis.nextEntry
                }
                hasDocXml
            }
        }.getOrDefault(false)
    }

    private fun findTemplateFileForDoc(context: Context, doc: AcademicDocument): File? {
        if (!doc.customTemplateAttached) return null
        val dir = File(context.filesDir, "templates")
        if (!dir.exists()) return null
        val safeDocKey = doc.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val exact = File(dir, "tpl_$safeDocKey.docx")
        if (isValidDocxZip(exact)) return exact
        if (doc.customTemplateName.endsWith(".docx", ignoreCase = true)) {
            val safeName = doc.customTemplateName.substringAfterLast('/').substringAfterLast('\\')
            val byName = File(dir, "tpl_$safeName")
            if (isValidDocxZip(byName)) return byName
        }
        return null
    }

    private fun injectIntoTemplate(
        templateFile: File,
        outFile: File,
        doc: AcademicDocument,
        sections: List<DocumentSection>,
        references: List<ReferenceItem>
    ) {
        val entries = linkedMapOf<String, ByteArray>()
        ZipInputStream(templateFile.inputStream()).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                entries[entry.name] = zis.readBytes()
                entry = zis.nextEntry
            }
        }
        val stylesXml = entries["word/styles.xml"]?.toString(Charsets.UTF_8).orEmpty()
        val hints = parseTemplateFormatHints(stylesXml, doc)
        val figImages = mutableListOf<DocxEmbeddedImage>()

        val origDocXml = entries["word/document.xml"]?.toString(Charsets.UTF_8)
        if (origDocXml != null) {
            var transformed = injectSectionsPreservingTemplate(
                originalXml = origDocXml,
                doc = doc,
                sections = sections,
                references = references,
                hints = hints,
                figImages = figImages
            )
            if (figImages.isNotEmpty()) {
                transformed = ensureDrawingNamespaces(transformed)
            }
            entries["word/document.xml"] = transformed.toByteArray(Charsets.UTF_8)
        }

        if (figImages.isNotEmpty()) {
            entries["[Content_Types].xml"]?.let { rawCt ->
                var ct = rawCt.toString(Charsets.UTF_8)
                if (!ct.contains("""Extension="png"""", ignoreCase = true) && ct.contains("</Types>")) {
                    ct = ct.replace("</Types>", """  <Default Extension="png" ContentType="image/png"/>${"\n"}</Types>""")
                    entries["[Content_Types].xml"] = ct.toByteArray(Charsets.UTF_8)
                }
            }
            val relKey = "word/_rels/document.xml.rels"
            val existingRels = entries[relKey]?.toString(Charsets.UTF_8)
                ?: """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
</Relationships>"""
            val relXmlChunk = figImages.joinToString("\n") { img ->
                """  <Relationship Id="${img.relId}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/image" Target="media/${img.fileName}"/>"""
            }
            val updatedRels = if (existingRels.contains("</Relationships>")) {
                existingRels.replace("</Relationships>", "$relXmlChunk\n</Relationships>")
            } else existingRels
            entries[relKey] = updatedRels.toByteArray(Charsets.UTF_8)
            figImages.forEach { img ->
                entries["word/media/${img.fileName}"] = img.pngBytes
            }
        }

        ZipOutputStream(FileOutputStream(outFile)).use { zos ->
            entries.forEach { (name, data) ->
                writeZipEntry(zos, name, data)
            }
        }
    }

    private fun ensureDrawingNamespaces(documentXml: String): String {
        val docTagMatch = Regex("""<w:document\b([^>]*)>""").find(documentXml) ?: return documentXml
        var attrs = docTagMatch.groupValues[1]
        val required = listOf(
            "xmlns:r" to "http://schemas.openxmlformats.org/officeDocument/2006/relationships",
            "xmlns:wp" to "http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing",
            "xmlns:a" to "http://schemas.openxmlformats.org/drawingml/2006/main",
            "xmlns:pic" to "http://schemas.openxmlformats.org/drawingml/2006/picture"
        )
        required.forEach { (key, uri) ->
            if (!attrs.contains("$key=")) {
                attrs += """ $key="$uri""""
            }
        }
        return documentXml.replaceRange(docTagMatch.range, "<w:document$attrs>")
    }

    private fun parseTemplateFormatHints(stylesXml: String, doc: AcademicDocument): TemplateFormatHints {
        val fontMatch = Regex("""w:rFonts[^>]*w:ascii="([^"]+)"""").find(stylesXml)
        val sizeMatch = Regex("""<w:sz\s+w:val="(\d+)"""").find(stylesXml)
        val lineMatch = Regex("""<w:spacing[^>]*w:line="(\d+)"""").find(stylesXml)
        return TemplateFormatHints(
            fontName = escapeXml(fontMatch?.groupValues?.get(1)?.ifBlank { null } ?: doc.fontName.ifBlank { "Times New Roman" }),
            halfPt = sizeMatch?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(18, 28) ?: (doc.fontSizePt.toInt() * 2).coerceIn(20, 28),
            lineVal = lineMatch?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(220, 600) ?: (doc.lineSpacing * 240).roundToInt().coerceIn(240, 600)
        )
    }

    private fun injectSectionsPreservingTemplate(
        originalXml: String,
        doc: AcademicDocument,
        sections: List<DocumentSection>,
        references: List<ReferenceItem>,
        hints: TemplateFormatHints,
        figImages: MutableList<DocxEmbeddedImage>
    ): String {
        val bodyStart = originalXml.indexOf("<w:body")
        val bodyEnd = originalXml.lastIndexOf("</w:body>")
        if (bodyStart == -1 || bodyEnd == -1) return originalXml
        val openTagEnd = originalXml.indexOf('>', bodyStart) + 1
        val insideBody = originalXml.substring(openTagEnd, bodyEnd)

        val sectPrRegex = Regex("<w:sectPr[\\s\\S]*?</w:sectPr>")
        val sectPrMatch = sectPrRegex.find(insideBody)
        val preservedSectPr = sectPrMatch?.value ?: ""
        val contentBeforeSect = if (sectPrMatch != null) insideBody.substring(0, sectPrMatch.range.first) else insideBody

        val pRegex = Regex("<w:p[\\s>][\\s\\S]*?</w:p>")
        val matches = pRegex.findAll(contentBeforeSect).toList()

        val insertions = mutableMapOf<Int, StringBuilder>()
        val matchedSectionIds = mutableSetOf<String>()

        // Match document sections to existing template headings to keep template layout intact
        matches.forEach { m ->
            val plain = m.value.replace(Regex("<[^>]+>"), " ").replace(Regex("\\s+"), " ").trim().lowercase()
            if (plain.length !in 3..70) return@forEach
            val matchedSec = sections.firstOrNull { sec ->
                sec.id !in matchedSectionIds && isMatchingHeading(plain, sec.sectionTitle.lowercase(), sec.chapterGroup.lowercase())
            }
            if (matchedSec != null && matchedSec.content.isNotBlank()) {
                val sb = insertions.getOrPut(m.range.last + 1) { StringBuilder() }
                sb.append("\n")
                sb.append(renderSectionContentOnly(matchedSec, hints, figImages))
                matchedSectionIds += matchedSec.id
            }
        }

        // If at least one heading matched inside the template, splice right underneath matching headings
        val resultBody = if (insertions.isNotEmpty()) {
            val built = StringBuilder()
            var cursor = 0
            insertions.toSortedMap().forEach { (pos, chunk) ->
                built.append(contentBeforeSect.substring(cursor, pos))
                built.append(chunk)
                cursor = pos
            }
            built.append(contentBeforeSect.substring(cursor))

            val remaining = sections.filter { it.id !in matchedSectionIds && it.content.isNotBlank() }
            if (remaining.isNotEmpty()) {
                remaining.forEach { sec ->
                    built.append("\n")
                    built.append(leftBoldHeadingPara(sec.sectionTitle.trimEnd('.'), hints.halfPt, hints.fontName))
                    built.append(renderSectionContentOnly(sec, hints, figImages))
                }
            }
            if (references.isNotEmpty()) {
                built.append("\n")
                built.append(centeredPara("DAFTAR PUSTAKA", true, hints.halfPt + 2, hints.fontName, 160))
                val outRefs = if (doc.parsedDocType == DocumentType.MAKALAH) {
                    BaitulHikmahJournalHelper.filterCitedAndSortAlphabetically(sections, references)
                } else references
                outRefs.forEachIndexed { idx, ref ->
                    val spans = CitationFormatter.formatBibliographySpans(ref, doc.parsedCitationStyle, idx + 1)
                    built.appendLine(bibSpansPara(spans, hints.halfPt, hints.fontName, hints.lineVal, doc.parsedCitationStyle == CitationStyle.APA7))
                }
            }
            built.toString()
        } else {
            // Keep template tables & preamble intact and append formatted sections using template font/size
            val tblRegex = Regex("<w:tbl[\\s\\S]*?</w:tbl>")
            val preservedTables = tblRegex.findAll(contentBeforeSect).joinToString("\n") { it.value }
            val generated = buildJournalSectionsXml(doc, sections, references, hints, figImages)
            "$preservedTables\n$generated"
        }

        val prefix = originalXml.substring(0, openTagEnd)
        val suffix = originalXml.substring(bodyEnd)
        return "$prefix\n$resultBody\n$preservedSectPr\n$suffix"
    }

    private fun isMatchingHeading(templateHeading: String, sectionTitle: String, chapterGroup: String): Boolean {
        val keywords = listOf("abstrak", "abstract", "pendahuluan", "introduction", "metode", "method", "hasil", "pembahasan", "results", "discussion", "kesimpulan", "conclusion", "penelitian terdahulu", "saran")
        return keywords.any { kw ->
            templateHeading.contains(kw) && (sectionTitle.contains(kw) || chapterGroup.contains(kw))
        }
    }

    private fun renderSectionContentOnly(
        sec: DocumentSection,
        hints: TemplateFormatHints,
        figImages: MutableList<DocxEmbeddedImage>
    ): String = buildString {
        val blocks = AcademicTextFormatter.parseBlocks(sec.content)
        var bi = 0
        while (bi < blocks.size) {
            when (val block = blocks[bi]) {
                is AcademicBlock.Subheading -> appendLine(leftBoldHeadingPara(block.text.trimEnd('.'), hints.halfPt, hints.fontName))
                is AcademicBlock.ListItem -> appendLine(hangingListPara("${block.marker} ${block.text}", hints.halfPt, hints.fontName, hints.lineVal))
                is AcademicBlock.Table -> appendLine(buildAcademicTableXml(block, hints.fontName))
                is AcademicBlock.Paragraph -> {
                    val consumedFig = FigureHelper.consumeFigureBlock(blocks, bi)
                    if (consumedFig != null) {
                        appendLine(
                            buildEmbeddedFigureXml(
                                consumedFig = consumedFig,
                                fontName = hints.fontName,
                                captionHalfPt = (hints.halfPt - 2).coerceAtLeast(18),
                                figImages = figImages,
                                relPrefix = "rIdSkripsiFig",
                                idOffset = 5000
                            )
                        )
                        bi = consumedFig.nextBlockIndex
                        continue
                    }
                    appendLine(bodyPara(block.text, hints.halfPt, hints.fontName, hints.lineVal))
                }
            }
            bi++
        }
    }

    private fun buildJournalSectionsXml(
        doc: AcademicDocument,
        sections: List<DocumentSection>,
        references: List<ReferenceItem>,
        hints: TemplateFormatHints,
        figImages: MutableList<DocxEmbeddedImage>
    ): String = buildString {
        appendLine(centeredPara(doc.title, true, hints.halfPt + 4, hints.fontName, 120))
        if (doc.authorName.isNotBlank()) {
            val meta = listOf(doc.authorName, doc.campusName).filter { it.isNotBlank() }.joinToString(" — ")
            appendLine(centeredPara(meta, false, hints.halfPt, hints.fontName, 180))
        }
        sections.forEach { sec ->
            appendLine(leftBoldHeadingPara(sec.sectionTitle.trimEnd('.'), hints.halfPt, hints.fontName))
            append(renderSectionContentOnly(sec, hints, figImages))
        }
        if (references.isNotEmpty()) {
            appendLine(centeredPara("DAFTAR PUSTAKA", true, hints.halfPt + 2, hints.fontName, 160))
            val outRefs = if (doc.parsedDocType == DocumentType.MAKALAH) {
                BaitulHikmahJournalHelper.filterCitedAndSortAlphabetically(sections, references)
            } else references
            outRefs.forEachIndexed { idx, ref ->
                val spans = CitationFormatter.formatBibliographySpans(ref, doc.parsedCitationStyle, idx + 1)
                appendLine(bibSpansPara(spans, hints.halfPt, hints.fontName, hints.lineVal, doc.parsedCitationStyle == CitationStyle.APA7))
            }
        }
    }

    private fun createFreshDocx(
        outFile: File,
        doc: AcademicDocument,
        bodyXml: String,
        logoBytes: ByteArray?,
        figImages: List<DocxEmbeddedImage>
    ) {
        val topTwips = cmToTwips(doc.marginTopCm)
        val leftTwips = cmToTwips(doc.marginLeftCm)
        val rightTwips = cmToTwips(doc.marginRightCm)
        val bottomTwips = cmToTwips(doc.marginBottomCm)
        val colsXml = if (doc.parsedDocType == DocumentType.JURNAL && doc.journalColumns >= 2L) {
            """<w:cols w:num="2" w:space="567"/>"""
        } else ""

        // Standard A4 paper: 21 cm × 29.7 cm = 11906 × 16838 twips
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

        val halfPt: Int = (doc.fontSizePt.toInt() * 2).coerceIn(20, 28)
        val lineVal = (doc.lineSpacing * 240).roundToInt().coerceIn(240, 600)
        val font = escapeXml(doc.fontName.ifBlank { "Times New Roman" })

        val stylesXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:styles xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:docDefaults>
    <w:rPrDefault><w:rPr><w:rFonts w:ascii="$font" w:hAnsi="$font" w:cs="$font"/><w:color w:val="000000"/><w:sz w:val="$halfPt"/><w:szCs w:val="$halfPt"/></w:rPr></w:rPrDefault>
    <w:pPrDefault><w:pPr><w:spacing w:after="120" w:line="$lineVal" w:lineRule="auto"/></w:pPr></w:pPrDefault>
  </w:docDefaults>
</w:styles>"""

        val contentTypes = buildString {
            appendLine("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            appendLine("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
            appendLine("""  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
            appendLine("""  <Default Extension="xml" ContentType="application/xml"/>""")
            if (logoBytes != null || figImages.isNotEmpty()) appendLine("""  <Default Extension="png" ContentType="image/png"/>""")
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
            writeZipEntry(zos, "word/document.xml", documentXml.toByteArray(Charsets.UTF_8))
            if (logoBytes != null) writeZipEntry(zos, "word/media/logo.png", logoBytes)
            figImages.forEach { img -> writeZipEntry(zos, "word/media/${img.fileName}", img.pngBytes) }
        }
    }

    private fun buildEmbeddedFigureXml(
        consumedFig: com.example.data.model.ConsumedFigureBlock,
        fontName: String,
        captionHalfPt: Int,
        figImages: MutableList<DocxEmbeddedImage>,
        relPrefix: String = "rIdFig",
        idOffset: Int = 10
    ): String {
        val (pngBytes, wPx, hPx) = FigureDiagramRenderer.renderFigurePngBytes(consumedFig.entry)
        val imgIndex = figImages.size + 1
        val relId = "$relPrefix$imgIndex"
        val docPrId = idOffset + imgIndex
        figImages += DocxEmbeddedImage(relId = relId, fileName = "fig_$docPrId.png", pngBytes = pngBytes)
        return FigureDiagramRenderer.buildDocxFigureBlockXml(
            entry = consumedFig.entry,
            sourceLine = consumedFig.sourceLine,
            relId = relId,
            docPrId = docPrId,
            widthPx = wPx,
            heightPx = hPx,
            fontName = fontName,
            captionHalfPt = captionHalfPt,
            boldCaption = true
        )
    }

    private fun buildBodyParagraphsXml(
        doc: AcademicDocument,
        sections: List<DocumentSection>,
        references: List<ReferenceItem>,
        hasLogo: Boolean,
        logoAspectRatio: Double,
        figImages: MutableList<DocxEmbeddedImage>
    ): String {
        val sb = StringBuilder()
        val font = escapeXml(doc.fontName.ifBlank { "Times New Roman" })
        val halfPt: Int = (doc.fontSizePt.toInt() * 2).coerceIn(20, 28)
        val lineVal = (doc.lineSpacing * 240).roundToInt().coerceIn(240, 600)
        val logoXml = if (hasLogo) buildLogoParagraphXml(doc, logoAspectRatio) else ""
        val isCatalogDoc = AcademicTemplateCatalogHelper.isInstitutionalCatalogId(doc.campusTemplate)
        val effectiveLogoPos = if (isCatalogDoc && doc.logoLocalPath.isBlank()) LogoPosition.BELOW_TITLE else doc.parsedLogoPosition

        if (doc.parsedDocType != DocumentType.JURNAL) {
            if (effectiveLogoPos == LogoPosition.ABOVE_TITLE && hasLogo) sb.appendLine(logoXml)
            val heading = AcademicTemplateCatalogHelper.customCoverHeading(doc)
                ?: if (doc.parsedDocType == DocumentType.MAKALAH) "MAKALAH" else "SKRIPSI"
            sb.appendLine(centeredPara(heading, true, halfPt + 4, font, 160))
            sb.appendLine(centeredPara(doc.title.uppercase(), true, halfPt + 4, font, 140))
            if (doc.subtitle.isNotBlank()) sb.appendLine(centeredPara(doc.subtitle, false, halfPt, font, 180))
            if (effectiveLogoPos == LogoPosition.BELOW_TITLE && hasLogo) sb.appendLine(logoXml)
            if (doc.courseName.isNotBlank()) sb.appendLine(centeredPara("Mata Kuliah: ${doc.courseName}", false, halfPt, font, 120))
            if (doc.lecturerName.isNotBlank()) sb.appendLine(centeredPara("Dosen Pengampu: ${doc.lecturerName}", false, halfPt, font, 240))
            if (doc.authorName.isNotBlank()) {
                sb.appendLine(centeredPara("Disusun oleh:", false, halfPt, font, 80))
                sb.appendLine(centeredPara(doc.authorName, true, halfPt, font, 40))
                if (doc.nim.isNotBlank()) sb.appendLine(centeredPara("NIM: ${doc.nim}", false, halfPt, font, 220))
            }
            if (effectiveLogoPos == LogoPosition.BELOW_AUTHOR && hasLogo) sb.appendLine(logoXml)
            listOf(doc.studyProgram, doc.faculty, doc.campusName, doc.year).filter { it.isNotBlank() }.forEach {
                sb.appendLine(centeredPara(it.uppercase(), true, halfPt, font, 60))
            }
            sb.appendLine(pageBreakPara())
        } else {
            sb.appendLine(centeredPara(doc.title, true, halfPt + 4, font, 120))
            if (doc.authorName.isNotBlank()) {
                val meta = listOf(doc.authorName, doc.campusName).filter { it.isNotBlank() }.joinToString(" — ")
                sb.appendLine(centeredPara(meta, false, halfPt, font, 200))
            }
        }

        if (doc.parsedDocType != DocumentType.JURNAL) {
            val isMakalah = doc.parsedDocType == DocumentType.MAKALAH
            val frontSections = sections.filter {
                it.chapterGroup.equals("AWAL", ignoreCase = true) &&
                    !(it.sectionTitle.contains("Kata Pengantar", ignoreCase = true) && !doc.includeKataPengantar)
            }
            val bodySections = sections.filterNot {
                it.chapterGroup.equals("AWAL", ignoreCase = true) ||
                    (IazMakalahHelper.isLampiranSection(it) && it.content.isBlank())
            }

            // 1. Front matter (Abstrak jika Skripsi, Kata Pengantar opsional untuk Makalah & Skripsi)
            frontSections.forEachIndexed { idx, sec ->
                if (idx > 0) sb.appendLine(pageBreakPara())
                val isKataPengantar = sec.sectionTitle.contains("Kata Pengantar", ignoreCase = true)
                sb.appendLine(centeredPara(if (isKataPengantar) "Kata Pengantar" else sec.sectionTitle.uppercase(), true, halfPt + 2, font, 160))
                if (isKataPengantar) {
                    val parts = MakalahStructureHelper.splitKataPengantar(sec.content, doc.authorName, doc.nim)
                    AcademicTextFormatter.parseBlocks(parts.bodyParagraphs).forEach { block ->
                        when (block) {
                            is AcademicBlock.Subheading -> sb.appendLine(leftBoldHeadingPara(block.text.trimEnd('.'), halfPt, font))
                            is AcademicBlock.ListItem -> sb.appendLine(hangingListPara("${block.marker} ${block.text}", halfPt, font, lineVal))
                            is AcademicBlock.Table -> sb.appendLine(buildAcademicTableXml(block, font))
                            is AcademicBlock.Paragraph -> sb.appendLine(bodyPara(block.text, halfPt, font, lineVal))
                        }
                    }
                    sb.appendLine(rightPara(parts.dateLine, false, halfPt, font, 720, 320))
                    sb.appendLine(rightPara(parts.authorLine, false, halfPt, font, 40, 0))
                    if (parts.nimLine.isNotBlank()) sb.appendLine(rightPara(parts.nimLine, true, halfPt, font, 60, 0))
                } else {
                    AcademicTextFormatter.parseBlocks(sec.content).forEach { block ->
                        when (block) {
                            is AcademicBlock.Subheading -> sb.appendLine(leftBoldHeadingPara(block.text.trimEnd('.'), halfPt, font))
                            is AcademicBlock.ListItem -> sb.appendLine(hangingListPara("${block.marker} ${block.text}", halfPt, font, lineVal))
                            is AcademicBlock.Table -> sb.appendLine(buildAcademicTableXml(block, font))
                            is AcademicBlock.Paragraph -> sb.appendLine(bodyPara(block.text, halfPt, font, lineVal))
                        }
                    }
                }
            }
            if (frontSections.isNotEmpty()) sb.appendLine(pageBreakPara())

            val finalRefs = if (isMakalah) {
                BaitulHikmahJournalHelper.filterCitedAndSortAlphabetically(sections, references)
            } else references

            // 2. Daftar Isi tepat setelah Kata Pengantar dan sebelum BAB I
            sb.appendLine(centeredPara("DAFTAR ISI", true, halfPt + 2, font, 180))
            MakalahStructureHelper.buildTocEntries(sections, finalRefs.isNotEmpty(), includeKataPengantar = doc.includeKataPengantar)
                .filterNot { it.first.equals("DAFTAR ISI", ignoreCase = true) }
                .forEach { (label, isMajor) ->
                    if (isMajor) {
                        sb.appendLine(leftBoldHeadingPara(label, halfPt, font))
                    } else {
                        sb.appendLine(tocLinePara("    $label", halfPt, font))
                    }
                }
            sb.appendLine(pageBreakPara())

            val stdFigures = com.example.data.model.FigureHelper.extractFigures(sections)
            if (stdFigures.isNotEmpty()) {
                sb.appendLine(centeredPara("DAFTAR GAMBAR", true, halfPt + 2, font, 160))
                stdFigures.forEach { fig ->
                    sb.appendLine(tocLinePara(fig.rawCaption, halfPt, font))
                }
                sb.appendLine(pageBreakPara())
            }

            // 3. BAB I, BAB II (2.1+ mengikuti Rumusan Masalah), BAB III
            var lastChapter = ""
            bodySections.forEach { sec ->
                if (sec.chapterGroup.isNotBlank() && sec.chapterGroup != lastChapter) {
                    if (lastChapter.isNotBlank()) sb.appendLine(pageBreakPara())
                    sb.appendLine(centeredPara(IazMakalahHelper.normalizeChapterGroupTitle(sec.chapterGroup), true, halfPt + 2, font, 160))
                    lastChapter = sec.chapterGroup
                }
                val titleClean = MakalahStructureHelper.cleanSubheadingForDisplay(sec.sectionTitle)
                sb.appendLine(
                    if (isMakalah) makalahSubheadingPara(titleClean, halfPt, font)
                    else leftBoldHeadingPara(titleClean, halfPt, font)
                )
                val strippedContent = IazMakalahHelper.stripLeadingDuplicateTitle(sec.sectionTitle, sec.content)
                val blocks = AcademicTextFormatter.filterOutDuplicateHeading(
                    titleClean,
                    AcademicTextFormatter.parseBlocks(strippedContent)
                )
                var bi = 0
                while (bi < blocks.size) {
                    when (val block = blocks[bi]) {
                        is AcademicBlock.Subheading -> sb.appendLine(
                            if (isMakalah) makalahSubheadingPara(block.text.trimEnd('.'), halfPt, font)
                            else leftBoldHeadingPara(block.text.trimEnd('.'), halfPt, font)
                        )
                        is AcademicBlock.ListItem -> sb.appendLine(
                            if (isMakalah) makalahSubListPara(block.marker, block.text, halfPt, font, lineVal)
                            else hangingListPara("${block.marker} ${block.text}", halfPt, font, lineVal)
                        )
                        is AcademicBlock.Table -> sb.appendLine(buildAcademicTableXml(block, font))
                        is AcademicBlock.Paragraph -> {
                            val consumedFig = FigureHelper.consumeFigureBlock(blocks, bi)
                            if (consumedFig != null) {
                                sb.appendLine(
                                    buildEmbeddedFigureXml(
                                        consumedFig = consumedFig,
                                        fontName = font,
                                        captionHalfPt = (halfPt - 2).coerceAtLeast(18),
                                        figImages = figImages
                                    )
                                )
                                bi = consumedFig.nextBlockIndex
                                continue
                            }
                            val t = block.text.trim()
                            if (isMakalah && (t.startsWith("---") || t.startsWith("–—") || t == "___")) {
                                sb.appendLine(
                                    """<w:p><w:pPr><w:spacing w:before="140" w:after="60"/><w:ind w:left="454"/><w:pBdr><w:bottom w:val="single" w:sz="6" w:space="1" w:color="64748B"/></w:pBdr></w:pPr><w:r><w:t></w:t></w:r></w:p>"""
                                )
                            } else if (isMakalah && t.startsWith("[") && Regex("^\\[\\d+]").containsMatchIn(t)) {
                                sb.appendLine(
                                    """<w:p><w:pPr><w:jc w:val="both"/><w:spacing w:line="240" w:lineRule="auto" w:after="40"/><w:ind w:left="694" w:hanging="240"/></w:pPr><w:r><w:rPr><w:rFonts w:ascii="${escapeXml(font)}" w:hAnsi="${escapeXml(font)}"/><w:sz w:val="20"/><w:szCs w:val="20"/></w:rPr><w:t xml:space="preserve">${escapeXml(t)}</w:t></w:r></w:p>"""
                                )
                            } else {
                                sb.appendLine(
                                    if (isMakalah) makalahSubBodyPara(block.text, halfPt, font, lineVal)
                                    else bodyPara(block.text, halfPt, font, lineVal)
                                )
                            }
                        }
                    }
                    bi++
                }
            }
        } else {
            var lastChapter = ""
            sections.forEach { sec ->
                if (sec.chapterGroup.isNotBlank() && sec.chapterGroup != lastChapter && sec.chapterGroup != "AWAL") {
                    sb.appendLine(centeredPara(sec.chapterGroup.uppercase(), true, halfPt + 2, font, 140))
                    lastChapter = sec.chapterGroup
                }
                sb.appendLine(leftBoldHeadingPara(sec.sectionTitle.trimEnd('.'), halfPt, font))
                val blocks = AcademicTextFormatter.parseBlocks(sec.content)
                var bi = 0
                while (bi < blocks.size) {
                    when (val block = blocks[bi]) {
                        is AcademicBlock.Subheading -> sb.appendLine(leftBoldHeadingPara(block.text.trimEnd('.'), halfPt, font))
                        is AcademicBlock.ListItem -> sb.appendLine(hangingListPara("${block.marker} ${block.text}", halfPt, font, lineVal))
                        is AcademicBlock.Table -> sb.appendLine(buildAcademicTableXml(block, font))
                        is AcademicBlock.Paragraph -> {
                            val consumedFig = FigureHelper.consumeFigureBlock(blocks, bi)
                            if (consumedFig != null) {
                                sb.appendLine(
                                    buildEmbeddedFigureXml(
                                        consumedFig = consumedFig,
                                        fontName = font,
                                        captionHalfPt = (halfPt - 2).coerceAtLeast(18),
                                        figImages = figImages
                                    )
                                )
                                bi = consumedFig.nextBlockIndex
                                continue
                            }
                            sb.appendLine(bodyPara(block.text, halfPt, font, lineVal))
                        }
                    }
                    bi++
                }
            }
        }

        val outRefs = if (doc.parsedDocType == DocumentType.MAKALAH) {
            BaitulHikmahJournalHelper.filterCitedAndSortAlphabetically(sections, references)
        } else references
        if (outRefs.isNotEmpty()) {
            sb.appendLine(pageBreakPara())
            sb.appendLine(centeredPara("DAFTAR PUSTAKA", true, halfPt + 2, font, 160))
            outRefs.forEachIndexed { idx, ref ->
                val spans = CitationFormatter.formatBibliographySpans(ref, doc.parsedCitationStyle, idx + 1)
                sb.appendLine(bibSpansPara(spans, halfPt, font, lineVal, doc.parsedCitationStyle == CitationStyle.APA7))
            }
        }
        return sb.toString()
    }

    private fun buildLogoParagraphXml(doc: AcademicDocument, logoAspectRatio: Double): String {
        val sizeCm = doc.logoSizeCm.coerceIn(1.5, 5.5).let {
            if (AcademicTemplateCatalogHelper.isInstitutionalCatalogId(doc.campusTemplate) && it < 3.0) 3.6 else it
        }
        val baseEmu = (sizeCm * 360000).roundToInt()
        val aspect = logoAspectRatio.coerceIn(0.4, 2.5)
        val cx = if (aspect >= 1.0) baseEmu else (baseEmu * aspect).roundToInt()
        val cy = if (aspect >= 1.0) (baseEmu / aspect).roundToInt() else baseEmu
        return """
            <w:p><w:pPr><w:jc w:val="center"/><w:spacing w:before="180" w:after="200"/></w:pPr>
            <w:r><w:drawing><wp:inline><wp:extent cx="$cx" cy="$cy"/><wp:docPr id="1" name="LogoKampus"/>
            <a:graphic><a:graphicData uri="http://schemas.openxmlformats.org/drawingml/2006/picture">
            <pic:pic><pic:nvPicPr><pic:cNvPr id="0" name="logo.png"/><pic:cNvPicPr/></pic:nvPicPr>
            <pic:blipFill><a:blip r:embed="rIdLogo"/><a:stretch><a:fillRect/></a:stretch></pic:blipFill>
            <pic:spPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="$cx" cy="$cy"/></a:xfrm>
            <a:prstGeom prst="rect"><a:avLst/></a:prstGeom></pic:spPr></pic:pic>
            </a:graphicData></a:graphic></wp:inline></w:drawing></w:r></w:p>
        """.trimIndent()
    }

    private fun centeredPara(text: String, bold: Boolean, halfPt: Int, font: String, spaceAfter: Int): String =
        """<w:p><w:pPr><w:jc w:val="center"/><w:spacing w:after="$spaceAfter"/></w:pPr><w:r><w:rPr><w:rFonts w:ascii="$font" w:hAnsi="$font"/><w:color w:val="000000"/><w:sz w:val="$halfPt"/>${if (bold) "<w:b/>" else ""}</w:rPr><w:t xml:space="preserve">${escapeXml(text)}</w:t></w:r></w:p>"""

    private fun rightPara(text: String, bold: Boolean, halfPt: Int, font: String, spaceAfter: Int, spaceBefore: Int): String =
        """<w:p><w:pPr><w:jc w:val="right"/><w:spacing w:before="$spaceBefore" w:after="$spaceAfter"/></w:pPr><w:r><w:rPr><w:rFonts w:ascii="$font" w:hAnsi="$font"/><w:color w:val="000000"/><w:sz w:val="$halfPt"/>${if (bold) "<w:b/>" else ""}</w:rPr><w:t xml:space="preserve">${escapeXml(text)}</w:t></w:r></w:p>"""

    private fun leftBoldHeadingPara(text: String, halfPt: Int, font: String): String =
        """<w:p><w:pPr><w:jc w:val="left"/><w:ind w:firstLine="0"/><w:spacing w:before="160" w:after="80"/></w:pPr><w:r><w:rPr><w:rFonts w:ascii="$font" w:hAnsi="$font"/><w:color w:val="000000"/><w:sz w:val="$halfPt"/><w:b/></w:rPr><w:t xml:space="preserve">${escapeXml(text)}</w:t></w:r></w:p>"""

    private fun buildAcademicTableXml(table: AcademicBlock.Table, font: String): String {
        val totalDxa = 8600
        val weights = AcademicTextFormatter.computeColumnWeights(table)
        val colWidths = IntArray(weights.size) { i -> (totalDxa * weights[i]).toInt().coerceAtLeast(600) }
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
            appendLine("""  <w:tblGrid>${colWidths.joinToString("") { """<w:gridCol w:w="$it"/>""" }}</w:tblGrid>""")
            appendLine("""  <w:tr><w:trPr><w:tblHeader/></w:trPr>""")
            table.headers.forEachIndexed { idx, cell ->
                val cw = colWidths.getOrElse(idx) { 1200 }
                appendLine(
                    """    <w:tc><w:tcPr><w:tcW w:w="$cw" w:type="dxa"/>""" +
                        """<w:shd w:val="clear" w:color="auto" w:fill="F1F5F9"/>""" +
                        """<w:tcMar><w:top w:w="80" w:type="dxa"/><w:bottom w:w="80" w:type="dxa"/><w:left w:w="90" w:type="dxa"/><w:right w:w="90" w:type="dxa"/></w:tcMar></w:tcPr>""" +
                        """<w:p><w:pPr><w:jc w:val="left"/><w:spacing w:after="0" w:line="220" w:lineRule="auto"/></w:pPr><w:r><w:rPr><w:rFonts w:ascii="$font" w:hAnsi="$font"/><w:color w:val="000000"/><w:sz w:val="18"/><w:b/></w:rPr><w:t xml:space="preserve">${escapeXml(cell)}</w:t></w:r></w:p></w:tc>"""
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
                            """<w:tcMar><w:top w:w="70" w:type="dxa"/><w:bottom w:w="70" w:type="dxa"/><w:left w:w="90" w:type="dxa"/><w:right w:w="90" w:type="dxa"/></w:tcMar></w:tcPr>""" +
                            """<w:p><w:pPr><w:jc w:val="left"/><w:spacing w:after="0" w:line="220" w:lineRule="auto"/></w:pPr><w:r><w:rPr><w:rFonts w:ascii="$font" w:hAnsi="$font"/><w:color w:val="000000"/><w:sz w:val="18"/></w:rPr><w:t xml:space="preserve">${escapeXml(cell)}</w:t></w:r></w:p></w:tc>"""
                    )
                }
                appendLine("""  </w:tr>""")
            }
            appendLine("""</w:tbl>""")
            appendLine("""<w:p><w:pPr><w:spacing w:after="100"/></w:pPr></w:p>""")
        }
    }

    private fun makalahSubheadingPara(text: String, halfPt: Int, font: String): String {
        val m = Regex("^(\\d+\\.\\d+(?:\\.\\d+)*)\\.?\\s+(.+)$").find(text.trim())
        return if (m != null) {
            """<w:p><w:pPr><w:jc w:val="left"/><w:tabs><w:tab w:val="left" w:pos="454"/></w:tabs><w:ind w:left="454" w:hanging="454"/><w:spacing w:before="160" w:after="60"/></w:pPr><w:r><w:rPr><w:rFonts w:ascii="$font" w:hAnsi="$font"/><w:color w:val="000000"/><w:sz w:val="$halfPt"/><w:b/></w:rPr><w:t xml:space="preserve">${escapeXml(m.groupValues[1])}</w:t></w:r><w:r><w:rPr><w:rFonts w:ascii="$font" w:hAnsi="$font"/><w:color w:val="000000"/><w:sz w:val="$halfPt"/><w:b/></w:rPr><w:tab/></w:r><w:r><w:rPr><w:rFonts w:ascii="$font" w:hAnsi="$font"/><w:color w:val="000000"/><w:sz w:val="$halfPt"/><w:b/></w:rPr><w:t xml:space="preserve">${escapeXml(m.groupValues[2])}</w:t></w:r></w:p>"""
        } else {
            leftBoldHeadingPara(text, halfPt, font)
        }
    }

    private fun makalahSubBodyPara(text: String, halfPt: Int, font: String, lineVal: Int): String =
        """<w:p><w:pPr><w:jc w:val="both"/><w:ind w:left="454" w:firstLine="720"/><w:spacing w:after="80" w:line="$lineVal" w:lineRule="auto"/></w:pPr><w:r><w:rPr><w:rFonts w:ascii="$font" w:hAnsi="$font"/><w:color w:val="000000"/><w:sz w:val="$halfPt"/></w:rPr><w:t xml:space="preserve">${escapeXml(text)}</w:t></w:r></w:p>"""

    private fun makalahSubListPara(marker: String, text: String, halfPt: Int, font: String, lineVal: Int): String =
        """<w:p><w:pPr><w:jc w:val="both"/><w:tabs><w:tab w:val="left" w:pos="814"/></w:tabs><w:ind w:left="814" w:hanging="360"/><w:spacing w:after="60" w:line="$lineVal" w:lineRule="auto"/></w:pPr><w:r><w:rPr><w:rFonts w:ascii="$font" w:hAnsi="$font"/><w:color w:val="000000"/><w:sz w:val="$halfPt"/></w:rPr><w:t xml:space="preserve">${escapeXml(marker)}</w:t></w:r><w:r><w:rPr><w:rFonts w:ascii="$font" w:hAnsi="$font"/><w:color w:val="000000"/><w:sz w:val="$halfPt"/></w:rPr><w:tab/></w:r><w:r><w:rPr><w:rFonts w:ascii="$font" w:hAnsi="$font"/><w:color w:val="000000"/><w:sz w:val="$halfPt"/></w:rPr><w:t xml:space="preserve">${escapeXml(text)}</w:t></w:r></w:p>"""

    private fun bibSpansPara(spans: List<BibSpan>, halfPt: Int, font: String, lineVal: Int, isApa7: Boolean): String {
        val runsXml = spans.joinToString("") { span ->
            val italicXml = if (span.italic) "<w:i/>" else ""
            """<w:r><w:rPr><w:rFonts w:ascii="$font" w:hAnsi="$font"/><w:color w:val="000000"/><w:sz w:val="$halfPt"/>$italicXml</w:rPr><w:t xml:space="preserve">${escapeXml(span.text)}</w:t></w:r>"""
        }
        val effectiveLine = if (isApa7) 480 else lineVal
        val spacingAfter = if (isApa7) 0 else 80
        val jc = if (isApa7) "left" else "both"
        return """<w:p><w:pPr><w:jc w:val="$jc"/><w:ind w:left="720" w:hanging="720"/><w:spacing w:before="0" w:after="$spacingAfter" w:line="$effectiveLine" w:lineRule="auto"/></w:pPr>$runsXml</w:p>"""
    }

    private fun bodyPara(text: String, halfPt: Int, font: String, lineVal: Int): String =
        """<w:p><w:pPr><w:jc w:val="both"/><w:ind w:firstLine="720"/><w:spacing w:after="100" w:line="$lineVal" w:lineRule="auto"/></w:pPr><w:r><w:rPr><w:rFonts w:ascii="$font" w:hAnsi="$font"/><w:color w:val="000000"/><w:sz w:val="$halfPt"/></w:rPr><w:t xml:space="preserve">${escapeXml(text)}</w:t></w:r></w:p>"""

    private fun hangingListPara(text: String, halfPt: Int, font: String, lineVal: Int): String =
        """<w:p><w:pPr><w:jc w:val="both"/><w:ind w:left="720" w:hanging="360"/><w:spacing w:after="80" w:line="$lineVal" w:lineRule="auto"/></w:pPr><w:r><w:rPr><w:rFonts w:ascii="$font" w:hAnsi="$font"/><w:color w:val="000000"/><w:sz w:val="$halfPt"/></w:rPr><w:t xml:space="preserve">${escapeXml(text)}</w:t></w:r></w:p>"""

    private fun tocLinePara(text: String, halfPt: Int, font: String): String =
        """<w:p><w:pPr><w:spacing w:after="60"/></w:pPr><w:r><w:rPr><w:rFonts w:ascii="$font" w:hAnsi="$font"/><w:color w:val="000000"/><w:sz w:val="$halfPt"/></w:rPr><w:t xml:space="preserve">${escapeXml(text)}</w:t></w:r></w:p>"""

    private fun pageBreakPara(): String =
        """<w:p><w:r><w:br w:type="page"/></w:r></w:p>"""

    private fun cmToTwips(cm: Double): Int = (cm * 566.929).roundToInt().coerceIn(567, 3402)

    private fun escapeXml(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    private fun writeZipEntry(zos: ZipOutputStream, name: String, data: ByteArray) {
        val entry = ZipEntry(name)
        zos.putNextEntry(entry)
        zos.write(data)
        zos.closeEntry()
    }
}
