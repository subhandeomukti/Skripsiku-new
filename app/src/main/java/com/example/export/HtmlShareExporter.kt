package com.example.export

import android.content.Context
import android.util.Base64
import com.example.data.model.AbdiUnisapJournalHelper
import com.example.data.model.AcademicDocument
import com.example.data.model.AcademicTemplateCatalogHelper
import com.example.data.model.BaitulHikmahJournalHelper
import com.example.data.model.CitationStyle
import com.example.data.model.DocumentSection
import com.example.data.model.DocumentType
import com.example.data.model.FigureEntry
import com.example.data.model.FigureHelper
import com.example.data.model.IazMakalahHelper
import com.example.data.model.IazMakalahLogoProvider
import com.example.data.model.IchesJournalHelper
import com.example.data.model.LaporanPenelitianHelper
import com.example.data.model.MakalahStructureHelper
import com.example.data.model.ReferenceItem
import com.example.data.network.CitationFormatter
import java.io.File

object HtmlShareExporter {

    fun export(
        context: Context,
        rawDoc: AcademicDocument,
        sections: List<DocumentSection>,
        references: List<ReferenceItem>
    ): File {
        val doc = when {
            AcademicTemplateCatalogHelper.isInstitutionalCatalogId(rawDoc.campusTemplate) ->
                AcademicTemplateCatalogHelper.enforceDefaults(rawDoc.campusTemplate, rawDoc)
            LaporanPenelitianHelper.isLaporanTemplateId(rawDoc.campusTemplate) ->
                LaporanPenelitianHelper.enforceDefaults(rawDoc)
            IazMakalahHelper.isIazMakalahTemplateId(rawDoc.campusTemplate) ->
                IazMakalahHelper.enforceDefaults(rawDoc)
            else -> rawDoc
        }
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = doc.title.replace(Regex("[^a-zA-Z0-9_\\-]+"), "_").take(36).ifBlank { "KALAM" }
        val outFile = File(dir, "$safeName.html")

        val html = when {
            LaporanPenelitianHelper.isLaporanPenelitian(doc) -> buildLaporanPenelitianHtml(context, doc, sections, references)
            IazMakalahHelper.isIazMakalah(doc) -> buildIazMakalahHtml(context, doc, sections, references)
            AbdiUnisapJournalHelper.isAbdiUnisap(doc) -> buildAbdiUnisapHtml(doc, sections, references)
            IchesJournalHelper.isIches(doc) -> buildIchesHtml(doc, sections, references)
            BaitulHikmahJournalHelper.isBaitulHikmahTemplate(doc) -> buildBaitulHikmahHtml(doc, sections, references)
            else -> buildStandardHtml(context, doc, sections, references)
        }
        outFile.writeText(html, Charsets.UTF_8)
        return outFile
    }

    private fun buildBaitulHikmahHtml(
        doc: AcademicDocument,
        sections: List<DocumentSection>,
        references: List<ReferenceItem>
    ): String {
        val norm = BaitulHikmahJournalHelper.enforceDefaults(doc)
        val author = norm.authorName.trim().ifBlank { "Nama Penulis" }
        val affiliation = norm.campusName.trim().ifBlank { BaitulHikmahJournalHelper.AFFILIATION_DEFAULT }
        val email = norm.authorEmail.trim().ifBlank { BaitulHikmahJournalHelper.EMAIL_PLACEHOLDER }
        val abstractSec = sections.firstOrNull { BaitulHikmahJournalHelper.isAbstractSection(it) }
        val absParts = BaitulHikmahJournalHelper.parseAbstractParts(abstractSec?.content.orEmpty())
        val bodySections = sections.filterNot { BaitulHikmahJournalHelper.isAbstractSection(it) }

        return buildString {
            appendLine("""<!DOCTYPE html><html lang="id"><head><meta charset="utf-8"/>""")
            appendLine("""<meta name="viewport" content="width=device-width,initial-scale=1"/>""")
            appendLine("""<title>${esc(norm.title)}</title>""")
            appendLine("""<style>body{font-family:"Book Antiqua",Georgia,serif;max-width:790px;margin:28px auto;padding:0 24px;color:#000;line-height:1.3}.bh-head{display:flex;justify-content:space-between;align-items:flex-start;border-bottom:4px double #006B00;padding-bottom:12px;margin-bottom:22px}.bh-meta{color:#005C00;font-size:13px}.bh-meta h2{margin:0;font-size:21px;color:#005C00}.bh-meta strong{font-size:14px}.issn{background:#006B00;color:#fff;padding:10px 14px;font-size:12px;line-height:1.5;border-radius:2px;white-space:nowrap}h1.jtitle{text-align:center;color:#005C00;font-size:19px;margin:18px 0 12px}.author{text-align:center;font-size:14px;margin:0 0 20px}.abs{font-family:Georgia,serif;font-style:italic;font-size:10pt;margin:6px 34px;text-align:justify;line-height:1.0}.abs-label{font-family:Georgia,serif;text-align:center;font-weight:bold;font-size:10pt;margin:12px 0 4px}.kw{font-family:Georgia,serif;font-size:10pt;line-height:1.0;margin:4px 34px 12px}.corr{display:flex;justify-content:space-between;font-size:12px;border-top:1px solid #d1d5db;padding-top:10px;margin:18px 0 26px}h3{color:#005C00;margin-top:22px;margin-bottom:6px;font-size:15px}p{text-align:justify;text-indent:1.2cm;margin:0 0 8px}p.hang{text-indent:-0.8cm;margin-left:0.8cm}p.cap{text-align:center;text-indent:0;font-weight:bold}p.src{text-align:left;text-indent:0;font-style:italic;font-size:12px;margin:2px 0 10px}table.acad{width:100%;border-collapse:collapse;margin:10px 0 14px;font-size:12.5px}table.acad th,table.acad td{border:1px solid #1F2937;padding:6px 8px;text-align:left;vertical-align:top;color:#000}table.acad th{background:#E9F2E9;font-weight:bold}$FIGURE_CSS</style></head><body>""")
            appendLine("""<div class="bh-head"><div class="bh-meta"><h2>${esc(BaitulHikmahJournalHelper.JOURNAL_NAME)}</h2><strong>${esc(BaitulHikmahJournalHelper.INSTITUTION_EN)}</strong><br/><em>${esc(BaitulHikmahJournalHelper.volumeLine(norm.year))}</em><br/><em>${esc(BaitulHikmahJournalHelper.DOI_LINE)}</em><br/>${esc(BaitulHikmahJournalHelper.ADDRESS_LINE)}<br/>${esc(BaitulHikmahJournalHelper.PHONE_LINE)}</div><div class="issn">${esc(BaitulHikmahJournalHelper.E_ISSN_LINE)}<br/>${esc(BaitulHikmahJournalHelper.P_ISSN_LINE)}</div></div>""")
            appendLine("""<h1 class="jtitle">${esc(norm.title.uppercase())}</h1>""")
            appendLine("""<div class="author"><strong>${esc(author)}&sup1;</strong><br/><em>${esc(affiliation)}</em><br/><em>email: ${esc(email)}</em></div>""")
            if (absParts.abstractEn.isNotBlank()) {
                appendLine("""<div class="abs-label">Abstract:</div><div class="abs">${esc(absParts.abstractEn)}</div>""")
                if (absParts.keywordsEn.isNotBlank()) appendLine("""<div class="kw"><strong>Keywords:</strong> ${esc(absParts.keywordsEn)}</div>""")
            }
            if (absParts.abstractId.isNotBlank()) {
                appendLine("""<div class="abs-label">Abstrak:</div><div class="abs">${esc(absParts.abstractId)}</div>""")
                if (absParts.keywordsId.isNotBlank()) appendLine("""<div class="kw"><strong>Kata Kunci:</strong> ${esc(absParts.keywordsId)}</div>""")
            }
            appendLine("""<div class="corr"><div>Korespondensi Penulis email: <a href="mailto:${esc(email)}">${esc(email)}</a></div><div><strong>CC BY-NC-ND</strong></div></div>""")
            val bhFigures = FigureHelper.extractFigures(bodySections)
            if (bhFigures.isNotEmpty()) {
                appendLine(renderFigureListHtml(bhFigures, headingTag = "h3"))
            }
            bodySections.forEach { sec ->
                appendLine("""<h3>${esc(sec.sectionTitle.trimEnd('.'))}</h3>""")
                append(renderBlocksWithFiguresHtml(AcademicTextFormatter.parseBlocks(sec.content)) { b ->
                    when (b) {
                        is AcademicBlock.Subheading -> """<h3 style="color:#000;font-size:14px">${esc(b.text)}</h3>"""
                        is AcademicBlock.ListItem -> """<p class="hang">${esc(b.marker)} ${esc(b.text)}</p>"""
                        is AcademicBlock.Table -> buildHtmlTable(b)
                        is AcademicBlock.Paragraph -> {
                            val cls = when {
                                BaitulHikmahJournalHelper.isTableCaption(b.text) -> """ class="cap""""
                                BaitulHikmahJournalHelper.isSourceLine(b.text) -> """ class="src""""
                                else -> ""
                            }
                            """<p$cls>${esc(b.text)}</p>"""
                        }
                    }
                })
            }
            if (references.isNotEmpty()) {
                appendLine("""<h3>Daftar Pustaka</h3>""")
                val citedSorted = BaitulHikmahJournalHelper.filterCitedAndSortAlphabetically(sections, references)
                citedSorted.forEachIndexed { idx, ref ->
                    appendLine("""<p class="hang">${renderBibSpansHtml(CitationFormatter.formatBibliographySpans(ref, CitationStyle.APA7, idx + 1))}</p>""")
                }
            }
            appendLine("</body></html>")
        }
    }

