import React, { useMemo, useState } from "react";
import {
  BookOpen,
  BookText,
  Edit3,
  FileText,
  LogOut,
  Plus,
  Trash2,
  User,
} from "lucide-react";
import {
  AcademicDocument,
  DOCUMENT_STATUS_LABELS,
  DOCUMENT_TYPE_META,
  DocumentSection,
  DocumentType,
  UserProfile,
} from "../types/academic";
import {
  ActivityWaveChart,
  CapsuleSearchBar,
  CircularProgressRing,
  WordCountBarChart,
} from "./GlassPrimitives";

interface DashboardScreenProps {
  profile: UserProfile | null;
  documents: AcademicDocument[];
  selectedDocId: string | null;
  sections: DocumentSection[];
  onSelectDocument: (docId: string) => void;
  onOpenEditor: (docId: string) => void;
  onOpenNewDoc: (docType: DocumentType) => void;
  onDeleteDocument: (docId: string) => void;
  onUpdateProfile: (
    name: string,
    university: string,
    studyProgram: string,
    nim: string,
    goal: number
  ) => void;
  onSignOut: () => void;
}

export const DashboardScreen: React.FC<DashboardScreenProps> = ({
  profile,
  documents,
  selectedDocId,
  sections,
  onSelectDocument,
  onOpenEditor,
  onOpenNewDoc,
  onDeleteDocument,
  onUpdateProfile,
  onSignOut,
}) => {
  const [searchQuery, setSearchQuery] = useState("");
  const [filterType, setFilterType] = useState<DocumentType | null>(null);
  const [showProfileModal, setShowProfileModal] = useState(false);

  const filteredDocs = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    return documents.filter((doc) => {
      const matchesType = filterType === null || doc.docType === filterType;
      const matchesQuery =
        !q ||
        doc.title.toLowerCase().includes(q) ||
        doc.campusName.toLowerCase().includes(q) ||
        doc.courseName.toLowerCase().includes(q);
      return matchesType && matchesQuery;
    });
  }, [documents, searchQuery, filterType]);

  const activeDoc =
    documents.find((d) => d.id === selectedDocId) ?? documents[0] ?? null;
  const totalWords = documents.reduce((acc, d) => acc + d.wordCount, 0);
  const completedChapters =
    activeDoc && activeDoc.sectionCount > 0
      ? activeDoc.completedSections / activeDoc.sectionCount
      : 0;
  const progressPct = Math.round(completedChapters * 100);

  const barData = useMemo(() => {
    if (sections.length > 0) {
      return sections.slice(0, 6).map((sec) => ({
        label: sec.sectionTitle.split(" ")[0]?.slice(0, 6) || "Bab",
        value: sec.wordCount,
      }));
    }
    return documents.slice(0, 5).map((d) => ({
      label: DOCUMENT_TYPE_META[d.docType].label.slice(0, 7),
      value: d.wordCount,
    }));
  }, [sections, documents]);

  const wavePoints = useMemo(() => {
    if (sections.length >= 2) {
      return sections.map((s) => s.wordCount + 10);
    }
    return [120, 340, 290, 520, 480, 690, Math.max(100, totalWords)];
  }, [sections, totalWords]);

  return (
    <div className="mx-auto w-full max-w-[900px] space-y-4 px-4 pb-28 pt-3 md:pb-12">
      {/* Header */}
      <header className="flex items-center justify-between gap-4">
        <div className="flex min-w-0 items-center gap-3">
          <div className="h-11 w-11 shrink-0 overflow-hidden rounded-full border border-[#6EE7B7]/70 bg-[#193631]">
            <img
              src="/images/skripsiku-mark.jpg"
              alt="Ikon SkripsiKu"
              className="h-full w-full object-cover"
              onError={(e) => {
                (e.currentTarget as HTMLImageElement).src =
                  "/images/skripsiku-icon.svg";
              }}
            />
          </div>
          <div className="min-w-0">
            <h1 className="font-display text-2xl font-bold leading-tight text-[#F0F7F5]">
              SkripsiKu
            </h1>
            <p className="truncate text-sm text-[#B7D1CB]">
              Halo, {profile?.displayName || "Mahasiswa"} · EYD V
            </p>
          </div>
        </div>

        <div className="flex shrink-0 items-center gap-1.5">
          <button
            type="button"
            onClick={() => setShowProfileModal(true)}
            title="Profil Akademik"
            className="flex h-11 w-11 cursor-pointer items-center justify-center rounded-full text-[#F0F7F5] transition-colors hover:bg-white/10"
          >
            <User className="h-5 w-5" />
          </button>
          <button
            type="button"
            onClick={onSignOut}
            title="Keluar Akun"
            className="flex h-11 w-11 cursor-pointer items-center justify-center rounded-full text-[#6EE7B7] transition-colors hover:bg-white/10"
          >
            <LogOut className="h-5 w-5" />
          </button>
        </div>
      </header>

      {/* Search Bar */}
      <CapsuleSearchBar
        value={searchQuery}
        onChange={setSearchQuery}
        placeholder="Cari judul makalah, jurnal, skripsi, atau kampus..."
      />

      {/* Active Progress Summary */}
      <section className="frosted-light-card p-5">
        <div className="flex items-center justify-between gap-4">
          <div className="min-w-0 flex-1">
            <h2 className="text-base font-bold text-[#0E2D29]">
              Progres Naskah Aktif
            </h2>
            <p className="mt-1 line-clamp-2 text-sm text-[#3C5E58]">
              {activeDoc?.title || "Belum ada naskah dipilih"}
            </p>
            <div className="mt-2.5 flex items-center gap-2 text-xs font-semibold text-[#0E2D29] tabular-nums">
              <span>{documents.length} Naskah</span>
              <span aria-hidden="true">·</span>
              <span>{totalWords} Kata</span>
            </div>
          </div>
          <CircularProgressRing
            progress={completedChapters}
            label={`${progressPct}%`}
            subLabel="Bab Selesai"
          />
        </div>
      </section>

      {/* Analytics Row */}
      <section className="grid grid-cols-1 gap-3 sm:grid-cols-2">
        <div className="glass-dark-card p-4">
          <h3 className="text-sm font-semibold text-[#F0F7F5]">
            Kata per Bagian
          </h3>
          <div className="mt-2.5">
            <WordCountBarChart bars={barData} />
          </div>
        </div>
        <div className="glass-dark-card p-4">
          <h3 className="text-sm font-semibold text-[#F0F7F5]">
            Gelombang Aktivitas
          </h3>
          <div className="mt-2.5">
            <ActivityWaveChart points={wavePoints} />
          </div>
          <p className="mt-1.5 text-xs text-[#B7D1CB] tabular-nums">
            Target: {profile?.dailyWordGoal ?? 500} kata/hari
          </p>
        </div>
      </section>

      {/* Three Separated Document Creation Flows */}
      <section>
        <h2 className="mb-2.5 text-base font-bold text-[#F0F7F5]">
          Buat Dokumen Baru (3 Alur Terpisah)
        </h2>
        <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
          {(
            [
              { type: "MAKALAH" as DocumentType, Icon: FileText },
              { type: "JURNAL" as DocumentType, Icon: BookText },
              { type: "SKRIPSI" as DocumentType, Icon: BookOpen },
            ] as const
          ).map(({ type, Icon }) => {
            const meta = DOCUMENT_TYPE_META[type];
            return (
              <button
                key={type}
                type="button"
                onClick={() => onOpenNewDoc(type)}
                className="frosted-light-card flex cursor-pointer flex-col items-start p-4 text-left transition-transform hover:-translate-y-0.5 active:scale-[0.99]"
              >
                <div className="flex w-full items-center justify-between">
                  <div className="flex h-9 w-9 items-center justify-center rounded-full bg-[#0D2E2A] text-[#6EE7B7]">
                    <Icon className="h-4 w-4" />
                  </div>
                  <Plus className="h-5 w-5 text-[#0D2E2A]" />
                </div>
                <span className="mt-2.5 text-base font-bold text-[#0E2D29]">
                  {meta.label}
                </span>
                <span className="mt-0.5 text-xs text-[#3C5E58]">
                  {meta.cardSubtitle}
                </span>
              </button>
            );
          })}
        </div>
      </section>

      {/* Filter Controls */}
      <div className="flex flex-wrap items-center gap-2">
        <button
          type="button"
          onClick={() => setFilterType(null)}
          className={`h-10 cursor-pointer rounded-full px-4 text-xs font-semibold whitespace-nowrap transition-colors ${
            filterType === null
              ? "bg-[#6EE7B7] text-[#0E2D29]"
              : "bg-white/15 text-[#F0F7F5] hover:bg-white/25"
          }`}
        >
          Semua
        </button>
        {(["MAKALAH", "JURNAL", "SKRIPSI"] as DocumentType[]).map((type) => (
          <button
            key={type}
            type="button"
            onClick={() => setFilterType(type)}
            className={`h-10 cursor-pointer rounded-full px-4 text-xs font-semibold whitespace-nowrap transition-colors ${
              filterType === type
                ? "bg-[#6EE7B7] text-[#0E2D29]"
                : "bg-white/15 text-[#F0F7F5] hover:bg-white/25"
            }`}
          >
            {DOCUMENT_TYPE_META[type].label}
          </button>
        ))}
      </div>

      {/* Document List */}
      {filteredDocs.length === 0 ? (
        <div className="frosted-light-card flex flex-col items-center p-7 text-center">
          <BookOpen className="h-10 w-10 text-[#3C5E58]" />
          <h3 className="mt-2.5 text-base font-bold text-[#0E2D29]">
            Belum Ada Naskah Tersimpan
          </h3>
          <p className="mt-1 max-w-md text-sm text-[#3C5E58]">
            Pilih Makalah, Artikel Jurnal, atau Skripsi di atas untuk mulai
            menyusun dengan AI EYD V dan referensi DOI aktif.
          </p>
        </div>
      ) : (
        <div className="space-y-3">
          {filteredDocs.map((doc) => {
            const isSelected = doc.id === activeDoc?.id;
            return (
              <div
                key={doc.id}
                onClick={() => {
                  onSelectDocument(doc.id);
                  onOpenEditor(doc.id);
                }}
                role="button"
                tabIndex={0}
                onKeyDown={(e) => {
                  if (e.key === "Enter" || e.key === " ") {
                    e.preventDefault();
                    onSelectDocument(doc.id);
                    onOpenEditor(doc.id);
                  }
                }}
                className={`frosted-light-card cursor-pointer p-4 transition-all hover:-translate-y-0.5 ${
                  isSelected ? "ring-2 ring-[#6EE7B7]" : ""
                }`}
              >
                <div className="flex items-center justify-between gap-2">
                  <div className="flex items-center gap-2 text-xs font-semibold text-[#3C5E58]">
                    <span className="text-[#0D2E2A]">
                      {DOCUMENT_TYPE_META[doc.docType].label}
                    </span>
                    <span aria-hidden="true">·</span>
                    <span>{DOCUMENT_STATUS_LABELS[doc.status]}</span>
                  </div>
                  <button
                    type="button"
                    onClick={(e) => {
                      e.stopPropagation();
                      onDeleteDocument(doc.id);
                    }}
                    title="Hapus Naskah"
                    className="flex h-9 w-9 cursor-pointer items-center justify-center rounded-full text-[#3C5E58] transition-colors hover:bg-red-500/15 hover:text-red-700"
                  >
                    <Trash2 className="h-4 w-4" />
                  </button>
                </div>

                <h3 className="mt-1 text-base font-bold text-[#0E2D29]">
                  {doc.title}
                </h3>
                <p className="mt-1 text-xs text-[#3C5E58] tabular-nums">
                  {doc.campusName ? `${doc.campusName} · ` : ""}
                  {doc.completedSections}/{doc.sectionCount} bagian ·{" "}
                  {doc.wordCount} kata
                </p>

                <div className="mt-2.5 flex items-center gap-1.5 text-xs font-bold text-[#0D2E2A]">
                  <Edit3 className="h-3.5 w-3.5" />
                  <span>Buka Editor &amp; Asisten AI</span>
                </div>
              </div>
            );
          })}
        </div>
      )}

      {showProfileModal && (
        <ProfileModal
          profile={profile}
          onClose={() => setShowProfileModal(false)}
          onSave={(n, u, p, nim, g) => {
            onUpdateProfile(n, u, p, nim, g);
            setShowProfileModal(false);
          }}
        />
      )}
    </div>
  );
};

