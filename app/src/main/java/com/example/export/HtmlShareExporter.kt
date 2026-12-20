package com.example.export

import android.content.Context
import com.example.data.model.AbdiUnisapJournalHelper
import com.example.data.model.AcademicDocument
import com.example.data.model.BaitulHikmahJournalHelper
import com.example.data.model.CitationStyle
import com.example.data.model.DocumentSection
import com.example.data.model.DocumentType
import com.example.data.model.IchesJournalHelper
import com.example.data.model.MakalahStructureHelper
import com.example.data.model.ReferenceItem
import com.example.data.network.CitationFormatter
import java.io.File

object HtmlShareExporter {

    fun export(
        context: Context,
        doc: AcademicDocument,
        sections: List<DocumentSection>,
        references: List<ReferenceItem>
    ): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = doc.title.replace(Regex("[^a-zA-Z0-9_\\-]+"), "_").take(36).ifBlank { "SkripsiKu" }
        val outFile = File(dir, "$safeName.html")

        val html = when {
            AbdiUnisapJournalHelper.isAbdiUnisap(doc) -> buildAbdiUnisapHtml(doc, sections, references)
            IchesJournalHelper.isIches(doc) -> buildIchesHtml(doc, sections, references)
            doc.parsedDocType == DocumentType.JURNAL -> buildBaitulHikmahHtml(doc, sections, references)
            else -> buildStandardHtml(doc, sections, references)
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
            appendLine("""<style>body{font-family:"Book Antiqua",Georgia,serif;max-width:790px;margin:28px auto;padding:0 24px;color:#000;line-height:1.3}.bh-head{display:flex;justify-content:space-between;align-items:flex-start;border-bottom:4px double #006B00;padding-bottom:12px;margin-bottom:22px}.bh-meta{color:#005C00;font-size:13px}.bh-meta h2{margin:0;font-size:21px;color:#005C00}.bh-meta strong{font-size:14px}.issn{background:#006B00;color:#fff;padding:10px 14px;font-size:12px;line-height:1.5;border-radius:2px;white-space:nowrap}h1.jtitle{text-align:center;color:#005C00;font-size:19px;margin:18px 0 12px}.author{text-align:center;font-size:14px;margin:0 0 20px}.abs{font-family:Georgia,serif;font-style:italic;font-size:10pt;margin:6px 34px;text-align:justify;line-height:1.0}.abs-label{font-family:Georgia,serif;text-align:center;font-weight:bold;font-size:10pt;margin:12px 0 4px}.kw{font-family:Georgia,serif;font-size:10pt;line-height:1.0;margin:4px 34px 12px}.corr{display:flex;justify-content:space-between;font-size:12px;border-top:1px solid #d1d5db;padding-top:10px;margin:18px 0 26px}h3{color:#005C00;margin-top:22px;margin-bottom:6px;font-size:15px}p{text-align:justify;text-indent:1.2cm;margin:0 0 8px}p.hang{text-indent:-0.8cm;margin-left:0.8cm}p.cap{text-align:center;text-indent:0;font-weight:bold}p.src{text-align:left;text-indent:0;font-style:italic;font-size:12px;margin:2px 0 10px}table.acad{width:100%;border-collapse:collapse;margin:10px 0 14px;font-size:12.5px}table.acad th,table.acad td{border:1px solid #1F2937;padding:6px 8px;text-align:left;vertical-align:top;color:#000}table.acad th{background:#E9F2E9;font-weight:bold}</style></head><body>""")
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
            bodySections.forEach { sec ->
                appendLine("""<h3>${esc(sec.sectionTitle.trimEnd('.'))}</h3>""")
                AcademicTextFormatter.parseBlocks(sec.content).forEach { b ->
                    when (b) {
                        is AcademicBlock.Subheading -> appendLine("""<h3 style="color:#000;font-size:14px">${esc(b.text)}</h3>""")
                        is AcademicBlock.ListItem -> appendLine("""<p class="hang">${esc(b.marker)} ${esc(b.text)}</p>""")
                        is AcademicBlock.Table -> appendLine(buildHtmlTable(b))
                        is AcademicBlock.Paragraph -> {
                            val cls = when {
                                BaitulHikmahJournalHelper.isTableCaption(b.text) || BaitulHikmahJournalHelper.isFigureCaption(b.text) -> """ class="cap""""
                                BaitulHikmahJournalHelper.isSourceLine(b.text) -> """ class="src""""
                                else -> ""
                            }
                            appendLine("""<p$cls>${esc(b.text)}</p>""")
                        }
                    }
                }
            }
            if (references.isNotEmpty()) {
                appendLine("""<h3>Daftar Pustaka</h3>""")
                val citedSorted = BaitulHikmahJournalHelper.filterCitedAndSortAlphabetically(sections, references)
                citedSorted.forEachIndexed { idx, ref ->
                    appendLine("""<p class="hang">${esc(CitationFormatter.formatBibliography(ref, CitationStyle.APA7, idx + 1))}</p>""")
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
            appendLine("""<style>body{font-family:Cambria,Georgia,serif;max-width:790px;margin:28px auto;padding:0 28px;color:#000;line-height:1.15;font-size:12pt}.iches-head{display:flex;align-items:center;gap:16px;border-bottom:1.5px solid #000;padding-bottom:12px;margin-bottom:24px}.iches-badge{border:1.5px solid #1B5E20;border-bottom:4px solid #1B5E20;padding:12px 10px;color:#1B5E20;font-weight:bold;font-size:13px;letter-spacing:0.6px;white-space:nowrap}.iches-conf{font-size:13px;color:#000}h1.ititle{text-align:center;color:#000;font-size:12pt;font-weight:bold;text-transform:uppercase;margin:12px 0 14px}.author{text-align:center;font-size:11.5pt;margin:0 0 22px}.abs-label{text-align:center;font-weight:bold;font-size:12pt;margin:12px 0 6px}.abs{font-family:Cambria,Georgia,serif;font-style:italic;font-size:12pt;line-height:1.0;text-align:justify;margin:0 0 6px}.kw{font-family:Cambria,Georgia,serif;font-size:11.5pt;line-height:1.0;margin:4px 0 12px}h3{color:#000;margin:18px 0 6px;font-size:12pt;font-weight:bold}h4{color:#000;margin:12px 0 4px 18px;font-size:11.5pt;font-weight:bold}p{text-align:justify;text-indent:0.85cm;margin:0 0 7px}p.hang{text-indent:-0.8cm;margin-left:0.8cm}p.cap{text-align:center;text-indent:0;margin:10px 0 3px;font-size:10.5pt}p.src{text-align:left;text-indent:0;margin:3px 0 10px;font-size:10pt}table.acad{width:100%;border-collapse:collapse;margin:4px 0 6px;font-size:10.5pt;border-top:1.5px solid #000;border-bottom:1.5px solid #000}table.acad th{border-bottom:1px solid #000;padding:5px 7px;text-align:left;font-weight:bold;color:#000}table.acad td{border-bottom:0.5px solid #bbb;padding:5px 7px;text-align:left;vertical-align:top;color:#000}.iches-foot{text-align:center;font-size:10pt;color:#000;margin-top:34px;border-top:1px solid #e5e7eb;padding-top:10px}</style></head><body>""")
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
            var lastGroup = ""
            bodySections.forEach { sec ->
                val group = sec.chapterGroup.trim()
                if (group.startsWith("C.", ignoreCase = true) && !group.equals(lastGroup, ignoreCase = true)) {
                    appendLine("""<h3>C. Hasil dan Pembahasan/ Results And Discussion</h3>""")
                }
                lastGroup = group
                val isSub = group.startsWith("C.", ignoreCase = true)
                appendLine(if (isSub) """<h4>${esc(sec.sectionTitle.trimEnd('.'))}</h4>""" else """<h3>${esc(sec.sectionTitle.trimEnd('.'))}</h3>""")
                AcademicTextFormatter.parseBlocks(sec.content).forEach { b ->
                    when (b) {
                        is AcademicBlock.Subheading -> appendLine("""<h4>${esc(b.text)}</h4>""")
                        is AcademicBlock.ListItem -> appendLine("""<p class="hang">${esc(b.marker)} ${esc(b.text)}</p>""")
                        is AcademicBlock.Table -> appendLine(buildHtmlTable(b))
                        is AcademicBlock.Paragraph -> {
                            val cls = when {
                                BaitulHikmahJournalHelper.isTableCaption(b.text) || BaitulHikmahJournalHelper.isFigureCaption(b.text) -> """ class="cap""""
                                BaitulHikmahJournalHelper.isSourceLine(b.text) -> """ class="src""""
                                else -> ""
                            }
                            appendLine("""<p$cls>${esc(b.text)}</p>""")
                        }
                    }
                }
            }
            if (references.isNotEmpty()) {
                appendLine("""<h3>Daftar Pustaka/ References</h3>""")
                val citedSorted = BaitulHikmahJournalHelper.filterCitedAndSortAlphabetically(sections, references)
                citedSorted.forEachIndexed { idx, ref ->
                    appendLine("""<p class="hang">${esc(CitationFormatter.formatBibliography(ref, CitationStyle.APA7, idx + 1))}</p>""")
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
            appendLine("""<style>body{font-family:"Times New Roman",serif;max-width:790px;margin:26px auto;padding:0 26px;color:#000;line-height:1.25;font-size:11pt}.au-head{display:flex;align-items:center;gap:14px;border-bottom:1.5px solid #212529;padding-bottom:10px;margin-bottom:22px}.au-badge{border:1px solid #424949;border-bottom:4px solid #D4A017;padding:8px 6px;font-size:10px;font-weight:bold;color:#00798C;text-align:center;line-height:1.15;white-space:nowrap}.au-meta{font-size:11.5px;line-height:1.35}.au-meta strong{font-size:14px;display:block}h1.atitle{text-align:center;color:#000;font-size:14pt;font-weight:bold;text-transform:uppercase;margin:14px 0 12px}.author{text-align:center;font-size:10.5pt;margin:0 0 18px}.abs-grid{display:grid;grid-template-columns:165px 1fr;gap:18px;border-top:1.5px solid #000;border-bottom:1.5px solid #000;padding:10px 0}.abs-head{font-weight:bold;font-size:10pt;text-align:center;border-bottom:1px solid #777;padding-bottom:4px;margin-bottom:8px}.info-col{font-size:9.5pt;line-height:1.35}.abs-col p{font-size:10pt;line-height:1.15;text-align:justify;text-indent:0;margin:0}.lic{text-align:right;font-style:italic;font-size:9pt;margin:8px 0 22px}.lic span{background:#000;color:#fff;font-style:normal;font-weight:bold;padding:1px 6px;margin-left:6px;font-size:8.5pt}h3{color:#000;margin:18px 0 6px;font-size:11pt;font-weight:bold;text-transform:uppercase}p{text-align:justify;text-indent:0.85cm;margin:0 0 7px}p.hang{text-indent:-0.8cm;margin-left:0.8cm}p.cap{text-align:center;text-indent:0;margin:10px 0 3px;font-size:10pt}p.src{text-align:left;text-indent:0;font-style:italic;font-size:9.5pt;margin:2px 0 8px}table.acad{width:100%;border-collapse:collapse;margin:4px 0 8px;font-size:10pt;border-top:1.5px solid #000;border-bottom:1.5px solid #000}table.acad th{border-bottom:1px solid #000;padding:5px 7px;text-align:left;font-weight:bold;color:#000}table.acad td{padding:5px 7px;text-align:left;vertical-align:top;color:#000}.au-foot{text-align:right;font-size:9pt;color:#4B5563;margin-top:32px;border-top:1px solid #e5e7eb;padding-top:8px}</style></head><body>""")
            appendLine("""<div class="au-head"><div class="au-badge">ABDI<br/>UNISAP</div><div class="au-meta"><strong>${esc(AbdiUnisapJournalHelper.JOURNAL_TITLE)}</strong>${esc(volumeLine)}<br/>${esc(AbdiUnisapJournalHelper.ISSN_LINE)}<br/>${esc(AbdiUnisapJournalHelper.WEBSITE_LINE)}<br/>${esc(AbdiUnisapJournalHelper.EMAIL_LINE)}</div></div>""")
            appendLine("""<h1 class="atitle">${esc(norm.title.uppercase())}</h1>""")
            appendLine("""<div class="author"><strong>${esc(author)}&sup1;*</strong><br/>${esc(affiliation)}&sup1;<br/>${esc(email)}<br/>Nomor WA: [Mohon Diisi untuk Kepentingan Korespondensi]</div>""")
            appendLine("""<div class="abs-grid"><div class="info-col"><div class="abs-head">Info Artikel</div><strong>Histori Artikel:</strong><br/><strong>Masuk:</strong><br/>-- Desember ${esc(cleanYear)}<br/><strong>Diterima:</strong><br/>-- Desember ${esc(cleanYear)}<br/><strong>Diterbitkan:</strong><br/>-- Desember ${esc(cleanYear)}<br/><br/><strong>Kata Kunci:</strong><br/>${kwList.mapIndexed { i, k -> esc(k) + if (i == kwList.lastIndex) "." else ";" }.joinToString("<br/>")}</div><div class="abs-col"><div class="abs-head">ABSTRAK</div><p>${esc(absParts.abstractId)}</p></div></div>""")
            appendLine("""<div class="lic">${esc(AbdiUnisapJournalHelper.LICENSE_LINE)}<span>CC BY-SA</span></div>""")
            bodySections.forEach { sec ->
                appendLine("""<h3>${esc(sec.sectionTitle.trimEnd('.').uppercase())}</h3>""")
                AcademicTextFormatter.parseBlocks(sec.content).forEach { b ->
                    when (b) {
                        is AcademicBlock.Subheading -> appendLine("""<h3 style="text-transform:none">${esc(b.text)}</h3>""")
                        is AcademicBlock.ListItem -> appendLine("""<p class="hang">${esc(b.marker)} ${esc(b.text)}</p>""")
                        is AcademicBlock.Table -> appendLine(buildHtmlTable(b))
                        is AcademicBlock.Paragraph -> {
                            val cls = when {
                                BaitulHikmahJournalHelper.isTableCaption(b.text) || BaitulHikmahJournalHelper.isFigureCaption(b.text) -> """ class="cap""""
                                BaitulHikmahJournalHelper.isSourceLine(b.text) -> """ class="src""""
                                else -> ""
                            }
                            appendLine("""<p$cls>${esc(b.text)}</p>""")
                        }
                    }
                }
            }
            if (references.isNotEmpty()) {
                appendLine("""<h3>DAFTAR PUSTAKA</h3>""")
                val citedSorted = BaitulHikmahJournalHelper.filterCitedAndSortAlphabetically(sections, references)
                citedSorted.forEachIndexed { idx, ref ->
                    appendLine("""<p class="hang">${esc(CitationFormatter.formatBibliography(ref, CitationStyle.APA7, idx + 1))}</p>""")
                }
            }
            appendLine("""<div class="au-foot">${esc("${AbdiUnisapJournalHelper.JOURNAL_TITLE} | $volumeLine")}</div>""")
            appendLine("</body></html>")
        }
    }

    private fun buildStandardHtml(
        doc: AcademicDocument,
        sections: List<DocumentSection>,
        references: List<ReferenceItem>
    ): String = buildString {
        appendLine("""<!DOCTYPE html><html lang="id"><head><meta charset="utf-8"/>""")
        appendLine("""<meta name="viewport" content="width=device-width,initial-scale=1"/>""")
        appendLine("""<title>${esc(doc.title)}</title>""")
        appendLine("""<style>body{font-family:"Times New Roman",serif;max-width:780px;margin:32px auto;padding:0 24px;line-height:${doc.lineSpacing};color:#000000}h1,h2{text-align:center}h3{margin-top:20px;font-weight:bold}p{text-align:justify;text-indent:1.27cm}table.acad{width:100%;border-collapse:collapse;margin:10px 0 14px;font-size:12.5px}table.acad th,table.acad td{border:1px solid #334155;padding:6px 8px;text-align:left;vertical-align:top;color:#000}table.acad th{background:#F1F5F9;font-weight:bold}</style></head><body>""")
        appendLine("""<h1>${esc(doc.title)}</h1>""")
        if (doc.authorName.isNotBlank()) {
            appendLine("""<p style="text-align:center;text-indent:0"><strong>${esc(doc.authorName)}</strong>${if (doc.nim.isNotBlank()) " (${esc(doc.nim)})" else ""}</p>""")
        }
        val frontSections = sections.filter { it.chapterGroup.equals("AWAL", ignoreCase = true) }
        val bodySections = sections.filterNot { it.chapterGroup.equals("AWAL", ignoreCase = true) }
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
        appendLine("""<h2>DAFTAR ISI</h2>""")
        MakalahStructureHelper.buildTocEntries(sections, references.isNotEmpty()).forEach { (label, isMajor) ->
            val style = if (isMajor) "font-weight:bold;text-indent:0;margin:6px 0 2px" else "text-indent:0;margin:2px 0 2px 24px"
            appendLine("""<p style="$style">${esc(label)}</p>""")
        }
        var lastChapter = ""
        bodySections.forEach { sec ->
            if (sec.chapterGroup.isNotBlank() && sec.chapterGroup != lastChapter) {
                appendLine("""<h2>${esc(sec.chapterGroup.uppercase())}</h2>""")
                lastChapter = sec.chapterGroup
            }
            appendLine("""<h3>${esc(sec.sectionTitle.trimEnd('.'))}</h3>""")
            AcademicTextFormatter.parseBlocks(sec.content).forEach { b ->
                when (b) {
                    is AcademicBlock.Subheading -> appendLine("""<h3>${esc(b.text)}</h3>""")
                    is AcademicBlock.ListItem -> appendLine("""<p style="text-indent:-0.6cm;margin-left:1.2cm">${esc(b.marker)} ${esc(b.text)}</p>""")
                    is AcademicBlock.Table -> appendLine(buildHtmlTable(b))
                    is AcademicBlock.Paragraph -> appendLine("""<p>${esc(b.text)}</p>""")
                }
            }
        }
        if (references.isNotEmpty()) {
            appendLine("""<h2>DAFTAR PUSTAKA</h2>""")
            references.forEachIndexed { idx, ref ->
                appendLine("""<p style="text-indent:-0.8cm;margin-left:0.8cm">${esc(CitationFormatter.formatBibliography(ref, doc.parsedCitationStyle, idx + 1))}</p>""")
            }
        }
        appendLine("</body></html>")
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

    private fun esc(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
}