    private fun buildIchesHtml(
        doc: AcademicDocument,
        sections: List<DocumentSection>,
        references: List<ReferenceItem>
    ): String {
        val norm = IchesJournalHelper.enforceDefaults(doc)
        val author = norm.authorName.trim().ifBlank { "Nama Penulis" }
        val affiliation = norm.campusName.trim().ifBlank { IchesJournalHelper.AFFILIATION_DEFAULT }
        val email = norm.authorEmail.trim().ifBlank { IchesJournalHelper.EMAIL_PLACEHOLDER }
        val abstractSec = sections.firstOrNull { BaitulHikmahJournalHelper.isAbstractSection(it) }
        val absParts = BaitulHikmahJournalHelper.parseAbstractParts(
            rawContent = abstractSec?.content.orEmpty(),
            maxWords = IchesJournalHelper.ABSTRACT_MAX_WORDS
        )
        val bodySections = sections.filterNot { BaitulHikmahJournalHelper.isAbstractSection(it) }

        return buildString {
            appendLine("""<!DOCTYPE html><html lang="id"><head><meta charset="utf-8"/>""")
            appendLine("""<meta name="viewport" content="width=device-width,initial-scale=1"/>""")
            appendLine("""<title>${esc(norm.title)}</title>""")
            appendLine("""<style>body{font-family:Cambria,Georgia,serif;max-width:790px;margin:28px auto;padding:0 28px;color:#000;line-height:1.15;font-size:12pt}.iches-head{display:flex;align-items:center;gap:16px;border-bottom:1.5px solid #000;padding-bottom:12px;margin-bottom:24px}.iches-badge{border:1.5px solid #1B5E20;border-bottom:4px solid #1B5E20;padding:12px 10px;color:#1B5E20;font-weight:bold;font-size:13px;letter-spacing:0.6px;white-space:nowrap}.iches-conf{font-size:13px;color:#000}h1.ititle{text-align:center;color:#000;font-size:12pt;font-weight:bold;text-transform:uppercase;margin:12px 0 14px}.author{text-align:center;font-size:11.5pt;margin:0 0 22px}.abs-label{text-align:center;font-weight:bold;font-size:12pt;margin:12px 0 6px}.abs{font-family:Cambria,Georgia,serif;font-style:italic;font-size:12pt;line-height:1.0;text-align:justify;margin:0 0 6px}.kw{font-family:Cambria,Georgia,serif;font-size:11.5pt;line-height:1.0;margin:4px 0 12px}h3{color:#000;margin:18px 0 6px;font-size:12pt;font-weight:bold}h4{color:#000;margin:12px 0 4px 18px;font-size:11.5pt;font-weight:bold}p{text-align:justify;text-indent:0.85cm;margin:0 0 7px}p.hang{text-indent:-0.8cm;margin-left:0.8cm}p.cap{text-align:center;text-indent:0;margin:10px 0 3px;font-size:10.5pt}p.src{text-align:left;text-indent:0;margin:3px 0 10px;font-size:10pt}table.acad{width:100%;border-collapse:collapse;margin:4px 0 6px;font-size:10.5pt;border-top:1.5px solid #000;border-bottom:1.5px solid #000}table.acad th{border-bottom:1px solid #000;padding:5px 7px;text-align:left;font-weight:bold;color:#000}table.acad td{border-bottom:0.5px solid #bbb;padding:5px 7px;text-align:left;vertical-align:top;color:#000}.iches-foot{text-align:center;font-size:10pt;color:#000;margin-top:34px;border-top:1px solid #e5e7eb;padding-top:10px}$FIGURE_CSS</style></head><body>""")
            appendLine("""<div class="iches-head"><div class="iches-badge">ICHES</div><div class="iches-conf">${esc(IchesJournalHelper.HEADER_TITLE)}</div></div>""")
            appendLine("""<h1 class="ititle">${esc(norm.title.uppercase())}</h1>""")
            appendLine("""<div class="author">${esc(author)}&sup1;<br/>${esc(affiliation)}<br/>e-mail: &sup1;${esc(email)}</div>""")
            if (absParts.abstractEn.isNotBlank() || absParts.abstractId.isNotBlank()) {
                appendLine("""<div class="abs-label">Abstract/Abstrak</div>""")
            }
            if (absParts.abstractEn.isNotBlank()) {
                appendLine("""<div class="abs"><strong>Abstract:</strong> ${esc(absParts.abstractEn)}</div>""")
                if (absParts.keywordsEn.isNotBlank()) appendLine("""<div class="kw"><strong>Keywords:</strong> ${esc(absParts.keywordsEn)}</div>""")
            }
            if (absParts.abstractId.isNotBlank()) {
                appendLine("""<div class="abs"><strong>Abstrak:</strong> ${esc(absParts.abstractId)}</div>""")
                if (absParts.keywordsId.isNotBlank()) appendLine("""<div class="kw"><strong>Kata Kunci:</strong> ${esc(absParts.keywordsId)}</div>""")
            }
            val ichesFigures = FigureHelper.extractFigures(bodySections)
            if (ichesFigures.isNotEmpty()) {
                appendLine(renderFigureListHtml(ichesFigures, headingTag = "h3"))
            }
            var lastGroup = ""
            bodySections.forEach { sec ->
                val group = sec.chapterGroup.trim()
                if (group.startsWith("C.", ignoreCase = true) && !group.equals(lastGroup, ignoreCase = true)) {
                    appendLine("""<h3>C. Hasil dan Pembahasan/ Results And Discussion</h3>""")
                }
                lastGroup = group
                val isSub = group.startsWith("C.", ignoreCase = true)
                appendLine(if (isSub) """<h4>${esc(sec.sectionTitle.trimEnd('.'))}</h4>""" else """<h3>${esc(sec.sectionTitle.trimEnd('.'))}</h3>""")
                append(renderBlocksWithFiguresHtml(AcademicTextFormatter.parseBlocks(sec.content)) { b ->
                    when (b) {
                        is AcademicBlock.Subheading -> """<h4>${esc(b.text)}</h4>"""
                        is AcademicBlock.ListItem -> """<p class="hang">${esc(b.marker)} ${esc(b.text)}</p>"""
                        is AcademicBlock.Table -> buildHtmlTable(b)
                        is AcademicBlock.Paragraph -> {
                            val cls = when {
                                BaitulHikmahJournalHelper.isTableCaption(b.text) -> """ class="cap""""
                                BaitulHikmahJournalHelper.isSourceLine(b.text) -> """ class="src""""
                                else -> ""
                            }
                            """<p$cls>${esc(b.text)}</p>"""
                        }
                    }
                })
            }
            if (references.isNotEmpty()) {
                appendLine("""<h3>Daftar Pustaka/ References</h3>""")
                val citedSorted = BaitulHikmahJournalHelper.filterCitedAndSortAlphabetically(sections, references)
                citedSorted.forEachIndexed { idx, ref ->
                    appendLine("""<p class="hang">${renderBibSpansHtml(CitationFormatter.formatBibliographySpans(ref, CitationStyle.APA7, idx + 1))}</p>""")
                }
            }
            appendLine("""<div class="iches-foot">${esc(IchesJournalHelper.FOOTER_LINE)}</div>""")
            appendLine("</body></html>")
        }
    }

