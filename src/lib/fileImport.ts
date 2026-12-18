import JSZip from "jszip";
import { ExtractedTemplateStyle, ImportedTemplateResult } from "../types/academic";

const DEFAULT_STYLE: ExtractedTemplateStyle = {
  fontName: "Times New Roman",
  fontSizePt: 12,
  lineSpacing: 1.5,
  journalColumns: 1,
  marginTopCm: 3.0,
  marginLeftCm: 3.0,
  marginRightCm: 3.0,
  marginBottomCm: 3.0,
};

function fileToArrayBuffer(file: File): Promise<ArrayBuffer> {
  return file.arrayBuffer();
}

function arrayBufferToBase64(buffer: ArrayBuffer): string {
  const bytes = new Uint8Array(buffer);
  let binary = "";
  const chunkSize = 0x8000;
  for (let i = 0; i < bytes.length; i += chunkSize) {
    const chunk = bytes.subarray(i, i + chunkSize);
    binary += String.fromCharCode(...chunk);
  }
  return btoa(binary);
}

export async function extractDocxPlainTextFromBuffer(buffer: ArrayBuffer): Promise<string> {
  try {
    const zip = await JSZip.loadAsync(buffer);
    const docXml = await zip.file("word/document.xml")?.async("string");
    if (!docXml) return "";

    const parser = new DOMParser();
    const xmlDoc = parser.parseFromString(docXml, "application/xml");
    const paragraphs = Array.from(xmlDoc.getElementsByTagName("*")).filter(
      (el) => el.localName === "p"
    );
    const lines: string[] = [];
    for (const p of paragraphs) {
      const texts = Array.from(p.getElementsByTagName("*"))
        .filter((el) => el.localName === "t")
        .map((el) => el.textContent ?? "")
        .join("");
      if (texts.trim()) lines.push(texts.trim());
    }
    return lines.join("\n").slice(0, 8000);
  } catch (err) {
    console.warn("DOCX text parse warning:", err);
    return "";
  }
}

export async function inspectDocxTemplateStyle(buffer: ArrayBuffer): Promise<ExtractedTemplateStyle> {
  const style: ExtractedTemplateStyle = { ...DEFAULT_STYLE };
  try {
    const zip = await JSZip.loadAsync(buffer);
    for (const entryName of ["word/document.xml", "word/styles.xml"]) {
      const xml = await zip.file(entryName)?.async("string");
      if (!xml) continue;

      const fontMatch = xml.match(/w:ascii="([^"]+)"/);
      if (fontMatch?.[1]) style.fontName = fontMatch[1];

      const szMatch = xml.match(/w:sz\s+w:val="(\d+)"/);
      if (szMatch?.[1]) {
        const halfPt = Number(szMatch[1]) || 24;
        style.fontSizePt = Math.max(10, Math.min(14, Math.floor(halfPt / 2)));
      }

      const colsMatch = xml.match(/w:cols[^>]*w:num="(\d+)"/);
      if (colsMatch?.[1]) {
        style.journalColumns = Math.max(1, Math.min(2, Number(colsMatch[1]) || 1));
      }

      const lineMatch = xml.match(/w:line="(\d+)"/);
      if (lineMatch?.[1]) {
        const twipLine = Number(lineMatch[1]) || 360;
        style.lineSpacing = Math.max(1.0, Math.min(2.5, Number((twipLine / 240.0).toFixed(2))));
      }

      const topMatch = xml.match(/w:pgMar[^>]*w:top="(\d+)"/);
      if (topMatch?.[1]) {
        style.marginTopCm = Math.max(1.0, Math.min(6.0, Number((Number(topMatch[1]) / 567.0).toFixed(1))));
      }
      const leftMatch = xml.match(/w:pgMar[^>]*w:left="(\d+)"/);
      if (leftMatch?.[1]) {
        style.marginLeftCm = Math.max(1.0, Math.min(6.0, Number((Number(leftMatch[1]) / 567.0).toFixed(1))));
      }
      const rightMatch = xml.match(/w:pgMar[^>]*w:right="(\d+)"/);
      if (rightMatch?.[1]) {
        style.marginRightCm = Math.max(1.0, Math.min(6.0, Number((Number(rightMatch[1]) / 567.0).toFixed(1))));
      }
      const bottomMatch = xml.match(/w:pgMar[^>]*w:bottom="(\d+)"/);
      if (bottomMatch?.[1]) {
        style.marginBottomCm = Math.max(1.0, Math.min(6.0, Number((Number(bottomMatch[1]) / 567.0).toFixed(1))));
      }
    }
  } catch (err) {
    console.warn("Template inspect warning:", err);
  }
  return style;
}

