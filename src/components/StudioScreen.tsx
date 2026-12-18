import React, { useState } from "react";
import {
  Copy,
  Download,
  GitFork,
  Loader2,
  Save,
  Sparkles,
  Trash2,
  Wand2,
} from "lucide-react";
import {
  AcademicDocument,
  AiTaskState,
  DIAGRAM_TYPE_LABELS,
  DiagramItem,
  DiagramType,
  LayeredDiagramSpec,
} from "../types/academic";
import { generateDiagramApi, streamParaphraseApi } from "../lib/api";
import { safeFileName, triggerBlobDownload } from "../lib/exporters";

interface StudioScreenProps {
  doc: AcademicDocument | null;
  diagrams: DiagramItem[];
  onSaveDiagram: (
    item: Omit<
      DiagramItem,
      "id" | "userId" | "docId" | "createdAt" | "updatedAt"
    >
  ) => DiagramItem;
  onDeleteDiagram: (diagramId: string) => void;
  onNotify: (msg: string) => void;
}

const PARAPHRASE_MODES = [
  "Parafrase Ketat EYD V",
  "Ringkas & Padat",
  "Akademik Formal",
  "Perluas Argumen",
];

function svgToDataUrl(svg: string): string {
  return `data:image/svg+xml;charset=utf-8,${encodeURIComponent(svg)}`;
}

