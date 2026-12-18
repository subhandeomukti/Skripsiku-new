import React, { useEffect, useMemo, useState } from "react";
import {
  ArrowLeft,
  Check,
  CheckCircle2,
  FileDown,
  Loader2,
  Save,
  Settings,
  Sparkles,
  Wand2,
} from "lucide-react";
import {
  AcademicDocument,
  AcademicSearchResult,
  AiTaskState,
  CITATION_STYLE_LABELS,
  DOCUMENT_TYPE_META,
  DocumentSection,
  ReferenceItem,
} from "../types/academic";
import { countWords, sectionsFor } from "../lib/templates";
import { searchAcademicPapersApi, streamSectionDraftApi } from "../lib/api";

interface EditorScreenProps {
  doc: AcademicDocument | null;
  sections: DocumentSection[];
  references: ReferenceItem[];
  onBackToDashboard: () => void;
  onOpenSetup: () => void;
  onOpenExport: () => void;
  onSaveSection: (
    sectionId: string,
    content: string,
    completed: boolean
  ) => void;
  onAddReference: (
    item: Omit<
      ReferenceItem,
      "id" | "userId" | "docId" | "createdAt" | "updatedAt"
    >
  ) => ReferenceItem;
  onNotify: (msg: string) => void;
}

export const EditorScreen: React.FC<EditorScreenProps> = ({
  doc,
  sections,
  references,
  onBackToDashboard,
  onOpenSetup,
  onOpenExport,
  onSaveSection,
  onAddReference,
  onNotify,
}) => {
  const [selectedSectionId, setSelectedSectionId] = useState<string | null>(
    null
  );
  const [draftText, setDraftText] = useState("");
  const [extraInstruction, setExtraInstruction] = useState("");
  const [aiState, setAiState] = useState<AiTaskState>({ status: "idle" });
  const [batchProgress, setBatchProgress] = useState<string | null>(null);

  const sortedSections = useMemo(
    () => [...sections].sort((a, b) => a.orderIndex - b.orderIndex),
    [sections]
  );

  const activeSection = useMemo(
    () =>
      sortedSections.find((s) => s.id === selectedSectionId) ??
      sortedSections[0] ??
      null,
    [sortedSections, selectedSectionId]
  );

  useEffect(() => {
    if (activeSection) {
      setDraftText(activeSection.content);
    } else {
      setDraftText("");
    }
  }, [activeSection?.id, activeSection?.content]);

  if (!doc) {
    return (
      <div className="mx-auto flex min-h-[65vh] max-w-lg flex-col items-center justify-center px-4 text-center">
        <div className="frosted-light-card p-7">
          <h2 className="text-lg font-bold text-[#0E2D29]">
            Belum Ada Naskah Aktif
          </h2>
          <p className="mt-1.5 text-sm text-[#3C5E58]">
            Pilih naskah di Beranda atau buat dokumen baru untuk mulai menyusun
            dengan Asisten AI EYD V.
          </p>
          <button
            type="button"
            onClick={onBackToDashboard}
            className="mt-4 h-11 cursor-pointer rounded-full bg-[#0D2E2A] px-6 text-sm font-bold text-white hover:bg-[#143E39]"
          >
            Kembali ke Beranda
          </button>
        </div>
      </div>
    );
  }

  const blueprints = sectionsFor(doc.docType);
  const guidanceHint =
    blueprints.find((b) => b.sectionTitle === activeSection?.sectionTitle)
      ?.guidanceHint ??
    "Susun bagian ini dalam bahasa Indonesia akademis baku EYD V.";

  const rumusanMasalahText = useMemo(() => {
    const rumusanSec = sortedSections.find((s) =>
      s.sectionTitle.toLowerCase().includes("rumusan masalah")
    );
    return rumusanSec?.content ?? "";
  }, [sortedSections]);

  const isBusy =
    aiState.status === "loading" ||
    aiState.status === "streaming" ||
    batchProgress !== null;

  const handleSaveManual = (markDone: boolean) => {
    if (!activeSection) return;
    onSaveSection(activeSection.id, draftText, markDone);
    onNotify(
      markDone
        ? `${activeSection.sectionTitle} ditandai selesai.`
        : `${activeSection.sectionTitle} disimpan.`
    );
  };

  const handleGenerateActiveSection = async () => {
    if (!activeSection || isBusy) return;
    setAiState({
      status: "loading",
      statusLabel: `Menyiapkan ${activeSection.sectionTitle}...`,
    });

    try {
      const finalText = await streamSectionDraftApi(
        {
          doc,
          section: activeSection,
          references,
          extraInstruction,
          rumusanMasalahText,
        },
        (partial) => {
          setDraftText(partial);
          setAiState({
            status: "streaming",
            statusLabel: `Menulis ${activeSection.sectionTitle}...`,
            text: partial,
          });
        }
      );
      if (finalText.trim()) {
        onSaveSection(activeSection.id, finalText, true);
        setAiState({ status: "success", text: finalText });
        onNotify(`${activeSection.sectionTitle} berhasil disusun AI.`);
      } else {
        setAiState({
          status: "error",
          message: "AI tidak menghasilkan teks untuk bagian ini.",
        });
      }
    } catch (err) {
      setAiState({
        status: "error",
        message:
          err instanceof Error ? err.message : "Gagal menyusun bagian naskah.",
      });
    }
  };

  const handleGenerateFullManuscript = async () => {
    if (isBusy || sortedSections.length === 0) return;

    try {
      let currentRefs = [...references];

      if (currentRefs.length < 3) {
        setBatchProgress("Mencari jurnal DOI aktif dari OpenAlex & Crossref...");
        try {
          const found: AcademicSearchResult[] = await searchAcademicPapersApi(
            doc.title,
            "ALL"
          );
          const verified = found
            .filter((r) => r.doiVerified && r.doi.trim())
            .slice(0, 4);
          for (const paper of verified) {
            const exists = currentRefs.some(
              (existing) =>
                existing.doi.toLowerCase() === paper.doi.toLowerCase()
            );
            if (!exists) {
              const savedRef = onAddReference({
                title: paper.title,
                authors: paper.authors,
                year: paper.year,
                journalName: paper.journalName,
                publisherCity: paper.publisherCity,
                volume: paper.volume,
                issue: paper.issue,
                pages: paper.pages,
                doi: paper.doi,
                doiVerified: paper.doiVerified,
                sourceDb: paper.sourceDb,
                directQuote: paper.directQuote,
                quotePageNote: paper.quotePageNote,
              });
              currentRefs.push(savedRef);
            }
          }
        } catch (searchErr) {
          console.warn("Auto reference search skipped:", searchErr);
        }
      }

      let latestRumusan = rumusanMasalahText;
      const total = sortedSections.length;

      for (let i = 0; i < total; i++) {
        const sec = sortedSections[i];
        setSelectedSectionId(sec.id);
        setBatchProgress(`Menyusun ${i + 1}/${total}: ${sec.sectionTitle}...`);
        setAiState({
          status: "loading",
          statusLabel: `Menyusun ${i + 1}/${total}: ${sec.sectionTitle}...`,
        });

        const generated = await streamSectionDraftApi(
          {
            doc,
            section: sec,
            references: currentRefs,
            extraInstruction,
            rumusanMasalahText: latestRumusan,
          },
          (partial) => {
            setDraftText(partial);
            setAiState({
              status: "streaming",
              statusLabel: `Menyusun ${i + 1}/${total}: ${sec.sectionTitle}`,
              text: partial,
            });
          }
        );

        if (generated.trim()) {
          onSaveSection(sec.id, generated, true);
          if (sec.sectionTitle.toLowerCase().includes("rumusan masalah")) {
            latestRumusan = generated;
          }
        }
      }

      setBatchProgress(null);
      setAiState({ status: "success", text: "Seluruh naskah selesai." });
      onNotify(
        "Seluruh naskah berhasil disusun lengkap sesuai EYD V & referensi DOI aktif."
      );
    } catch (err) {
      setBatchProgress(null);
      setAiState({
        status: "error",
        message:
          err instanceof Error ? err.message : "Penyusunan otomatis terhenti.",
      });
    }
  };

  const liveWords = countWords(draftText);

  return (
    <div className="mx-auto w-full max-w-[960px] space-y-4 px-4 pb-28 pt-3 md:pb-12">
      {/* Header Bar */}
      <header className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex min-w-0 flex-1 items-center gap-3">
          <button
            type="button"
            onClick={onBackToDashboard}
            title="Kembali ke Beranda"
            className="flex h-11 w-11 shrink-0 cursor-pointer items-center justify-center rounded-full bg-white/10 text-[#F0F7F5] hover:bg-white/20"
          >
            <ArrowLeft className="h-5 w-5" />
          </button>
          <div className="min-w-0">
            <h1 className="truncate font-display text-lg font-bold text-[#F0F7F5] sm:text-xl">
              {doc.title}
            </h1>
            <p className="truncate text-xs text-[#B7D1CB] tabular-nums">
              {DOCUMENT_TYPE_META[doc.docType].label} ·{" "}
              {CITATION_STYLE_LABELS[doc.citationStyle]} · {doc.wordCount} kata ·{" "}
              {references.length} referensi
            </p>
          </div>
        </div>

        <div className="flex shrink-0 items-center gap-2">
          <button
            type="button"
            onClick={onOpenSetup}
            title="Pengaturan Naskah"
            className="flex h-10 cursor-pointer items-center gap-1.5 rounded-full bg-white/15 px-3.5 text-xs font-semibold text-[#F0F7F5] hover:bg-white/25"
          >
            <Settings className="h-4 w-4" />
            <span className="hidden sm:inline">Atur Naskah</span>
          </button>
          <button
            type="button"
            onClick={onOpenExport}
            title="Pratinjau & Ekspor"
            className="flex h-10 cursor-pointer items-center gap-1.5 rounded-full bg-[#6EE7B7] px-4 text-xs font-bold text-[#0E2D29] hover:bg-[#82eec3]"
          >
            <FileDown className="h-4 w-4" />
            <span>Ekspor</span>
          </button>
        </div>
      </header>

      {/* Auto-Draft Full Manuscript Banner */}
      <div className="glass-dark-card flex flex-col items-start justify-between gap-3 p-4 sm:flex-row sm:items-center">
        <div className="min-w-0">
          <h2 className="text-sm font-bold text-[#F0F7F5]">
            Susun Seluruh Naskah Otomatis
          </h2>
          <p className="mt-0.5 text-xs text-[#B7D1CB]">
            {batchProgress ||
              "Mencari jurnal DOI aktif jika referensi < 3, lalu menyusun setiap bab berurutan sesuai EYD V."}
          </p>
        </div>
        <button
          type="button"
          disabled={isBusy}
          onClick={handleGenerateFullManuscript}
          className="flex h-10 shrink-0 cursor-pointer items-center gap-2 rounded-full bg-[#6EE7B7] px-4 text-xs font-bold text-[#0E2D29] transition-colors hover:bg-[#82eec3] disabled:cursor-not-allowed disabled:opacity-60"
        >
          {batchProgress ? (
            <>
              <Loader2 className="h-4 w-4 animate-spin" />
              <span>Sedang Menyusun...</span>
            </>
          ) : (
            <>
              <Wand2 className="h-4 w-4" />
              <span>Buat Naskah Lengkap (AI + DOI)</span>
            </>
          )}
        </button>
      </div>

      {/* Horizontal Section Tabs */}
      <div className="flex gap-2 overflow-x-auto pb-1">
        {sortedSections.map((sec) => {
          const isActive = sec.id === activeSection?.id;
          return (
            <button
              key={sec.id}
              type="button"
              onClick={() => setSelectedSectionId(sec.id)}
              className={`flex h-10 shrink-0 cursor-pointer items-center gap-1.5 rounded-full px-3.5 text-xs font-semibold transition-colors ${
                isActive
                  ? "bg-[#E8F0ED] text-[#0E2D29] shadow-md"
                  : "bg-white/12 text-[#F0F7F5] hover:bg-white/20"
              }`}
            >
              {sec.completed && (
                <CheckCircle2
                  className={`h-3.5 w-3.5 ${
                    isActive ? "text-[#0D2E2A]" : "text-[#6EE7B7]"
                  }`}
                />
              )}
              <span>{sec.sectionTitle}</span>
              <span
                className={`text-[10px] tabular-nums ${
                  isActive ? "text-[#3C5E58]" : "text-[#B7D1CB]"
                }`}
              >
                {sec.wordCount}k
              </span>
            </button>
          );
        })}
      </div>

      {/* Main Editor Card */}
      {activeSection && (
        <section className="frosted-light-card space-y-3 p-5">
          <div className="flex flex-wrap items-start justify-between gap-2">
            <div>
              <span className="text-[11px] font-bold uppercase tracking-wider text-[#3C5E58]">
                {activeSection.chapterGroup}
              </span>
              <h2 className="text-lg font-bold text-[#0E2D29]">
                {activeSection.sectionTitle}
              </h2>
            </div>
            <span className="rounded-full bg-[#0D2E2A]/10 px-3 py-1 text-xs font-bold text-[#0D2E2A] tabular-nums">
              {liveWords} kata
            </span>
          </div>

          <div className="rounded-xl border border-[#3C5E58]/20 bg-white/70 px-3.5 py-2.5 text-xs text-[#3C5E58]">
            <strong className="text-[#0E2D29]">Panduan:</strong> {guidanceHint}
          </div>

          <textarea
            rows={14}
            value={draftText}
            onChange={(e) => setDraftText(e.target.value)}
            placeholder={`Tulis atau gunakan Asisten AI untuk menyusun ${activeSection.sectionTitle}...`}
            className="w-full resize-y rounded-2xl border border-[#3C5E58]/25 bg-white/90 p-4 text-sm leading-relaxed text-[#0E2D29] placeholder:text-[#3C5E58]/50 focus:border-[#0D2E2A] focus:outline-none"
          />

          <div className="flex flex-wrap items-center justify-end gap-2">
            <button
              type="button"
              disabled={isBusy}
              onClick={() => handleSaveManual(false)}
              className="flex h-10 cursor-pointer items-center gap-1.5 rounded-full border border-[#0D2E2A]/25 bg-white/80 px-4 text-xs font-bold text-[#0E2D29] hover:bg-white disabled:opacity-50"
            >
              <Save className="h-3.5 w-3.5" />
              <span>Simpan Draf</span>
            </button>
            <button
              type="button"
              disabled={isBusy}
              onClick={() => handleSaveManual(!activeSection.completed)}
              className={`flex h-10 cursor-pointer items-center gap-1.5 rounded-full px-5 text-xs font-bold transition-colors disabled:opacity-50 ${
                activeSection.completed
                  ? "bg-[#193631] text-[#6EE7B7]"
                  : "bg-[#0D2E2A] text-white hover:bg-[#143E39]"
              }`}
            >
              <Check className="h-3.5 w-3.5" />
              <span>
                {activeSection.completed
                  ? "Bab Selesai"
                  : "Tandai Bab Selesai"}
              </span>
            </button>
          </div>
        </section>
      )}

      {/* AI Section Assistant Card */}
      {activeSection && (
        <section className="glass-dark-card space-y-3 p-5">
          <div className="flex items-center justify-between gap-2">
            <div className="flex items-center gap-2">
              <Sparkles className="h-4 w-4 text-[#6EE7B7]" />
              <h3 className="text-sm font-bold text-[#F0F7F5]">
                Asisten Bab AI (EYD V · Tanpa Markdown)
              </h3>
            </div>
            {(aiState.status === "loading" || aiState.status === "streaming") && (
              <span className="flex items-center gap-1.5 text-xs font-semibold text-[#6EE7B7]">
                <Loader2 className="h-3.5 w-3.5 animate-spin" />
                {aiState.statusLabel}
              </span>
            )}
          </div>

          {aiState.status === "error" && (
            <div className="rounded-xl border border-red-400/40 bg-red-950/50 px-3.5 py-2.5 text-xs text-red-100">
              {aiState.message}
            </div>
          )}

          <div className="flex flex-col gap-2.5 sm:flex-row">
            <input
              type="text"
              value={extraInstruction}
              onChange={(e) => setExtraInstruction(e.target.value)}
              placeholder="Arahan tambahan untuk bab ini (misal: fokus metode kuantitatif)..."
              className="h-11 flex-1 rounded-xl border border-white/20 bg-white/10 px-3.5 text-sm text-[#F0F7F5] placeholder:text-[#B7D1CB]/70 focus:border-[#6EE7B7] focus:outline-none"
            />
            <button
              type="button"
              disabled={isBusy}
              onClick={handleGenerateActiveSection}
              className="flex h-11 shrink-0 cursor-pointer items-center justify-center gap-2 rounded-xl bg-[#6EE7B7] px-5 text-sm font-bold text-[#0E2D29] transition-colors hover:bg-[#82eec3] disabled:cursor-not-allowed disabled:opacity-60"
            >
              {isBusy ? (
                <>
                  <Loader2 className="h-4 w-4 animate-spin" />
                  <span>Menyusun...</span>
                </>
              ) : (
                <>
                  <Sparkles className="h-4 w-4" />
                  <span>Susun Bab Ini</span>
                </>
              )}
            </button>
          </div>
        </section>
      )}
    </div>
  );
};
