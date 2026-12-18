import JSZip from "jszip";
import { jsPDF } from "jspdf";
import {
  AcademicDocument,
  DiagramItem,
  DocumentSection,
  ReferenceItem,
} from "../types/academic";
import { formatBibliographyEntry, formatInTextOrFootnote } from "./citationFormatter";
import { AcademicBlock, normalizeSubheading, parseSectionBlocks } from "./textFormatter";

function cmToTwips(cm: number): number {
  return Math.round(cm * 566.929);
}

function cmToEmu(cm: number): number {
  return Math.round(cm * 360000.0);
}

function escapeXml(s: string): string {
  return s
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&apos;");
}

function escHtml(s: string): string {
  return s
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;");
}

export function safeFileName(title: string, fallback = "SkripsiKu"): string {
  return title.replace(/[^a-zA-Z0-9_-]+/g, "_").slice(0, 40) || fallback;
}

function dataUrlToUint8Array(dataUrl: string): Uint8Array | null {
  const parts = dataUrl.split(",");
  if (parts.length < 2) return null;
  try {
    const bin = atob(parts[1]);
    const arr = new Uint8Array(bin.length);
    for (let i = 0; i < bin.length; i++) {
      arr[i] = bin.charCodeAt(i);
    }
    return arr;
  } catch {
    return null;
  }
}

function base64ToUint8Array(b64: string): Uint8Array {
  const bin = atob(b64);
  const arr = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i++) {
    arr[i] = bin.charCodeAt(i);
  }
  return arr;
}

function getImageAspect(dataUrl: string): Promise<number> {
  return new Promise((resolve) => {
    const img = new Image();
    img.onload = () => {
      if (img.width > 0 && img.height > 0) {
        resolve(img.height / img.width);
      } else {
        resolve(1);
      }
    };
    img.onerror = () => resolve(1);
    img.src = dataUrl;
  });
}

function centeredPara(
  text: string,
  bold: boolean,
  halfPt: number,
  font: string,
  spaceAfter: number
): string {
  return `<w:p>
  <w:pPr><w:jc w:val="center"/><w:spacing w:after="${spaceAfter}" w:line="360" w:lineRule="auto"/></w:pPr>
  <w:r><w:rPr><w:rFonts w:ascii="${font}" w:hAnsi="${font}"/><w:sz w:val="${halfPt}"/>${bold ? "<w:b/>" : ""}</w:rPr><w:t xml:space="preserve">${escapeXml(text)}</w:t></w:r>
</w:p>`;
}

function leftBoldHeadingPara(
  text: string,
  font: string,
  halfPt: number,
  lineVal: number
): string {
  return `<w:p>
  <w:pPr><w:jc w:val="left"/><w:ind w:firstLine="0"/><w:spacing w:before="180" w:after="100" w:line="${lineVal}" w:lineRule="auto"/></w:pPr>
  <w:r><w:rPr><w:rFonts w:ascii="${font}" w:hAnsi="${font}"/><w:sz w:val="${halfPt}"/><w:b/></w:rPr><w:t xml:space="preserve">${escapeXml(text)}</w:t></w:r>
</w:p>`;
}

function bodyPara(
  text: string,
  font: string,
  halfPt: number,
  lineVal: number,
  indent: boolean
): string {
  return `<w:p>
  <w:pPr><w:jc w:val="both"/>${indent ? '<w:ind w:firstLine="720"/>' : ""}<w:spacing w:after="120" w:line="${lineVal}" w:lineRule="auto"/></w:pPr>
  <w:r><w:rPr><w:rFonts w:ascii="${font}" w:hAnsi="${font}"/><w:sz w:val="${halfPt}"/></w:rPr><w:t xml:space="preserve">${escapeXml(text)}</w:t></w:r>
</w:p>`;
}

function hangingListPara(
  prefix: string,
  text: string,
  font: string,
  halfPt: number,
  lineVal: number
): string {
  const full = prefix.trim() ? `${prefix} ${text}` : text;
  return `<w:p>
  <w:pPr><w:jc w:val="both"/><w:ind w:left="540" w:hanging="360"/><w:spacing w:after="100" w:line="${lineVal}" w:lineRule="auto"/></w:pPr>
  <w:r><w:rPr><w:rFonts w:ascii="${font}" w:hAnsi="${font}"/><w:sz w:val="${halfPt}"/></w:rPr><w:t xml:space="preserve">${escapeXml(full)}</w:t></w:r>
</w:p>`;
}