export const StudioScreen: React.FC<StudioScreenProps> = ({
  doc,
  diagrams,
  onSaveDiagram,
  onDeleteDiagram,
  onNotify,
}) => {
  const [tab, setTab] = useState<0 | 1>(0);

  // Diagram state
  const [topic, setTopic] = useState(doc?.title ?? "");
  const [diagramType, setDiagramType] =
    useState<DiagramType>("KERANGKA_PEMIKIRAN");
  const [generatingDiagram, setGeneratingDiagram] = useState(false);
  const [diagramSpec, setDiagramSpec] = useState<LayeredDiagramSpec | null>(
    null
  );

  // Paraphrase state
  const [paraMode, setParaMode] = useState(PARAPHRASE_MODES[0]);
  const [originalText, setOriginalText] = useState("");
  const [paraState, setParaState] = useState<AiTaskState>({ status: "idle" });

  const handleGenerateDiagram = async () => {
    const clean = topic.trim() || doc?.title?.trim() || "";
    if (!clean) {
      onNotify("Masukkan topik atau judul untuk membuat diagram.");
      return;
    }
    setGeneratingDiagram(true);
    try {
      const spec = await generateDiagramApi(clean, diagramType);
      setDiagramSpec(spec);
      onNotify("Diagram berlapis siap ditinjau.");
    } catch (err) {
      onNotify(
        err instanceof Error ? err.message : "Gagal membuat diagram SVG."
      );
    } finally {
      setGeneratingDiagram(false);
    }
  };

  const handleSaveCurrentDiagram = () => {
    if (!doc) {
      onNotify("Pilih atau buat naskah terlebih dahulu.");
      return;
    }
    if (!diagramSpec) return;
    onSaveDiagram({
      title: diagramSpec.title,
      diagramType,
      svgContent: diagramSpec.svgContent,
      nodesCount: diagramSpec.nodes.length,
    });
    onNotify("Diagram disimpan ke naskah aktif.");
  };

  const handleCopySvg = async (svg: string) => {
    try {
      await navigator.clipboard.writeText(svg);
      onNotify("Kode SVG disalin ke papan klip.");
    } catch {
      onNotify("Gagal menyalin SVG.");
    }
  };

  const handleDownloadSvg = (svg: string, title: string) => {
    const blob = new Blob([svg], { type: "image/svg+xml;charset=utf-8" });
    triggerBlobDownload(blob, `${safeFileName(title, "diagram")}.svg`);
    onNotify("File .svg diunduh.");
  };

  const handleParaphrase = async () => {
    if (!originalText.trim()) {
      onNotify("Masukkan paragraf sumber terlebih dahulu.");
      return;
    }
    setParaState({
      status: "loading",
      statusLabel: "Memparafrasekan teks sesuai EYD V...",
    });
    try {
      const finalResult = await streamParaphraseApi(
        originalText,
        paraMode,
        (partial) => {
          setParaState({
            status: "streaming",
            statusLabel: "Menyusun ulang kalimat...",
            text: partial,
          });
        }
      );
      setParaState({ status: "success", text: finalResult });
    } catch (err) {
      setParaState({
        status: "error",
        message: err instanceof Error ? err.message : "Parafrase gagal.",
      });
    }
  };

  return (
    <div className="mx-auto w-full max-w-[920px] space-y-4 px-4 pb-28 pt-3 md:pb-12">
      <header>
        <h1 className="font-display text-2xl font-bold text-[#F0F7F5]">
          Studio Diagram &amp; Parafrase EYD V
        </h1>
        <p className="mt-0.5 text-sm text-[#B7D1CB]">
          Rancang diagram kerangka pemikiran SVG dan perhalus sitasi untuk
          menurunkan indeks kemiripan teks.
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
          Studio Diagram Berlapis
        </button>
        <button
          type="button"
          onClick={() => setTab(1)}
          className={`h-10 cursor-pointer rounded-full px-4 text-xs font-semibold transition-colors ${
            tab === 1
              ? "bg-[#6EE7B7] text-[#0E2D29]"
              : "bg-white/15 text-[#F0F7F5] hover:bg-white/25"
          }`}
        >
          Parafrase Anti-Plagiasi
        </button>
      </div>

      {tab === 0 ? (
        <div className="space-y-4">
          <section className="frosted-light-card space-y-3 p-5">
            <div className="flex items-center gap-2">
              <GitFork className="h-5 w-5 text-[#0D2E2A]" />
              <h2 className="text-base font-bold text-[#0E2D29]">
                Generator Diagram Akademik Berlapis (SVG)
              </h2>
            </div>

            <div>
              <label className="mb-1 block text-xs font-semibold text-[#3C5E58]">
                Topik / Variabel Penelitian
              </label>
              <input
                type="text"
                value={topic}
                onChange={(e) => setTopic(e.target.value)}
                placeholder="Contoh: Pengaruh Kualitas Layanan dan Harga Terhadap Kepuasan Pelanggan"
                className="h-11 w-full rounded-xl border border-[#3C5E58]/30 bg-white/90 px-3 text-sm text-[#0E2D29] focus:border-[#0D2E2A] focus:outline-none"
              />
            </div>

            <div className="flex flex-wrap gap-2">
              {(Object.keys(DIAGRAM_TYPE_LABELS) as DiagramType[]).map(
                (type) => (
                  <button
                    key={type}
                    type="button"
                    onClick={() => setDiagramType(type)}
                    className={`h-9 cursor-pointer rounded-full px-3.5 text-xs font-semibold transition-colors ${
                      diagramType === type
                        ? "bg-[#0D2E2A] text-white"
                        : "bg-white/80 text-[#3C5E58] hover:bg-white"
                    }`}
                  >
                    {DIAGRAM_TYPE_LABELS[type]}
                  </button>
                )
              )}
            </div>

            <button
              type="button"
              disabled={generatingDiagram}
              onClick={handleGenerateDiagram}
              className="flex h-11 cursor-pointer items-center justify-center gap-2 rounded-full bg-[#0D2E2A] px-6 text-sm font-bold text-white hover:bg-[#143E39] disabled:opacity-60"
            >
              {generatingDiagram ? (
                <>
                  <Loader2 className="h-4 w-4 animate-spin" />
                  <span>Merancang Diagram...</span>
                </>
              ) : (
                <>
                  <Sparkles className="h-4 w-4" />
                  <span>Buat Diagram SVG</span>
                </>
              )}
            </button>
          </section>

          {diagramSpec && (
            <section className="frosted-light-card space-y-3 p-5">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <h3 className="text-base font-bold text-[#0E2D29]">
                  {diagramSpec.title}
                </h3>
                <span className="text-xs font-semibold text-[#3C5E58] tabular-nums">
                  {diagramSpec.nodes.length} simpul · {diagramSpec.edges.length}{" "}
                  alur
                </span>
              </div>

              <div className="overflow-hidden rounded-2xl border border-[#0D2E2A]/15 bg-white p-3">
                <img
                  src={svgToDataUrl(diagramSpec.svgContent)}
                  alt={diagramSpec.title}
                  className="mx-auto max-h-[420px] w-full object-contain"
                />
              </div>

              <div className="flex flex-wrap justify-end gap-2">
                <button
                  type="button"
                  onClick={() => handleCopySvg(diagramSpec.svgContent)}
                  className="flex h-9 cursor-pointer items-center gap-1.5 rounded-full border border-[#0D2E2A]/25 bg-white px-3.5 text-xs font-semibold text-[#0E2D29]"
                >
                  <Copy className="h-3.5 w-3.5" />
                  Salin SVG
                </button>
                <button
                  type="button"
                  onClick={() =>
                    handleDownloadSvg(diagramSpec.svgContent, diagramSpec.title)
                  }
                  className="flex h-9 cursor-pointer items-center gap-1.5 rounded-full border border-[#0D2E2A]/25 bg-white px-3.5 text-xs font-semibold text-[#0E2D29]"
                >
                  <Download className="h-3.5 w-3.5" />
                  Unduh .svg
                </button>
                <button
                  type="button"
                  onClick={handleSaveCurrentDiagram}
                  className="flex h-9 cursor-pointer items-center gap-1.5 rounded-full bg-[#0D2E2A] px-4 text-xs font-bold text-white"
                >
                  <Save className="h-3.5 w-3.5" />
                  Simpan ke Naskah
                </button>
              </div>
            </section>
          )}

          {diagrams.length > 0 && (
            <section className="space-y-2.5">
              <h3 className="text-sm font-bold text-[#F0F7F5]">
                Diagram Tersimpan di Naskah ({diagrams.length})
              </h3>
              <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                {diagrams.map((d) => (
                  <div
                    key={d.id}
                    className="frosted-light-card space-y-2.5 p-4"
                  >
                    <div className="flex items-start justify-between gap-2">
                      <div>
                        <span className="text-[11px] font-bold text-[#3C5E58]">
                          {DIAGRAM_TYPE_LABELS[d.diagramType]}
                        </span>
                        <h4 className="text-sm font-bold text-[#0E2D29]">
                          {d.title}
                        </h4>
                      </div>
                      <button
                        type="button"
                        onClick={() => onDeleteDiagram(d.id)}
                        className="flex h-8 w-8 cursor-pointer items-center justify-center rounded-full text-[#3C5E58] hover:bg-red-500/15 hover:text-red-700"
                      >
                        <Trash2 className="h-4 w-4" />
                      </button>
                    </div>
                    <img
                      src={svgToDataUrl(d.svgContent)}
                      alt={d.title}
                      className="h-44 w-full rounded-xl border border-black/10 bg-white object-contain p-2"
                    />
                    <div className="flex justify-end gap-2">
                      <button
                        type="button"
                        onClick={() => handleCopySvg(d.svgContent)}
                        className="flex h-8 cursor-pointer items-center gap-1 rounded-full bg-white px-3 text-xs font-semibold text-[#0E2D29]"
                      >
                        <Copy className="h-3 w-3" />
                        Salin SVG
                      </button>
                      <button
                        type="button"
                        onClick={() => handleDownloadSvg(d.svgContent, d.title)}
                        className="flex h-8 cursor-pointer items-center gap-1 rounded-full bg-[#0D2E2A] px-3 text-xs font-bold text-white"
                      >
                        <Download className="h-3 w-3" />
                        Unduh
                      </button>
                    </div>
                  </div>
                ))}
              </div>
            </section>
          )}
        </div>
      ) : (
        <div className="space-y-4">
          <section className="frosted-light-card space-y-3 p-5">
            <h2 className="text-base font-bold text-[#0E2D29]">
              Parafrase Akademik Anti-Plagiasi (EYD V)
            </h2>

            <div className="flex flex-wrap gap-2">
              {PARAPHRASE_MODES.map((m) => (
                <button
                  key={m}
                  type="button"
                  onClick={() => setParaMode(m)}
                  className={`h-9 cursor-pointer rounded-full px-3.5 text-xs font-semibold transition-colors ${
                    paraMode === m
                      ? "bg-[#0D2E2A] text-white"
                      : "bg-white/80 text-[#3C5E58] hover:bg-white"
                  }`}
                >
                  {m}
                </button>
              ))}
            </div>

            <textarea
              rows={6}
              value={originalText}
              onChange={(e) => setOriginalText(e.target.value)}
              placeholder="Tempelkan paragraf yang ingin diparafrasekan tanpa mengubah makna ilmiahnya..."
              className="w-full resize-y rounded-2xl border border-[#3C5E58]/25 bg-white/90 p-3.5 text-sm leading-relaxed text-[#0E2D29] focus:border-[#0D2E2A] focus:outline-none"
            />

            <button
              type="button"
              disabled={
                paraState.status === "loading" ||
                paraState.status === "streaming"
              }
              onClick={handleParaphrase}
              className="flex h-11 cursor-pointer items-center justify-center gap-2 rounded-full bg-[#0D2E2A] px-6 text-sm font-bold text-white hover:bg-[#143E39] disabled:opacity-60"
            >
              {paraState.status === "loading" ||
              paraState.status === "streaming" ? (
                <>
                  <Loader2 className="h-4 w-4 animate-spin" />
                  <span>Memparafrasekan...</span>
                </>
              ) : (
                <>
                  <Wand2 className="h-4 w-4" />
                  <span>Proses Parafrase AI</span>
                </>
              )}
            </button>
          </section>

          {paraState.status !== "idle" && (
            <section className="glass-dark-card space-y-2.5 p-5">
              <div className="flex items-center justify-between">
                <h3 className="text-sm font-bold text-[#6EE7B7]">
                  Hasil Parafrase ({paraMode})
                </h3>
                {(paraState.status === "streaming" ||
                  paraState.status === "success") && (
                  <button
                    type="button"
                    onClick={async () => {
                      await navigator.clipboard.writeText(paraState.text);
                      onNotify("Hasil parafrase disalin.");
                    }}
                    className="flex h-8 cursor-pointer items-center gap-1.5 rounded-full bg-white/15 px-3 text-xs font-semibold text-[#F0F7F5] hover:bg-white/25"
                  >
                    <Copy className="h-3.5 w-3.5" />
                    Salin Hasil
                  </button>
                )}
              </div>

              {paraState.status === "loading" && (
                <p className="flex items-center gap-2 text-xs text-[#B7D1CB]">
                  <Loader2 className="h-4 w-4 animate-spin" />
                  {paraState.statusLabel}
                </p>
              )}

              {(paraState.status === "streaming" ||
                paraState.status === "success") && (
                <p className="whitespace-pre-wrap text-sm leading-relaxed text-[#F0F7F5]">
                  {paraState.text}
                </p>
              )}

              {paraState.status === "error" && (
                <p className="text-xs text-red-300">{paraState.message}</p>
              )}
            </section>
          )}
        </div>
      )}
    </div>
  );
};
