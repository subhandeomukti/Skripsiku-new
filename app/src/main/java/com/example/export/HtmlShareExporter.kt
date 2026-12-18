package com.example.export

import android.content.Context
import android.util.Base64
import com.example.data.model.AcademicDocument
import com.example.data.model.DiagramItem
import com.example.data.model.DocumentSection
import com.example.data.model.DocumentType
import com.example.data.model.LogoPosition
import com.example.data.model.ReferenceItem
import com.example.data.network.CitationFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object HtmlShareExporter {

    suspend fun exportStandaloneHtml(
        context: Context,
        doc: AcademicDocument,
        sections: List<DocumentSection>,
        references: List<ReferenceItem>,
        diagrams: List<DiagramItem>
    ): File = withContext(Dispatchers.IO) {
        val outDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = doc.title.replace(Regex("[^a-zA-Z0-9_\\-]+"), "_").take(36).ifBlank { "SkripsiKu_Naskah" }
        val outFile = File(outDir, "SkripsiKu_${safeName}.html")

        val logoDataUri = doc.logoLocalPath?.let { path ->
            val f = File(path)
            if (f.exists()) "data:image/png;base64," + Base64.encodeToString(f.readBytes(), Base64.NO_WRAP) else null
        }

        val sorted = sections.sortedBy { it.orderIndex }
        val html = buildString {
            appendLine("""<!DOCTYPE html><html lang="id"><head><meta charset="utf-8"/>""")
            appendLine("""<meta name="viewport" content="width=device-width,initial-scale=1"/>""")
            appendLine("""<title>${esc(doc.title)} — SkripsiKu</title>""")
            appendLine("""<style>
                body{margin:0;background:#18312D;color:#0E2D29;font-family:'Times New Roman',serif;line-height:${doc.lineSpacing};}
                .sheet{max-width:21cm;margin:24px auto;background:#fff;padding:${doc.marginTopCm}cm ${doc.marginRightCm}cm ${doc.marginBottomCm}cm ${doc.marginLeftCm}cm;box-shadow:0 12px 40px rgba(0,0,0,.35);border-radius:8px;}
                .cover{text-align:center;page-break-after:always;padding-bottom:32px;border-bottom:1px solid #d7e3df;margin-bottom:32px;}
                .chapter{text-align:center;font-weight:bold;text-transform:uppercase;margin:28px 0 14px;font-size:1.12em;}
                .subhead{text-align:left;font-weight:bold;margin:16px 0 8px;text-indent:0;}
                .para{text-align:justify;text-indent:1.27cm;margin:0 0 8px;}
                .numitem{text-align:justify;padding-left:1cm;text-indent:-0.6cm;margin:0 0 6px;}
                .toc-major{font-weight:bold;margin:6px 0;}
                .toc-sub{margin:4px 0 4px 1cm;}
                .bib-item{text-align:justify;padding-left:1cm;text-indent:-1cm;margin:0 0 8px;}
                .banner{background:#E8F0ED;border-radius:12px;padding:12px 16px;font-family:sans-serif;font-size:13px;margin:14px auto;max-width:21cm;display:flex;justify-content:space-between;align-items:center;}
                .btn{background:#0D2E2A;color:#fff;border:none;border-radius:20px;padding:8px 16px;cursor:pointer;font-weight:600;}
                @media print{.banner{display:none;}body{background:#fff;}.sheet{box-shadow:none;margin:0;}}
            </style></head><body>""")
            appendLine("""<div class="banner"><span><strong>SkripsiKu</strong> • Naskah Siap Cetak (${esc(doc.parsedDocType.label)})</span><button class="btn" onclick="window.print()">Cetak / Simpan PDF</button></div>""")
            appendLine("""<div class="sheet">""")

            if (doc.parsedDocType != DocumentType.JURNAL) {
                appendLine("""<div class="cover">""")
                if (logoDataUri != null && doc.parsedLogoPosition == LogoPosition.ABOVE_TITLE) {
                    appendLine("""<img src="$logoDataUri" style="width:${doc.logoSizeCm}cm;margin-bottom:16px;" alt="Logo Kampus"/>""")
                }
                appendLine("""<h2>${if (doc.parsedDocType == DocumentType.MAKALAH) "MAKALAH" else "SKRIPSI"}</h2>""")
                appendLine("""<h2>${esc(doc.title.uppercase())}</h2>""")
                if (doc.subtitle.isNotBlank()) appendLine("""<p>${esc(doc.subtitle)}</p>""")
                if (logoDataUri != null && doc.parsedLogoPosition == LogoPosition.BELOW_TITLE) {
                    appendLine("""<img src="$logoDataUri" style="width:${doc.logoSizeCm}cm;margin:14px 0;" alt="Logo Kampus"/>""")
                }
                if (doc.courseName.isNotBlank()) appendLine("""<p>Mata Kuliah: ${esc(doc.courseName)}</p>""")
                if (doc.lecturerName.isNotBlank()) appendLine("""<p>Dosen Pengampu: ${esc(doc.lecturerName)}</p>""")
                appendLine("""<p style="margin-top:24px;"><strong>Disusun oleh:</strong><br/>${esc(doc.authorName)}<br/>NIM. ${esc(doc.nim)}</p>""")
                if (logoDataUri != null && doc.parsedLogoPosition == LogoPosition.BELOW_AUTHOR) {
                    appendLine("""<img src="$logoDataUri" style="width:${doc.logoSizeCm}cm;margin:14px 0;" alt="Logo Kampus"/>""")
                }
                appendLine("""<p style="margin-top:24px;"><strong>${esc(doc.studyProgram.uppercase())}<br/>${esc(doc.faculty.uppercase())}<br/>${esc(doc.campusName.uppercase())}<br/>${esc(doc.year)}</strong></p>""")
                appendLine("""</div>""")
            } else {
                appendLine("""<h2 style="text-align:center;">${esc(doc.title)}</h2>""")
                appendLine("""<p style="text-align:center;">${esc(doc.authorName)} — ${esc(doc.campusName)}</p>""")
            }

            if (doc.parsedDocType != DocumentType.JURNAL) {
                appendLine("""<div class="chapter">DAFTAR ISI</div>""")
                var grp = ""
                sorted.forEach { sec ->
                    if (sec.chapterGroup != grp) {
                        grp = sec.chapterGroup
                        appendLine("""<div class="toc-major">${esc(sec.chapterGroup)}</div>""")
                    }
                    if (sec.sectionTitle != sec.chapterGroup) {
                        appendLine("""<div class="toc-sub">${esc(AcademicTextFormatter.normalizeSubheading(sec.sectionTitle))}</div>""")
                    }
                }
                appendLine("""<div class="toc-major">DAFTAR PUSTAKA</div>""")
            }

            var currentGroup = ""
            sorted.forEach { sec ->
                if (sec.chapterGroup != currentGroup) {
                    currentGroup = sec.chapterGroup
                    appendLine("""<div class="chapter">${esc(sec.chapterGroup)}</div>""")
                }
                AcademicTextFormatter.parseSectionBlocks(sec.chapterGroup, sec.sectionTitle, sec.content).forEach { block ->
                    when (block) {
                        is AcademicBlock.SubHeading -> appendLine("""<div class="subhead">${esc(block.text)}</div>""")
                        is AcademicBlock.NumberedItem -> appendLine("""<div class="numitem">${esc(block.numberPrefix)} ${esc(block.text)}</div>""")
                        is AcademicBlock.BodyParagraph -> appendLine("""<p class="para">${esc(block.text)}</p>""")
                        else -> Unit
                    }
                }
            }

            if (diagrams.isNotEmpty()) {
                appendLine("""<div class="chapter">LAMPIRAN DIAGRAM</div>""")
                diagrams.forEach { d ->
                    appendLine("""<div class="subhead">${esc(d.title)}</div>""")
                    appendLine("""<div style="text-align:center;margin:12px 0;">${d.svgContent}</div>""")
                }
            }

            appendLine("""<div class="chapter">DAFTAR PUSTAKA</div>""")
            references.forEachIndexed { idx, ref ->
                appendLine("""<div class="bib-item">${esc(CitationFormatter.formatBibliographyEntry(ref, doc.parsedCitationStyle, idx + 1))}</div>""")
            }
            appendLine("""</div></body></html>""")
        }

        outFile.writeText(html, Charsets.UTF_8)
        outFile
    }

    private fun esc(s: String): String =
        s.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
}