function tocLinePara(
  title: string,
  isMajor: boolean,
  font: string,
  halfPt: number
): string {
  return `<w:p>
  <w:pPr><w:jc w:val="left"/>${!isMajor ? '<w:ind w:left="480"/>' : ""}<w:spacing w:after="80" w:line="300" w:lineRule="auto"/></w:pPr>
  <w:r><w:rPr><w:rFonts w:ascii="${font}" w:hAnsi="${font}"/><w:sz w:val="${halfPt}"/>${isMajor ? "<w:b/>" : ""}</w:rPr><w:t xml:space="preserve">${escapeXml(title)}</w:t></w:r>
</w:p>`;
}

function pageBreakPara(): string {
  return `<w:p><w:r><w:br w:type="page"/></w:r></w:p>`;
}

function blockToWordXml(
  block: AcademicBlock,
  font: string,
  halfPt: number,
  lineVal: number
): string {
  switch (block.type) {
    case "chapter":
      return centeredPara(block.text.toUpperCase(), true, halfPt + 2, font, 180);
    case "subheading":
      return leftBoldHeadingPara(block.text, font, halfPt, lineVal);
    case "numbered":
      return hangingListPara(block.numberPrefix, block.text, font, halfPt, lineVal);
    case "paragraph":
      return bodyPara(block.text, font, halfPt, lineVal, true);
    case "toc":
      return tocLinePara(block.title, block.isMajor, font, halfPt);
  }
}

function buildLogoParagraphXml(doc: AcademicDocument, aspect: number): string {
  const clampedCm = Math.max(1.5, Math.min(5.5, doc.logoSizeCm));
  const cx = cmToEmu(clampedCm);
  const cy = Math.max(100000, Math.round(cx * aspect));
  return `<w:p>
  <w:pPr><w:jc w:val="center"/><w:spacing w:after="180"/></w:pPr>
  <w:r>
    <w:drawing>
      <wp:inline distT="0" distB="0" distL="0" distR="0">
        <wp:extent cx="${cx}" cy="${cy}"/>
        <wp:docPr id="1" name="LogoKampus"/>
        <a:graphic>
          <a:graphicData uri="http://schemas.openxmlformats.org/drawingml/2006/picture">
            <pic:pic>
              <pic:nvPicPr><pic:cNvPr id="0" name="logo.png"/><pic:cNvPicPr/></pic:nvPicPr>
              <pic:blipFill><a:blip r:embed="rIdLogo"/><a:stretch><a:fillRect/></a:stretch></pic:blipFill>
              <pic:spPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="${cx}" cy="${cy}"/></a:xfrm><a:prstGeom prst="rect"><a:avLst/></a:prstGeom></pic:spPr>
            </pic:pic>
          </a:graphicData>
        </a:graphic>
      </wp:inline>
    </w:drawing>
  </w:r>
</w:p>`;
}

