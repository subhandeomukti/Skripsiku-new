package com.example.export

import android.content.Context
import com.example.data.model.AcademicDocument
import com.example.data.model.DocumentSection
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

        val html = buildString {
            appendLine("""<!DOCTYPE html><html lang="id"><head><meta charset="utf-8"/>""")
            appendLine("""<meta name="viewport" content="width=device-width,initial-scale=1"/>""")
            appendLine("""<title>${esc(doc.title)}</title>""")
            appendLine("""<style>body{font-family:"Times New Roman",serif;max-width:780px;margin:32px auto;padding:0 24px;line-height:${doc.lineSpacing};color:#000000}h1,h2{text-align:center}h3{margin-top:20px;font-weight:bold}p{text-align:justify;text-indent:1.27cm}</style></head><body>""")
            appendLine("""<h1>${esc(doc.title)}</h1>""")
            if (doc.authorName.isNotBlank()) {
                appendLine("""<p style="text-align:center;text-indent:0"><strong>${esc(doc.authorName)}</strong>${if (doc.nim.isNotBlank()) " (${esc(doc.nim)})" else ""}</p>""")
            }
            sections.forEach { sec ->
                appendLine("""<h3>${esc(sec.sectionTitle.trimEnd('.'))}</h3>""")
                AcademicTextFormatter.parseBlocks(sec.content).forEach { b ->
                    when (b) {
                        is AcademicBlock.Subheading -> appendLine("""<h3>${esc(b.text)}</h3>""")
                        is AcademicBlock.ListItem -> appendLine("""<p style="text-indent:-0.6cm;margin-left:1.2cm">${esc(b.marker)} ${esc(b.text)}</p>""")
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
        outFile.writeText(html, Charsets.UTF_8)
        return outFile
    }

    private fun esc(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
}
