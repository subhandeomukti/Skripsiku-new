import React, { useState } from "react";
import {
  BadgeCheck,
  BookMarked,
  CheckCircle2,
  Copy,
  ExternalLink,
  Loader2,
  Plus,
  Search,
  Sparkles,
  Trash2,
  X,
} from "lucide-react";
import {
  ACADEMIC_SOURCE_FILTER_LABELS,
  AcademicDocument,
  AcademicSearchResult,
  AcademicSourceFilter,
  AiTaskState,
  CITATION_MODE_LABELS,
  CITATION_STYLE_LABELS,
  CitationMode,
  CitationStyle,
  DocumentSection,
  ReferenceItem,
} from "../types/academic";
import { CapsuleSearchBar } from "./GlassPrimitives";
import {
  searchAcademicPapersApi,
  streamBibliographyAuditApi,
  verifyDoiActiveApi,
} from "../lib/api";
import {
  formatBibliographyEntry,
  formatInTextOrFootnote,
} from "../lib/citationFormatter";

interface ResearchScreenProps {
  doc: AcademicDocument | null;
  sections: DocumentSection[];
  references: ReferenceItem[];
  onAddReference: (
    item: Omit<
      ReferenceItem,
      "id" | "userId" | "docId" | "createdAt" | "updatedAt"
    >
  ) => ReferenceItem;
  onDeleteReference: (refId: string) => void;
  onUpdateCitationFormat: (style: CitationStyle, mode: CitationMode) => void;
  onNotify: (msg: string) => void;
}