function buildBodyParagraphsXml(
  doc: AcademicDocument,
  sections: DocumentSection[],
  references: ReferenceItem[],
  hasLogo: boolean,
  logoAspect: number
): string {
  const out: string[] = [];
  const font = escapeXml(doc.fontName.trim() || "Times New Roman");
  const halfPt = Math.max(20, Math.min(28, Math.round(doc.fontSizePt * 2)));
  const lineVal = Math.max(240, Math.min(600, Math.round(doc.lineSpacing * 240)));

  const logoXml = hasLogo ? buildLogoParagraphXml(doc, logoAspect) : "";
  if (doc.docType !== "JURNAL") {
    if (doc.logoPosition === "ABOVE_TITLE" && hasLogo) out.push(logoXml);
    const typeHeading = doc.docType === "MAKALAH" ? "MAKALAH" : "SKRIPSI";
    out.push(centeredPara(typeHeading, true, halfPt + 4, font, 160));
    out.push(centeredPara(doc.title.toUpperCase(), true, halfPt + 4, font, 120));
    if (doc.subtitle.trim()) {
      out.push(centeredPara(doc.subtitle, false, halfPt, font, 180));
    }
    if (doc.logoPosition === "BELOW_TITLE" && hasLogo) out.push(logoXml);
    if (doc.courseName.trim()) {
      out.push(
        centeredPara(
          `Diajukan untuk memenuhi tugas mata kuliah ${doc.courseName}`,
          false,
          halfPt,
          font,
          160
        )
      );
    }
    if (doc.lecturerName.trim()) {
      out.push(
        centeredPara(`Dosen Pengampu: ${doc.lecturerName}`, false, halfPt, font, 240)
      );
    }
    out.push(centeredPara("Disusun oleh:", true, halfPt, font, 80));
    if (doc.authorName.trim()) out.push(centeredPara(doc.authorName, false, halfPt, font, 40));
    if (doc.nim.trim()) out.push(centeredPara(`NIM. ${doc.nim}`, false, halfPt, font, 220));
    if (doc.logoPosition === "BELOW_AUTHOR" && hasLogo) out.push(logoXml);
    if (doc.studyProgram.trim())
      out.push(centeredPara(doc.studyProgram.toUpperCase(), true, halfPt, font, 40));
    if (doc.faculty.trim())
      out.push(centeredPara(doc.faculty.toUpperCase(), true, halfPt, font, 40));
    if (doc.campusName.trim())
      out.push(centeredPara(doc.campusName.toUpperCase(), true, halfPt, font, 40));
    out.push(centeredPara(doc.year.trim() || "2026", true, halfPt, font, 240));
    out.push(pageBreakPara());
  } else {
    out.push(centeredPara(doc.title, true, halfPt + 4, font, 100));
    if (doc.authorName.trim()) {
      out.push(
        centeredPara(`${doc.authorName} — ${doc.campusName}`, false, halfPt - 2, font, 180)
      );
    }
  }

  const sortedSections = [...sections].sort((a, b) => a.orderIndex - b.orderIndex);
  if (doc.docType !== "JURNAL") {
    const frontSections = sortedSections.filter(
      (s) =>
        s.chapterGroup.toLowerCase() === "kata pengantar" ||
        s.chapterGroup.toLowerCase() === "abstrak"
    );
    frontSections.forEach((sec) => {
      out.push(centeredPara(sec.chapterGroup.toUpperCase(), true, halfPt + 2, font, 180));
      parseSectionBlocks(sec.chapterGroup, sec.sectionTitle, sec.content).forEach((blk) => {
        out.push(blockToWordXml(blk, font, halfPt, lineVal));
      });
      out.push(pageBreakPara());
    });

    out.push(centeredPara("DAFTAR ISI", true, halfPt + 2, font, 180));
    let lastGroup = "";
    sortedSections.forEach((sec) => {
      if (sec.chapterGroup !== lastGroup) {
        lastGroup = sec.chapterGroup;
        out.push(tocLinePara(sec.chapterGroup, true, font, halfPt));
      }
      if (sec.sectionTitle !== sec.chapterGroup) {
        out.push(tocLinePara(normalizeSubheading(sec.sectionTitle), false, font, halfPt));
      }
    });
    out.push(tocLinePara("DAFTAR PUSTAKA", true, font, halfPt));
    out.push(pageBreakPara());
  }

  let currentChapterGroup = "";
  const mainSections =
    doc.docType === "JURNAL"
      ? sortedSections
      : sortedSections.filter(
          (s) =>
            s.chapterGroup.toLowerCase() !== "kata pengantar" &&
            s.chapterGroup.toLowerCase() !== "abstrak"
        );

  mainSections.forEach((sec, idx) => {
    if (sec.chapterGroup !== currentChapterGroup) {
      if (idx > 0 && doc.docType !== "JURNAL") {
        out.push(pageBreakPara());
      }
      currentChapterGroup = sec.chapterGroup;
      if (doc.docType === "JURNAL") {
        out.push(leftBoldHeadingPara(sec.chapterGroup, font, halfPt + 2, lineVal));
      } else {
        out.push(centeredPara(sec.chapterGroup.toUpperCase(), true, halfPt + 2, font, 180));
      }
    }
    parseSectionBlocks(sec.chapterGroup, sec.sectionTitle, sec.content).forEach((blk) => {
      out.push(blockToWordXml(blk, font, halfPt, lineVal));
    });
  });

  if (references.length > 0 && doc.citationMode === "FOOTNOTE") {
    out.push(leftBoldHeadingPara("Catatan Kaki Referensi", font, halfPt, lineVal));
    references.forEach((ref, idx) => {
      const note = formatInTextOrFootnote(ref, doc.citationStyle, "FOOTNOTE", idx + 1);
      out.push(hangingListPara("", note, font, halfPt, lineVal));
    });
  }

  if (doc.docType !== "JURNAL") out.push(pageBreakPara());
  out.push(centeredPara("DAFTAR PUSTAKA", true, halfPt + 2, font, 180));
  if (references.length === 0) {
    out.push(bodyPara("(Belum ada referensi tersimpan.)", font, halfPt, lineVal, false));
  } else {
    references.forEach((ref, idx) => {
      const entry = formatBibliographyEntry(ref, doc.citationStyle, idx + 1);
      out.push(hangingListPara("", entry, font, halfPt, lineVal));
    });
  }

  return out.join("\n");
}