    private fun buildAbdiUnisapHtml(
        doc: AcademicDocument,
        sections: List<DocumentSection>,
        references: List<ReferenceItem>
    ): String {
        val norm = AbdiUnisapJournalHelper.enforceDefaults(doc)
        val author = norm.authorName.trim().ifBlank { "Nama Penulis" }
        val affiliation = norm.campusName.trim().ifBlank { AbdiUnisapJournalHelper.AFFILIATION_DEFAULT }
        val email = norm.authorEmail.trim().ifBlank { AbdiUnisapJournalHelper.EMAIL_PLACEHOLDER }
        val volumeLine = AbdiUnisapJournalHelper.volumeLine(norm.year)
        val cleanYear = norm.year.trim().ifBlank { "2026" }
        val absSec = sections.firstOrNull { BaitulHikmahJournalHelper.isAbstractSection(it) }
        val absParts = AbdiUnisapJournalHelper.parseAbstractParts(absSec?.content.orEmpty())
        val kwList = absParts.keywords.ifEmpty { listOf("Pengabdian", "Mitra", "Pemberdayaan") }
        val bodySections = sections.filterNot { BaitulHikmahJournalHelper.isAbstractSection(it) }

        return buildString {
            appendLine("""<!DOCTYPE html><html lang="id"><head><meta charset="utf-8"/>""")
            appendLine("""<meta name="viewport" content="width=device-width,initial-scale=1"/>""")
            appendLine("""<title>${esc(norm.title)}</title>""")
            appendLine("""<style>body{font-family:"Times New Roman",serif;max-width:790px;margin:26px auto;padding:0 26px;color:#000;line-height:1.25;font-size:11pt}.au-head{display:flex;align-items:center;gap:14px;border-bottom:1.5px solid #212529;padding-bottom:10px;margin-bottom:22px}.au-badge{border:1px solid #424949;border-bottom:4px solid #D4A017;padding:8px 6px;font-size:10px;font-weight:bold;color:#00798C;text-align:center;line-height:1.15;white-space:nowrap}.au-meta{font-size:11.5px;line-height:1.35}.au-meta strong{font-size:14px;display:block}h1.atitle{text-align:center;color:#000;font-size:14pt;font-weight:bold;text-transform:uppercase;margin:14px 0 12px}.author{text-align:center;font-size:10.5pt;margin:0 0 18px}.abs-grid{display:grid;grid-template-columns:165px 1fr;gap:18px;border-top:1.5px solid #000;border-bottom:1.5px solid #000;padding:10px 0}.abs-head{font-weight:bold;font-size:10pt;text-align:center;border-bottom:1px solid #777;padding-bottom:4px;margin-bottom:8px}.info-col{font-size:9.5pt;line-height:1.35}.abs-col p{font-size:10pt;line-height:1.15;text-align:justify;text-indent:0;margin:0}.lic{text-align:right;font-style:italic;font-size:9pt;margin:8px 0 22px}.lic span{background:#000;color:#fff;font-style:normal;font-weight:bold;padding:1px 6px;margin-left:6px;font-size:8.5pt}h3{color:#000;margin:18px 0 6px;font-size:11pt;font-weight:bold;text-transform:uppercase}p{text-align:justify;text-indent:0.85cm;margin:0 0 7px}p.hang{text-indent:-0.8cm;margin-left:0.8cm}p.cap{text-align:center;text-indent:0;margin:10px 0 3px;font-size:10pt}p.src{text-align:left;text-indent:0;font-style:italic;font-size:9.5pt;margin:2px 0 8px}table.acad{width:100%;border-collapse:collapse;margin:4px 0 8px;font-size:10pt;border-top:1.5px solid #000;border-bottom:1.5px solid #000}table.acad th{border-bottom:1px solid #000;padding:5px 7px;text-align:left;font-weight:bold;color:#000}table.acad td{padding:5px 7px;text-align:left;vertical-align:top;color:#000}.au-foot{text-align:right;font-size:9pt;color:#4B5563;margin-top:32px;border-top:1px solid #e5e7eb;padding-top:8px}$FIGURE_CSS</style></head><body>""")
            appendLine("""<div class="au-head"><div class="au-badge">ABDI<br/>UNISAP</div><div class="au-meta"><strong>${esc(AbdiUnisapJournalHelper.JOURNAL_TITLE)}</strong>${esc(volumeLine)}<br/>${esc(AbdiUnisapJournalHelper.ISSN_LINE)}<br/>${esc(AbdiUnisapJournalHelper.WEBSITE_LINE)}<br/>${esc(AbdiUnisapJournalHelper.EMAIL_LINE)}</div></div>""")
            appendLine("""<h1 class="atitle">${esc(norm.title.uppercase())}</h1>""")
            appendLine("""<div class="author"><strong>${esc(author)}&sup1;*</strong><br/>${esc(affiliation)}&sup1;<br/>${esc(email)}<br/>Nomor WA: [Mohon Diisi untuk Kepentingan Korespondensi]</div>""")
            appendLine("""<div class="abs-grid"><div class="info-col"><div class="abs-head">Info Artikel</div><strong>Histori Artikel:</strong><br/><strong>Masuk:</strong><br/>-- Desember ${esc(cleanYear)}<br/><strong>Diterima:</strong><br/>-- Desember ${esc(cleanYear)}<br/><strong>Diterbitkan:</strong><br/>-- Desember ${esc(cleanYear)}<br/><br/><strong>Kata Kunci:</strong><br/>${kwList.mapIndexed { i, k -> esc(k) + if (i == kwList.lastIndex) "." else ";" }.joinToString("<br/>")}</div><div class="abs-col"><div class="abs-head">ABSTRAK</div><p>${esc(absParts.abstractId)}</p></div></div>""")
            appendLine("""<div class="lic">${esc(AbdiUnisapJournalHelper.LICENSE_LINE)}<span>CC BY-SA</span></div>""")
            val auFigures = FigureHelper.extractFigures(bodySections)
            if (auFigures.isNotEmpty()) {
                appendLine(renderFigureListHtml(auFigures, headingTag = "h3"))
            }
            bodySections.forEach { sec ->
                appendLine("""<h3>${esc(sec.sectionTitle.trimEnd('.').uppercase())}</h3>""")
                append(renderBlocksWithFiguresHtml(AcademicTextFormatter.parseBlocks(sec.content)) { b ->
                    when (b) {
                        is AcademicBlock.Subheading -> """<h3 style="text-transform:none">${esc(b.text)}</h3>"""
                        is AcademicBlock.ListItem -> """<p class="hang">${esc(b.marker)} ${esc(b.text)}</p>"""
                        is AcademicBlock.Table -> buildHtmlTable(b)
                        is AcademicBlock.Paragraph -> {
                            val cls = when {
                                BaitulHikmahJournalHelper.isTableCaption(b.text) -> """ class="cap""""
                                BaitulHikmahJournalHelper.isSourceLine(b.text) -> """ class="src""""
                                else -> ""
                            }
                            """<p$cls>${esc(b.text)}</p>"""
                        }
                    }
                })
            }
            if (references.isNotEmpty()) {
                appendLine("""<h3>DAFTAR PUSTAKA</h3>""")
                val citedSorted = BaitulHikmahJournalHelper.filterCitedAndSortAlphabetically(sections, references)
                citedSorted.forEachIndexed { idx, ref ->
                    appendLine("""<p class="hang">${renderBibSpansHtml(CitationFormatter.formatBibliographySpans(ref, CitationStyle.APA7, idx + 1))}</p>""")
                }
            }
            appendLine("""<div class="au-foot">${esc("${AbdiUnisapJournalHelper.JOURNAL_TITLE} | $volumeLine")}</div>""")
            appendLine("</body></html>")
        }
    }

