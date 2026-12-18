import React, { useRef, useState } from "react";
import {
  ArrowLeft,
  CheckCircle2,
  FileSpreadsheet,
  Image as ImageIcon,
  Sparkles,
  Trash2,
  Upload,
} from "lucide-react";
import {
  AcademicDocument,
  CAMPUS_TEMPLATES,
  CITATION_MODE_LABELS,
  CITATION_STYLE_LABELS,
  CampusTemplateKey,
  CitationMode,
  CitationStyle,
  DOCUMENT_TYPE_META,
  DocumentType,
  LOGO_POSITION_LABELS,
  LogoPosition,
  UserProfile,
} from "../types/academic";
import {
  importTemplateFile,
  readCoverPayload,
  resizeImageToDataUrl,
} from "../lib/fileImport";
import { extractCoverMetadataApi } from "../lib/api";
import { saveStoredTemplateBase64 } from "../lib/storage";

interface DocumentSetupScreenProps {
  initialDocType: DocumentType;
  existingDoc: AcademicDocument | null;
  profile: UserProfile | null;
  onCancel: () => void;
  onSubmit: (
    payload: Omit<
      AcademicDocument,
      | "id"
      | "userId"
      | "wordCount"
      | "targetWords"
      | "sectionCount"
      | "completedSections"
      | "status"
      | "createdAt"
      | "updatedAt"
    >,
    existingDocId?: string
  ) => void;
  onNotify: (msg: string) => void;
}