function mergeBodyIntoTemplateXml(originalXml: string, generatedBodyXml: string): string {
  const bodyStart = originalXml.indexOf("<w:body");
  const bodyEnd = originalXml.indexOf("</w:body>");
  if (bodyStart === -1 || bodyEnd === -1) return originalXml;

  const openTagEnd = originalXml.indexOf(">", bodyStart) + 1;
  const insideBody = originalXml.slice(openTagEnd, bodyEnd);

  const sectPrMatch = insideBody.match(/<w:sectPr[\s\S]*?<\/w:sectPr>/);
  const preservedSectPr = sectPrMatch?.[0] ?? "";

  const tblMatch = insideBody.match(/<w:tbl[\s\S]*?<\/w:tbl>/);
  const preservedTables = tblMatch?.[0] ?? "";

  const prefix = originalXml.slice(0, openTagEnd);
  const suffix = originalXml.slice(bodyEnd);
  return `${prefix}\n${preservedTables}\n${generatedBodyXml}\n${preservedSectPr}\n${suffix}`;
}

export async function exportDocxBlob(
  doc: AcademicDocument,
  sections: DocumentSection[],
  references: ReferenceItem[],
  templateBase64?: string | null
): Promise<Blob> {
  const logoBytes = doc.logoDataUrl ? dataUrlToUint8Array(doc.logoDataUrl) : null;
  const logoAspect = doc.logoDataUrl ? await getImageAspect(doc.logoDataUrl) : 1;

  if (templateBase64) {
    const zip = await JSZip.loadAsync(base64ToUint8Array(templateBase64));
    const origXml = await zip.file("word/document.xml")?.async("string");
    if (origXml) {
      const bodyXml = buildBodyParagraphsXml(doc, sections, references, false, logoAspect);
      zip.file("word/document.xml", mergeBodyIntoTemplateXml(origXml, bodyXml));
      return await zip.generateAsync({
        type: "blob",
        mimeType: "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
      });
    }
  }

  const bodyXml = buildBodyParagraphsXml(
    doc,
    sections,
    references,
    logoBytes !== null,
    logoAspect
  );

  const topTwips = cmToTwips(doc.marginTopCm);
  const leftTwips = cmToTwips(doc.marginLeftCm);
  const rightTwips = cmToTwips(doc.marginRightCm);
  const bottomTwips = cmToTwips(doc.marginBottomCm);
  const colsXml =
    doc.docType === "JURNAL" && doc.journalColumns >= 2
      ? '<w:cols w:num="2" w:space="567"/>'
      : "";

  const sectPr = `<w:sectPr>
  <w:pgSz w:w="11906" w:h="16838"/>
  <w:pgMar w:top="${topTwips}" w:right="${rightTwips}" w:bottom="${bottomTwips}" w:left="${leftTwips}" w:header="708" w:footer="708" w:gutter="0"/>
  ${colsXml}
</w:sectPr>`;

  const documentXml = `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"
            xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"
            xmlns:wp="http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing"
            xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main"
            xmlns:pic="http://schemas.openxmlformats.org/drawingml/2006/picture">
  <w:body>
    ${bodyXml}
    ${sectPr}
  </w:body>
</w:document>`;

  const halfPt = Math.max(20, Math.min(28, Math.round(doc.fontSizePt * 2)));
  const lineVal = Math.max(240, Math.min(600, Math.round(doc.lineSpacing * 240)));
  const font = escapeXml(doc.fontName.trim() || "Times New Roman");

  const stylesXml = `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:styles xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:docDefaults>
    <w:rPrDefault>
      <w:rPr>
        <w:rFonts w:ascii="${font}" w:hAnsi="${font}" w:cs="${font}"/>
        <w:sz w:val="${halfPt}"/>
        <w:szCs w:val="${halfPt}"/>
      </w:rPr>
    </w:rPrDefault>
    <w:pPrDefault>
      <w:pPr>
        <w:spacing w:after="120" w:line="${lineVal}" w:lineRule="auto"/>
      </w:pPr>
    </w:pPrDefault>
  </w:docDefaults>
</w:styles>`;

  const contentTypes = `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  ${logoBytes ? '<Default Extension="png" ContentType="image/png"/>' : ""}
  <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
  <Override PartName="/word/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml"/>
</Types>`;

  const rootRels = `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
</Relationships>`;

  const docRels = `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
  ${logoBytes ? '<Relationship Id="rIdLogo" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/image" Target="media/logo.png"/>' : ""}
</Relationships>`;

  const zip = new JSZip();
  zip.file("[Content_Types].xml", contentTypes);
  zip.file("_rels/.rels", rootRels);
  zip.file("word/_rels/document.xml.rels", docRels);
  zip.file("word/styles.xml", stylesXml);
  zip.file("word/document.xml", documentXml);
  if (logoBytes) {
    zip.file("word/media/logo.png", logoBytes);
  }

  return await zip.generateAsync({
    type: "blob",
    mimeType: "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
  });
}