export async function importTemplateFile(file: File): Promise<ImportedTemplateResult> {
  const lower = file.name.toLowerCase();
  const buffer = await fileToArrayBuffer(file);

  if (lower.endsWith(".docx")) {
    const style = await inspectDocxTemplateStyle(buffer);
    const extractedText = await extractDocxPlainTextFromBuffer(buffer);
    const templateBase64 = arrayBufferToBase64(buffer);
    return {
      fileName: file.name,
      templateBase64,
      extractedText,
      style,
    };
  }

  let extractedText = "";
  if (lower.endsWith(".txt") || file.type === "text/plain") {
    extractedText = (await file.text()).slice(0, 8000);
  }
  return {
    fileName: file.name,
    templateBase64: null,
    extractedText,
    style: { ...DEFAULT_STYLE },
  };
}

export async function readCoverPayload(file: File): Promise<{
  rawText?: string;
  fileBase64?: string;
  mimeType?: string;
}> {
  const lower = file.name.toLowerCase();
  const mime = file.type.toLowerCase();

  if (
    mime.startsWith("image/") ||
    lower.endsWith(".png") ||
    lower.endsWith(".jpg") ||
    lower.endsWith(".jpeg") ||
    lower.endsWith(".webp")
  ) {
    const dataUrl = await resizeImageToDataUrl(file, 1280, "image/jpeg", 0.9);
    const base64 = dataUrl.split(",")[1] ?? "";
    return { fileBase64: base64, mimeType: "image/jpeg" };
  }

  if (mime === "application/pdf" || lower.endsWith(".pdf")) {
    const buf = await fileToArrayBuffer(file);
    return { fileBase64: arrayBufferToBase64(buf), mimeType: "application/pdf" };
  }

  if (lower.endsWith(".docx") || mime.includes("wordprocessingml")) {
    const buf = await fileToArrayBuffer(file);
    const rawText = await extractDocxPlainTextFromBuffer(buf);
    return { rawText };
  }

  const rawText = (await file.text()).slice(0, 8000);
  return { rawText };
}

export function resizeImageToDataUrl(
  file: File,
  maxDim = 600,
  outputMime: "image/png" | "image/jpeg" = "image/png",
  quality = 0.95
): Promise<string> {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onerror = () => reject(new Error("Gagal membaca file gambar."));
    reader.onload = () => {
      const img = new Image();
      img.onerror = () => reject(new Error("Format gambar tidak didukung."));
      img.onload = () => {
        const largest = Math.max(img.width, img.height, 1);
        const scale = largest > maxDim ? maxDim / largest : 1;
        const w = Math.max(1, Math.round(img.width * scale));
        const h = Math.max(1, Math.round(img.height * scale));
        const canvas = document.createElement("canvas");
        canvas.width = w;
        canvas.height = h;
        const ctx = canvas.getContext("2d");
        if (!ctx) {
          reject(new Error("Canvas tidak tersedia."));
          return;
        }
        ctx.drawImage(img, 0, 0, w, h);
        resolve(canvas.toDataURL(outputMime, quality));
      };
      img.src = String(reader.result);
    };
    reader.readAsDataURL(file);
  });
}