export const DocumentSetupScreen: React.FC<DocumentSetupScreenProps> = ({
  initialDocType,
  existingDoc,
  profile,
  onCancel,
  onSubmit,
  onNotify,
}) => {
  const [docType, setDocType] = useState<DocumentType>(
    existingDoc?.docType ?? initialDocType
  );
  const [title, setTitle] = useState(existingDoc?.title ?? "");
  const [subtitle, setSubtitle] = useState(existingDoc?.subtitle ?? "");
  const [courseName, setCourseName] = useState(existingDoc?.courseName ?? "");
  const [authorName, setAuthorName] = useState(
    existingDoc?.authorName ?? profile?.displayName ?? ""
  );
  const [nim, setNim] = useState(existingDoc?.nim ?? profile?.nim ?? "");
  const [lecturerName, setLecturerName] = useState(
    existingDoc?.lecturerName ?? ""
  );
  const [studyProgram, setStudyProgram] = useState(
    existingDoc?.studyProgram ?? profile?.studyProgram ?? ""
  );
  const [faculty, setFaculty] = useState(existingDoc?.faculty ?? "");
  const [campusName, setCampusName] = useState(
    existingDoc?.campusName ?? profile?.university ?? ""
  );
  const [year, setYear] = useState(existingDoc?.year ?? "2026");

  const [campusTemplate, setCampusTemplate] = useState<CampusTemplateKey>(
    existingDoc?.campusTemplate ??
      (initialDocType === "MAKALAH" ? "STANDAR_MAKALAH" : "SN_DIKTI")
  );
  const [citationStyle, setCitationStyle] = useState<CitationStyle>(
    existingDoc?.citationStyle ?? "APA7"
  );
  const [citationMode, setCitationMode] = useState<CitationMode>(
    existingDoc?.citationMode ?? "IN_TEXT"
  );
  const [journalColumns, setJournalColumns] = useState<number>(
    existingDoc?.journalColumns ?? 1
  );
  const [logoDataUrl, setLogoDataUrl] = useState<string | null>(
    existingDoc?.logoDataUrl ?? null
  );
  const [logoPosition, setLogoPosition] = useState<LogoPosition>(
    existingDoc?.logoPosition ?? "BELOW_TITLE"
  );
  const [logoSizeCm, setLogoSizeCm] = useState<number>(
    existingDoc?.logoSizeCm ?? 3.2
  );
  const [fontName, setFontName] = useState(
    existingDoc?.fontName ?? "Times New Roman"
  );
  const [fontSizePt, setFontSizePt] = useState(existingDoc?.fontSizePt ?? 12);
  const [lineSpacing, setLineSpacing] = useState(
    existingDoc?.lineSpacing ?? 1.5
  );
  const [marginTop, setMarginTop] = useState(existingDoc?.marginTopCm ?? 4.0);
  const [marginLeft, setMarginLeft] = useState(existingDoc?.marginLeftCm ?? 3.0);
  const [marginRight, setMarginRight] = useState(
    existingDoc?.marginRightCm ?? 3.0
  );
  const [marginBottom, setMarginBottom] = useState(
    existingDoc?.marginBottomCm ?? 3.0
  );
  const [templateAttached, setTemplateAttached] = useState(
    existingDoc?.customTemplateAttached ?? false
  );
  const [templateName, setTemplateName] = useState<string | null>(
    existingDoc?.customTemplateName ?? null
  );
  const [extractingCover, setExtractingCover] = useState(false);

  const coverInputRef = useRef<HTMLInputElement>(null);
  const logoInputRef = useRef<HTMLInputElement>(null);
  const templateInputRef = useRef<HTMLInputElement>(null);

  const handleCoverUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    e.target.value = "";
    if (!file) return;
    setExtractingCover(true);
    try {
      const payload = await readCoverPayload(file);
      const extracted = await extractCoverMetadataApi(payload);
      if (extracted.title) setTitle(extracted.title);
      if (extracted.courseName) setCourseName(extracted.courseName);
      if (extracted.authorName) setAuthorName(extracted.authorName);
      if (extracted.nim) setNim(extracted.nim);
      if (extracted.lecturerName) setLecturerName(extracted.lecturerName);
      if (extracted.studyProgram) setStudyProgram(extracted.studyProgram);
      if (extracted.faculty) setFaculty(extracted.faculty);
      if (extracted.campusName) setCampusName(extracted.campusName);
      if (extracted.year) setYear(extracted.year);
      onNotify("Identitas cover berhasil diekstrak oleh AI.");
    } catch (err) {
      onNotify(
        err instanceof Error ? err.message : "Gagal mengekstrak cover."
      );
    } finally {
      setExtractingCover(false);
    }
  };

  const handleLogoUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    e.target.value = "";
    if (!file) return;
    try {
      const dataUrl = await resizeImageToDataUrl(file, 600, "image/png", 0.95);
      setLogoDataUrl(dataUrl);
      onNotify("Logo kampus berhasil disimpan.");
    } catch (err) {
      onNotify(err instanceof Error ? err.message : "Gagal memuat logo.");
    }
  };

  const handleTemplateUpload = async (
    e: React.ChangeEvent<HTMLInputElement>
  ) => {
    const file = e.target.files?.[0];
    e.target.value = "";
    if (!file) return;
    try {
      const result = await importTemplateFile(file);
      if (result.templateBase64) {
        saveStoredTemplateBase64(existingDoc?.id ?? "draft", result.templateBase64);
      }
      setFontName(result.style.fontName);
      setFontSizePt(result.style.fontSizePt);
      setLineSpacing(result.style.lineSpacing);
      setJournalColumns(result.style.journalColumns);
      setMarginTop(result.style.marginTopCm);
      setMarginLeft(result.style.marginLeftCm);
      setMarginRight(result.style.marginRightCm);
      setMarginBottom(result.style.marginBottomCm);
      setCampusTemplate("CUSTOM_TEMPLATE");
      setTemplateAttached(true);
      setTemplateName(result.fileName);
      onNotify(
        `Template ${result.fileName} terpasang (${result.style.journalColumns} kolom).`
      );
    } catch (err) {
      onNotify(
        err instanceof Error ? err.message : "Gagal membaca file template."
      );
    }
  };

  const handleCampusSelect = (key: CampusTemplateKey) => {
    setCampusTemplate(key);
    const spec = CAMPUS_TEMPLATES[key];
    setFontName(spec.fontName);
    setFontSizePt(spec.fontSizePt);
    setLineSpacing(spec.lineSpacing);
    setMarginTop(spec.topCm);
    setMarginLeft(spec.leftCm);
    setMarginRight(spec.rightCm);
    setMarginBottom(spec.bottomCm);
  };

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!title.trim()) {
      onNotify("Judul naskah wajib diisi terlebih dahulu.");
      return;
    }
    onSubmit(
      {
        docType,
        title: title.trim(),
        subtitle: subtitle.trim(),
        courseName: courseName.trim(),
        authorName: authorName.trim(),
        nim: nim.trim(),
        lecturerName: lecturerName.trim(),
        studyProgram: studyProgram.trim(),
        faculty: faculty.trim(),
        campusName: campusName.trim(),
        year: year.trim() || "2026",
        campusTemplate,
        citationStyle,
        citationMode,
        logoPosition,
        logoSizeCm,
        journalColumns,
        fontName,
        fontSizePt,
        lineSpacing,
        marginTopCm: marginTop,
        marginLeftCm: marginLeft,
        marginRightCm: marginRight,
        marginBottomCm: marginBottom,
        customTemplateAttached: templateAttached,
        customTemplateName: templateName,
        logoDataUrl,
      },
      existingDoc?.id
    );
  };

  return (
    <form
      onSubmit={handleSubmit}
      className="mx-auto w-full max-w-[820px] space-y-4 px-4 pb-28 pt-3 md:pb-12"
    >
      {/* Top Bar */}
      <div className="flex items-center gap-3">
        <button
          type="button"
          onClick={onCancel}
          className="flex h-11 w-11 shrink-0 cursor-pointer items-center justify-center rounded-full bg-white/10 text-[#F0F7F5] transition-colors hover:bg-white/20"
          aria-label="Kembali"
        >
          <ArrowLeft className="h-5 w-5" />
        </button>
        <div className="min-w-0">
          <h1 className="font-display text-xl font-bold text-[#F0F7F5] sm:text-2xl">
            {existingDoc
              ? "Pengaturan Naskah"
              : `Buat ${DOCUMENT_TYPE_META[docType].label}`}
          </h1>
          <p className="text-xs text-[#B7D1CB]">
            {DOCUMENT_TYPE_META[docType].shortDesc}
          </p>
        </div>
      </div>

      {/* Document Type Switcher (only when creating new) */}
      {!existingDoc && (
        <div className="flex flex-wrap gap-2">
          {(["MAKALAH", "JURNAL", "SKRIPSI"] as DocumentType[]).map((type) => (
            <button
              key={type}
              type="button"
              onClick={() => {
                setDocType(type);
                if (type === "MAKALAH") handleCampusSelect("STANDAR_MAKALAH");
                if (type === "SKRIPSI") handleCampusSelect("SN_DIKTI");
              }}
              className={`h-10 cursor-pointer rounded-full px-4 text-xs font-semibold transition-colors ${
                docType === type
                  ? "bg-[#6EE7B7] text-[#0E2D29]"
                  : "bg-white/15 text-[#F0F7F5] hover:bg-white/25"
              }`}
            >
              {DOCUMENT_TYPE_META[type].label}
            </button>
          ))}
        </div>
      )}

      {/* Hidden File Inputs */}
      <input
        ref={coverInputRef}
        type="file"
        accept=".docx,.pdf,.txt,.png,.jpg,.jpeg,.webp"
        onChange={handleCoverUpload}
        className="hidden"
      />
      <input
        ref={logoInputRef}
        type="file"
        accept="image/png,image/jpeg,image/webp"
        onChange={handleLogoUpload}
        className="hidden"
      />
      <input
        ref={templateInputRef}
        type="file"
        accept=".docx,.txt"
        onChange={handleTemplateUpload}
        className="hidden"
      />

      {/* Card 1: Impor & Ekstraksi AI */}
      <section className="frosted-light-card space-y-3.5 p-5">
        <div>
          <h2 className="text-base font-bold text-[#0E2D29]">
            Impor &amp; Ekstraksi AI
          </h2>
          <p className="mt-0.5 text-xs text-[#3C5E58]">
            Unggah contoh cover (.docx/.pdf/.txt/gambar), logo kampus, atau
            template Word (.docx).
          </p>
        </div>

        <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-2">
          <button
            type="button"
            disabled={extractingCover}
            onClick={() => coverInputRef.current?.click()}
            className="flex h-11 cursor-pointer items-center justify-center gap-2 rounded-xl border border-[#3C5E58]/30 bg-white/80 px-4 text-sm font-semibold text-[#0E2D29] transition-colors hover:bg-white disabled:opacity-60"
          >
            {extractingCover ? (
              <>
                <Sparkles className="h-4 w-4 animate-pulse text-[#0D2E2A]" />
                <span>Mengekstrak Cover...</span>
              </>
            ) : (
              <>
                <Upload className="h-4 w-4 text-[#0D2E2A]" />
                <span>Unggah Cover</span>
              </>
            )}
          </button>

          <button
            type="button"
            onClick={() => logoInputRef.current?.click()}
            className="flex h-11 cursor-pointer items-center justify-center gap-2 rounded-xl border border-[#3C5E58]/30 bg-white/80 px-4 text-sm font-semibold text-[#0E2D29] transition-colors hover:bg-white"
          >
            <ImageIcon className="h-4 w-4 text-[#0D2E2A]" />
            <span>{logoDataUrl ? "Ganti Logo Kampus" : "Logo Kampus"}</span>
          </button>
        </div>

        <button
          type="button"
          onClick={() => templateInputRef.current?.click()}
          className="flex h-11 w-full cursor-pointer items-center justify-center gap-2 rounded-xl border border-[#3C5E58]/30 bg-white/80 px-4 text-sm font-semibold text-[#0E2D29] transition-colors hover:bg-white"
        >
          <FileSpreadsheet className="h-4 w-4 text-[#0D2E2A]" />
          <span className="truncate">
            {templateAttached
              ? `Template Terpasang: ${templateName || "Template Kustom"}`
              : "Unggah Template Word (.docx) — Struktur Dipertahankan"}
          </span>
        </button>

        {/* Logo Controls */}
        {logoDataUrl && (
          <div className="space-y-3 rounded-2xl border border-[#0D2E2A]/15 bg-white/75 p-4">
            <div className="flex items-center justify-between gap-3">
              <div className="flex items-center gap-3">
                <img
                  src={logoDataUrl}
                  alt="Preview Logo Kampus"
                  className="h-12 w-12 rounded-lg border border-black/10 bg-white object-contain p-1"
                />
                <div>
                  <p className="text-xs font-bold text-[#0E2D29]">
                    Logo Kampus Aktif
                  </p>
                  <p className="text-xs text-[#3C5E58] tabular-nums">
                    Ukuran cetak: {logoSizeCm.toFixed(1)} cm
                  </p>
                </div>
              </div>
              <button
                type="button"
                onClick={() => setLogoDataUrl(null)}
                className="flex h-9 items-center gap-1 rounded-full px-3 text-xs font-semibold text-red-700 hover:bg-red-500/10"
              >
                <Trash2 className="h-3.5 w-3.5" />
                Hapus
              </button>
            </div>

            <div>
              <p className="mb-1.5 text-xs font-bold text-[#0E2D29]">
                Posisi Logo Cover
              </p>
              <div className="flex flex-wrap gap-2">
                {(
                  ["ABOVE_TITLE", "BELOW_TITLE", "BELOW_AUTHOR"] as LogoPosition[]
                ).map((pos) => (
                  <button
                    key={pos}
                    type="button"
                    onClick={() => setLogoPosition(pos)}
                    className={`h-9 cursor-pointer rounded-full px-3.5 text-xs font-semibold transition-colors ${
                      logoPosition === pos
                        ? "bg-[#0D2E2A] text-white"
                        : "bg-[#E8F0ED] text-[#3C5E58] hover:bg-[#d7e5e0]"
                    }`}
                  >
                    {LOGO_POSITION_LABELS[pos]}
                  </button>
                ))}
              </div>
            </div>

            <div>
              <div className="mb-1 flex items-center justify-between text-xs font-semibold text-[#0E2D29]">
                <span>Ukuran Logo Cover</span>
                <span className="tabular-nums">{logoSizeCm.toFixed(1)} cm</span>
              </div>
              <input
                type="range"
                min={1.8}
                max={5.0}
                step={0.2}
                value={logoSizeCm}
                onChange={(e) => setLogoSizeCm(Number(e.target.value))}
                className="w-full accent-[#0D2E2A]"
              />
            </div>
          </div>
        )}
      </section>

      {/* Card 2: Identitas Naskah Akademik */}
      <section className="frosted-light-card space-y-3 p-5">
        <h2 className="text-base font-bold text-[#0E2D29]">
          Identitas Naskah Akademik
        </h2>
        <SetupField
          label="Judul Naskah *"
          value={title}
          onChange={setTitle}
          placeholder="Contoh: Analisis Pengaruh Digitalisasi Terhadap Produktivitas UMKM"
          multiline
        />
        <SetupField
          label="Subjudul (Opsional)"
          value={subtitle}
          onChange={setSubtitle}
          placeholder="Studi kasus atau subtema naskah"
        />
        {(docType === "MAKALAH" || courseName.length > 0) && (
          <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
            <SetupField
              label="Mata Kuliah"
              value={courseName}
              onChange={setCourseName}
              placeholder="Contoh: Metodologi Penelitian"
            />
            <SetupField
              label="Dosen Pengampu"
              value={lecturerName}
              onChange={setLecturerName}
              placeholder="Nama lengkap & gelar dosen"
            />
          </div>
        )}
        <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
          <SetupField
            label="Nama Penulis / Mahasiswa"
            value={authorName}
            onChange={setAuthorName}
          />
          <SetupField label="NIM / NPM" value={nim} onChange={setNim} />
        </div>
        <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
          <SetupField
            label="Program Studi"
            value={studyProgram}
            onChange={setStudyProgram}
          />
          <SetupField
            label="Fakultas"
            value={faculty}
            onChange={setFaculty}
          />
        </div>
        <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
          <div className="sm:col-span-2">
            <SetupField
              label="Universitas / Kampus"
              value={campusName}
              onChange={setCampusName}
            />
          </div>
          <SetupField label="Tahun" value={year} onChange={setYear} />
        </div>
      </section>

      {/* Card 3: Format Pedoman & Gaya Sitasi */}
      <section className="frosted-light-card space-y-4 p-5">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <h2 className="text-base font-bold text-[#0E2D29]">
            Format Pedoman &amp; Gaya Sitasi
          </h2>
          <span className="rounded-full bg-[#0D2E2A]/10 px-3 py-1 text-xs font-semibold text-[#0E2D2A] tabular-nums">
            {fontName} {fontSizePt}pt · Spasi {lineSpacing} · Margin {marginTop}-
            {marginLeft}-{marginRight}-{marginBottom} cm
          </span>
        </div>

        {docType === "SKRIPSI" && (
          <div>
            <p className="mb-1.5 text-xs font-bold text-[#0E2D29]">
              Pedoman Kampus
            </p>
            <div className="flex flex-wrap gap-2">
              {(Object.keys(CAMPUS_TEMPLATES) as CampusTemplateKey[]).map(
                (key) => (
                  <button
                    key={key}
                    type="button"
                    onClick={() => handleCampusSelect(key)}
                    className={`h-9 cursor-pointer rounded-full px-3.5 text-xs font-semibold transition-colors ${
                      campusTemplate === key
                        ? "bg-[#0D2E2A] text-white"
                        : "bg-white/80 text-[#3C5E58] hover:bg-white"
                    }`}
                  >
                    {CAMPUS_TEMPLATES[key].label}
                  </button>
                )
              )}
            </div>
          </div>
        )}

        {docType === "JURNAL" && (
          <div>
            <p className="mb-1.5 text-xs font-bold text-[#0E2D29]">
              Tata Letak Kolom Jurnal
            </p>
            <div className="flex gap-2">
              {[1, 2].map((cols) => (
                <button
                  key={cols}
                  type="button"
                  onClick={() => setJournalColumns(cols)}
                  className={`h-9 cursor-pointer rounded-full px-4 text-xs font-semibold transition-colors ${
                    journalColumns === cols
                      ? "bg-[#0D2E2A] text-white"
                      : "bg-white/80 text-[#3C5E58] hover:bg-white"
                  }`}
                >
                  {cols} Kolom
                </button>
              ))}
            </div>
          </div>
        )}

        <div>
          <p className="mb-1.5 text-xs font-bold text-[#0E2D29]">Gaya Sitasi</p>
          <div className="flex flex-wrap gap-2">
            {(Object.keys(CITATION_STYLE_LABELS) as CitationStyle[]).map(
              (style) => (
                <button
                  key={style}
                  type="button"
                  onClick={() => setCitationStyle(style)}
                  className={`h-9 cursor-pointer rounded-full px-4 text-xs font-semibold transition-colors ${
                    citationStyle === style
                      ? "bg-[#0D2E2A] text-white"
                      : "bg-white/80 text-[#3C5E58] hover:bg-white"
                  }`}
                >
                  {CITATION_STYLE_LABELS[style]}
                </button>
              )
            )}
          </div>
        </div>

        <div>
          <p className="mb-1.5 text-xs font-bold text-[#0E2D29]">Mode Sitasi</p>
          <div className="flex flex-wrap gap-2">
            {(Object.keys(CITATION_MODE_LABELS) as CitationMode[]).map(
              (mode) => (
                <button
                  key={mode}
                  type="button"
                  onClick={() => setCitationMode(mode)}
                  className={`h-9 cursor-pointer rounded-full px-4 text-xs font-semibold transition-colors ${
                    citationMode === mode
                      ? "bg-[#0D2E2A] text-white"
                      : "bg-white/80 text-[#3C5E58] hover:bg-white"
                  }`}
                >
                  {CITATION_MODE_LABELS[mode]}
                </button>
              )
            )}
          </div>
        </div>
      </section>

      {/* Submit Bar */}
      <div className="flex items-center justify-end gap-3 pt-1">
        <button
          type="button"
          onClick={onCancel}
          className="h-12 cursor-pointer rounded-full border border-white/25 px-6 text-sm font-semibold text-[#F0F7F5] hover:bg-white/10"
        >
          Batal
        </button>
        <button
          type="submit"
          className="flex h-12 cursor-pointer items-center gap-2 rounded-full bg-[#6EE7B7] px-7 text-sm font-bold text-[#0E2D29] shadow-lg transition-colors hover:bg-[#82eec3]"
        >
          <CheckCircle2 className="h-4 w-4" />
          <span>
            {existingDoc
              ? "Simpan Perubahan"
              : "Buat Dokumen & Mulai Menulis"}
          </span>
        </button>
      </div>
    </form>
  );
};

const SetupField: React.FC<{
  label: string;
  value: string;
  onChange: (val: string) => void;
  placeholder?: string;
  multiline?: boolean;
}> = ({ label, value, onChange, placeholder, multiline }) => (
  <div>
    <label className="mb-1 block text-xs font-semibold text-[#3C5E58]">
      {label}
    </label>
    {multiline ? (
      <textarea
        rows={2}
        value={value}
        onChange={(e) => onChange(e.target.value)}
        placeholder={placeholder}
        className="w-full resize-y rounded-xl border border-[#3C5E58]/30 bg-white/85 px-3 py-2.5 text-sm text-[#0E2D29] placeholder:text-[#3C5E58]/60 focus:border-[#0D2E2A] focus:outline-none"
      />
    ) : (
      <input
        type="text"
        value={value}
        onChange={(e) => onChange(e.target.value)}
        placeholder={placeholder}
        className="h-11 w-full rounded-xl border border-[#3C5E58]/30 bg-white/85 px-3 text-sm text-[#0E2D29] placeholder:text-[#3C5E58]/60 focus:border-[#0D2E2A] focus:outline-none"
      />
    )}
  </div>
);