interface ProfileModalProps {
  profile: UserProfile | null;
  onClose: () => void;
  onSave: (
    name: string,
    university: string,
    prodi: string,
    nim: string,
    goal: number
  ) => void;
}

const ProfileModal: React.FC<ProfileModalProps> = ({
  profile,
  onClose,
  onSave,
}) => {
  const [name, setName] = useState(profile?.displayName ?? "");
  const [nim, setNim] = useState(profile?.nim ?? "");
  const [prodi, setProdi] = useState(profile?.studyProgram ?? "");
  const [univ, setUniv] = useState(profile?.university ?? "");
  const [goal, setGoal] = useState(String(profile?.dailyWordGoal ?? 500));

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 p-4 backdrop-blur-sm">
      <div className="frosted-light-card w-full max-w-md p-6">
        <h2 className="text-lg font-bold text-[#0E2D29]">
          Profil Akademik Mahasiswa
        </h2>
        <div className="mt-4 space-y-3">
          <Field label="Nama Lengkap" value={name} onChange={setName} />
          <Field label="NIM / NPM" value={nim} onChange={setNim} />
          <Field label="Program Studi" value={prodi} onChange={setProdi} />
          <Field
            label="Universitas / Kampus"
            value={univ}
            onChange={setUniv}
          />
          <Field
            label="Target Kata Harian"
            value={goal}
            onChange={(v) => setGoal(v.replace(/\D/g, ""))}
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
            onClick={() => onSave(name, univ, prodi, nim, Number(goal) || 500)}
            className="h-10 cursor-pointer rounded-full bg-[#0D2E2A] px-5 text-sm font-bold text-white hover:bg-[#143E39]"
          >
            Simpan
          </button>
        </div>
      </div>
    </div>
  );
};

const Field: React.FC<{
  label: string;
  value: string;
  onChange: (val: string) => void;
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
