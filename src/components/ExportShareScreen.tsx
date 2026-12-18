import React, { useMemo, useState } from "react";
import {
  Copy,
  FileCode2,
  FileText,
  Loader2,
  Printer,
  Settings,
} from "lucide-react";
import {
  AcademicDocument,
  CAMPUS_TEMPLATES,
  CITATION_STYLE_LABELS,
  DOCUMENT_TYPE_META,
  DiagramItem,
  DocumentSection,
  ReferenceItem,
} from "../types/academic";
import {
  exportDocxBlob,
  exportPdfBlob,
  exportStandaloneHtmlString,
  safeFileName,
  triggerBlobDownload,
} from "../lib/exporters";
import { getStoredTemplateBase64 } from "../lib/storage";
import { normalizeSubheading, parseSectionBlocks } from "../lib/textFormatter";
import { formatBibliographyEntry } from "../lib/citationFormatter";

interface ExportShareScreenProps {
  doc: AcademicDocument | null;
  sections: DocumentSection[];
  references: ReferenceItem[];
  diagrams: DiagramItem[];
  onOpenSetup: () => void;
  onGoDashboard: () => void;
  onNotify: (msg: string) => void;
}

export const ExportShareScreen: React.FC<ExportShareScreenProps> = ({
  doc,
  sections,
  references,
  diagrams,
  onOpenSetup,
  onGoDashboard,
  onNotify,
}) => {
  const [busyFormat, setBusyFormat] = useState<string | null>(null);

  const sortedSections = useMemo(
    () => [...sections].sort((a, b) => a.orderIndex - b.orderIndex),
    [sections]
  );

  if (!doc) {
    return (
      <div className="mx-auto flex min-h-[65vh] max-w-lg flex-col items-center justify-center px-4 text-center">
        <div className="frosted-light-card p-7">
          <h2 className="text-lg font-bold text-[#0E2D29]">
            Belum Ada Naskah Aktif
          </h2>
          <p className="mt-1.5 text-sm text-[#3C5E58]">
            Pilih naskah di Beranda untuk mengekspor ke Word (.docx), PDF A4,
            atau halaman HTML siap cetak.
          </p>
          <button
            type="button"
            onClick={onGoDashboard}
            className="mt-4 h-11 cursor-pointer rounded-full bg-[#0D2E2A] px-6 text-sm font-bold text-white hover:bg-[#143E39]"
          >
            Kembali ke Beranda
          </button>
        </div>
      </div>
    );
  }

  const handleExportDocx = async () => {
    setBusyFormat("docx");
    try {
      const tpl =
        getStoredTemplateBase64(doc.id) ?? getStoredTemplateBase64("draft");
      const blob = await exportDocxBlob(doc, sortedSections, references, tpl);
      triggerBlobDownload(blob, `${safeFileName(doc.title)}.docx`);
      onNotify("File Microsoft Word (.docx) berhasil diunduh.");
    } catch (err) {
      onNotify(
        err instanceof Error ? err.message : "Gagal mengekspor file .docx."
      );
    } finally {
      setBusyFormat(null);
    }
  };

  const handleExportPdf = async () => {
    setBusyFormat("pdf");
    try {
      const blob = await exportPdfBlob(doc, sortedSections, references);
      triggerBlobDownload(blob, `${safeFileName(doc.title)}.pdf`);
      onNotify("File PDF A4 siap cetak berhasil diunduh.");
    } catch (err) {
      onNotify(
        err instanceof Error ? err.message : "Gagal mengekspor file .pdf."
      );
    } finally {
      setBusyFormat(null);
    }
  };

  const handleExportHtml = () => {
    setBusyFormat("html");
    try {
      const html = exportStandaloneHtmlString(
        doc,
        sortedSections,
        references,
        diagrams
      );
      const blob = new Blob([html], { type: "text/html;charset=utf-8" });
      triggerBlobDownload(blob, `${safeFileName(doc.title)}.html`);
      onNotify("Halaman web mandiri (.html) berhasil diunduh.");
    } finally {
      setBusyFormat(null);
    }
  };

  const handleCopySummary = async () => {
    const summary = `${doc.title}\nJenis: ${DOCUMENT_TYPE_META[doc.docType].label}\nPenulis: ${doc.authorName} (${doc.nim})\nKampus: ${doc.campusName}\nGaya Sitasi: ${CITATION_STYLE_LABELS[doc.citationStyle]}\nTotal Kata: ${doc.wordCount} kata | Referensi: ${references.length}`;
    await navigator.clipboard.writeText(summary);
    onNotify("Ringkasan naskah disalin.");
  };

  const frontSections =
    doc.docType === "JURNAL"
      ? []
      : sortedSections.filter(
          (s) =>
            s.chapterGroup.toLowerCase() === "kata pengantar" ||
            s.chapterGroup.toLowerCase() === "abstrak"
        );
  const mainSections =
    doc.docType === "JURNAL"
      ? sortedSections
      : sortedSections.filter(
          (s) =>
            s.chapterGroup.toLowerCase() !== "kata pengantar" &&
            s.chapterGroup.toLowerCase() !== "abstrak"
        );

  return (
    <div className="mx-auto w-full max-w-[920px] space-y-5 px-4 pb-28 pt-3 md:pb-12">
      <header className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="font-display text-2xl font-bold text-[#F0F7F5]">
            Ekspor &amp; Pratinjau Cetak
          </h1>
          <p className="mt-0.5 text-sm text-[#B7D1CB]">
            {DOCUMENT_TYPE_META[doc.docType].label} ·{" "}
            {CAMPUS_TEMPLATES[doc.campusTemplate]?.label ?? doc.campusTemplate}
          </p>
        </div>
        <button
          type="button"
          onClick={onOpenSetup}
          className="flex h-10 cursor-pointer items-center gap-1.5 rounded-full bg-white/15 px-4 text-xs font-semibold text-[#F0F7F5] hover:bg-white/25"
        >
          <Settings className="h-4 w-4" />
          <span>Atur Cover &amp; Margin</span>
        </button>
      </header>

      {/* Export Actions Card */}
      <section className="frosted-light-card space-y-4 p-5">
        <div className="flex flex-wrap items-start justify-between gap-3">
          <div>
            <h2 className="text-lg font-bold text-[#0E2D29]">{doc.title}</h2>
            <p className="mt-1 text-xs text-[#3C5E58] tabular-nums">
              {doc.fontName} {doc.fontSizePt}pt · Spasi {doc.lineSpacing} ·
              Margin {doc.marginTopCm}-{doc.marginLeftCm}-{doc.marginRightCm}-
              {doc.marginBottomCm} cm · {doc.wordCount} kata ·{" "}
              {references.length} referensi
            </p>
          </div>
          <button
            type="button"
            onClick={handleCopySummary}
            className="flex h-9 cursor-pointer items-center gap-1.5 rounded-full border border-[#0D2E2A]/20 bg-white px-3.5 text-xs font-semibold text-[#0E2D29]"
          >
            <Copy className="h-3.5 w-3.5" />
            Salin Info
          </button>
        </div>

        <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-3">
          <button
            type="button"
            disabled={busyFormat !== null}
            onClick={handleExportDocx}
            className="flex h-12 cursor-pointer items-center justify-center gap-2 rounded-2xl bg-[#0D2E2A] px-4 text-sm font-bold text-white shadow-md transition-colors hover:bg-[#143E39] disabled:opacity-60"
          >
            {busyFormat === "docx" ? (
              <Loader2 className="h-4 w-4 animate-spin" />
            ) : (
              <FileText className="h-4 w-4" />
            )}
            <span>Unduh Word (.docx)</span>
          </button>

          <button
            type="button"
            disabled={busyFormat !== null}
            onClick={handleExportPdf}
            className="flex h-12 cursor-pointer items-center justify-center gap-2 rounded-2xl bg-[#193631] px-4 text-sm font-bold text-[#6EE7B7] shadow-md transition-colors hover:bg-[#21453f] disabled:opacity-60"
          >
            {busyFormat === "pdf" ? (
              <Loader2 className="h-4 w-4 animate-spin" />
            ) : (
              <Printer className="h-4 w-4" />
            )}
            <span>Unduh PDF (.pdf)</span>
          </button>

          <button
            type="button"
            disabled={busyFormat !== null}
            onClick={handleExportHtml}
            className="flex h-12 cursor-pointer items-center justify-center gap-2 rounded-2xl border border-[#0D2E2A]/25 bg-white px-4 text-sm font-bold text-[#0E2D29] shadow-sm transition-colors hover:bg-[#f6faf8] disabled:opacity-60"
          >
            <FileCode2 className="h-4 w-4" />
            <span>Unduh HTML Cetak</span>
          </button>
        </div>
      </section>

      {/* Live Print A4 Preview */}
      <section className="space-y-4">
        <div className="flex items-center justify-between">
          <h2 className="text-base font-bold text-[#F0F7F5]">
            Live Pratinjau Cetak PDF (A4)
          </h2>
          <span className="text-xs text-[#B7D1CB] tabular-nums">
            {doc.docType === "JURNAL" && doc.journalColumns >= 2
              ? "Format 2 Kolom Jurnal"
              : "Standar A4 Akademik"}
          </span>
        </div>

        {/* Page 1: Cover */}
        {doc.docType !== "JURNAL" && (
          <div
            className="mx-auto flex min-h-[680px] max-w-[740px] flex-col items-center justify-between rounded-xl bg-white p-10 text-center text-[#0E2D29] shadow-2xl sm:p-14"
            style={{ fontFamily: "'Times New Roman', Times, serif" }}
          >
            <div className="space-y-3">
              {doc.logoPosition === "ABOVE_TITLE" && doc.logoDataUrl && (
                <img
                  src={doc.logoDataUrl}
                  alt="Logo Kampus"
                  style={{ width: `${doc.logoSizeCm}cm` }}
                  className="mx-auto mb-3 object-contain"
                />
              )}
              <p className="text-base font-bold uppercase tracking-wide">
                {doc.docType === "MAKALAH" ? "MAKALAH" : "SKRIPSI"}
              </p>
              <h3 className="text-lg font-bold uppercase leading-snug">
                {doc.title}
              </h3>
              {doc.subtitle && (
                <p className="text-sm text-neutral-700">{doc.subtitle}</p>
              )}
              {doc.logoPosition === "BELOW_TITLE" && doc.logoDataUrl && (
                <img
                  src={doc.logoDataUrl}
                  alt="Logo Kampus"
                  style={{ width: `${doc.logoSizeCm}cm` }}
                  className="mx-auto my-5 object-contain"
                />
              )}
            </div>

            <div className="my-6 space-y-2 text-sm">
              {doc.courseName && <p>Mata Kuliah: {doc.courseName}</p>}
              {doc.lecturerName && <p>Dosen Pengampu: {doc.lecturerName}</p>}
              <div className="pt-4">
                <p className="font-bold">Disusun oleh:</p>
                <p>{doc.authorName || "Nama Penulis"}</p>
                {doc.nim && <p>NIM. {doc.nim}</p>}
              </div>
              {doc.logoPosition === "BELOW_AUTHOR" && doc.logoDataUrl && (
                <img
                  src={doc.logoDataUrl}
                  alt="Logo Kampus"
                  style={{ width: `${doc.logoSizeCm}cm` }}
                  className="mx-auto my-4 object-contain"
                />
              )}
            </div>

            <div className="space-y-0.5 text-sm font-bold uppercase">
              {doc.studyProgram && <p>{doc.studyProgram}</p>}
              {doc.faculty && <p>{doc.faculty}</p>}
              {doc.campusName && <p>{doc.campusName}</p>}
              <p>{doc.year || "2026"}</p>
            </div>
          </div>
        )}

        {/* Front Matter */}
        {frontSections.map((sec) => (
          <div
            key={sec.id}
            className="mx-auto max-w-[740px] rounded-xl bg-white p-10 text-[#0E2D29] shadow-2xl sm:p-14"
            style={{
              fontFamily: "'Times New Roman', Times, serif",
              lineHeight: doc.lineSpacing,
            }}
          >
            <h3 className="mb-5 text-center text-base font-bold uppercase">
              {sec.chapterGroup}
            </h3>
            {parseSectionBlocks(sec.chapterGroup, sec.sectionTitle, sec.content).map(
              (blk, i) => (
                <PreviewBlock key={i} block={blk} />
              )
            )}
          </div>
        ))}

        {/* Main Manuscript Pages */}
        <div
          className="mx-auto max-w-[740px] space-y-5 rounded-xl bg-white p-10 text-[#0E2D29] shadow-2xl sm:p-14"
          style={{
            fontFamily: "'Times New Roman', Times, serif",
            lineHeight: doc.lineSpacing,
          }}
        >
          {doc.docType === "JURNAL" && (
            <div className="border-b border-neutral-200 pb-4 text-center">
              <h3 className="text-lg font-bold">{doc.title}</h3>
              {doc.authorName && (
                <p className="mt-1 text-sm text-neutral-700">
                  {doc.authorName} — {doc.campusName}
                </p>
              )}
            </div>
          )}

          {doc.docType !== "JURNAL" && (
            <div className="border-b border-neutral-200 pb-5">
              <h3 className="mb-3 text-center text-base font-bold uppercase">
                DAFTAR ISI
              </h3>
              <div className="space-y-1 text-sm">
                {sortedSections.map((sec, idx) => {
                  const prevGroup = sortedSections[idx - 1]?.chapterGroup;
                  return (
                    <React.Fragment key={sec.id}>
                      {sec.chapterGroup !== prevGroup && (
                        <p className="pt-1 font-bold">{sec.chapterGroup}</p>
                      )}
                      {sec.sectionTitle !== sec.chapterGroup && (
                        <p className="pl-6">
                          {normalizeSubheading(sec.sectionTitle)}
                        </p>
                      )}
                    </React.Fragment>
                  );
                })}
                <p className="pt-1 font-bold">DAFTAR PUSTAKA</p>
              </div>
            </div>
          )}

          <div
            className={
              doc.docType === "JURNAL" && doc.journalColumns >= 2
                ? "columns-1 gap-6 md:columns-2"
                : "space-y-4"
            }
          >
            {mainSections.map((sec, idx) => {
              const prevGroup = mainSections[idx - 1]?.chapterGroup;
              return (
                <div key={sec.id} className="space-y-2">
                  {sec.chapterGroup !== prevGroup && (
                    <h4
                      className={
                        doc.docType === "JURNAL"
                          ? "pt-3 text-left text-base font-bold"
                          : "pt-4 text-center text-base font-bold uppercase"
                      }
                    >
                      {sec.chapterGroup}
                    </h4>
                  )}
                  {parseSectionBlocks(
                    sec.chapterGroup,
                    sec.sectionTitle,
                    sec.content
                  ).map((blk, bIdx) => (
                    <PreviewBlock key={bIdx} block={blk} />
                  ))}
                </div>
              );
            })}

            <div className="border-t border-neutral-200 pt-5">
              <h4 className="mb-3 text-center text-base font-bold uppercase">
                DAFTAR PUSTAKA
              </h4>
              {references.length === 0 ? (
                <p className="text-sm italic text-neutral-500">
                  (Belum ada referensi tersimpan.)
                </p>
              ) : (
                <div className="space-y-2 text-sm">
                  {references.map((ref, idx) => (
                    <p key={ref.id} className="pl-8 -indent-8 text-justify">
                      {formatBibliographyEntry(ref, doc.citationStyle, idx + 1)}
                    </p>
                  ))}
                </div>
              )}
            </div>
          </div>
        </div>
      </section>
    </div>
  );
};

const PreviewBlock: React.FC<{
  block: ReturnType<typeof parseSectionBlocks>[number];
}> = ({ block }) => {
  switch (block.type) {
    case "chapter":
      return (
        <h4 className="text-center text-base font-bold uppercase">
          {block.text}
        </h4>
      );
    case "subheading":
      return <h5 className="pt-2 text-left text-sm font-bold">{block.text}</h5>;
    case "numbered":
      return (
        <p className="pl-8 -indent-5 text-justify text-sm">
          {block.numberPrefix} {block.text}
        </p>
      );
    case "paragraph":
      return (
        <p className="indent-8 text-justify text-sm">{block.text}</p>
      );
    case "toc":
      return null;
  }
};