    private fun buildIazMakalahHtml(
        context: Context,
        doc: AcademicDocument,
        sections: List<DocumentSection>,
        references: List<ReferenceItem>
    ): String {
        val norm = IazMakalahHelper.enforceDefaults(doc)
        val logoB64 = runCatching {
            val bytes = IazMakalahLogoProvider.loadPngBytes(context)
            Base64.encodeToString(bytes, Base64.NO_WRAP)
        }.getOrDefault("")
        val bab1 = sections.filter { it.chapterGroup.equals(IazMakalahHelper.BAB_I_GROUP, ignoreCase = true) }
        val bab2 = sections.filter { it.chapterGroup.contains("PEMBAHASAN", ignoreCase = true) }
        val bab3 = sections.filter { it.chapterGroup.contains("PENUTUP", ignoreCase = true) }
        val lampiran = sections.filter { IazMakalahHelper.isLampiranSection(it) && it.content.isNotBlank() }
        val sortedRefs = BaitulHikmahJournalHelper.filterCitedAndSortAlphabetically(sections, references)
        val kpSec = sections.firstOrNull { it.sectionTitle.contains("kata pengantar", ignoreCase = true) }
        val showKataPengantar = doc.includeKataPengantar && (kpSec != null || sections.isEmpty())
        val kpParts = IazMakalahHelper.splitKataPengantar(kpSec?.content.orEmpty(), norm.authorName, norm.nim)

        val iazFigures = FigureHelper.extractFigures(sections)

        return buildString {
            appendLine("""<!DOCTYPE html><html lang="id"><head><meta charset="utf-8"/>""")
            appendLine("""<meta name="viewport" content="width=device-width,initial-scale=1"/>""")
            appendLine("""<title>${esc(norm.title)}</title>""")
            appendLine("""<style>body{font-family:"Times New Roman",serif;max-width:790px;margin:28px auto;padding:0 28px;color:#000;line-height:1.5;font-size:12pt}.cover{text-align:center;padding:42px 12px 64px;border-bottom:1px solid #cbd5e1;margin-bottom:36px}.cover h1{font-size:14pt;margin:10px 0}.cover img{width:140px;height:auto;margin:26px auto;display:block}h2.chap{text-align:center;font-size:13pt;margin:36px 0 18px;page-break-before:always}h3{font-size:12pt;margin:16px 0 6px}.subhead{display:flex;font-size:12pt;font-weight:bold;margin:14px 0 4px}.subhead-num{min-width:0.8cm;flex-shrink:0}.subhead-title{flex:1}p{text-align:justify;text-indent:1.1cm;margin:0 0 8px}p.subbody{text-indent:1.27cm;margin:0 0 8px 0.8cm;text-align:justify}p.sublist{text-indent:-0.6cm;margin:0 0 6px 1.4cm;text-align:justify}p.noind{text-indent:0}p.hang{text-indent:-0.8cm;margin-left:0.8cm}p.bib-apa7{text-indent:-1.27cm;margin:0 0 0 1.27cm;line-height:2.0;text-align:left}.sig{text-align:right;margin-top:32px}.sig p{text-align:right;text-indent:0;margin:2px 0}.toc-row{display:flex;justify-content:space-between;gap:8px;margin:3px 0}.toc-dots{flex:1;border-bottom:1px dotted #333;margin-bottom:5px}table.acad{width:100%;border-collapse:collapse;margin:10px 0 14px;font-size:11pt}table.acad th,table.acad td{border:1px solid #334155;padding:6px 8px;text-align:left;vertical-align:top;color:#000}table.acad th{background:#F1F5F9;font-weight:bold}$FIGURE_CSS</style></head><body>""")
            appendLine("""<div class="cover"><h1>MAKALAH</h1><h1>${esc(norm.title.ifBlank { "[JUDUL MAKALAH]" }.uppercase())}</h1><p class="noind" style="text-align:center;margin-top:20px">Makalah ini disusun untuk memenuhi tugas mata kuliah:<br/><strong>${esc(norm.courseName.ifBlank { "[NAMA MATA KULIAH]" }.uppercase())}</strong><br/>Dosen Pengampu: ${esc(norm.lecturerName.ifBlank { "[NAMA DOSEN]" })}</p>""")
            if (logoB64.isNotBlank()) appendLine("""<img src="data:image/png;base64,$logoB64" alt="Logo Institut Kiai Haji Abu Zairi"/>""")
            appendLine("""<p class="noind" style="text-align:center;margin-top:16px">Disusun oleh:<br/><strong>${esc(norm.authorName.ifBlank { "Nama penulis" })}</strong><br/>${esc(if (norm.nim.isNotBlank()) "NIM ${norm.nim.uppercase()}" else "NIM PENULIS")}</p>""")
            appendLine("""<p class="noind" style="text-align:center;margin-top:32px;font-weight:bold">${esc(IazMakalahHelper.formatProdiCoverLine(norm.studyProgram))}<br/>${esc(IazMakalahHelper.COVER_INSTITUTION)}<br/>${esc(IazMakalahHelper.COVER_CITY)}<br/>${esc(norm.year.ifBlank { IazMakalahHelper.DEFAULT_YEAR })}</p></div>""")
            if (showKataPengantar) {
                appendLine("""<h2 class="chap">KATA PENGANTAR</h2>""")
                AcademicTextFormatter.parseBlocks(kpParts.bodyParagraphs).forEach { b ->
                    when (b) {
                        is AcademicBlock.Subheading -> appendLine(renderSubheadingHtml(b.text.trimEnd('.')))
                        is AcademicBlock.ListItem -> appendLine("""<p class="hang">${esc(b.marker)} ${esc(b.text)}</p>""")
                        is AcademicBlock.Table -> appendLine(buildHtmlTable(b))
                        is AcademicBlock.Paragraph -> appendLine("""<p>${esc(b.text)}</p>""")
                    }
                }
                appendLine("""<div class="sig"><p>${esc(kpParts.placeDateLine)}</p><p style="margin-bottom:44px">${esc(kpParts.roleLine)}</p><p>${esc(kpParts.authorLine)}</p>${if (kpParts.nimLine.isNotBlank()) """<p>${esc(kpParts.nimLine)}</p>""" else ""}</div>""")
            }
            appendLine("""<h2 class="chap">DAFTAR ISI</h2>""")
            fun toc(label: String, bold: Boolean, indentPx: Int = 0) {
                val style = if (bold) "font-weight:bold;" else ""
                appendLine("""<div class="toc-row" style="margin-left:${indentPx}px;$style"><span>${esc(label)}</span><span class="toc-dots"></span><span>[ ]</span></div>""")
            }
            if (showKataPengantar) toc("KATA PENGANTAR", true)
            if (iazFigures.isNotEmpty()) toc("DAFTAR GAMBAR", true)
            toc("BAB I PENDAHULUAN", true)
            bab1.forEach { toc(it.sectionTitle.trimEnd('.'), false, 24) }
            toc("BAB II PEMBAHASAN", true)
            bab2.forEach { toc(it.sectionTitle.trimEnd('.'), false, 24) }
            toc("BAB III PENUTUP", true)
            bab3.forEach { toc(it.sectionTitle.trimEnd('.'), false, 24) }
            if (sortedRefs.isNotEmpty()) toc("DAFTAR PUSTAKA", true)
            if (lampiran.isNotEmpty()) toc("LAMPIRAN", true)
            appendLine("""<p class="noind" style="margin-top:16px;font-size:10.5pt">${esc(IazMakalahHelper.TOC_NOTE)}</p>""")
            if (iazFigures.isNotEmpty()) {
                appendLine(renderFigureListHtml(iazFigures, headingTag = """h2 class="chap""""))
            }
            fun renderChap(title: String, list: List<DocumentSection>) {
                if (list.isEmpty()) return
                appendLine("""<h2 class="chap">$title</h2>""")
                list.forEach { sec ->
                    val titleClean = MakalahStructureHelper.cleanSubheadingForDisplay(sec.sectionTitle)
                    appendLine(renderSubheadingHtml(titleClean))
                    val stripped = IazMakalahHelper.stripLeadingDuplicateTitle(sec.sectionTitle, sec.content)
                    val rawBlocks = AcademicTextFormatter.parseBlocks(stripped)
                    val blocks = AcademicTextFormatter.filterOutDuplicateHeading(titleClean, rawBlocks)
                    append(renderBlocksWithFiguresHtml(blocks) { b ->
                        when (b) {
                            is AcademicBlock.Subheading -> renderSubheadingHtml(b.text.trimEnd('.'))
                            is AcademicBlock.ListItem -> """<p class="sublist">${esc(b.marker)} ${esc(b.text)}</p>"""
                            is AcademicBlock.Table -> buildHtmlTable(b)
                            is AcademicBlock.Paragraph -> {
                                val t = b.text.trim()
                                when {
                                    t.startsWith("---") || t.startsWith("–—") || t == "___" ->
                                        """<hr style="width:130px;margin:12px 0 6px 0.8cm;border:0;border-top:1px solid #64748b;"/>"""
                                    t.startsWith("[") && Regex("^\\[\\d+]").containsMatchIn(t) ->
                                        """<p class="subbody" style="font-size:10pt;line-height:1.3;margin-bottom:4px;text-indent:-0.5cm;padding-left:0.5cm;">${esc(t)}</p>"""
                                    else -> """<p class="subbody">${esc(b.text)}</p>"""
                                }
                            }
                        }
                    })
                }
            }
            renderChap("BAB I<br/>PENDAHULUAN", bab1)
            renderChap("BAB II<br/>PEMBAHASAN", bab2)
            renderChap("BAB III<br/>PENUTUP", bab3)
            if (sortedRefs.isNotEmpty()) {
                appendLine("""<h2 class="chap">DAFTAR PUSTAKA</h2>""")
                sortedRefs.forEachIndexed { idx, ref ->
                    appendLine("""<p class="bib-apa7">${renderBibSpansHtml(CitationFormatter.formatBibliographySpans(ref, CitationStyle.APA7, idx + 1))}</p>""")
                }
            }
            if (lampiran.isNotEmpty()) {
                appendLine("""<h2 class="chap">LAMPIRAN</h2>""")
                lampiran.forEach { sec ->
                    AcademicTextFormatter.parseBlocks(sec.content).forEach { b ->
                        when (b) {
                            is AcademicBlock.Subheading -> appendLine(renderSubheadingHtml(b.text.trimEnd('.')))
                            is AcademicBlock.ListItem -> appendLine("""<p class="hang">${esc(b.marker)} ${esc(b.text)}</p>""")
                            is AcademicBlock.Table -> appendLine(buildHtmlTable(b))
                            is AcademicBlock.Paragraph -> appendLine("""<p class="noind">${esc(b.text)}</p>""")
                        }
                    }
                }
            }
            appendLine("</body></html>")
        }
    }

    private fun buildLaporanPenelitianHtml(
        context: Context,
        doc: AcademicDocument,
        sections: List<DocumentSection>,
        references: List<ReferenceItem>
    ): String {
        val norm = LaporanPenelitianHelper.enforceDefaults(doc)
        val logoB64 = runCatching {
            val customBytes = norm.logoLocalPath.takeIf { it.isNotBlank() && File(it).exists() }?.let { File(it).readBytes() }
            val bytes = customBytes ?: IazMakalahLogoProvider.loadPngBytes(context)
            Base64.encodeToString(bytes, Base64.NO_WRAP)
        }.getOrDefault("")
        val timRows = LaporanPenelitianHelper.parseTimPeneliti(norm)
        val meta = LaporanPenelitianHelper.parsePengesahanMetadata(norm)
        val kpSec = sections.firstOrNull { LaporanPenelitianHelper.isKataPengantarSection(it) }
        val kpParts = LaporanPenelitianHelper.splitKataPengantar(kpSec?.content.orEmpty(), norm)
        val absSec = sections.firstOrNull { LaporanPenelitianHelper.isAbstrakSection(it) }
        val absParts = LaporanPenelitianHelper.splitAbstrakAndAbstract(absSec?.content.orEmpty(), norm)
        val bab1 = sections.filter { it.chapterGroup.equals(LaporanPenelitianHelper.GROUP_BAB_I, ignoreCase = true) }
        val bab2 = sections.filter { it.chapterGroup.equals(LaporanPenelitianHelper.GROUP_BAB_II, ignoreCase = true) }
        val bab3 = sections.filter { it.chapterGroup.equals(LaporanPenelitianHelper.GROUP_BAB_III, ignoreCase = true) }
        val bab4 = sections.filter { it.chapterGroup.equals(LaporanPenelitianHelper.GROUP_BAB_IV, ignoreCase = true) }
        val bab5 = sections.filter { it.chapterGroup.equals(LaporanPenelitianHelper.GROUP_BAB_V, ignoreCase = true) }
        val bab6 = sections.filter { it.chapterGroup.equals(LaporanPenelitianHelper.GROUP_BAB_VI, ignoreCase = true) }
        val lampiran = sections.filter { LaporanPenelitianHelper.isLampiranSection(it) }
        val sortedRefs = BaitulHikmahJournalHelper.filterCitedAndSortAlphabetically(sections, references)
            .ifEmpty { references }

        return buildString {
            appendLine("""<!DOCTYPE html><html lang="id"><head><meta charset="utf-8"/>""")
            appendLine("""<meta name="viewport" content="width=device-width,initial-scale=1"/>""")
            appendLine("""<title>${esc(norm.title)}</title>""")
            appendLine("""<style>body{font-family:"Times New Roman",serif;max-width:790px;margin:28px auto;padding:0 28px;color:#000;line-height:1.5;font-size:12pt}.cover{text-align:center;padding:36px 12px 54px;border-bottom:1px solid #cbd5e1;margin-bottom:32px}.cover h1{font-size:14pt;margin:10px 0}.cover img{width:130px;height:auto;margin:22px auto;display:block}table.tim{width:100%;border-collapse:collapse;margin:12px 0 28px;font-size:11pt}table.tim th,table.tim td{border:1px solid #000;padding:6px 10px}table.tim th{text-align:center;font-weight:bold}table.meta{width:100%;border-collapse:collapse;margin:12px 0 24px;font-size:11.5pt}table.meta td{padding:3px 4px;vertical-align:top}.sig-grid{display:flex;justify-content:space-between;gap:24px;margin:24px 0 36px;page-break-inside:avoid}.sig-col{width:46%}h2.chap{text-align:center;font-size:13pt;margin:34px 0 16px;page-break-before:always}h3{font-size:12pt;margin:14px 0 6px}p{text-align:justify;text-indent:1.1cm;margin:0 0 8px}p.noind{text-indent:0}p.cap{text-align:center;text-indent:0;font-weight:bold;margin:12px 0 4px}p.src{text-align:left;text-indent:0;font-style:italic;font-size:10.5pt;margin:4px 0 12px}p.hang{text-indent:-0.8cm;margin-left:0.8cm}p.bib-apa7{text-indent:-1.27cm;margin:0 0 0 1.27cm;line-height:2.0;text-align:left}.toc-row{display:flex;justify-content:space-between;gap:8px;margin:3px 0}.toc-dots{flex:1;border-bottom:1px dotted #333;margin-bottom:5px}.dash-box{border:1px dashed #64748b;padding:32px 16px;text-align:center;color:#475569;margin:12px 0}table.acad{width:100%;border-collapse:collapse;margin:8px 0 10px;font-size:10.5pt}table.acad th,table.acad td{border:1px solid #000;padding:6px 8px;text-align:left;vertical-align:top;color:#000}table.acad th{background:#F8FAFC;font-weight:bold}$FIGURE_CSS</style></head><body>""")

            // Cover
            val quotedTitle = "\"${norm.title.trim().ifBlank { "[TULIS JUDUL PENELITIAN ANDA DI SINI]" }.uppercase()}\""
            appendLine("""<div class="cover"><h1>LAPORAN PENELITIAN</h1><h1>${esc(quotedTitle)}</h1>""")
            if (logoB64.isNotBlank()) {
                appendLine("""<img src="data:image/png;base64,$logoB64" alt="Logo STIS Abu Zairi Bondowoso"/>""")
            } else {
                appendLine("""<div class="dash-box" style="width:160px;margin:18px auto">[Logo Institusi / Kampus]</div>""")
            }
            appendLine("""<p class="noind" style="text-align:center;font-weight:bold;margin:10px 0 4px">TIM PENELITI:</p>""")
            appendLine("""<table class="tim"><thead><tr><th>NAMA</th><th>NIDN / NIM / NPM</th><th>JABATAN</th></tr></thead><tbody>""")
            timRows.forEach { row ->
                appendLine("""<tr><td>${esc(row.nama)}</td><td style="text-align:center">${esc(row.idNumber)}</td><td style="text-align:center">${esc(row.jabatan)}</td></tr>""")
            }
            appendLine("""</tbody></table>""")
            appendLine("""<p class="noind" style="text-align:center;font-weight:bold;margin-top:24px">${esc(norm.campusName.uppercase())}<br/>${esc(norm.year)}</p></div>""")

            // Halaman Pengesahan
            appendLine("""<h2 class="chap">HALAMAN PENGESAHAN</h2><table class="meta">""")
            listOf(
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
            ).forEach { (k, v) ->
                appendLine("""<tr><td style="width:190px">${esc(k)}</td><td style="width:16px">:</td><td>${esc(v)}</td></tr>""")
            }
            appendLine("""</table><div class="sig-grid"><div class="sig-col"><p class="noind">Mengetahui,<br/>Ketua LP2M</p><p class="noind" style="margin-top:56px"><strong>${esc(meta.namaKetuaLp2m)}</strong><br/>NIDN. ${esc(meta.nidnKetuaLp2m)}</p></div><div class="sig-col"><p class="noind">${esc("${meta.kota}, ${meta.bulanTahun}")}<br/>Ketua Peneliti</p><p class="noind" style="margin-top:56px"><strong>${esc(meta.peneliti)}</strong><br/>NIDN. ${esc(meta.nidnOrNim)}</p></div></div>""")

            // Kata Pengantar
            appendLine("""<h2 class="chap">KATA PENGANTAR</h2>""")
            AcademicTextFormatter.parseBlocks(kpParts.bodyParagraphs).forEach { b ->
                when (b) {
                    is AcademicBlock.Subheading -> appendLine("""<h3>${esc(b.text)}</h3>""")
                    is AcademicBlock.ListItem -> appendLine("""<p class="hang">${esc(b.marker)} ${esc(b.text)}</p>""")
                    is AcademicBlock.Table -> appendLine(buildHtmlTable(b))
                    is AcademicBlock.Paragraph -> {
                        val isSalam = b.text.trim().startsWith("Assalamu", ignoreCase = true)
                        appendLine(if (isSalam) """<p class="noind">${esc(b.text)}</p>""" else """<p>${esc(b.text)}</p>""")
                    }
                }
            }
            appendLine("""<div style="text-align:right;margin-top:24px"><p class="noind" style="text-align:right;margin-bottom:48px">${esc(kpParts.placeDateLine)}</p><p class="noind" style="text-align:right"><strong>${esc(kpParts.authorLine)}</strong></p></div>""")

            // Daftar Isi
            appendLine("""<h2 class="chap">DAFTAR ISI</h2>""")
            fun tocRow(label: String, bold: Boolean, indentPx: Int = 0, pg: String = "[hal]") {
                val st = if (bold) "font-weight:bold;" else ""
                appendLine("""<div class="toc-row" style="margin-left:${indentPx}px;$st"><span>${esc(label)}</span><span class="toc-dots"></span><span>${esc(pg)}</span></div>""")
            }
            tocRow("LAPORAN PENELITIAN", false, 0, "i")
            tocRow("HALAMAN PENGESAHAN", false, 0, "ii")
            tocRow("KATA PENGANTAR", false, 0, "iii")
            tocRow("DAFTAR ISI", false, 0, "iv")
            tocRow("ABSTRAK / ABSTRACT", false, 0, "v")
            tocRow("BAB I PENDAHULUAN", true, 0, "1")
            bab1.forEach { tocRow(it.sectionTitle.trimEnd('.'), false, 24) }
            tocRow("BAB II KAJIAN PUSTAKA", true, 0)
            bab2.forEach { tocRow(it.sectionTitle.trimEnd('.'), false, 24) }
            tocRow("BAB III METODOLOGI PENELITIAN", true, 0)
            bab3.forEach { tocRow(it.sectionTitle.trimEnd('.'), false, 24) }
            tocRow("BAB IV HASIL DAN PEMBAHASAN", true, 0)
            tocRow("BAB V PEMBAHASAN", true, 0)
            tocRow("BAB VI PENUTUP", true, 0)
            bab6.forEach { tocRow(it.sectionTitle.trimEnd('.'), false, 24) }
            if (sortedRefs.isNotEmpty()) tocRow("DAFTAR PUSTAKA", false, 0)
            tocRow("LAMPIRAN", false, 0)

            // Abstrak & Abstract
            appendLine("""<h2 class="chap">ABSTRAK</h2>""")
            appendLine("""<p class="noind"><strong>${esc(absParts.idHeader)}</strong></p>""")
            appendLine("""<p>${esc(absParts.idBody)}</p>""")
            appendLine("""<p class="noind"><strong>Kata Kunci:</strong> ${esc(absParts.idKeywords)}</p>""")
            appendLine("""<h2 style="margin-top:28px;font-size:13pt">ABSTRACT</h2>""")
            appendLine("""<p class="noind"><strong>${esc(absParts.enHeader)}</strong></p>""")
            appendLine("""<p>${esc(absParts.enBody)}</p>""")
            appendLine("""<p class="noind"><strong>Keywords:</strong> ${esc(absParts.enKeywords)}</p>""")

            // Chapters I..VI
            fun renderChap(titleHtml: String, list: List<DocumentSection>) {
                appendLine("""<h2 class="chap">$titleHtml</h2>""")
                list.forEach { sec ->
                    appendLine("""<h3>${esc(sec.sectionTitle.trimEnd('.'))}</h3>""")
                    val stripped = LaporanPenelitianHelper.stripLeadingDuplicateTitle(sec.sectionTitle, sec.content)
                    val blocks = AcademicTextFormatter.filterOutDuplicateHeading(
                        sec.sectionTitle,
                        AcademicTextFormatter.parseBlocks(stripped)
                    )
                    if (blocks.isEmpty() && sec.sectionTitle.contains("kerangka berfikir", ignoreCase = true)) {
                        appendLine("""<div class="dash-box">[Sisipkan Bagan / Alur Kerangka Berpikir Penelitian di Sini]</div>""")
                    } else {
                        append(renderBlocksWithFiguresHtml(blocks) { b ->
                            when (b) {
                                is AcademicBlock.Subheading ->
                                    if (b.text.startsWith("Tabel ", ignoreCase = true)) """<p class="cap">${esc(b.text)}</p>"""
                                    else """<h3>${esc(b.text)}</h3>"""
                                is AcademicBlock.ListItem -> """<p class="hang">${esc(b.marker)} ${esc(b.text)}</p>"""
                                is AcademicBlock.Table -> buildHtmlTable(b)
                                is AcademicBlock.Paragraph -> {
                                    val t = b.text.trim()
                                    when {
                                        t.startsWith("Tabel ", ignoreCase = true) && t.length < 140 -> """<p class="cap">${esc(t)}</p>"""
                                        t.startsWith("Sumber:", ignoreCase = true) -> """<p class="src">${esc(t)}</p>"""
                                        else -> """<p>${esc(t)}</p>"""
                                    }
                                }
                            }
                        })
                    }
                }
            }
            renderChap("BAB I<br/>PENDAHULUAN", bab1)
            renderChap("BAB II<br/>KAJIAN PUSTAKA", bab2)
            renderChap("BAB III<br/>METODOLOGI PENELITIAN", bab3)
            renderChap("BAB IV<br/>HASIL DAN PEMBAHASAN", bab4)
            renderChap("BAB V<br/>PEMBAHASAN", bab5)
            renderChap("BAB VI<br/>PENUTUP", bab6)

            if (sortedRefs.isNotEmpty()) {
                appendLine("""<h2 class="chap">DAFTAR PUSTAKA</h2>""")
                sortedRefs.forEachIndexed { idx, ref ->
                    appendLine("""<p class="bib-apa7">${renderBibSpansHtml(CitationFormatter.formatBibliographySpans(ref, CitationStyle.APA7, idx + 1))}</p>""")
                }
            }

            appendLine("""<h2 class="chap">LAMPIRAN 1<br/>DOKUMENTASI PENELITIAN</h2>""")
            val nonEmptyLamp = lampiran.filter { it.content.isNotBlank() }
            if (nonEmptyLamp.isNotEmpty()) {
                nonEmptyLamp.forEach { sec ->
                    append(renderBlocksWithFiguresHtml(AcademicTextFormatter.parseBlocks(sec.content)) { b ->
                        when (b) {
                            is AcademicBlock.Subheading -> """<h3>${esc(b.text)}</h3>"""
                            is AcademicBlock.ListItem -> """<p class="hang">${esc(b.marker)} ${esc(b.text)}</p>"""
                            is AcademicBlock.Table -> buildHtmlTable(b)
                            is AcademicBlock.Paragraph -> """<p class="noind">${esc(b.text)}</p>"""
                        }
                    })
                }
            } else {
                appendLine("""<div class="dash-box">[Tempel Foto / Dokumentasi Kegiatan Penelitian di Sini]</div>""")
            }

            appendLine("</body></html>")
        }
    }

    private fun buildStandardHtml(
        context: Context,
        doc: AcademicDocument,
        sections: List<DocumentSection>,
        references: List<ReferenceItem>
    ): String = buildString {
        val isMakalah = doc.parsedDocType == DocumentType.MAKALAH
        val logoB64 = runCatching {
            val customBytes = doc.logoLocalPath.takeIf { it.isNotBlank() && File(it).exists() }?.let { File(it).readBytes() }
            val bytes = customBytes ?: if (AcademicTemplateCatalogHelper.isIazBranded(doc)) {
                IazMakalahLogoProvider.loadPngBytes(context)
            } else null
            if (bytes != null && bytes.isNotEmpty()) Base64.encodeToString(bytes, Base64.NO_WRAP) else ""
        }.getOrDefault("")
        val coverHeading = AcademicTemplateCatalogHelper.customCoverHeading(doc) ?: doc.parsedDocType.label.uppercase()
        appendLine("""<!DOCTYPE html><html lang="id"><head><meta charset="utf-8"/>""")
        appendLine("""<meta name="viewport" content="width=device-width,initial-scale=1"/>""")
        appendLine("""<title>${esc(doc.title)}</title>""")
        appendLine("""<style>body{font-family:"Times New Roman",serif;max-width:780px;margin:32px auto;padding:0 24px;line-height:${doc.lineSpacing};color:#000000}.cover{text-align:center;padding:42px 12px 60px;border-bottom:1px solid #cbd5e1;margin-bottom:32px;page-break-after:always}.cover img{width:135px;height:auto;margin:24px auto;display:block}h1,h2{text-align:center}h3{margin-top:20px;font-weight:bold}.subhead{display:flex;font-weight:bold;margin:16px 0 6px}.subhead-num{min-width:0.8cm;flex-shrink:0}.subhead-title{flex:1}p{text-align:justify;text-indent:1.27cm}p.subbody{text-indent:1.27cm;margin:0 0 8px 0.8cm;text-align:justify}p.sublist{text-indent:-0.6cm;margin:0 0 6px 1.4cm;text-align:justify}p.bib-apa7{text-indent:-1.27cm;margin:0 0 0 1.27cm;line-height:2.0;text-align:left}table.acad{width:100%;border-collapse:collapse;margin:10px 0 14px;font-size:12.5px}table.acad th,table.acad td{border:1px solid #334155;padding:6px 8px;text-align:left;vertical-align:top;color:#000}table.acad th{background:#F1F5F9;font-weight:bold}$FIGURE_CSS</style></head><body>""")
        appendLine("""<div class="cover"><p style="text-align:center;text-indent:0;font-weight:bold;font-size:13pt">${esc(coverHeading)}</p><h1>${esc(doc.title)}</h1>""")
        if (logoB64.isNotEmpty()) {
            appendLine("""<img src="data:image/png;base64,$logoB64" alt="Logo Institusi"/>""")
        }
        if (doc.authorName.isNotBlank()) {
            appendLine("""<p style="text-align:center;text-indent:0"><strong>${esc(doc.authorName)}</strong>${if (doc.nim.isNotBlank()) "<br/>NIM: ${esc(doc.nim)}" else ""}</p>""")
        }
        val instLines = listOf(doc.studyProgram, doc.faculty, doc.campusName, doc.year).filter { it.isNotBlank() }
        if (instLines.isNotEmpty()) {
            appendLine("""<p style="text-align:center;text-indent:0;font-weight:bold;margin-top:20px">${instLines.joinToString("<br/>") { esc(it.uppercase()) }}</p>""")
        }
        appendLine("</div>")
        val frontSections = sections.filter {
            it.chapterGroup.equals("AWAL", ignoreCase = true) &&
                !(it.sectionTitle.contains("Kata Pengantar", ignoreCase = true) && !doc.includeKataPengantar)
        }
        val bodySections = sections.filterNot {
            it.chapterGroup.equals("AWAL", ignoreCase = true) ||
                (IazMakalahHelper.isLampiranSection(it) && it.content.isBlank())
        }
        frontSections.forEach { sec ->
            val isKataPengantar = sec.sectionTitle.contains("Kata Pengantar", ignoreCase = true)
            appendLine("""<h2>${esc(if (isKataPengantar) "Kata Pengantar" else sec.sectionTitle.uppercase())}</h2>""")
            if (isKataPengantar) {
                val parts = MakalahStructureHelper.splitKataPengantar(sec.content, doc.authorName, doc.nim)
                AcademicTextFormatter.parseBlocks(parts.bodyParagraphs).forEach { b ->
                    when (b) {
                        is AcademicBlock.Subheading -> appendLine("""<h3>${esc(b.text)}</h3>""")
                        is AcademicBlock.ListItem -> appendLine("""<p style="text-indent:-0.6cm;margin-left:1.2cm">${esc(b.marker)} ${esc(b.text)}</p>""")
                        is AcademicBlock.Table -> appendLine(buildHtmlTable(b))
                        is AcademicBlock.Paragraph -> appendLine("""<p>${esc(b.text)}</p>""")
                    }
                }
                appendLine("""<p style="text-align:right;text-indent:0;margin-top:28px;margin-bottom:44px">${esc(parts.dateLine)}</p>""")
                appendLine("""<p style="text-align:right;text-indent:0;margin:0">${esc(parts.authorLine)}</p>""")
                if (parts.nimLine.isNotBlank()) {
                    appendLine("""<p style="text-align:right;text-indent:0;margin:4px 0 0"><strong>${esc(parts.nimLine)}</strong></p>""")
                }
            } else {
                AcademicTextFormatter.parseBlocks(sec.content).forEach { b ->
                    when (b) {
                        is AcademicBlock.Subheading -> appendLine("""<h3>${esc(b.text)}</h3>""")
                        is AcademicBlock.ListItem -> appendLine("""<p style="text-indent:-0.6cm;margin-left:1.2cm">${esc(b.marker)} ${esc(b.text)}</p>""")
                        is AcademicBlock.Table -> appendLine(buildHtmlTable(b))
                        is AcademicBlock.Paragraph -> appendLine("""<p>${esc(b.text)}</p>""")
                    }
                }
            }
        }
        val finalRefs = if (isMakalah) {
            BaitulHikmahJournalHelper.filterCitedAndSortAlphabetically(sections, references)
        } else references
        appendLine("""<h2>DAFTAR ISI</h2>""")
        MakalahStructureHelper.buildTocEntries(sections, finalRefs.isNotEmpty(), includeKataPengantar = doc.includeKataPengantar)
            .filterNot { it.first.equals("DAFTAR ISI", ignoreCase = true) }
            .forEach { (label, isMajor) ->
                val style = if (isMajor) "font-weight:bold;text-indent:0;margin:6px 0 2px" else "text-indent:0;margin:2px 0 2px 24px"
                appendLine("""<p style="$style">${esc(label)}</p>""")
            }
        val stdFigures = FigureHelper.extractFigures(sections)
        if (stdFigures.isNotEmpty()) {
            appendLine(renderFigureListHtml(stdFigures, headingTag = "h2"))
        }
        var lastChapter = ""
        bodySections.forEach { sec ->
            if (sec.chapterGroup.isNotBlank() && sec.chapterGroup != lastChapter) {
                appendLine("""<h2>${esc(sec.chapterGroup.uppercase())}</h2>""")
                lastChapter = sec.chapterGroup
            }
            appendLine(if (isMakalah) renderSubheadingHtml(sec.sectionTitle.trimEnd('.')) else """<h3>${esc(sec.sectionTitle.trimEnd('.'))}</h3>""")
            append(renderBlocksWithFiguresHtml(AcademicTextFormatter.parseBlocks(sec.content)) { b ->
                when (b) {
                    is AcademicBlock.Subheading -> if (isMakalah) renderSubheadingHtml(b.text.trimEnd('.')) else """<h3>${esc(b.text)}</h3>"""
                    is AcademicBlock.ListItem ->
                        if (isMakalah) """<p class="sublist">${esc(b.marker)} ${esc(b.text)}</p>"""
                        else """<p style="text-indent:-0.6cm;margin-left:1.2cm">${esc(b.marker)} ${esc(b.text)}</p>"""
                    is AcademicBlock.Table -> buildHtmlTable(b)
                    is AcademicBlock.Paragraph ->
                        if (isMakalah) """<p class="subbody">${esc(b.text)}</p>"""
                        else """<p>${esc(b.text)}</p>"""
                }
            })
        }
        if (finalRefs.isNotEmpty()) {
            appendLine("""<h2>DAFTAR PUSTAKA</h2>""")
            finalRefs.forEachIndexed { idx, ref ->
                val spansHtml = renderBibSpansHtml(CitationFormatter.formatBibliographySpans(ref, doc.parsedCitationStyle, idx + 1))
                val cls = if (doc.parsedCitationStyle == CitationStyle.APA7) """ class="bib-apa7"""" else """ style="text-indent:-0.8cm;margin-left:0.8cm""""
                appendLine("""<p$cls>$spansHtml</p>""")
            }
        }
        appendLine("</body></html>")
    }

    private fun renderSubheadingHtml(text: String): String {
        val m = Regex("^(\\d+\\.\\d+(?:\\.\\d+)*)\\.?\\s+(.+)$").find(text.trim())
        return if (m != null) {
            """<div class="subhead"><span class="subhead-num">${esc(m.groupValues[1])}</span><span class="subhead-title">${esc(m.groupValues[2])}</span></div>"""
        } else {
            """<h3>${esc(text)}</h3>"""
        }
    }

    private fun renderBibSpansHtml(spans: List<com.example.data.network.BibSpan>): String =
        spans.joinToString("") { sp ->
            if (sp.italic) "<em>${esc(sp.text)}</em>" else esc(sp.text)
        }

    private fun buildHtmlTable(table: AcademicBlock.Table): String = buildString {
        appendLine("""<table class="acad"><thead><tr>""")
        table.headers.forEach { appendLine("""<th>${esc(it)}</th>""") }
        appendLine("""</tr></thead><tbody>""")
        table.rows.forEach { row ->
            appendLine("""<tr>""")
            table.headers.indices.forEach { idx ->
                appendLine("""<td>${esc(row.getOrElse(idx) { "" })}</td>""")
            }
            appendLine("""</tr>""")
        }
        appendLine("""</tbody></table>""")
    }

    private const val FIGURE_CSS =
        """.fig-card{margin:14px 0 18px;padding:12px;border:1px solid #CBD5E1;border-radius:10px;background:#FFFFFF;page-break-inside:avoid}.fig-card svg{display:block;width:100%;height:auto;margin:0 auto 8px}.fig-cap{text-align:center;font-weight:bold;font-size:10.5pt;color:#0F172A;margin:4px 0 2px}.fig-src{text-align:center;font-style:italic;font-size:9.5pt;color:#475569;margin:2px 0 0}.fig-list{margin:14px 0 20px;padding:12px 16px;border:1px solid #CBD5E1;border-radius:8px;background:#F8FAFC}.fig-list-row{display:flex;gap:8px;margin:4px 0;font-size:11pt;color:#0F172A}"""

    private fun renderFigureHtml(entry: FigureEntry, sourceLine: String?): String = buildString {
        appendLine("""<figure class="fig-card">""")
        appendLine(FigureHelper.buildFigureSvg(entry))
        appendLine("""<figcaption class="fig-cap">${esc(entry.rawCaption)}</figcaption>""")
        if (!sourceLine.isNullOrBlank()) {
            appendLine("""<div class="fig-src">${esc(sourceLine)}</div>""")
        }
        appendLine("""</figure>""")
    }

    private fun renderFigureListHtml(figures: List<FigureEntry>, headingTag: String): String = buildString {
        val openTag = headingTag
        val closeTag = headingTag.substringBefore(' ')
        appendLine("""<$openTag>DAFTAR GAMBAR</$closeTag>""")
        appendLine("""<div class="fig-list">""")
        figures.forEach { fig ->
            appendLine("""<div class="fig-list-row"><strong>${esc(fig.label)}.</strong><span>${esc(fig.title)}</span></div>""")
        }
        appendLine("""</div>""")
    }

    private fun renderBlocksWithFiguresHtml(
        blocks: List<AcademicBlock>,
        fallback: (AcademicBlock) -> String
    ): String = buildString {
        var i = 0
        while (i < blocks.size) {
            val block = blocks[i]
            if (block is AcademicBlock.Paragraph) {
                val consumed = FigureHelper.consumeFigureBlock(blocks, i)
                if (consumed != null) {
                    append(renderFigureHtml(consumed.entry, consumed.sourceLine.ifBlank { null }))
                    i = consumed.nextBlockIndex
                    continue
                }
            }
            appendLine(fallback(block))
            i++
        }
    }

    private fun esc(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
}