export async function exportPdfBlob(
  doc: AcademicDocument,
  sections: DocumentSection[],
  references: ReferenceItem[]
): Promise<Blob> {
  const PAGE_W = 595.28;
  const PAGE_H = 841.89;
  const cmToPt = (cm: number) => cm * 28.3465;

  const pdf = new jsPDF({ unit: "pt", format: "a4", orientation: "portrait" });
  const mTop = cmToPt(doc.marginTopCm);
  const mLeft = cmToPt(doc.marginLeftCm);
  const mRight = cmToPt(doc.marginRightCm);
  const mBottom = cmToPt(doc.marginBottomCm);
  const contentW = PAGE_W - mLeft - mRight;
  const fontSize = Math.max(10, Math.min(14, doc.fontSizePt));
  const lineHeight = fontSize * Math.max(1.1, Math.min(2.2, doc.lineSpacing));
  let y = mTop;

  const newPage = () => {
    pdf.addPage("a4", "portrait");
    y = mTop;
  };

  const ensureSpace = (needed: number) => {
    if (y + needed > PAGE_H - mBottom) {
      newPage();
    }
  };

  const drawCentered = (text: string, bold: boolean, size: number, extraGap = 8) => {
    pdf.setFont("times", bold ? "bold" : "normal");
    pdf.setFontSize(size);
    const lines = pdf.splitTextToSize(text, contentW) as string[];
    const lh = size * Math.max(1.1, Math.min(2.2, doc.lineSpacing));
    for (const line of lines) {
      ensureSpace(lh);
      pdf.text(line, PAGE_W / 2, y + size, { align: "center" });
      y += lh;
    }
    y += extraGap;
  };

  const drawLogoIfPresent = async () => {
    if (!doc.logoDataUrl) return;
    const aspect = await getImageAspect(doc.logoDataUrl);
    const targetW = cmToPt(Math.max(1.5, Math.min(5.0, doc.logoSizeCm)));
    const targetH = Math.max(24, targetW * aspect);
    ensureSpace(targetH + 16);
    const left = mLeft + (contentW - targetW) / 2;
    pdf.addImage(doc.logoDataUrl, "PNG", left, y, targetW, targetH);
    y += targetH + 18;
  };

  const drawParagraph = (
    text: string,
    bold: boolean,
    firstIndentPt: number,
    hangingIndentPt = 0
  ) => {
    pdf.setFont("times", bold ? "bold" : "normal");
    pdf.setFontSize(fontSize);
    const firstW = contentW - firstIndentPt;
    const restW = contentW - hangingIndentPt;

    // Simple word-wrap with independent first-line & hanging indent
    const words = text.split(/\s+/).filter(Boolean);
    if (words.length === 0) return;
    const lines: string[] = [];
    let current = "";
    let isFirst = true;

    for (const w of words) {
      const limit = isFirst ? firstW : restW;
      const candidate = current ? `${current} ${w}` : w;
      if (pdf.getTextWidth(candidate) <= limit) {
        current = candidate;
      } else {
        if (current) lines.push(current);
        current = w;
        isFirst = false;
      }
    }
    if (current) lines.push(current);

    lines.forEach((line, idx) => {
      ensureSpace(lineHeight);
      const x = mLeft + (idx === 0 ? firstIndentPt : hangingIndentPt);
      pdf.text(line, x, y + fontSize);
      y += lineHeight;
    });
    y += 6;
  };

  if (doc.docType !== "JURNAL") {
    if (doc.logoPosition === "ABOVE_TITLE") await drawLogoIfPresent();
    drawCentered(doc.docType === "MAKALAH" ? "MAKALAH" : "SKRIPSI", true, fontSize + 2, 12);
    drawCentered(doc.title.toUpperCase(), true, fontSize + 2, 12);
    if (doc.subtitle.trim()) drawCentered(doc.subtitle, false, fontSize, 14);
    if (doc.logoPosition === "BELOW_TITLE") await drawLogoIfPresent();
    if (doc.courseName.trim()) drawCentered(`Mata Kuliah: ${doc.courseName}`, false, fontSize, 12);
    if (doc.lecturerName.trim())
      drawCentered(`Dosen Pengampu: ${doc.lecturerName}`, false, fontSize, 20);
    drawCentered("Disusun oleh:", true, fontSize, 6);
    if (doc.authorName.trim()) drawCentered(doc.authorName, false, fontSize, 4);
    if (doc.nim.trim()) drawCentered(`NIM. ${doc.nim}`, false, fontSize, 18);
    if (doc.logoPosition === "BELOW_AUTHOR") await drawLogoIfPresent();
    if (doc.studyProgram.trim()) drawCentered(doc.studyProgram.toUpperCase(), true, fontSize, 4);
    if (doc.faculty.trim()) drawCentered(doc.faculty.toUpperCase(), true, fontSize, 4);
    if (doc.campusName.trim()) drawCentered(doc.campusName.toUpperCase(), true, fontSize, 4);
    drawCentered(doc.year.trim() || "2026", true, fontSize, 10);
    newPage();
  } else {
    drawCentered(doc.title, true, fontSize + 2, 8);
    if (doc.authorName.trim()) {
      drawCentered(`${doc.authorName} — ${doc.campusName}`, false, fontSize, 14);
    }
  }

  const sorted = [...sections].sort((a, b) => a.orderIndex - b.orderIndex);
  if (doc.docType !== "JURNAL") {
    const front = sorted.filter(
      (s) =>
        s.chapterGroup.toLowerCase() === "kata pengantar" ||
        s.chapterGroup.toLowerCase() === "abstrak"
    );
    front.forEach((sec) => {
      drawCentered(sec.chapterGroup.toUpperCase(), true, fontSize + 2, 12);
      parseSectionBlocks(sec.chapterGroup, sec.sectionTitle, sec.content).forEach((blk) => {
        if (blk.type === "subheading") {
          y += 6;
          drawParagraph(blk.text, true, 0, 0);
        } else if (blk.type === "numbered") {
          drawParagraph(`${blk.numberPrefix} ${blk.text}`, false, 0, 18);
        } else if (blk.type === "paragraph") {
          drawParagraph(blk.text, false, 36, 0);
        }
      });
      newPage();
    });

    drawCentered("DAFTAR ISI", true, fontSize + 2, 14);
    let lastGrp = "";
    sorted.forEach((sec) => {
      if (sec.chapterGroup !== lastGrp) {
        lastGrp = sec.chapterGroup;
        drawParagraph(sec.chapterGroup, true, 0, 0);
      }
      if (sec.sectionTitle !== sec.chapterGroup) {
        drawParagraph(normalizeSubheading(sec.sectionTitle), false, 24, 24);
      }
    });
    drawParagraph("DAFTAR PUSTAKA", true, 0, 0);
    newPage();
  }

  let activeGroup = "";
  const mainSections =
    doc.docType === "JURNAL"
      ? sorted
      : sorted.filter(
          (s) =>
            s.chapterGroup.toLowerCase() !== "kata pengantar" &&
            s.chapterGroup.toLowerCase() !== "abstrak"
        );

  mainSections.forEach((sec, idx) => {
    if (sec.chapterGroup !== activeGroup) {
      if (idx > 0 && doc.docType !== "JURNAL") newPage();
      activeGroup = sec.chapterGroup;
      if (doc.docType === "JURNAL") {
        y += 8;
        drawParagraph(sec.chapterGroup, true, 0, 0);
      } else {
        drawCentered(sec.chapterGroup.toUpperCase(), true, fontSize + 2, 12);
      }
    }
    parseSectionBlocks(sec.chapterGroup, sec.sectionTitle, sec.content).forEach((blk) => {
      if (blk.type === "subheading") {
        y += 6;
        drawParagraph(blk.text, true, 0, 0);
      } else if (blk.type === "numbered") {
        drawParagraph(`${blk.numberPrefix} ${blk.text}`, false, 0, 18);
      } else if (blk.type === "paragraph") {
        drawParagraph(blk.text, false, 36, 0);
      }
    });
  });

  if (doc.docType !== "JURNAL") newPage();
  drawCentered("DAFTAR PUSTAKA", true, fontSize + 2, 12);
  if (references.length === 0) {
    drawParagraph("(Belum ada referensi tersimpan.)", false, 0, 0);
  } else {
    references.forEach((ref, idx) => {
      const entry = formatBibliographyEntry(ref, doc.citationStyle, idx + 1);
      drawParagraph(entry, false, 0, 22);
    });
  }

  return pdf.output("blob");
}

