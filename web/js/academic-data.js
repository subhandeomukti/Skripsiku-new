import { buildStoredZip, downloadBlob, xmlEsc, countWords } from "./firebase-core.js";

export const DOC_TYPES = [
  { id: "MAKALAH", label: "Makalah Akademik", short: "Makalah", desc: "A4 • Margin 4-3-3-3 cm • Tanpa Abstrak" },
  { id: "JURNAL", label: "Artikel Jurnal Ilmiah", short: "Jurnal", desc: "Abstrak, IMRaD & Daftar Pustaka DOI" },
  { id: "SKRIPSI", label: "Skripsi Lengkap", short: "Skripsi", desc: "SN-Dikti BAB I–V & Lampiran" }
];

export const CAMPUS_PRESETS = [
  { id: "SN-Dikti", label: "SN-Dikti Standar Nasional", top: 4, left: 4, right: 3, bottom: 3, font: "Times New Roman", size: 12, spacing: 1.5, citation: "APA7", cols: 1 },
  { id: "UI", label: "Universitas Indonesia (UI)", top: 3, left: 4, right: 3, bottom: 3, font: "Times New Roman", size: 12, spacing: 1.5, citation: "APA7", cols: 1 },
  { id: "UGM", label: "Universitas Gadjah Mada (UGM)", top: 4, left: 4, right: 3, bottom: 3, font: "Times New Roman", size: 12, spacing: 2.0, citation: "HARVARD", cols: 1 },
  { id: "ITB", label: "Institut Teknologi Bandung (ITB)", top: 3, left: 4, right: 3, bottom: 3, font: "Times New Roman", size: 12, spacing: 1.5, citation: "IEEE", cols: 1 },
  { id: "UB", label: "Universitas Brawijaya (UB)", top: 4, left: 4, right: 3, bottom: 3, font: "Times New Roman", size: 12, spacing: 1.5, citation: "APA7", cols: 1 },
  { id: "IPB", label: "IPB University", top: 3, left: 4, right: 3, bottom: 3, font: "Times New Roman", size: 12, spacing: 1.5, citation: "APA7", cols: 1 },
  { id: "BAITUL_HIKMAH", label: "Jurnal Baitul Hikmah (2 Kolom)", top: 2.5, left: 2.5, right: 2.0, bottom: 2.5, font: "Times New Roman", size: 11, spacing: 1.0, citation: "APA7", cols: 2 }
];

