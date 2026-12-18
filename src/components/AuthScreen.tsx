import React, { useState } from "react";
import {
  FileText,
  BadgeCheck,
  Sparkles,
  CloudCheck,
  ArrowRight,
} from "lucide-react";

interface AuthScreenProps {
  onSignIn: (displayName: string, email: string) => void;
}

export const AuthScreen: React.FC<AuthScreenProps> = ({ onSignIn }) => {
  const [displayName, setDisplayName] = useState("");
  const [email, setEmail] = useState("");
  const [heroError, setHeroError] = useState(false);
  const [markError, setMarkError] = useState(false);

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    onSignIn(
      displayName.trim() || "Mahasiswa Akademik",
      email.trim() || "mahasiswa@kampus.ac.id"
    );
  };

  return (
    <div className="flex min-h-screen w-full items-center justify-center px-4 py-8">
      <div className="flex w-full max-w-[540px] flex-col items-center">
        <div className="flex h-[84px] w-[84px] items-center justify-center overflow-hidden rounded-full border-2 border-[#6EE7B7]/70 bg-[#193631] shadow-xl">
          {!markError ? (
            <img
              src="/images/skripsiku-mark.jpg"
              alt="Logo SkripsiKu"
              referrerPolicy="no-referrer"
              onError={() => setMarkError(true)}
              className="h-full w-full object-cover"
            />
          ) : (
            <img
              src="/images/skripsiku-icon.svg"
              alt="Logo SkripsiKu"
              className="h-full w-full object-cover"
            />
          )}
        </div>

        <h1 className="font-display mt-3.5 text-center text-3xl font-bold tracking-tight text-[#F0F7F5] sm:text-4xl">
          SkripsiKu
        </h1>
        <p className="mt-1.5 max-w-md text-center text-sm text-[#B7D1CB] sm:text-base">
          Studio Penulisan Skripsi, Makalah &amp; Artikel Jurnal Ilmiah Baku (EYD V)
        </p>

        <div className="glass-dark-card mt-5 w-full p-3">
          {!heroError ? (
            <img
              src="/images/skripsiku-hero.jpg"
              alt="Ilustrasi Ruang Kerja SkripsiKu"
              referrerPolicy="no-referrer"
              onError={() => setHeroError(true)}
              className="h-[175px] w-full rounded-2xl object-cover"
            />
          ) : (
            <div className="flex h-[175px] w-full flex-col items-center justify-center rounded-2xl bg-gradient-to-br from-[#26433E] to-[#18312D] p-6 text-center">
              <span className="font-display text-xl font-bold text-[#E8F0ED]">
                Ruang Kerja Akademik EYD V
              </span>
              <span className="mt-1 text-xs text-[#B7D1CB]">
                Makalah · Artikel Jurnal · Skripsi Lengkap
              </span>
            </div>
          )}
        </div>

        <div className="frosted-light-card mt-4 w-full p-5 sm:p-6">
          <h2 className="text-lg font-bold text-[#0E2D29]">
            Masuk ke Workspace Penulisan
          </h2>

          <ul className="mt-3 space-y-2 text-sm text-[#0E2D29]">
            <li className="flex items-start gap-2.5">
              <FileText className="mt-0.5 h-4 w-4 shrink-0 text-[#3C5E58]" />
              <span>Makalah (tanpa abstrak), Artikel Jurnal &amp; Skripsi Lengkap</span>
            </li>
            <li className="flex items-start gap-2.5">
              <BadgeCheck className="mt-0.5 h-4 w-4 shrink-0 text-[#3C5E58]" />
              <span>Pencarian Jurnal OpenAlex, Crossref &amp; SINTA ber-DOI aktif</span>
            </li>
            <li className="flex items-start gap-2.5">
              <Sparkles className="mt-0.5 h-4 w-4 shrink-0 text-[#3C5E58]" />
              <span>Asisten Bab AI EYD V, Parafrase, &amp; Studio Diagram SVG</span>
            </li>
            <li className="flex items-start gap-2.5">
              <CloudCheck className="mt-0.5 h-4 w-4 shrink-0 text-[#3C5E58]" />
              <span>Ekspor Word (.docx) sesuai template &amp; Pratinjau PDF A4</span>
            </li>
          </ul>

          <form onSubmit={handleSubmit} className="mt-5 space-y-3">
            <div>
              <label className="mb-1 block text-xs font-semibold text-[#3C5E58]">
                Nama Mahasiswa / Penulis
              </label>
              <input
                type="text"
                value={displayName}
                onChange={(e) => setDisplayName(e.target.value)}
                placeholder="Misal: Budi Santoso"
                className="h-11 w-full rounded-xl border border-[#3C5E58]/30 bg-white/80 px-3.5 text-sm text-[#0E2D29] placeholder:text-[#3C5E58]/60 focus:border-[#0D2E2A] focus:outline-none"
              />
            </div>
            <div>
              <label className="mb-1 block text-xs font-semibold text-[#3C5E58]">
                Email Akademik (Opsional)
              </label>
              <input
                type="email"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="nama@mahasiswa.ac.id"
                className="h-11 w-full rounded-xl border border-[#3C5E58]/30 bg-white/80 px-3.5 text-sm text-[#0E2D29] placeholder:text-[#3C5E58]/60 focus:border-[#0D2E2A] focus:outline-none"
              />
            </div>
            <button
              type="submit"
              className="mt-2 flex h-[52px] w-full cursor-pointer items-center justify-center gap-2 rounded-full bg-[#0D2E2A] px-6 text-sm font-bold text-white shadow-md transition-transform hover:bg-[#143E39] active:scale-[0.99]"
            >
              <span>Mulai Menulis di SkripsiKu</span>
              <ArrowRight className="h-4 w-4" />
            </button>
          </form>
        </div>
      </div>
    </div>
  );
};