export function exportStandaloneHtmlString(
  doc: AcademicDocument,
  sections: DocumentSection[],
  references: ReferenceItem[],
  diagrams: DiagramItem[]
): string {
  const sorted = [...sections].sort((a, b) => a.orderIndex - b.orderIndex);
  const logoImg = (marginStyle: string) =>
    doc.logoDataUrl
      ? `<img src="${doc.logoDataUrl}" style="width:${doc.logoSizeCm}cm;${marginStyle}" alt="Logo Kampus"/>`
      : "";

  const lines: string[] = [];
  lines.push(`<!DOCTYPE html><html lang="id"><head><meta charset="utf-8"/>`);
  lines.push(`<meta name="viewport" content="width=device-width,initial-scale=1"/>`);
  lines.push(`<title>${escHtml(doc.title)} — SkripsiKu</title>`);
  lines.push(`<style>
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
  </style></head><body>`);

  const docTypeLabel =
    doc.docType === "MAKALAH"
      ? "Makalah"
      : doc.docType === "JURNAL"
        ? "Artikel Jurnal"
        : "Skripsi Lengkap";

  lines.push(
    `<div class="banner"><span><strong>SkripsiKu</strong> • Naskah Siap Cetak (${escHtml(docTypeLabel)})</span><button class="btn" onclick="window.print()">Cetak / Simpan PDF</button></div>`
  );
  lines.push(`<div class="sheet">`);

  if (doc.docType !== "JURNAL") {
    lines.push(`<div class="cover">`);
    if (doc.logoPosition === "ABOVE_TITLE") lines.push(logoImg("margin-bottom:16px;"));
    lines.push(`<h2>${doc.docType === "MAKALAH" ? "MAKALAH" : "SKRIPSI"}</h2>`);
    lines.push(`<h2>${escHtml(doc.title.toUpperCase())}</h2>`);
    if (doc.subtitle.trim()) lines.push(`<p>${escHtml(doc.subtitle)}</p>`);
    if (doc.logoPosition === "BELOW_TITLE") lines.push(logoImg("margin:14px 0;"));
    if (doc.courseName.trim()) lines.push(`<p>Mata Kuliah: ${escHtml(doc.courseName)}</p>`);
    if (doc.lecturerName.trim()) lines.push(`<p>Dosen Pengampu: ${escHtml(doc.lecturerName)}</p>`);
    lines.push(
      `<p style="margin-top:24px;"><strong>Disusun oleh:</strong><br/>${escHtml(doc.authorName)}<br/>NIM. ${escHtml(doc.nim)}</p>`
    );
    if (doc.logoPosition === "BELOW_AUTHOR") lines.push(logoImg("margin:14px 0;"));
    lines.push(
      `<p style="margin-top:24px;"><strong>${escHtml(doc.studyProgram.toUpperCase())}<br/>${escHtml(doc.faculty.toUpperCase())}<br/>${escHtml(doc.campusName.toUpperCase())}<br/>${escHtml(doc.year)}</strong></p>`
    );
    lines.push(`</div>`);
  } else {
    lines.push(`<h2 style="text-align:center;">${escHtml(doc.title)}</h2>`);
    lines.push(
      `<p style="text-align:center;">${escHtml(doc.authorName)} — ${escHtml(doc.campusName)}</p>`
    );
  }

  if (doc.docType !== "JURNAL") {
    lines.push(`<div class="chapter">DAFTAR ISI</div>`);
    let grp = "";
    sorted.forEach((sec) => {
      if (sec.chapterGroup !== grp) {
        grp = sec.chapterGroup;
        lines.push(`<div class="toc-major">${escHtml(sec.chapterGroup)}</div>`);
      }
      if (sec.sectionTitle !== sec.chapterGroup) {
        lines.push(`<div class="toc-sub">${escHtml(normalizeSubheading(sec.sectionTitle))}</div>`);
      }
    });
    lines.push(`<div class="toc-major">DAFTAR PUSTAKA</div>`);
  }

  let currentGroup = "";
  sorted.forEach((sec) => {
    if (sec.chapterGroup !== currentGroup) {
      currentGroup = sec.chapterGroup;
      lines.push(`<div class="chapter">${escHtml(sec.chapterGroup)}</div>`);
    }
    parseSectionBlocks(sec.chapterGroup, sec.sectionTitle, sec.content).forEach((blk) => {
      if (blk.type === "subheading") {
        lines.push(`<div class="subhead">${escHtml(blk.text)}</div>`);
      } else if (blk.type === "numbered") {
        lines.push(`<div class="numitem">${escHtml(blk.numberPrefix)} ${escHtml(blk.text)}</div>`);
      } else if (blk.type === "paragraph") {
        lines.push(`<p class="para">${escHtml(blk.text)}</p>`);
      }
    });
  });

  if (diagrams.length > 0) {
    lines.push(`<div class="chapter">LAMPIRAN DIAGRAM</div>`);
    diagrams.forEach((d) => {
      lines.push(`<div class="subhead">${escHtml(d.title)}</div>`);
      lines.push(`<div style="text-align:center;margin:12px 0;">${d.svgContent}</div>`);
    });
  }

  lines.push(`<div class="chapter">DAFTAR PUSTAKA</div>`);
  references.forEach((ref, idx) => {
    lines.push(
      `<div class="bib-item">${escHtml(formatBibliographyEntry(ref, doc.citationStyle, idx + 1))}</div>`
    );
  });
  lines.push(`</div></body></html>`);

  return lines.join("\n");
}

export function triggerBlobDownload(blob: Blob, filename: string) {
  const url = URL.createObjectURL(blob);
  const a = document.createElement("a");
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  document.body.removeChild(a);
  setTimeout(() => URL.revokeObjectURL(url), 1500);
}