export function getDefaultSections(docType) {
  if (docType === "JURNAL") {
    return [
      { chapterGroup: "ABSTRAK", sectionTitle: "Abstrak dan Kata Kunci" },
      { chapterGroup: "PENDAHULUAN", sectionTitle: "Pendahuluan" },
      { chapterGroup: "METODE", sectionTitle: "Metode Penelitian" },
      { chapterGroup: "HASIL & PEMBAHASAN", sectionTitle: "Hasil dan Pembahasan" },
      { chapterGroup: "KESIMPULAN", sectionTitle: "Kesimpulan dan Saran" }
    ];
  }
  if (docType === "SKRIPSI") {
    return [
      { chapterGroup: "BAGIAN AWAL", sectionTitle: "Abstrak" },
      { chapterGroup: "BAGIAN AWAL", sectionTitle: "Kata Pengantar" },
      { chapterGroup: "BAB I PENDAHULUAN", sectionTitle: "1.1 Latar Belakang" },
      { chapterGroup: "BAB I PENDAHULUAN", sectionTitle: "1.2 Rumusan Masalah" },
      { chapterGroup: "BAB I PENDAHULUAN", sectionTitle: "1.3 Tujuan dan Manfaat Penelitian" },
      { chapterGroup: "BAB II TINJAUAN PUSTAKA", sectionTitle: "2.1 Landasan Teori" },
      { chapterGroup: "BAB II TINJAUAN PUSTAKA", sectionTitle: "2.2 Penelitian Terdahulu" },
      { chapterGroup: "BAB II TINJAUAN PUSTAKA", sectionTitle: "2.3 Kerangka Pemikiran" },
      { chapterGroup: "BAB III METODOLOGI", sectionTitle: "3.1 Jenis dan Pendekatan Penelitian" },
      { chapterGroup: "BAB III METODOLOGI", sectionTitle: "3.2 Teknik Pengumpulan dan Analisis Data" },
      { chapterGroup: "BAB IV HASIL & PEMBAHASAN", sectionTitle: "4.1 Hasil Penelitian" },
      { chapterGroup: "BAB IV HASIL & PEMBAHASAN", sectionTitle: "4.2 Pembahasan" },
      { chapterGroup: "BAB V PENUTUP", sectionTitle: "5.1 Kesimpulan" },
      { chapterGroup: "BAB V PENUTUP", sectionTitle: "5.2 Saran" }
    ];
  }
  // MAKALAH (tanpa abstrak sesuai EYD V SkripsiKu)
  return [
    { chapterGroup: "BAGIAN AWAL", sectionTitle: "Kata Pengantar" },
    { chapterGroup: "BAB I PENDAHULUAN", sectionTitle: "1.1 Latar Belakang" },
    { chapterGroup: "BAB I PENDAHULUAN", sectionTitle: "1.2 Rumusan Masalah" },
    { chapterGroup: "BAB I PENDAHULUAN", sectionTitle: "1.3 Tujuan Penulisan" },
    { chapterGroup: "BAB II PEMBAHASAN", sectionTitle: "2.1 Landasan Teori" },
    { chapterGroup: "BAB II PEMBAHASAN", sectionTitle: "2.2 Penelitian Terdahulu" },
    { chapterGroup: "BAB II PEMBAHASAN", sectionTitle: "2.3 Analisis dan Pembahasan" },
    { chapterGroup: "BAB III PENUTUP", sectionTitle: "3.1 Kesimpulan" },
    { chapterGroup: "BAB III PENUTUP", sectionTitle: "3.2 Saran" }
  ];
}

// ---------------- Citation Formatter ----------------
export function formatInTextCitation(ref, style = "APA7", index = 1) {
  const firstAuthor = String(ref.authors || "Anonim")
    .split(";")[0]
    .split(",")[0]
    .trim();
  const year = ref.year || "t.t.";
  if (style === "IEEE") return `[${index}]`;
  if (style === "CHICAGO") return `(${firstAuthor} ${year})`;
  if (style === "HARVARD") return `(${firstAuthor}, ${year})`;
  return `(${firstAuthor}, ${year})`;
}

export function formatBibliographyEntry(ref, style = "APA7", index = 1) {
  const authors = ref.authors || "Penulis Tidak Tercantum";
  const year = ref.year || "t.t.";
  const title = ref.title || "Tanpa Judul";
  const journal = ref.journalName || "";
  const vol = ref.volume ? `${ref.volume}` : "";
  const issue = ref.issue ? `(${ref.issue})` : "";
  const pages = ref.pages && !ref.pages.includes("Belum") ? ref.pages : "";
  const doi = ref.doi ? `https://doi.org/${String(ref.doi).replace(/^https?:\/\/doi\.org\//i, "")}` : "";

  if (style === "IEEE") {
    return `[${index}] ${authors}, "${title}," ${journal ? journal + ", " : ""}${vol ? "vol. " + vol + ", " : ""}${issue ? "no. " + ref.issue + ", " : ""}${pages ? "pp. " + pages + ", " : ""}${year}.${doi ? " doi: " + ref.doi : ""}`.replace(/\s+/g, " ").trim();
  }
  if (style === "CHICAGO") {
    return `${authors}. "${title}." ${journal}${vol ? " " + vol : ""}${ref.issue ? ", no. " + ref.issue : ""} (${year})${pages ? ": " + pages : ""}.${doi ? " " + doi : ""}`.replace(/\s+/g, " ").trim();
  }
  if (style === "HARVARD") {
    return `${authors} (${year}) '${title}', ${journal}${vol ? ", " + vol + issue : ""}${pages ? ", pp. " + pages : ""}.${doi ? " Available at: " + doi : ""}`.replace(/\s+/g, " ").trim();
  }
  // APA 7
  return `${authors} (${year}). ${title}. ${journal}${vol ? ", " + vol + issue : ""}${pages ? ", " + pages : ""}.${doi ? " " + doi : ""}`.replace(/\s+/g, " ").trim();
}

