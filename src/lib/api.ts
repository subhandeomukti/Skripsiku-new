import {
  AcademicDocument,
  AcademicSearchResult,
  AcademicSourceFilter,
  CITATION_MODE_LABELS,
  CITATION_STYLE_LABELS,
  DIAGRAM_TYPE_LABELS,
  DOCUMENT_TYPE_META,
  DiagramType,
  DocumentSection,
  ExtractedCoverMetadata,
  LayeredDiagramSpec,
  ReferenceItem,
} from "../types/academic";
import { formatBibliographyEntry, formatInTextOrFootnote } from "./citationFormatter";

async function consumeSseStream(
  url: string,
  body: unknown,
  onChunk: (fullText: string) => void
): Promise<string> {
  const resp = await fetch(url, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(body),
  });

  if (!resp.ok) {
    const errJson = await resp.json().catch(() => ({}));
    throw new Error(errJson.error || `Permintaan AI gagal (${resp.status}).`);
  }

  const reader = resp.body?.getReader();
  if (!reader) throw new Error("Stream respons tidak tersedia.");

  const decoder = new TextDecoder();
  let buffer = "";
  let latestText = "";

  while (true) {
    const { value, done } = await reader.read();
    if (done) break;
    buffer += decoder.decode(value, { stream: true });
    const events = buffer.split("\n\n");
    buffer = events.pop() ?? "";

    for (const evt of events) {
      const line = evt
        .split("\n")
        .find((l) => l.startsWith("data:"));
      if (!line) continue;
      const jsonStr = line.slice(5).trim();
      if (!jsonStr) continue;
      const payload = JSON.parse(jsonStr) as {
        text?: string;
        done?: boolean;
        error?: string;
      };
      if (payload.error) {
        throw new Error(payload.error);
      }
      if (typeof payload.text === "string") {
        latestText = payload.text;
        onChunk(latestText);
      }
    }
  }

  return latestText;
}

export async function streamSectionDraftApi(
  params: {
    doc: AcademicDocument;
    section: DocumentSection;
    references: ReferenceItem[];
    extraInstruction: string;
    rumusanMasalahText: string;
  },
  onChunk: (text: string) => void
): Promise<string> {
  const { doc, section, references, extraInstruction, rumusanMasalahText } = params;
  const refContext =
    references.length === 0
      ? "Belum ada referensi tersimpan. Jangan mengarang DOI atau nama peneliti fiktif."
      : references
          .map((ref, idx) => {
            const citationTag = formatInTextOrFootnote(
              ref,
              doc.citationStyle,
              doc.citationMode,
              idx + 1
            );
            const fullEntry = formatBibliographyEntry(ref, doc.citationStyle, idx + 1);
            return `- Sumber ${idx + 1}: ${fullEntry} | Sitasi: ${citationTag} | Kutipan langsung: "${ref.directQuote}" (${ref.quotePageNote})`;
          })
          .join("\n");

  return consumeSseStream(
    "/api/ai/section-draft",
    {
      docType: doc.docType,
      docTypeLabel: DOCUMENT_TYPE_META[doc.docType].label,
      title: doc.title,
      subtitle: doc.subtitle,
      courseName: doc.courseName,
      studyProgram: doc.studyProgram,
      lecturerName: doc.lecturerName,
      year: doc.year,
      citationStyleLabel: CITATION_STYLE_LABELS[doc.citationStyle],
      citationModeLabel: CITATION_MODE_LABELS[doc.citationMode],
      chapterGroup: section.chapterGroup,
      sectionTitle: section.sectionTitle,
      rumusanMasalahText,
      extraInstruction,
      refContext,
    },
    onChunk
  );
}

export async function streamParaphraseApi(
  originalText: string,
  modeLabel: string,
  onChunk: (text: string) => void
): Promise<string> {
  return consumeSseStream(
    "/api/ai/paraphrase",
    { originalText, modeLabel },
    onChunk
  );
}

export async function streamBibliographyAuditApi(
  doc: AcademicDocument,
  references: ReferenceItem[],
  sections: DocumentSection[],
  onChunk: (text: string) => void
): Promise<string> {
  const bibText = references
    .map((ref, idx) => {
      const formatted = formatBibliographyEntry(ref, doc.citationStyle, idx + 1);
      return `${idx + 1}. ${formatted} | DOI verified=${ref.doiVerified} | Pages=${ref.pages} | City=${ref.publisherCity}`;
    })
    .join("\n");

  const bodyPreview = sections
    .map((s) => `${s.sectionTitle}: ${s.content.slice(0, 400)}`)
    .join("\n")
    .slice(0, 4000);

  return consumeSseStream(
    "/api/ai/audit-bibliography",
    {
      citationStyleLabel: CITATION_STYLE_LABELS[doc.citationStyle],
      citationModeLabel: CITATION_MODE_LABELS[doc.citationMode],
      bibText,
      bodyPreview,
    },
    onChunk
  );
}

export async function extractCoverMetadataApi(payload: {
  rawText?: string;
  fileBase64?: string;
  mimeType?: string;
}): Promise<ExtractedCoverMetadata> {
  const resp = await fetch("/api/ai/extract-cover", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(payload),
  });
  const data = await resp.json();
  if (!resp.ok) {
    throw new Error(data.error || "Gagal membaca metadata cover.");
  }
  return data as ExtractedCoverMetadata;
}

export async function generateDiagramApi(
  topic: string,
  diagramType: DiagramType
): Promise<LayeredDiagramSpec> {
  const resp = await fetch("/api/ai/generate-diagram", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({
      topic,
      diagramTypeLabel: DIAGRAM_TYPE_LABELS[diagramType],
    }),
  });
  const data = await resp.json();
  if (!resp.ok) {
    throw new Error(data.error || "Gagal membuat diagram.");
  }
  return data as LayeredDiagramSpec;
}

export async function searchAcademicPapersApi(
  query: string,
  filter: AcademicSourceFilter
): Promise<AcademicSearchResult[]> {
  const params = new URLSearchParams({ q: query, filter });
  const resp = await fetch(`/api/academic/search?${params.toString()}`);
  const data = await resp.json();
  if (!resp.ok) {
    throw new Error(data.error || "Pencarian jurnal gagal.");
  }
  return (data.results ?? []) as AcademicSearchResult[];
}

export async function verifyDoiActiveApi(doi: string): Promise<boolean> {
  const clean = doi
    .replace(/^https?:\/\/doi\.org\//i, "")
    .replace(/^doi:/i, "")
    .trim();
  if (!clean || !clean.startsWith("10.")) return false;
  const resp = await fetch(`/api/academic/verify-doi?doi=${encodeURIComponent(clean)}`);
  const data = await resp.json().catch(() => ({ verified: false }));
  return Boolean(data.verified);
}