export const ResearchScreen: React.FC<ResearchScreenProps> = ({
  doc,
  sections,
  references,
  onAddReference,
  onDeleteReference,
  onUpdateCitationFormat,
  onNotify,
}) => {
  const [tab, setTab] = useState<0 | 1>(0);
  const [query, setQuery] = useState("");
  const [sourceFilter, setSourceFilter] = useState<AcademicSourceFilter>("ALL");
  const [searching, setSearching] = useState(false);
  const [results, setResults] = useState<AcademicSearchResult[]>([]);
  const [searchError, setSearchError] = useState<string | null>(null);
  const [showManualModal, setShowManualModal] = useState(false);
  const [auditState, setAuditState] = useState<AiTaskState>({ status: "idle" });

  const handleSearch = async () => {
    const clean = query.trim();
    if (!clean) {
      onNotify("Masukkan topik atau kata kunci jurnal.");
      return;
    }
    setSearching(true);
    setSearchError(null);
    try {
      const items = await searchAcademicPapersApi(clean, sourceFilter);
      setResults(items);
      if (items.length === 0) {
        setSearchError(
          "Tidak ditemukan artikel yang cocok. Coba kata kunci yang lebih umum."
        );
      }
    } catch (err) {
      setSearchError(
        err instanceof Error ? err.message : "Pencarian jurnal gagal."
      );
    } finally {
      setSearching(false);
    }
  };

  const handleCopyText = async (text: string, label: string) => {
    try {
      await navigator.clipboard.writeText(text);
      onNotify(`${label} disalin ke papan klip.`);
    } catch {
      onNotify("Gagal menyalin teks.");
    }
  };

  const handleSaveResult = (paper: AcademicSearchResult) => {
    if (!doc) {
      onNotify("Pilih atau buat naskah terlebih dahulu.");
      return;
    }
    onAddReference({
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
    onNotify("Referensi disimpan ke Daftar Pustaka.");
  };

  const handleRunAudit = async () => {
    if (!doc) {
      onNotify("Pilih naskah terlebih dahulu.");
      return;
    }
    if (references.length === 0) {
      onNotify("Tambahkan minimal 1 referensi sebelum audit.");
      return;
    }
    setAuditState({
      status: "loading",
      statusLabel: "Mengaudit Daftar Pustaka & DOI...",
    });
    try {
      const finalAudit = await streamBibliographyAuditApi(
        doc,
        references,
        sections,
        (partial) => {
          setAuditState({
            status: "streaming",
            statusLabel: "Mengaudit Daftar Pustaka...",
            text: partial,
          });
        }
      );
      setAuditState({ status: "success", text: finalAudit });
    } catch (err) {
      setAuditState({
        status: "error",
        message:
          err instanceof Error ? err.message : "Gagal melakukan audit AI.",
      });
    }
  };

  return (
    <div className="mx-auto w-full max-w-[920px] space-y-4 px-4 pb-28 pt-3 md:pb-12">
      <header>
        <h1 className="font-display text-2xl font-bold text-[#F0F7F5]">
          Riset Jurnal &amp; Daftar Pustaka
        </h1>
        <p className="mt-0.5 text-sm text-[#B7D1CB]">
          Pencarian SINTA, Garuda, OpenAlex, dan Crossref dengan verifikasi DOI
          aktif.
        </p>
      </header>

      {/* Tabs */}
      <div className="flex flex-wrap gap-2">
        <button
          type="button"
          onClick={() => setTab(0)}
          className={`h-10 cursor-pointer rounded-full px-4 text-xs font-semibold transition-colors ${
            tab === 0
              ? "bg-[#6EE7B7] text-[#0E2D29]"
              : "bg-white/15 text-[#F0F7F5] hover:bg-white/25"
          }`}
        >
          Cari Jurnal SINTA &amp; Global
        </button>
        <button
          type="button"
          onClick={() => setTab(1)}
          className={`h-10 cursor-pointer rounded-full px-4 text-xs font-semibold tabular-nums transition-colors ${
            tab === 1
              ? "bg-[#6EE7B7] text-[#0E2D29]"
              : "bg-white/15 text-[#F0F7F5] hover:bg-white/25"
          }`}
        >
          Daftar Pustaka ({references.length})
        </button>
      </div>

      {tab === 0 ? (
        <div className="space-y-4">
          <div className="flex flex-col gap-2.5 sm:flex-row">
            <div className="flex-1">
              <CapsuleSearchBar
                value={query}
                onChange={setQuery}
                onSubmit={handleSearch}
                placeholder="Cari topik penelitian, DOI, atau judul artikel..."
              />
            </div>
            <button
              type="button"
              disabled={searching}
              onClick={handleSearch}
              className="flex h-[52px] shrink-0 cursor-pointer items-center justify-center gap-2 rounded-full bg-[#6EE7B7] px-6 text-sm font-bold text-[#0E2D29] shadow-md transition-colors hover:bg-[#82eec3] disabled:opacity-60"
            >
              {searching ? (
                <Loader2 className="h-4 w-4 animate-spin" />
              ) : (
                <Search className="h-4 w-4" />
              )}
              <span>Cari Jurnal</span>
            </button>
          </div>

          {/* Filter Chips */}
          <div className="flex flex-wrap gap-2">
            {(
              Object.keys(
                ACADEMIC_SOURCE_FILTER_LABELS
              ) as AcademicSourceFilter[]
            ).map((key) => (
              <button
                key={key}
                type="button"
                onClick={() => setSourceFilter(key)}
                className={`h-9 cursor-pointer rounded-full px-3.5 text-xs font-semibold transition-colors ${
                  sourceFilter === key
                    ? "bg-[#E8F0ED] text-[#0E2D29]"
                    : "bg-white/12 text-[#F0F7F5] hover:bg-white/20"
                }`}
              >
                {ACADEMIC_SOURCE_FILTER_LABELS[key]}
              </button>
            ))}
          </div>

          {searchError && (
            <div className="glass-dark-card p-4 text-sm text-[#B7D1CB]">
              {searchError}
            </div>
          )}

          {results.length === 0 && !searching && !searchError && (
            <div className="frosted-light-card flex flex-col items-center p-7 text-center">
              <BookMarked className="h-9 w-9 text-[#3C5E58]" />
              <h3 className="mt-2 text-base font-bold text-[#0E2D29]">
                Jelajahi Literatur Ilmiah Terverifikasi
              </h3>
              <p className="mt-1 max-w-md text-xs text-[#3C5E58]">
                Hasil pencarian otomatis menampilkan status DOI aktif, kutipan
                langsung dari abstrak, dan siap disimpan ke naskah aktif.
              </p>
            </div>
          )}

          <div className="space-y-3">
            {results.map((paper, idx) => (
              <article
                key={`${paper.doi || paper.title}-${idx}`}
                className="frosted-light-card space-y-2.5 p-5"
              >
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div className="flex flex-wrap items-center gap-2 text-xs font-semibold">
                    <span className="rounded-full bg-[#0D2E2A]/10 px-2.5 py-0.5 text-[#0D2E2A]">
                      {paper.sourceDb}
                    </span>
                    {paper.doiVerified ? (
                      <span className="inline-flex items-center gap-1 rounded-full bg-emerald-100 px-2.5 py-0.5 text-emerald-800">
                        <BadgeCheck className="h-3.5 w-3.5" />
                        DOI Aktif
                      </span>
                    ) : (
                      <span className="rounded-full bg-amber-100 px-2.5 py-0.5 text-amber-800">
                        Tanpa DOI Terverifikasi
                      </span>
                    )}
                  </div>
                  {paper.doi && (
                    <a
                      href={`https://doi.org/${paper.doi}`}
                      target="_blank"
                      rel="noopener noreferrer"
                      className="inline-flex items-center gap-1 text-xs font-semibold text-[#0D2E2A] underline"
                    >
                      <span>{paper.doi}</span>
                      <ExternalLink className="h-3 w-3" />
                    </a>
                  )}
                </div>

                <h3 className="text-base font-bold text-[#0E2D29]">
                  {paper.title}
                </h3>
                <p className="text-xs text-[#3C5E58]">
                  {paper.authors} ({paper.year}) · {paper.journalName}
                  {paper.volume ? ` Vol. ${paper.volume}` : ""}
                  {paper.pages && paper.pages !== "Belum tersedia"
                    ? `, hlm. ${paper.pages}`
                    : ""}
                </p>

                {paper.directQuote && (
                  <div className="rounded-xl border border-[#0D2E2A]/15 bg-white/80 p-3 text-xs leading-relaxed text-[#0E2D29]">
                    <span className="font-bold">Kutipan Langsung:</span> “
                    {paper.directQuote}”{" "}
                    <span className="text-[#3C5E58]">
                      ({paper.quotePageNote})
                    </span>
                  </div>
                )}

                <div className="flex flex-wrap justify-end gap-2 pt-1">
                  {paper.directQuote && (
                    <button
                      type="button"
                      onClick={() =>
                        handleCopyText(paper.directQuote, "Kutipan")
                      }
                      className="flex h-9 cursor-pointer items-center gap-1.5 rounded-full border border-[#0D2E2A]/20 bg-white/80 px-3.5 text-xs font-semibold text-[#0E2D29] hover:bg-white"
                    >
                      <Copy className="h-3.5 w-3.5" />
                      Salin Kutipan
                    </button>
                  )}
                  <button
                    type="button"
                    onClick={() => handleSaveResult(paper)}
                    className="flex h-9 cursor-pointer items-center gap-1.5 rounded-full bg-[#0D2E2A] px-4 text-xs font-bold text-white hover:bg-[#143E39]"
                  >
                    <Plus className="h-3.5 w-3.5" />
                    Simpan ke Pustaka
                  </button>
                </div>
              </article>
            ))}
          </div>
        </div>
      ) : (
        <div className="space-y-4">
          {/* Format Controls + Actions */}
          <div className="glass-dark-card space-y-3 p-4">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <div className="flex flex-wrap gap-1.5">
                {(Object.keys(CITATION_STYLE_LABELS) as CitationStyle[]).map(
                  (style) => (
                    <button
                      key={style}
                      type="button"
                      onClick={() =>
                        doc && onUpdateCitationFormat(style, doc.citationMode)
                      }
                      className={`h-8 cursor-pointer rounded-full px-3 text-xs font-semibold transition-colors ${
                        doc?.citationStyle === style
                          ? "bg-[#6EE7B7] text-[#0E2D29]"
                          : "bg-white/15 text-[#F0F7F5] hover:bg-white/25"
                      }`}
                    >
                      {CITATION_STYLE_LABELS[style]}
                    </button>
                  )
                )}
              </div>

              <div className="flex flex-wrap gap-2">
                <button
                  type="button"
                  onClick={() => setShowManualModal(true)}
                  className="flex h-9 cursor-pointer items-center gap-1.5 rounded-full bg-white/15 px-3.5 text-xs font-semibold text-[#F0F7F5] hover:bg-white/25"
                >
                  <Plus className="h-3.5 w-3.5" />
                  Tambah Manual
                </button>
                <button
                  type="button"
                  onClick={handleRunAudit}
                  className="flex h-9 cursor-pointer items-center gap-1.5 rounded-full bg-[#6EE7B7] px-3.5 text-xs font-bold text-[#0E2D29] hover:bg-[#82eec3]"
                >
                  <Sparkles className="h-3.5 w-3.5" />
                  Audit AI
                </button>
              </div>
            </div>

            {doc && (
              <div className="flex flex-wrap gap-2">
                {(Object.keys(CITATION_MODE_LABELS) as CitationMode[]).map(
                  (mode) => (
                    <button
                      key={mode}
                      type="button"
                      onClick={() =>
                        onUpdateCitationFormat(doc.citationStyle, mode)
                      }
                      className={`h-8 cursor-pointer rounded-full px-3 text-xs font-semibold transition-colors ${
                        doc.citationMode === mode
                          ? "bg-[#E8F0ED] text-[#0E2D29]"
                          : "bg-white/10 text-[#B7D1CB] hover:bg-white/20"
                      }`}
                    >
                      {CITATION_MODE_LABELS[mode]}
                    </button>
                  )
                )}
              </div>
            )}
          </div>

          {/* Audit Result */}
          {auditState.status !== "idle" && (
            <div className="frosted-light-card space-y-2 p-4">
              <div className="flex items-center justify-between">
                <h3 className="text-sm font-bold text-[#0E2D29]">
                  Hasil Audit Daftar Pustaka AI
                </h3>
                <button
                  type="button"
                  onClick={() => setAuditState({ status: "idle" })}
                  className="flex h-8 w-8 items-center justify-center rounded-full text-[#3C5E58] hover:bg-black/5"
                >
                  <X className="h-4 w-4" />
                </button>
              </div>
              {auditState.status === "loading" && (
                <p className="flex items-center gap-2 text-xs text-[#3C5E58]">
                  <Loader2 className="h-4 w-4 animate-spin" />
                  {auditState.statusLabel}
                </p>
              )}
              {(auditState.status === "streaming" ||
                auditState.status === "success") && (
                <pre className="whitespace-pre-wrap font-sans text-xs leading-relaxed text-[#0E2D29]">
                  {auditState.text}
                </pre>
              )}
              {auditState.status === "error" && (
                <p className="text-xs font-semibold text-red-700">
                  {auditState.message}
                </p>
              )}
            </div>
          )}

          {references.length === 0 ? (
            <div className="frosted-light-card flex flex-col items-center p-7 text-center">
              <BookMarked className="h-9 w-9 text-[#3C5E58]" />
              <h3 className="mt-2 text-base font-bold text-[#0E2D29]">
                Daftar Pustaka Masih Kosong
              </h3>
              <p className="mt-1 text-xs text-[#3C5E58]">
                Cari jurnal ber-DOI di tab sebelah atau klik Tambah Manual.
              </p>
            </div>
          ) : (
            <div className="space-y-3">
              {references.map((ref, idx) => {
                const style = doc?.citationStyle ?? "APA7";
                const mode = doc?.citationMode ?? "IN_TEXT";
                const formattedEntry = formatBibliographyEntry(
                  ref,
                  style,
                  idx + 1
                );
                const citationTag = formatInTextOrFootnote(
                  ref,
                  style,
                  mode,
                  idx + 1
                );

                return (
                  <article
                    key={ref.id}
                    className="frosted-light-card space-y-2 p-4"
                  >
                    <div className="flex items-center justify-between gap-2">
                      <div className="flex items-center gap-2 text-xs font-semibold">
                        <span className="rounded-full bg-[#0D2E2A]/10 px-2.5 py-0.5 text-[#0D2E2A] tabular-nums">
                          #{idx + 1} · {ref.sourceDb || "Manual"}
                        </span>
                        {ref.doiVerified && (
                          <span className="inline-flex items-center gap-1 rounded-full bg-emerald-100 px-2.5 py-0.5 text-emerald-800">
                            <CheckCircle2 className="h-3.5 w-3.5" />
                            DOI Terverifikasi
                          </span>
                        )}
                      </div>
                      <button
                        type="button"
                        onClick={() => onDeleteReference(ref.id)}
                        className="flex h-8 w-8 cursor-pointer items-center justify-center rounded-full text-[#3C5E58] hover:bg-red-500/15 hover:text-red-700"
                        title="Hapus Referensi"
                      >
                        <Trash2 className="h-4 w-4" />
                      </button>
                    </div>

                    <p className="text-sm leading-relaxed text-[#0E2D29]">
                      {formattedEntry}
                    </p>
                    <p className="text-xs text-[#3C5E58]">
                      Format sitasi: <strong>{citationTag}</strong>
                    </p>

                    <div className="flex flex-wrap justify-end gap-2">
                      <button
                        type="button"
                        onClick={() => handleCopyText(citationTag, "Sitasi")}
                        className="flex h-8 cursor-pointer items-center gap-1 rounded-full border border-[#0D2E2A]/20 bg-white/80 px-3 text-xs font-semibold text-[#0E2D29] hover:bg-white"
                      >
                        <Copy className="h-3 w-3" />
                        Salin Sitasi
                      </button>
                      <button
                        type="button"
                        onClick={() =>
                          handleCopyText(formattedEntry, "Entri Pustaka")
                        }
                        className="flex h-8 cursor-pointer items-center gap-1 rounded-full bg-[#0D2E2A] px-3 text-xs font-bold text-white hover:bg-[#143E39]"
                      >
                        <Copy className="h-3 w-3" />
                        Salin Pustaka
                      </button>
                    </div>
                  </article>
                );
              })}
            </div>
          )}
        </div>
      )}

      {showManualModal && (
        <ManualReferenceModal
          onClose={() => setShowManualModal(false)}
          onSave={(item) => {
            if (!doc) {
              onNotify("Pilih atau buat naskah terlebih dahulu.");
              return;
            }
            onAddReference(item);
            setShowManualModal(false);
            onNotify("Referensi manual ditambahkan.");
          }}
        />
      )}
    </div>
  );
};

const ManualReferenceModal: React.FC<{
  onClose: () => void;
  onSave: (
    item: Omit<
      ReferenceItem,
      "id" | "userId" | "docId" | "createdAt" | "updatedAt"
    >
  ) => void;
}> = ({ onClose, onSave }) => {
  const [title, setTitle] = useState("");
  const [authors, setAuthors] = useState("");
  const [year, setYear] = useState("2025");
  const [journalName, setJournalName] = useState("");
  const [publisherCity, setPublisherCity] = useState("");
  const [volume, setVolume] = useState("");
  const [issue, setIssue] = useState("");
  const [pages, setPages] = useState("");
  const [doi, setDoi] = useState("");
  const [doiVerified, setDoiVerified] = useState(false);
  const [verifying, setVerifying] = useState(false);
  const [directQuote, setDirectQuote] = useState("");
  const [quotePageNote, setQuotePageNote] = useState("");

  const handleVerifyDoi = async () => {
    if (!doi.trim()) return;
    setVerifying(true);
    try {
      const ok = await verifyDoiActiveApi(doi);
      setDoiVerified(ok);
    } finally {
      setVerifying(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/65 p-4 backdrop-blur-sm">
      <div className="frosted-light-card max-h-[90vh] w-full max-w-lg overflow-y-auto p-6">
        <div className="flex items-center justify-between">
          <h2 className="text-lg font-bold text-[#0E2D29]">
            Tambah Referensi Manual
          </h2>
          <button
            type="button"
            onClick={onClose}
            className="flex h-8 w-8 items-center justify-center rounded-full text-[#3C5E58] hover:bg-black/5"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        <div className="mt-4 space-y-3">
          <RefInput label="Judul Artikel / Buku *" value={title} onChange={setTitle} />
          <RefInput label="Nama Penulis *" value={authors} onChange={setAuthors} />
          <div className="grid grid-cols-2 gap-2.5">
            <RefInput label="Tahun" value={year} onChange={setYear} />
            <RefInput
              label="Kota Terbit"
              value={publisherCity}
              onChange={setPublisherCity}
            />
          </div>
          <RefInput
            label="Nama Jurnal / Penerbit"
            value={journalName}
            onChange={setJournalName}
          />
          <div className="grid grid-cols-3 gap-2">
            <RefInput label="Volume" value={volume} onChange={setVolume} />
            <RefInput label="Nomor/Issue" value={issue} onChange={setIssue} />
            <RefInput label="Halaman" value={pages} onChange={setPages} />
          </div>

          <div>
            <label className="mb-1 block text-xs font-semibold text-[#3C5E58]">
              DOI (Opsional)
            </label>
            <div className="flex gap-2">
              <input
                type="text"
                value={doi}
                onChange={(e) => {
                  setDoi(e.target.value);
                  setDoiVerified(false);
                }}
                placeholder="10.xxxx/..."
                className="h-10 flex-1 rounded-xl border border-[#3C5E58]/30 bg-white/85 px-3 text-sm text-[#0E2D29] focus:border-[#0D2E2A] focus:outline-none"
              />
              <button
                type="button"
                disabled={verifying || !doi.trim()}
                onClick={handleVerifyDoi}
                className="h-10 cursor-pointer rounded-xl bg-[#0D2E2A] px-3 text-xs font-bold text-white disabled:opacity-50"
              >
                {verifying ? "Cek..." : doiVerified ? "Aktif" : "Cek DOI"}
              </button>
            </div>
          </div>

          <RefInput
            label="Kutipan Langsung (Opsional)"
            value={directQuote}
            onChange={setDirectQuote}
          />
          <RefInput
            label="Catatan Halaman Kutipan"
            value={quotePageNote}
            onChange={setQuotePageNote}
          />
        </div>

        <div className="mt-5 flex justify-end gap-2">
          <button
            type="button"
            onClick={onClose}
            className="h-10 cursor-pointer rounded-full px-4 text-sm font-semibold text-[#3C5E58] hover:bg-black/5"
          >
            Batal
          </button>
          <button
            type="button"
            onClick={() => {
              if (!title.trim()) return;
              onSave({
                title: title.trim(),
                authors: authors.trim() || "Penulis Tidak Tercantum",
                year: year.trim() || "2025",
                journalName: journalName.trim(),
                publisherCity: publisherCity.trim() || "Tidak tercantum",
                volume: volume.trim(),
                issue: issue.trim(),
                pages: pages.trim() || "Belum tersedia",
                doi: doi.trim(),
                doiVerified,
                sourceDb: "Manual",
                directQuote: directQuote.trim(),
                quotePageNote: quotePageNote.trim() || "Belum tersedia",
              });
            }}
            className="h-10 cursor-pointer rounded-full bg-[#0D2E2A] px-5 text-sm font-bold text-white hover:bg-[#143E39]"
          >
            Simpan Referensi
          </button>
        </div>
      </div>
    </div>
  );
};

const RefInput: React.FC<{
  label: string;
  value: string;
  onChange: (v: string) => void;
}> = ({ label, value, onChange }) => (
  <div>
    <label className="mb-1 block text-xs font-semibold text-[#3C5E58]">
      {label}
    </label>
    <input
      type="text"
      value={value}
      onChange={(e) => onChange(e.target.value)}
      className="h-10 w-full rounded-xl border border-[#3C5E58]/30 bg-white/85 px-3 text-sm text-[#0E2D29] focus:border-[#0D2E2A] focus:outline-none"
    />
  </div>
);