export function buildBibliographyText(refs, style = "APA7") {
  if (!refs.length) return "Belum ada referensi tersimpan.";
  return refs.map((r, i) => formatBibliographyEntry(r, style, i + 1)).join("\n\n");
}

// ---------------- EYD V Text Cleanup ----------------
export function cleanIndonesianAcademicText(raw) {
  let t = String(raw ?? "");
  t = t.replace(/\r\n/g, "\n");
  t = t.replace(/^#{1,6}\s*/gm, "");
  t = t.replace(/\*\*/g, "").replace(/__/g, "").replace(/```/g, "");
  t = t.replace(/[ \t]+/g, " ");
  t = t.replace(/\s+([,.;:!?])/g, "$1");
  t = t.replace(/([,.;:!?])([^\s\d"\')\]])/g, "$1 $2");
  t = t.replace(/\bdi\s+(atas|bawah|dalam|luar|samping|antara|mana|sana|sini|situ|rumah|kampus|sekolah|indonesia)\b/gi, "di $1");
  t = t.replace(/\b(tersebut|yaitu|yakni|adalah)\s*,/gi, "$1");
  t = t.replace(/\n{3,}/g, "\n\n");
  return t.trim();
}

// ---------------- Pure-JS Real .DOCX Exporter ----------------
function cmToTwips(cm) {
  return Math.round((Number(cm) || 3) * 566.929);
}

function docParagraphXml(text, opts = {}) {
  const font = xmlEsc(opts.font || "Times New Roman");
  const sz = Math.round((Number(opts.sizePt) || 12) * 2);
  const line = Math.round((Number(opts.lineSpacing) || 1.5) * 240);
  const align = opts.align || "both";
  const bold = opts.bold ? "<w:b/>" : "";
  const italic = opts.italic ? "<w:i/>" : "";
  const spaceAfter = opts.spaceAfter ?? 120;
  const firstLine = opts.firstLine ? ` w:firstLine="${opts.firstLine}"` : "";
  const hanging = opts.hanging ? ` w:left="720" w:hanging="720"` : "";
  const pageBreakBefore = opts.pageBreakBefore ? "<w:pageBreakBefore/>" : "";

  return `<w:p>
    <w:pPr>
      ${pageBreakBefore}
      <w:spacing w:after="${spaceAfter}" w:line="${line}" w:lineRule="auto"/>
      ${hanging || opts.firstLine ? `<w:ind${hanging || firstLine}/>` : ""}
      <w:jc w:val="${align}"/>
    </w:pPr>
    <w:r>
      <w:rPr>
        <w:rFonts w:ascii="${font}" w:hAnsi="${font}" w:cs="${font}"/>
        ${bold}${italic}
        <w:sz w:val="${sz}"/>
        <w:szCs w:val="${sz}"/>
      </w:rPr>
      <w:t xml:space="preserve">${xmlEsc(text)}</w:t>
    </w:r>
  </w:p>`;
}

export function exportDocumentToDocx(docObj, sections, refs) {
  const font = docObj.fontName || "Times New Roman";
  const sizePt = Number(docObj.fontSizePt) || 12;
  const lineSpacing = Number(docObj.lineSpacing) || 1.5;
  const topT = cmToTwips(docObj.marginTopCm ?? 4);
  const leftT = cmToTwips(docObj.marginLeftCm ?? 4);
  const rightT = cmToTwips(docObj.marginRightCm ?? 3);
  const bottomT = cmToTwips(docObj.marginBottomCm ?? 3);

  const paras = [];
  // Cover Page (for MAKALAH / SKRIPSI)
  if (docObj.docType !== "JURNAL") {
    paras.push(docParagraphXml(docObj.docType === "SKRIPSI" ? "SKRIPSI" : "MAKALAH", { font, sizePt: sizePt + 2, bold: true, align: "center", spaceAfter: 240 }));
    paras.push(docParagraphXml((docObj.title || "Judul Naskah").toUpperCase(), { font, sizePt: sizePt + 2, bold: true, align: "center", spaceAfter: 160 }));
    if (docObj.subtitle) {
      paras.push(docParagraphXml(docObj.subtitle, { font, sizePt, italic: true, align: "center", spaceAfter: 240 }));
    }
    if (docObj.courseName) {
      paras.push(docParagraphXml(`Diajukan untuk memenuhi tugas mata kuliah ${docObj.courseName}`, { font, sizePt, align: "center", spaceAfter: 360 }));
    }
    if (docObj.lecturerName) {
      paras.push(docParagraphXml(`Dosen Pengampu: ${docObj.lecturerName}`, { font, sizePt, align: "center", spaceAfter: 480 }));
    }
    paras.push(docParagraphXml("Disusun oleh:", { font, sizePt, align: "center", spaceAfter: 80 }));
    paras.push(docParagraphXml(`${docObj.authorName || "Penulis"}${docObj.nim ? " — NIM: " + docObj.nim : ""}`, { font, sizePt, bold: true, align: "center", spaceAfter: 600 }));
    if (docObj.studyProgram) paras.push(docParagraphXml(`PROGRAM STUDI ${docObj.studyProgram.toUpperCase()}`, { font, sizePt, bold: true, align: "center", spaceAfter: 60 }));
    if (docObj.faculty) paras.push(docParagraphXml(`FAKULTAS ${docObj.faculty.toUpperCase()}`, { font, sizePt, bold: true, align: "center", spaceAfter: 60 }));
    if (docObj.campusName) paras.push(docParagraphXml(docObj.campusName.toUpperCase(), { font, sizePt, bold: true, align: "center", spaceAfter: 60 }));
    paras.push(docParagraphXml(String(docObj.year || new Date().getFullYear()), { font, sizePt, bold: true, align: "center", spaceAfter: 200 }));
  } else {
    paras.push(docParagraphXml(docObj.title || "Judul Artikel Jurnal", { font, sizePt: sizePt + 3, bold: true, align: "center", spaceAfter: 100 }));
    paras.push(docParagraphXml(`${docObj.authorName || "Penulis"}${docObj.campusName ? " • " + docObj.campusName : ""}`, { font, sizePt: sizePt - 1, align: "center", spaceAfter: 180 }));
  }

  let lastChapter = "";
  const sorted = [...sections].sort((a, b) => (a.orderIndex ?? 0) - (b.orderIndex ?? 0));
  sorted.forEach((sec, idx) => {
    const isNewChapter = sec.chapterGroup && sec.chapterGroup !== lastChapter;
    if (isNewChapter) {
      const breakPage = docObj.docType !== "JURNAL" && (idx === 0 || sec.chapterGroup.startsWith("BAB") || sec.chapterGroup === "BAGIAN AWAL");
      paras.push(docParagraphXml(sec.chapterGroup, { font, sizePt: sizePt + 1, bold: true, align: "center", spaceAfter: 120, pageBreakBefore: breakPage }));
      lastChapter = sec.chapterGroup;
    }
    if (sec.sectionTitle && sec.sectionTitle !== sec.chapterGroup) {
      paras.push(docParagraphXml(sec.sectionTitle, { font, sizePt, bold: true, align: "left", spaceAfter: 80 }));
    }
    const blocks = String(sec.content || "").split(/\n\s*\n/).map((b) => b.trim()).filter(Boolean);
    if (!blocks.length) {
      paras.push(docParagraphXml("(Bagian ini belum diisi)", { font, sizePt, italic: true, align: "left", spaceAfter: 120 }));
    } else {
      blocks.forEach((p) => {
        paras.push(docParagraphXml(p.replace(/\n+/g, " "), { font, sizePt, lineSpacing, align: "both", firstLine: 720, spaceAfter: 120 }));
      });
    }
  });

  if (refs && refs.length) {
    paras.push(docParagraphXml("DAFTAR PUSTAKA", { font, sizePt: sizePt + 1, bold: true, align: "center", spaceAfter: 160, pageBreakBefore: docObj.docType !== "JURNAL" }));
    refs.forEach((r, i) => {
      paras.push(docParagraphXml(formatBibliographyEntry(r, docObj.citationStyle || "APA7", i + 1), { font, sizePt, lineSpacing: 1.0, align: "both", hanging: true, spaceAfter: 140 }));
    });
  }

  const documentXml = `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:body>
    ${paras.join("\n")}
    <w:sectPr>
      <w:pgSz w:w="11906" w:h="16838"/>
      <w:pgMar w:top="${topT}" w:right="${rightT}" w:bottom="${bottomT}" w:left="${leftT}" w:header="708" w:footer="708" w:gutter="0"/>
      ${Number(docObj.journalColumns) === 2 ? `<w:cols w:num="2" w:space="420"/>` : `<w:cols w:space="708"/>`}
    </w:sectPr>
  </w:body>
</w:document>`;

  const entries = [
    {
      name: "[Content_Types].xml",
      content: `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
</Types>`
    },
    {
      name: "_rels/.rels",
      content: `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
</Relationships>`
    },
    {
      name: "word/document.xml",
      content: documentXml
    }
  ];

  const blob = buildStoredZip(entries, "application/vnd.openxmlformats-officedocument.wordprocessingml.document");
  const safeName = (docObj.title || "SkripsiKu_Naskah").replace(/[^a-zA-Z0-9_-]+/g, "_").slice(0, 55);
  downloadBlob(blob, `${safeName}.docx`);
}

export function buildAcademicHtmlDocument(docObj, sections, refs) {
  const esc = (s) => xmlEsc(s);
  const sorted = [...sections].sort((a, b) => (a.orderIndex ?? 0) - (b.orderIndex ?? 0));
  let lastChapter = "";
  const bodyHtml = sorted.map((s) => {
    let chunk = "";
    if (s.chapterGroup && s.chapterGroup !== lastChapter) {
      chunk += `<h2 style="text-align:center;margin-top:26px">${esc(s.chapterGroup)}</h2>`;
      lastChapter = s.chapterGroup;
    }
    if (s.sectionTitle && s.sectionTitle !== s.chapterGroup) {
      chunk += `<h3>${esc(s.sectionTitle)}</h3>`;
    }
    const paras = String(s.content || "").split(/\n\s*\n/).map((b) => b.trim()).filter(Boolean);
    chunk += paras.length
      ? paras.map((p) => `<p style="text-align:justify;text-indent:1.25cm;margin:0 0 10px">${esc(p)}</p>`).join("")
      : `<p style="color:#666;font-style:italic">(Belum diisi)</p>`;
    return chunk;
  }).join("\n");

  const refsHtml = refs?.length
    ? `<h2 style="text-align:center;margin-top:32px;page-break-before:always">DAFTAR PUSTAKA</h2>` +
      refs.map((r, i) => `<p style="padding-left:1.25cm;text-indent:-1.25cm;margin:0 0 10px;text-align:justify">${esc(formatBibliographyEntry(r, docObj.citationStyle || "APA7", i + 1))}</p>`).join("")
    : "";

  return `<!DOCTYPE html><html lang="id"><head><meta charset="UTF-8"/><title>${esc(docObj.title)}</title>
  <style>body{font-family:"${esc(docObj.fontName || "Times New Roman")}",serif;font-size:${Number(docObj.fontSizePt) || 12}pt;line-height:${Number(docObj.lineSpacing) || 1.5};max-width:21cm;margin:0 auto;padding:${docObj.marginTopCm ?? 4}cm ${docObj.marginRightCm ?? 3}cm ${docObj.marginBottomCm ?? 3}cm ${docObj.marginLeftCm ?? 4}cm;color:#000}@media print{body{padding:0}@page{size:A4;margin:${docObj.marginTopCm ?? 4}cm ${docObj.marginRightCm ?? 3}cm ${docObj.marginBottomCm ?? 3}cm ${docObj.marginLeftCm ?? 4}cm}}</style>
  </head><body>
  <div style="text-align:center;margin-bottom:28px;${docObj.docType !== "JURNAL" ? "page-break-after:always;padding-top:40px;" : ""}">
    <p><strong>${docObj.docType === "SKRIPSI" ? "SKRIPSI" : docObj.docType === "JURNAL" ? "ARTIKEL JURNAL ILMIAH" : "MAKALAH"}</strong></p>
    <h1 style="font-size:15pt">${esc(docObj.title)}</h1>
    ${docObj.subtitle ? `<p><em>${esc(docObj.subtitle)}</em></p>` : ""}
    ${docObj.courseName ? `<p>Mata Kuliah: ${esc(docObj.courseName)}</p>` : ""}
    ${docObj.lecturerName ? `<p>Dosen Pengampu: ${esc(docObj.lecturerName)}</p>` : ""}
    <p style="margin-top:24px"><strong>${esc(docObj.authorName || "")}${docObj.nim ? " (" + esc(docObj.nim) + ")" : ""}</strong></p>
    <p>${esc([docObj.studyProgram, docObj.faculty, docObj.campusName, docObj.year].filter(Boolean).join(" • "))}</p>
  </div>
  ${bodyHtml}
  ${refsHtml}
  </body></html>`;
}

export function exportDocumentToHtml(docObj, sections, refs) {
  const html = buildAcademicHtmlDocument(docObj, sections, refs);
  const safeName = (docObj.title || "SkripsiKu_Naskah").replace(/[^a-zA-Z0-9_-]+/g, "_").slice(0, 55);
  downloadBlob(new Blob([html], { type: "text/html;charset=utf-8" }), `${safeName}.html`);
}

export function exportDocumentToTxt(docObj, sections, refs) {
  const lines = [
    `${docObj.docType}: ${docObj.title}`,
    docObj.subtitle || "",
    `Penulis: ${docObj.authorName || "-"} ${docObj.nim ? "(" + docObj.nim + ")" : ""}`,
    `Kampus: ${docObj.campusName || "-"} • Tahun: ${docObj.year || ""}`,
    "========================================",
    ""
  ];
  [...sections].sort((a, b) => (a.orderIndex ?? 0) - (b.orderIndex ?? 0)).forEach((s) => {
    lines.push(`[${s.chapterGroup}] ${s.sectionTitle}`);
    lines.push(s.content || "(Kosong)");
    lines.push("");
  });
  if (refs?.length) {
    lines.push("DAFTAR PUSTAKA");
    lines.push(buildBibliographyText(refs, docObj.citationStyle || "APA7"));
  }
  const safeName = (docObj.title || "SkripsiKu_Naskah").replace(/[^a-zA-Z0-9_-]+/g, "_").slice(0, 55);
  downloadBlob(new Blob([lines.join("\n")], { type: "text/plain;charset=utf-8" }), `${safeName}.txt`);
}

export function printDocumentAsPdf(docObj, sections, refs) {
  const html = buildAcademicHtmlDocument(docObj, sections, refs);
  const win = window.open("", "_blank");
  if (win) {
    win.document.open();
    win.document.write(html);
    win.document.close();
    setTimeout(() => {
      win.focus();
      win.print();
    }, 250);
    return;
  }
  // Popup blocked fallback (iOS Safari): print inline container.
  const container = document.getElementById("printDeckContainer");
  if (container) {
    const match = html.match(/<body>([\s\S]*?)<\/body>/i);
    container.innerHTML = `<div class="print-slide-page" style="border:none">${match ? match[1] : html}</div>`;
    setTimeout(() => window.print(), 120);
  }
}

// ---------------- Diagram SVG Generator ----------------
export function buildDiagramSvg(title, rawSteps, diagramType = "ALUR_PENELITIAN") {
  const steps = String(rawSteps || "")
    .split("\n")
    .map((l) => l.trim())
    .filter(Boolean)
    .slice(0, 12);
  const list = steps.length ? steps : ["Identifikasi Masalah", "Kajian Pustaka", "Metodologi", "Hasil & Analisis", "Kesimpulan"];
  const width = 760;
  const boxW = diagramType === "KERANGKA_PEMIKIRAN" ? 420 : 380;
  const boxH = 60;
  const gap = 36;
  const startY = 82;
  const height = startY + list.length * (boxH + gap) + 30;
  const cx = width / 2;
  const bx = cx - boxW / 2;

  const nodesSvg = list.map((label, i) => {
    const y = startY + i * (boxH + gap);
    const arrow = i < list.length - 1
      ? `<line x1="${cx}" y1="${y + boxH}" x2="${cx}" y2="${y + boxH + gap - 4}" stroke="#1B8A6B" stroke-width="3" marker-end="url(#skArrow)"/>`
      : "";
    return `
      <rect x="${bx}" y="${y}" width="${boxW}" height="${boxH}" rx="14" fill="#E8F0ED" stroke="#1B8A6B" stroke-width="2.2"/>
      <text x="${cx}" y="${y + 36}" text-anchor="middle" fill="#0E2D29" font-family="Plus Jakarta Sans, Arial, sans-serif" font-size="14" font-weight="700">${xmlEsc(label.slice(0, 52))}</text>
      ${arrow}`;
  }).join("\n");

  return {
    svg: `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${width} ${height}" width="${width}" height="${height}">
  <defs>
    <linearGradient id="skBg" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0%" stop-color="#26433E"/>
      <stop offset="100%" stop-color="#18312D"/>
    </linearGradient>
    <marker id="skArrow" markerWidth="10" markerHeight="10" refX="8" refY="3.5" orient="auto">
      <polygon points="0 0, 10 3.5, 0 7" fill="#1B8A6B"/>
    </marker>
  </defs>
  <rect width="${width}" height="${height}" rx="22" fill="url(#skBg)"/>
  <text x="${cx}" y="44" text-anchor="middle" fill="#F3F8F6" font-family="Playfair Display, Georgia, serif" font-size="20" font-weight="700">${xmlEsc((title || "Diagram Akademik").slice(0, 64))}</text>
  ${nodesSvg}
</svg>`,
    nodesCount: list.length
  };
}

// ---------------- Live Academic Search (OpenAlex + Crossref CORS) ----------------
export async function searchAcademicPapers(queryText, filter = "ALL") {
  const q = String(queryText || "").trim();
  if (!q) return [];
  const results = [];
  const seen = new Set();

  const tasks = [];
  if (filter === "ALL" || filter === "OPENALEX" || filter === "SINTA_GARUDA") {
    const flt = filter === "SINTA_GARUDA" ? "&filter=primary_location.source.country_code:ID,has_doi:true" : "&filter=has_doi:true";
    tasks.push(
      fetch(`https://api.openalex.org/works?search=${encodeURIComponent(q)}${flt}&per-page=10`)
        .then((r) => (r.ok ? r.json() : { results: [] }))
        .then((data) => {
          (data.results || []).forEach((item) => {
            const title = String(item.title || "").trim();
            const doi = String(item.doi || "").replace(/^https?:\/\/doi\.org\//i, "").trim();
            if (!title || !doi) return;
            const authors = (item.authorships || []).slice(0, 4).map((a) => a?.author?.display_name).filter(Boolean).join("; ") || "Penulis Tidak Tercantum";
            const src = item.primary_location?.source;
            const bib = item.biblio || {};
            const pages = bib.first_page ? (bib.last_page && bib.last_page !== bib.first_page ? `${bib.first_page}-${bib.last_page}` : String(bib.first_page)) : "";
            results.push({
              title,
              authors,
              year: item.publication_year ? String(item.publication_year) : "",
              journalName: String(src?.display_name || "Jurnal Ilmiah"),
              publisherCity: src?.country_code === "ID" ? "Indonesia" : "",
              volume: bib.volume && bib.volume !== "null" ? String(bib.volume) : "",
              issue: bib.issue && bib.issue !== "null" ? String(bib.issue) : "",
              pages: pages || "Belum tersedia",
              doi,
              doiVerified: true,
              sourceDb: filter === "SINTA_GARUDA" || src?.country_code === "ID" ? "SINTA/Garuda" : "OpenAlex",
              directQuote: "",
              quotePageNote: pages ? `Rentang halaman: ${pages}` : "Halaman belum tersedia"
            });
          });
        })
        .catch(() => {})
    );
  }
  if (filter === "ALL" || filter === "CROSSREF") {
    tasks.push(
      fetch(`https://api.crossref.org/works?query=${encodeURIComponent(q)}&filter=type:journal-article&rows=8`)
        .then((r) => (r.ok ? r.json() : { message: { items: [] } }))
        .then((data) => {
          (data.message?.items || []).forEach((item) => {
            const title = Array.isArray(item.title) ? String(item.title[0] || "").trim() : "";
            const doi = String(item.DOI || "").trim();
            if (!title || !doi) return;
            const authors = (item.author || []).slice(0, 4).map((a) => [a.family, a.given].filter(Boolean).join(", ")).filter(Boolean).join("; ") || "Penulis Tidak Tercantum";
            const yr = item["published-print"]?.["date-parts"]?.[0]?.[0] || item["published-online"]?.["date-parts"]?.[0]?.[0] || item.issued?.["date-parts"]?.[0]?.[0] || "";
            results.push({
              title,
              authors,
              year: yr ? String(yr) : "",
              journalName: Array.isArray(item["container-title"]) ? String(item["container-title"][0] || "Crossref") : "Crossref",
              publisherCity: String(item["publisher-location"] || ""),
              volume: String(item.volume || ""),
              issue: String(item.issue || ""),
              pages: String(item.page || "Belum tersedia"),
              doi,
              doiVerified: true,
              sourceDb: "Crossref",
              directQuote: "",
              quotePageNote: item.page ? `Rentang halaman: ${item.page}` : "Halaman belum tersedia"
            });
          });
        })
        .catch(() => {})
    );
  }

  await Promise.all(tasks);
  return results.filter((item) => {
    const key = (item.doi || item.title).toLowerCase();
    if (seen.has(key)) return false;
    seen.add(key);
    return true;
  }).slice(0, 20);
}

export async function verifyDoiLive(rawDoi) {
  const clean = String(rawDoi || "").replace(/^https?:\/\/doi\.org\//i, "").replace(/^doi:/i, "").trim();
  if (!clean.startsWith("10.")) return false;
  try {
    const res = await fetch(`https://api.crossref.org/works/${encodeURIComponent(clean)}`);
    return res.ok;
  } catch {
    return false;
  }
}

export function recalcDocStats(sections) {
  let words = 0;
  let done = 0;
  sections.forEach((s) => {
    words += countWords(s.content || "");
    if (s.completed) done += 1;
  });
  return { wordCount: words, sectionCount: sections.length, completedSections: done };
}
