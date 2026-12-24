import { buildStoredZip, downloadBlob, xmlEsc, countWords } from "./firebase-core.js";

export const DOC_TYPES = [
  { id: "MAKALAH", label: "Makalah Akademik", short: "Makalah", desc: "A4 • Margin 4-3-3-3 cm • Tanpa Abstrak" },
  { id: "JURNAL", label: "Artikel Jurnal Ilmiah", short: "Jurnal", desc: "Abstrak, IMRaD & Daftar Pustaka DOI" },
  { id: "SKRIPSI", label: "Skripsi Lengkap", short: "Skripsi", desc: "SN-Dikti BAB I–V & Lampiran" }
];

export const CAMPUS_PRESETS = [
  { id: "LAPORAN_PKM_IAZ", label: "Wajib IAZ — Laporan Kegiatan PKM", top: 4, left: 3, right: 3, bottom: 3, font: "Times New Roman", size: 12, spacing: 1.5, citation: "APA7", cols: 1 },
  { id: "PROPOSAL_SKRIPSI_IAZ", label: "Wajib IAZ — Proposal Skripsi", top: 4, left: 3, right: 3, bottom: 3, font: "Times New Roman", size: 12, spacing: 1.5, citation: "APA7", cols: 1 },
  { id: "PROPOSAL_PENELITIAN_IKHAS", label: "Wajib IAZ — Proposal Penelitian LP2M", top: 4, left: 3, right: 3, bottom: 3, font: "Times New Roman", size: 12, spacing: 1.5, citation: "APA7", cols: 1 },
  { id: "PROPOSAL_PKM_IAZ", label: "Wajib IAZ — Proposal PKM LP2M", top: 4, left: 3, right: 3, bottom: 3, font: "Times New Roman", size: 12, spacing: 1.5, citation: "APA7", cols: 1 },
  { id: "RPS_OBE_DOSEN", label: "Wajib IAZ — Perangkat Pembelajaran & RPS OBE (Khusus Dosen)", top: 2.5, left: 2.5, right: 2.5, bottom: 2.5, font: "Times New Roman", size: 11, spacing: 1.15, citation: "APA7", cols: 1, dosenOnly: true },
  { id: "LAPORAN_PENELITIAN", label: "Laporan Penelitian (STIS / LP2M)", top: 4, left: 3, right: 3, bottom: 3, font: "Times New Roman", size: 12, spacing: 1.5, citation: "APA7", cols: 1 },
  { id: "IAZ_MAKALAH_WAJIB", label: "Makalah Wajib Institut KH. Abu Zairi", top: 4, left: 3, right: 3, bottom: 3, font: "Times New Roman", size: 12, spacing: 1.5, citation: "APA7", cols: 1 },
  { id: "BAITUL_HIKMAH_IAZ", label: "Jurnal Baitul Hikmah — Institut KH. Abu Zairi", top: 2.5, left: 2.5, right: 2.5, bottom: 2.5, font: "Book Antiqua", size: 11, spacing: 1.15, citation: "APA7", cols: 1 },
  { id: "ICHES_CONFERENCE", label: "ICHES (International Conference)", top: 2.5, left: 2.5, right: 2.5, bottom: 2.5, font: "Cambria", size: 12, spacing: 1.0, citation: "APA7", cols: 1 },
  { id: "ABDI_UNISAP", label: "ABDI UNISAP (Jurnal Pengabdian)", top: 2.5, left: 2.5, right: 2.5, bottom: 2.5, font: "Times New Roman", size: 11, spacing: 1.15, citation: "APA7", cols: 1 },
  { id: "SN-Dikti", label: "SN-Dikti (4-3-3-3)", top: 4, left: 3, right: 3, bottom: 3, font: "Times New Roman", size: 12, spacing: 1.5, citation: "APA7", cols: 1 },
  { id: "UI", label: "Universitas Indonesia (4-4-3-3)", top: 4, left: 4, right: 3, bottom: 3, font: "Times New Roman", size: 12, spacing: 1.5, citation: "APA7", cols: 1 },
  { id: "UGM", label: "Universitas Gadjah Mada (Spasi 2.0)", top: 4, left: 4, right: 3, bottom: 3, font: "Times New Roman", size: 12, spacing: 2.0, citation: "HARVARD", cols: 1 },
  { id: "ITB", label: "Institut Teknologi Bandung (ITB)", top: 4, left: 4, right: 3, bottom: 3, font: "Times New Roman", size: 12, spacing: 1.5, citation: "IEEE", cols: 1 },
  { id: "UB", label: "Universitas Brawijaya (UB)", top: 4, left: 4, right: 3, bottom: 3, font: "Times New Roman", size: 12, spacing: 1.5, citation: "APA7", cols: 1 },
  { id: "IPB", label: "IPB University", top: 3, left: 4, right: 3, bottom: 3, font: "Times New Roman", size: 12, spacing: 1.5, citation: "APA7", cols: 1 }
];

export const BUILTIN_TEMPLATES = [
  {
    id: "builtin_rps_obe_dosen",
    name: "Wajib IAZ — Perangkat Pembelajaran & RPS OBE (Khusus Dosen)",
    category: "RPS_DOSEN",
    isDosenOnly: true,
    description: "Template Wajib Institut KH. Abu Zairi khusus Dosen terverifikasi: Kontrak Perkuliahan OBE (CPL 1–4), Analisis Pembelajaran (Minggu 1–16), RPS Matriks 16 Minggu lengkap bobot 100% & Case/PjBL, Daftar Referensi APA, Rubrik Penilaian CPMK 0–100, serta Rencana Tugas Mahasiswa (RTM).",
    creatorOrSource: "LPM — Institut KH. Abu Zairi Bondowoso",
    institution: "Institut KH. Abu Zairi, Bondowoso",
    updatedLabel: "Desember 2026",
    popularityScore: 995,
    docType: "SKRIPSI",
    campusTemplate: "RPS_OBE_DOSEN",
    marginTopCm: 2.5,
    marginLeftCm: 2.5,
    marginRightCm: 2.5,
    marginBottomCm: 2.5,
    fontName: "Times New Roman",
    fontSizePt: 11,
    lineSpacing: 1.15,
    citationStyle: "APA7",
    citationMode: "IN_TEXT",
    journalColumns: 1,
    sectionsSummary: "1. Kontrak Perkuliahan · 2. Analisis Pembelajaran · 3. RPS & Matriks 16 Minggu · Daftar Referensi APA · 4. Rubrik CPMK · 5. RTM (PjBL)",
    rulesSummary: "Template Wajib Institut KH. Abu Zairi eksklusif akun Dosen/Admin. Times New Roman 11 pt, spasi 1.15, margin 2.5 cm merata, matriks 16 pertemuan bobot tepat 100%.",
    previewLines: "PERANGKAT PEMBELAJARAN BERBASIS OBE — INSTITUT KH. ABU ZAIRI\n1. KONTRAK PERKULIAHAN (MK, SKS, CPL 1–4, Strategi & Etika)\n2. ANALISIS PEMBELAJARAN (CPMK 1–4 -> UTS Mg 8 -> UAS Mg 16)\n3. RENCANA PEMBELAJARAN SEMESTER (Matriks Minggu 1–16 = 100%)\n4. RUBRIK PENILAIAN CPMK (0–100)\n5. RENCANA TUGAS MAHASISWA (RTM — PjBL)",
    isBuiltin: true,
    isPublished: true
  },
  {
    id: "builtin_laporan_pkm_iaz",
    name: "Wajib IAZ — Laporan Kegiatan PKM",
    category: "SKRIPSI",
    description: "Template Wajib Institut KH. Abu Zairi Bondowoso untuk Laporan Kegiatan Pengabdian kepada Masyarakat (PKM) lengkap dengan Lembar Pengesahan Tim & LP2M, SK Penetapan Bantuan, Surat Keterangan Selesai PKM, Kata Pengantar, dan BAB I–IV.",
    creatorOrSource: "LP2M — Institut KH. Abu Zairi Bondowoso",
    institution: "Institut KH. Abu Zairi, Bondowoso",
    updatedLabel: "Desember 2026",
    popularityScore: 972,
    docType: "SKRIPSI",
    campusTemplate: "LAPORAN_PKM_IAZ",
    marginTopCm: 4.0,
    marginLeftCm: 3.0,
    marginRightCm: 3.0,
    marginBottomCm: 3.0,
    fontName: "Times New Roman",
    fontSizePt: 12,
    lineSpacing: 1.5,
    citationStyle: "APA7",
    citationMode: "IN_TEXT",
    journalColumns: 1,
    sectionsSummary: "Cover · Lembar Pengesahan · SK Penetapan & Surat Selesai PKM · Kata Pengantar · BAB I Pendahuluan · BAB II Pelaksanaan (A–G) · BAB III Evaluasi · BAB IV Kesimpulan & Rekomendasi",
    rulesSummary: "Times New Roman 12 pt, spasi 1.5, margin 4-3-3-3 cm, tabel pengesahan Ketua Tim & Ketua LP2M Institut KH. Abu Zairi.",
    previewLines: "LAPORAN KEGIATAN PKM — INSTITUT KH. ABU ZAIRI\nLEMBAR PENGESAHAN (Tim Pelaksana & Ketua LP2M)\nSK PENETAPAN & SURAT KETERANGAN SELESAI PKM\nKATA PENGANTAR\nBAB I PENDAHULUAN (A–F)\nBAB II PELAKSANAAN KEGIATAN (A–G)\nBAB III EVALUASI KEGIATAN\nBAB IV KESIMPULAN DAN REKOMENDASI",
    isBuiltin: true,
    isPublished: true
  },
  {
    id: "builtin_proposal_skripsi_iaz",
    name: "Wajib IAZ — Proposal Skripsi",
    category: "SKRIPSI",
    description: "Template Wajib Institut KH. Abu Zairi Bondowoso untuk Proposal Skripsi lengkap dengan Surat Keterangan Layak Seminar Proposal bertanda tangan Pembimbing I, II, & Kaprodi serta BAB I–III (termasuk tabel Penelitian Terdahulu 6 kolom).",
    creatorOrSource: "Akademik — Institut KH. Abu Zairi Bondowoso",
    institution: "Institut KH. Abu Zairi, Bondowoso",
    updatedLabel: "Desember 2026",
    popularityScore: 965,
    docType: "SKRIPSI",
    campusTemplate: "PROPOSAL_SKRIPSI_IAZ",
    marginTopCm: 4.0,
    marginLeftCm: 3.0,
    marginRightCm: 3.0,
    marginBottomCm: 3.0,
    fontName: "Times New Roman",
    fontSizePt: 12,
    lineSpacing: 1.5,
    citationStyle: "APA7",
    citationMode: "IN_TEXT",
    journalColumns: 1,
    sectionsSummary: "Cover Proposal · Surat Keterangan Sempro (Pembimbing I/II & Kaprodi) · BAB I Pendahuluan · BAB II Kajian Pustaka (Tabel 6 Kolom & Kerangka Berfikir) · BAB III Metode Penelitian · Daftar Pustaka",
    rulesSummary: "Times New Roman 12 pt, spasi 1.5, margin 4-3-3-3 cm, memuat kop resmi YPPIS / Institut KH. Abu Zairi & tabel Penelitian Terdahulu.",
    previewLines: "PROPOSAL SKRIPSI — INSTITUT KH. ABU ZAIRI\nSURAT KETERANGAN LAYAK SEMINAR PROPOSAL\nBAB I PENDAHULUAN (Latar Belakang s.d. Definisi Operasional)\nBAB II KAJIAN PUSTAKA (Tabel Penelitian Terdahulu 6 Kolom, Kajian Teori, Kerangka Berfikir)\nBAB III METODE PENELITIAN (Pendekatan s.d. Analisis Data)",
    isBuiltin: true,
    isPublished: true
  },
  {
    id: "builtin_proposal_penelitian_ikhas",
    name: "Wajib IAZ — Proposal Penelitian LP2M",
    category: "PROPOSAL_PENELITIAN",
    description: "Template Wajib Institut KH. Abu Zairi Bondowoso untuk Proposal Penelitian LP2M berisi struktur lengkap poin A–M termasuk Literatur Review, Metode Penelitian, Indikator Capaian, Jadwal Kerja Bulan I–IV, dan Rencana Anggaran.",
    creatorOrSource: "LP2M — Institut KH. Abu Zairi Bondowoso",
    institution: "LP2M — Institut KH. Abu Zairi, Bondowoso",
    updatedLabel: "Desember 2026",
    popularityScore: 960,
    docType: "SKRIPSI",
    campusTemplate: "PROPOSAL_PENELITIAN_IKHAS",
    marginTopCm: 4.0,
    marginLeftCm: 3.0,
    marginRightCm: 3.0,
    marginBottomCm: 3.0,
    fontName: "Times New Roman",
    fontSizePt: 12,
    lineSpacing: 1.5,
    citationStyle: "APA7",
    citationMode: "IN_TEXT",
    journalColumns: 1,
    sectionsSummary: "A. Judul · B. Analisis Situasi · C. Landasan Teori · D–G. Masalah s.d. Kerangka · H. Literatur Review · I–K. Informan, Metode, Evaluasi · L. Jadwal Bulan I–IV · M. Anggaran · Daftar Pustaka",
    rulesSummary: "Times New Roman 12 pt, spasi 1.5, margin 4-3-3-3 cm, tabel Jadwal Kerja 6 tahap (Bulan I–IV), sitasi APA 7 wajib Institut KH. Abu Zairi.",
    previewLines: "PROPOSAL PENELITIAN — LP2M INSTITUT KH. ABU ZAIRI\nA. Judul | B. Analisis Situasi | C. Landasan Teori\nD. Identifikasi & Rumusan Masalah | E–G. Tujuan, Manfaat & Kerangka\nH. Literatur Review | I–J. Informan & Metode Penelitian\nK–M. Evaluasi, Tabel Jadwal Bulan I–IV & Rencana Anggaran",
    isBuiltin: true,
    isPublished: true
  },
  {
    id: "builtin_proposal_pkm_iaz",
    name: "Wajib IAZ — Proposal PKM LP2M",
    category: "PROPOSAL_PENELITIAN",
    description: "Template Wajib Institut KH. Abu Zairi Bondowoso untuk Proposal Pengabdian kepada Masyarakat (PKM) LP2M lengkap dengan struktur A–O: Analisis Situasi, Jadwal Kerja Bulan I–IV, Rencana Anggaran (RAB), Tim Pelaksana, dan Luaran.",
    creatorOrSource: "LP2M — Institut KH. Abu Zairi Bondowoso",
    institution: "LP2M — Institut KH. Abu Zairi, Bondowoso",
    updatedLabel: "Desember 2026",
    popularityScore: 958,
    docType: "SKRIPSI",
    campusTemplate: "PROPOSAL_PKM_IAZ",
    marginTopCm: 4.0,
    marginLeftCm: 3.0,
    marginRightCm: 3.0,
    marginBottomCm: 3.0,
    fontName: "Times New Roman",
    fontSizePt: 12,
    lineSpacing: 1.5,
    citationStyle: "APA7",
    citationMode: "IN_TEXT",
    journalColumns: 1,
    sectionsSummary: "A–K. Judul s.d. Evaluasi · L. Tabel Jadwal Bulan I–IV · M. Tabel Rencana Anggaran (6 item) · N. Tabel Tim Pelaksana · O. Luaran · Daftar Pustaka",
    rulesSummary: "Times New Roman 12 pt, spasi 1.5, margin 4-3-3-3 cm, memuat 3 tabel terstruktur (Jadwal, RAB, Pembagian Tugas) wajib Institut KH. Abu Zairi.",
    previewLines: "PROPOSAL PKM — LP2M INSTITUT KH. ABU ZAIRI\nA–K. Judul, Analisis Situasi, Teori, Masalah, Solusi & Rancangan Evaluasi\nL. Tabel Rencana & Jadwal Kerja (Bulan I–IV)\nM. Tabel Rencana Anggaran (6 komponen paket)\nN–O. Tim Pelaksana, Luaran & Daftar Pustaka",
    isBuiltin: true,
    isPublished: true
  },
  {
    id: "builtin_laporan_penelitian",
    name: "Laporan Penelitian (STIS / LP2M)",
    category: "LAPORAN_PENELITIAN",
    description: "Template resmi Laporan Penelitian 7 bagian (STIS Abu Zairi / LP2M): Cover Tim Peneliti, Halaman Pengesahan, Kata Pengantar, Daftar Isi Romawi/Arab, Abstrak & Abstract, BAB I (termasuk Tabel 1.1 Kajian Terdahulu), BAB II (dengan Kerangka Berfikir), BAB III–VI, Daftar Pustaka APA 7, dan Lampiran Dokumentasi.",
    creatorOrSource: "LP2M STIS Abu Zairi Bondowoso",
    institution: "SEKOLAH TINGGI ILMU SYARIAH ABU ZAIRI BONDOWOSO",
    updatedLabel: "Desember 2026",
    popularityScore: 955,
    docType: "SKRIPSI",
    campusTemplate: "LAPORAN_PENELITIAN",
    marginTopCm: 4.0,
    marginLeftCm: 3.0,
    marginRightCm: 3.0,
    marginBottomCm: 3.0,
    fontName: "Times New Roman",
    fontSizePt: 12,
    lineSpacing: 1.5,
    citationStyle: "APA7",
    citationMode: "IN_TEXT",
    journalColumns: 1,
    sectionsSummary: "Cover Tim Peneliti · Halaman Pengesahan · Kata Pengantar · Daftar Isi · Abstrak & Abstract · BAB I–VI · Daftar Pustaka · Lampiran",
    rulesSummary: "Times New Roman 12 pt, spasi 1.5, margin 4-3-3-3 cm, tabel Tim Peneliti & Pengesahan, Tabel 1.1 Kajian Terdahulu, Bagan Kerangka Berfikir, sitasi APA 7.",
    previewLines: "LAPORAN PENELITIAN\n\"[TULIS JUDUL PENELITIAN ANDA DI SINI]\"\nTabel Tim Peneliti (Ketua & Anggota)\n\nHALAMAN PENGESAHAN & KATA PENGANTAR\nDAFTAR ISI (i–viii & 1–...)\nABSTRAK / ABSTRACT\nBAB I PENDAHULUAN (A–D + Tabel 1.1)\nBAB II KAJIAN PUSTAKA (A–E + Kerangka Berfikir)\nBAB III METODOLOGI PENELITIAN (A–G)\nBAB IV HASIL DAN PEMBAHASAN\nBAB V PEMBAHASAN (A–F)\nBAB VI PENUTUP (A. Kesimpulan, B. Saran)\nDAFTAR PUSTAKA & LAMPIRAN 1",
    isBuiltin: true,
    isPublished: true
  },
  {
    id: "builtin_iaz_makalah",
    name: "Makalah Wajib Institut KH. Abu Zairi",
    category: "MAKALAH",
    description: "Template resmi wajib mahasiswa Institut KH. Abu Zairi Bondowoso lengkap dengan cover berlogo resmi, Kata Pengantar opsional, Daftar Isi otomatis, BAB I–III, dan Daftar Pustaka APA 7.",
    creatorOrSource: "Pedoman Institut KH. Abu Zairi",
    institution: "Institut KH. Abuzairi, Bondowoso",
    updatedLabel: "Desember 2026",
    popularityScore: 980,
    docType: "MAKALAH",
    campusTemplate: "IAZ_MAKALAH_WAJIB",
    marginTopCm: 4.0,
    marginLeftCm: 3.0,
    marginRightCm: 3.0,
    marginBottomCm: 3.0,
    fontName: "Times New Roman",
    fontSizePt: 12,
    lineSpacing: 1.5,
    citationStyle: "APA7",
    citationMode: "IN_TEXT",
    journalColumns: 1,
    sectionsSummary: "Cover Resmi · Kata Pengantar (Opsional) · Daftar Isi · BAB I Pendahuluan (1.1–1.4) · BAB II Pembahasan (2.1+) · BAB III Penutup (3.1–3.2) · Daftar Pustaka · Lampiran",
    rulesSummary: "Mendukung pilihan Sitasi Dalam Teks (Bodynote APA 7) maupun Catatan Kaki (Footnote). Judul subbab tidak berulang otomatis.",
    previewLines: "MAKALAH\n[JUDUL MAKALAH]\nLogo Resmi IAZ\n\nBAB I PENDAHULUAN\n1.1 Latar Belakang\n1.2 Rumusan Masalah\n1.3 Tujuan Penulisan\n1.4 Metode Penulisan\n\nBAB II PEMBAHASAN\n2.1 Subjudul Pertama\n\nBAB III PENUTUP\n3.1 Kesimpulan\n3.2 Saran",
    isBuiltin: true,
    isPublished: true
  },
  {
    id: "builtin_iaz_jurnal_bh",
    name: "Jurnal Baitul Hikmah — Institut KH. Abu Zairi",
    category: "JURNAL",
    description: "Template artikel jurnal resmi Baitul Hikmah (Institut KH. Abu Zairi) dengan abstrak dwibahasa (EN/ID), heading kapital standar, dan sitasi APA 7.",
    creatorOrSource: "Redaksi Jurnal Baitul Hikmah",
    institution: "Institut KH. Abuzairi, Bondowoso",
    updatedLabel: "Desember 2026",
    popularityScore: 910,
    docType: "JURNAL",
    campusTemplate: "BAITUL_HIKMAH_IAZ",
    marginTopCm: 2.5,
    marginLeftCm: 2.5,
    marginRightCm: 2.5,
    marginBottomCm: 2.5,
    fontName: "Book Antiqua",
    fontSizePt: 11,
    lineSpacing: 1.15,
    citationStyle: "APA7",
    citationMode: "IN_TEXT",
    journalColumns: 1,
    sectionsSummary: "Judul & Afiliasi · Abstract & Abstrak · Pendahuluan · Metode Penelitian · Hasil dan Pembahasan · Kesimpulan · Daftar Pustaka",
    rulesSummary: "Book Antiqua 11 pt, spasi 1.15, margin 2.5 cm merata, daftar pustaka otomatis disaring hanya dari referensi yang dikutip.",
    previewLines: "JUDUL ARTIKEL\nPenulis, Afiliasi\nAbstract (English) & Abstrak (Indonesia)\n\nPENDAHULUAN\nMETODE PENELITIAN\nHASIL DAN PEMBAHASAN\nKESIMPULAN\nDAFTAR PUSTAKA",
    isBuiltin: true,
    isPublished: true
  },
  {
    id: "builtin_iches_proceeding",
    name: "ICHES (International Conference on Humanity Education and Social)",
    category: "ARTIKEL_ILMIAH",
    description: "Format prosiding konferensi internasional ICHES dengan struktur dwibahasa A–D (Introduction, Research Method, Results & Discussion, Conclusion).",
    creatorOrSource: "Komite Prosiding ICHES",
    institution: "ICHES Conference",
    updatedLabel: "November 2026",
    popularityScore: 760,
    docType: "JURNAL",
    campusTemplate: "ICHES_CONFERENCE",
    marginTopCm: 2.5,
    marginLeftCm: 2.5,
    marginRightCm: 2.5,
    marginBottomCm: 2.5,
    fontName: "Cambria",
    fontSizePt: 12,
    lineSpacing: 1.0,
    citationStyle: "APA7",
    citationMode: "IN_TEXT",
    journalColumns: 1,
    sectionsSummary: "Abstract & Abstrak · A. Pendahuluan/Introduction · B. Metode/Research Method · C. Hasil dan Pembahasan · D. Kesimpulan/Conclusion",
    rulesSummary: "Cambria 12 pt, spasi tunggal 1.0, abstrak ringkas sesuai batas prosiding ICHES.",
    previewLines: "TITLE / JUDUL ARTIKEL\nAbstract & Keywords\nA. PENDAHULUAN / INTRODUCTION\nB. METODE / RESEARCH METHOD\nC. HASIL DAN PEMBAHASAN\n  1. Hasil / Results\n  2. Pembahasan / Discussion\nD. KESIMPULAN / CONCLUSION",
    isBuiltin: true,
    isPublished: true
  },
  {
    id: "builtin_abdi_unisap",
    name: "ABDI UNISAP (Jurnal Pengabdian Kepada Masyarakat)",
    category: "JURNAL",
    description: "Template jurnal pengabdian kepada masyarakat ABDI UNISAP lengkap dengan bagian Ucapan Terima Kasih, Pernyataan AI, Kontribusi Penulis, Pendanaan, dan Konflik Kepentingan.",
    creatorOrSource: "Redaksi ABDI UNISAP",
    institution: "UNISAP",
    updatedLabel: "November 2026",
    popularityScore: 720,
    docType: "JURNAL",
    campusTemplate: "ABDI_UNISAP",
    marginTopCm: 2.5,
    marginLeftCm: 2.5,
    marginRightCm: 2.5,
    marginBottomCm: 2.5,
    fontName: "Times New Roman",
    fontSizePt: 11,
    lineSpacing: 1.15,
    citationStyle: "APA7",
    citationMode: "IN_TEXT",
    journalColumns: 1,
    sectionsSummary: "Abstrak · Pendahuluan · Metode Pelaksanaan · Hasil dan Pembahasan · Penutup · Ucapan Terima Kasih · Pernyataan (AI, Kontribusi, Pendanaan, Konflik)",
    rulesSummary: "Times New Roman 11 pt, spasi 1.15, wajib memuat pernyataan etika publikasi lengkap.",
    previewLines: "JUDUL PENGABDIAN\nAbstrak & Kata Kunci\nPendahuluan\nMetode Pelaksanaan\nHasil dan Pembahasan\nPenutup\nUcapan Terima Kasih\nPernyataan Penggunaan AI",
    isBuiltin: true,
    isPublished: true
  },
  {
    id: "builtin_makalah_sndikti",
    name: "Makalah Akademik Standar (SN-Dikti)",
    category: "MAKALAH",
    description: "Template makalah umum perguruan tinggi Indonesia dengan format margin 4-3-3-3 cm, font Times New Roman 12 pt, spasi 1.5, dan struktur BAB I–III.",
    creatorOrSource: "Tim SkripsiKu (Standar SN-Dikti)",
    institution: "Umum / Nasional",
    updatedLabel: "Desember 2026",
    popularityScore: 880,
    docType: "MAKALAH",
    campusTemplate: "SN-Dikti",
    marginTopCm: 4.0,
    marginLeftCm: 3.0,
    marginRightCm: 3.0,
    marginBottomCm: 3.0,
    fontName: "Times New Roman",
    fontSizePt: 12,
    lineSpacing: 1.5,
    citationStyle: "APA7",
    citationMode: "IN_TEXT",
    journalColumns: 1,
    sectionsSummary: "Kata Pengantar · Daftar Isi · BAB I Pendahuluan · BAB II Pembahasan · BAB III Penutup · Daftar Pustaka",
    rulesSummary: "Format umum tugas mata kuliah semua jurusan. Mendukung pilihan sitasi APA 7, IEEE, Chicago, atau Harvard.",
    previewLines: "COVER MAKALAH\nKATA PENGANTAR\nDAFTAR ISI\nBAB I PENDAHULUAN\nBAB II PEMBAHASAN\nBAB III PENUTUP\nDAFTAR PUSTAKA",
    isBuiltin: true,
    isPublished: true
  },
  {
    id: "builtin_skripsi_sndikti",
    name: "Skripsi Lengkap Standar SN-Dikti (4-3-3-3)",
    category: "SKRIPSI",
    description: "Struktur skripsi lengkap mulai dari Abstrak, Kata Pengantar, hingga BAB V Penutup dengan format baku margin 4-3-3-3 cm.",
    creatorOrSource: "Tim SkripsiKu (Standar SN-Dikti)",
    institution: "Umum / Nasional",
    updatedLabel: "Desember 2026",
    popularityScore: 940,
    docType: "SKRIPSI",
    campusTemplate: "SN-Dikti",
    marginTopCm: 4.0,
    marginLeftCm: 3.0,
    marginRightCm: 3.0,
    marginBottomCm: 3.0,
    fontName: "Times New Roman",
    fontSizePt: 12,
    lineSpacing: 1.5,
    citationStyle: "APA7",
    citationMode: "IN_TEXT",
    journalColumns: 1,
    sectionsSummary: "Abstrak · Kata Pengantar · BAB I Pendahuluan · BAB II Tinjauan Pustaka · BAB III Metodologi · BAB IV Hasil & Pembahasan · BAB V Penutup",
    rulesSummary: "Target minimum 12.000 kata dengan kerangka teori, penelitian terdahulu, dan metodologi lengkap.",
    previewLines: "HALAMAN JUDUL SKRIPSI\nABSTRAK\nBAB I PENDAHULUAN\nBAB II TINJAUAN PUSTAKA\nBAB III METODOLOGI PENELITIAN\nBAB IV HASIL DAN PEMBAHASAN\nBAB V PENUTUP",
    isBuiltin: true,
    isPublished: true
  },
  {
    id: "builtin_skripsi_ui",
    name: "Skripsi Format Universitas Indonesia (4-4-3-3)",
    category: "SKRIPSI",
    description: "Preset margin kiri-atas 4 cm dan kanan-bawah 3 cm dengan spasi 1.5 sesuai gaya penulisan tugas akhir UI.",
    creatorOrSource: "Referensi Pedoman Kampus",
    institution: "Universitas Indonesia",
    updatedLabel: "Oktober 2026",
    popularityScore: 690,
    docType: "SKRIPSI",
    campusTemplate: "UI",
    marginTopCm: 4.0,
    marginLeftCm: 4.0,
    marginRightCm: 3.0,
    marginBottomCm: 3.0,
    fontName: "Times New Roman",
    fontSizePt: 12,
    lineSpacing: 1.5,
    citationStyle: "APA7",
    citationMode: "IN_TEXT",
    journalColumns: 1,
    sectionsSummary: "Abstrak · Kata Pengantar · BAB I–V lengkap",
    rulesSummary: "Margin 4-4-3-3 cm, Times New Roman 12 pt, spasi 1.5, sitasi APA 7.",
    previewLines: "TUGAS AKHIR / SKRIPSI\nMargin: Atas 4cm, Kiri 4cm, Kanan 3cm, Bawah 3cm\nBAB I–V Lengkap",
    isBuiltin: true,
    isPublished: true
  },
  {
    id: "builtin_skripsi_ugm",
    name: "Skripsi Format UGM (Spasi Ganda 2.0)",
    category: "SKRIPSI",
    description: "Preset penulisan skripsi dengan margin 4-4-3-3 cm dan spasi ganda 2.0 sesuai tradisi akademik Universitas Gadjah Mada.",
    creatorOrSource: "Referensi Pedoman Kampus",
    institution: "Universitas Gadjah Mada",
    updatedLabel: "Oktober 2026",
    popularityScore: 670,
    docType: "SKRIPSI",
    campusTemplate: "UGM",
    marginTopCm: 4.0,
    marginLeftCm: 4.0,
    marginRightCm: 3.0,
    marginBottomCm: 3.0,
    fontName: "Times New Roman",
    fontSizePt: 12,
    lineSpacing: 2.0,
    citationStyle: "HARVARD",
    citationMode: "IN_TEXT",
    journalColumns: 1,
    sectionsSummary: "Abstrak · Kata Pengantar · BAB I–V lengkap",
    rulesSummary: "Margin 4-4-3-3 cm, Times New Roman 12 pt, spasi 2.0, sitasi Harvard.",
    previewLines: "SKRIPSI\nFormat UGM (Spasi 2.0, Harvard)\nBAB I–V Lengkap",
    isBuiltin: true,
    isPublished: true
  },
  {
    id: "builtin_proposal_penelitian",
    name: "Proposal Penelitian (BAB I–III)",
    category: "PROPOSAL_PENELITIAN",
    description: "Template khusus seminar proposal penelitian kuantitatif maupun kualitatif meliputi Pendahuluan, Tinjauan Pustaka, dan Metode Penelitian.",
    creatorOrSource: "Tim SkripsiKu",
    institution: "Umum / Nasional",
    updatedLabel: "Desember 2026",
    popularityScore: 820,
    docType: "MAKALAH",
    campusTemplate: "SN-Dikti",
    marginTopCm: 4.0,
    marginLeftCm: 4.0,
    marginRightCm: 3.0,
    marginBottomCm: 3.0,
    fontName: "Times New Roman",
    fontSizePt: 12,
    lineSpacing: 1.5,
    citationStyle: "APA7",
    citationMode: "IN_TEXT",
    journalColumns: 1,
    sectionsSummary: "Cover Proposal · Kata Pengantar · BAB I Pendahuluan · BAB II Tinjauan Pustaka · BAB III Metode Penelitian · Daftar Pustaka",
    rulesSummary: "Cocok untuk persiapan seminar proposal (sempro) sebelum pengambilan data lapangan.",
    previewLines: "PROPOSAL PENELITIAN\nBAB I PENDAHULUAN\nBAB II TINJAUAN PUSTAKA\nBAB III METODE PENELITIAN\nDAFTAR PUSTAKA",
    isBuiltin: true,
    isPublished: true
  },
  {
    id: "builtin_artikel_imrad",
    name: "Artikel Ilmiah Standar IMRaD (2 Kolom)",
    category: "ARTIKEL_ILMIAH",
    description: "Format artikel ilmiah dua kolom berbasis struktur IMRaD (Introduction, Methods, Results, and Discussion) siap kirim ke seminar atau jurnal nasional.",
    creatorOrSource: "Tim SkripsiKu",
    institution: "Umum / Nasional",
    updatedLabel: "November 2026",
    popularityScore: 640,
    docType: "JURNAL",
    campusTemplate: "SN-Dikti",
    marginTopCm: 2.5,
    marginLeftCm: 2.5,
    marginRightCm: 2.5,
    marginBottomCm: 2.5,
    fontName: "Times New Roman",
    fontSizePt: 11,
    lineSpacing: 1.15,
    citationStyle: "IEEE",
    citationMode: "IN_TEXT",
    journalColumns: 2,
    sectionsSummary: "Abstrak · Pendahuluan · Metode · Hasil dan Pembahasan · Kesimpulan · Referensi IEEE",
    rulesSummary: "Tata letak 2 kolom ringkas, cocok untuk artikel teknik, sains, dan prosiding.",
    previewLines: "JUDUL ARTIKEL ILMIAH\n[2 Kolom — IMRaD]\n1. Pendahuluan\n2. Metode\n3. Hasil & Pembahasan\n4. Kesimpulan",
    isBuiltin: true,
    isPublished: true
  },
  {
    id: "builtin_lainnya_resensi",
    name: "Laporan Studi Kasus / Esai Kritis",
    category: "LAINNYA",
    description: "Format ringkas untuk laporan praktikum, tugas studi kasus, review buku, atau esai kritis perkuliahan.",
    creatorOrSource: "Tim SkripsiKu",
    institution: "Umum / Nasional",
    updatedLabel: "November 2026",
    popularityScore: 510,
    docType: "MAKALAH",
    campusTemplate: "SN-Dikti",
    marginTopCm: 3.0,
    marginLeftCm: 3.0,
    marginRightCm: 3.0,
    marginBottomCm: 3.0,
    fontName: "Times New Roman",
    fontSizePt: 12,
    lineSpacing: 1.5,
    citationStyle: "APA7",
    citationMode: "FOOTNOTE",
    journalColumns: 1,
    sectionsSummary: "Identitas & Judul · Pendahuluan · Analisis / Pembahasan · Penutup · Referensi",
    rulesSummary: "Default menggunakan Catatan Kaki (Footnote) dengan margin rapi 3 cm merata.",
    previewLines: "LAPORAN STUDI KASUS / ESAI\n1. Pendahuluan\n2. Pembahasan & Analisis\n3. Kesimpulan & Refleksi",
    isBuiltin: true,
    isPublished: true
  }
];

export function getDefaultSections(docType, campusTemplate = "") {
  const tpl = String(campusTemplate || "").toUpperCase();
  if (tpl === "LAPORAN_PKM_IAZ") {
    return [
      {
        chapterGroup: "AWAL",
        sectionTitle: "Lembar Pengesahan",
        content: [
          "1. Judul : [Tulis Judul Kegiatan PKM]",
          "2. Tim Pelaksana",
          "Ketua",
          "- Nama Lengkap : [Nama Lengkap & Gelar]",
          "- Tempat, Tanggal Lahir : [Kota, Tanggal Bulan Tahun]",
          "- NIDN : [Nomor]",
          "- Jabatan Fungsional : [Jabatan]",
          "- Institusi / Prodi : [Institut KH. Abu Zairi / Prodi]",
          "- Alamat : [Alamat Lengkap]",
          "- No. HP / Email : [No. HP] / [Email]",
          "",
          "Anggota",
          "- Nama Lengkap / NIDN : [Nama Lengkap & Gelar] / [NIDN]",
          "- Institusi / Prodi : [Nama Institusi / Prodi]",
          "",
          "3. Lokasi PKM : [Desa, Kec., Kab.]",
          "4. Kerjasama Instansi Lain : [Nama Mitra / -]",
          "5. Lama Kegiatan : [Misal: 1 Bulan]",
          "6. Biaya yang diperlukan : Rp [Jumlah]",
          "7. Sumber dari Luar PT : Rp [Jumlah / -]",
          "8. Sumber dari PT : Rp [Jumlah]",
          "",
          "| Pihak Mengetahui | Pihak Pelaksana |",
          "|---|---|",
          "| Mengetahui, Ketua LP2M | [Kota], [Tanggal Bulan Tahun] / Tim Pelaksana |",
          "| [Nama Ketua LP2M, Gelar] (NIDN. [Nomor]) | [Nama Ketua Tim, Gelar] (NIDN. [Nomor]) |"
        ].join("\n")
      },
      {
        chapterGroup: "AWAL",
        sectionTitle: "SK Penetapan & Surat Keterangan Selesai PKM",
        content: [
          "KEPUTUSAN KETUA TENTANG PENETAPAN PENERIMA BANTUAN PKM",
          "[Lampirkan Salinan SK Penetapan Penerima Bantuan PKM & Daftar Penerima dari LP2M]",
          "",
          "SURAT KETERANGAN SELESAI PKM",
          "[Lampirkan Surat Keterangan Selesai Melaksanakan PKM dari Mitra / Lokasi Kegiatan]"
        ].join("\n")
      },
      {
        chapterGroup: "AWAL",
        sectionTitle: "Kata Pengantar",
        content: "Puji syukur kehadirat Allah Swt. atas segala rahmat, taufik, dan hidayah-Nya sehingga laporan kegiatan Pengabdian kepada Masyarakat (PKM) yang berjudul \"[Judul Kegiatan PKM]\" dapat diselesaikan dengan baik sebagai bentuk pertanggungjawaban dan dokumentasi kegiatan.\n\nTim pengabdian menyampaikan terima kasih kepada pengurus mitra, tokoh masyarakat, pemerintah desa, serta seluruh pihak yang telah berpartisipasi dalam tahap persiapan, pelaksanaan, pendampingan, hingga evaluasi kegiatan."
      },
      { chapterGroup: "BAB I PENDAHULUAN", sectionTitle: "A. Latar Belakang", content: "[Uraikan potensi lokasi/mitra, kondisi awal masyarakat, permasalahan utama yang ditemukan, serta alasan mengapa kegiatan PKM ini relevan dilaksanakan.]" },
      { chapterGroup: "BAB I PENDAHULUAN", sectionTitle: "B. Tujuan", content: "1. Mengidentifikasi kondisi awal [objek/sasaran PKM].\n2. Meningkatkan pemahaman dan kapasitas masyarakat/mitra mengenai [topik].\n3. Memberikan pendampingan dan solusi praktis atas kendala yang dihadapi.\n4. Mendorong keberlanjutan program bersama mitra lokal." },
      { chapterGroup: "BAB I PENDAHULUAN", sectionTitle: "C. Bentuk Kegiatan", content: "[Jelaskan bentuk kegiatan secara partisipatif dan bertahap mulai dari observasi, koordinasi, sosialisasi, pendampingan, hingga evaluasi dan tindak lanjut.]" },
      { chapterGroup: "BAB I PENDAHULUAN", sectionTitle: "D. Tempat Kegiatan", content: "[Sebutkan lokasi utama pelaksanaan kegiatan PKM beserta alasan pemilihannya.]" },
      { chapterGroup: "BAB I PENDAHULUAN", sectionTitle: "E. Waktu Kegiatan", content: "Kegiatan dilaksanakan selama [durasi], yaitu pada tanggal [tanggal mulai] sampai dengan [tanggal selesai]." },
      { chapterGroup: "BAB I PENDAHULUAN", sectionTitle: "F. Kegiatan", content: "1. Pengambilan Data (Observasi Lokasi Pengabdian): [Deskripsi singkat.]\n2. Musyawarah Bersama Mitra / Pemuda / Masyarakat: [Deskripsi singkat.]" },
      { chapterGroup: "BAB II PELAKSANAAN KEGIATAN", sectionTitle: "A. Observasi Awal", content: "[Uraikan hasil pengamatan awal di lokasi kegiatan dan komunikasi dengan mitra.]" },
      { chapterGroup: "BAB II PELAKSANAAN KEGIATAN", sectionTitle: "B. Identifikasi Masalah", content: "[Sebutkan dan jelaskan poin-poin permasalahan utama yang ditemukan dari hasil observasi.]" },
      { chapterGroup: "BAB II PELAKSANAAN KEGIATAN", sectionTitle: "C. Koordinasi dengan Mitra dan Pemerintah Desa", content: "[Jelaskan proses koordinasi, penyamaan persepsi, dan pembagian peran.]" },
      { chapterGroup: "BAB II PELAKSANAAN KEGIATAN", sectionTitle: "D. Sosialisasi", content: "[Jelaskan penyampaian materi, respons masyarakat, dan partisipasi peserta.]" },
      { chapterGroup: "BAB II PELAKSANAAN KEGIATAN", sectionTitle: "E. Pendampingan Kegiatan", content: "[Jelaskan proses pendampingan langsung di lapangan dan penguatan kapasitas mitra.]" },
      { chapterGroup: "BAB II PELAKSANAAN KEGIATAN", sectionTitle: "F. Evaluasi", content: "[Uraikan hasil evaluasi pelaksanaan, peningkatan pemahaman peserta, dan kendala.]" },
      { chapterGroup: "BAB II PELAKSANAAN KEGIATAN", sectionTitle: "G. Monitoring dan Tindak Lanjut", content: "[Jelaskan upaya pemantauan pascakegiatan dan rencana pembaruan/keberlanjutan.]" },
      { chapterGroup: "BAB III EVALUASI KEGIATAN", sectionTitle: "Evaluasi Pelaksanaan Kegiatan", content: "[Ulasan menyeluruh dari aspek pelaksanaan kegiatan, capaian pendataan/program, peningkatan kapasitas mitra, pemahaman masyarakat, kendala yang dihadapi, serta prospek keberlanjutan.]" },
      { chapterGroup: "BAB IV KESIMPULAN DAN REKOMENDASI", sectionTitle: "A. Kesimpulan", content: "[Ringkasan padat mengenai pelaksanaan, hasil utama, dan sinergi yang terbentuk selama kegiatan PKM.]" },
      { chapterGroup: "BAB IV KESIMPULAN DAN REKOMENDASI", sectionTitle: "B. Rekomendasi", content: "[Berikan rekomendasi konkret bagi mitra, pengurus lembaga lokal, pemerintah desa, masyarakat, dan kegiatan pengabdian selanjutnya.]" }
    ];
  }
  if (tpl === "PROPOSAL_PENELITIAN_IKHAS") {
    return [
      { chapterGroup: "BAGIAN UTAMA PROPOSAL PENELITIAN", sectionTitle: "A. Judul", content: "[Tuliskan judul lengkap penelitian Anda secara spesifik dan jelas.]" },
      { chapterGroup: "BAGIAN UTAMA PROPOSAL PENELITIAN", sectionTitle: "B. Analisis Situasi", content: "[Uraikan gambaran umum objek penelitian, kondisi aktual di lapangan, masalah/kesenjangan utama yang terjadi, serta alasan mengapa penelitian ini penting dilakukan.]" },
      { chapterGroup: "BAGIAN UTAMA PROPOSAL PENELITIAN", sectionTitle: "C. Landasan Teori", content: "1. [Konsep/Teori Utama 1]: [Penjelasan definisi dan ruang lingkup.]\n2. [Konsep/Teori Utama 2]: [Penjelasan teori pendukung.]\n3. [Konsep/Teori Utama 3]: [Penjelasan variabel/perspektif penelitian.]" },
      { chapterGroup: "BAGIAN UTAMA PROPOSAL PENELITIAN", sectionTitle: "D. Identifikasi dan Perumusan Masalah", content: "1. Identifikasi Masalah\n1. [Identifikasi masalah 1.]\n2. [Identifikasi masalah 2.]\n3. [Identifikasi masalah 3.]\n\n2. Rumusan Masalah\n1. Bagaimana [rumusan masalah 1]?\n2. Bagaimana [rumusan masalah 2]?\n3. Apa saja [rumusan masalah 3]?" },
      { chapterGroup: "BAGIAN UTAMA PROPOSAL PENELITIAN", sectionTitle: "E. Tujuan Penelitian", content: "1. Menganalisis [tujuan 1].\n2. Menganalisis [tujuan 2].\n3. Merumuskan rekomendasi [tujuan 3]." },
      { chapterGroup: "BAGIAN UTAMA PROPOSAL PENELITIAN", sectionTitle: "F. Manfaat Penelitian", content: "1. Secara teoritis, [manfaat bagi keilmuan].\n2. Secara praktis, [manfaat bagi objek/mitra penelitian].\n3. Bagi lembaga/instansi terkait, [manfaat kebijakan/pengembangan]." },
      { chapterGroup: "BAGIAN UTAMA PROPOSAL PENELITIAN", sectionTitle: "G. Kerangka Pemecahan Masalah", content: "1. Memetakan kondisi awal / objek penelitian.\n2. Mengidentifikasi sumber masalah dan kesenjangan utama.\n3. Menganalisis dampak dan faktor penghambat/pendukung.\n4. Memverifikasi data melalui informan kunci/lembaga terkait.\n5. Menyusun model/rekomendasi strategis." },
      { chapterGroup: "BAGIAN UTAMA PROPOSAL PENELITIAN", sectionTitle: "H. Literatur Review (Penelitian Terdahulu)", content: "[Ringkas temuan penelitian terdahulu yang relevan dan jelaskan research gap atau kebaruan penelitian Anda.]" },
      { chapterGroup: "BAGIAN UTAMA PROPOSAL PENELITIAN", sectionTitle: "I. Khalayak/Informan Sasaran yang Strategis", content: "[Jelaskan teknik pemilihan informan (misal: purposive), informan utama, dan informan pendukung yang relevan.]" },
      { chapterGroup: "BAGIAN UTAMA PROPOSAL PENELITIAN", sectionTitle: "J. Metode Penelitian", content: "1. Pendekatan dan Jenis Penelitian: [Kualitatif studi kasus / kuantitatif / dll.]\n2. Lokasi dan Fokus Penelitian: [Lokasi dan poin-poin fokus kajian.]\n3. Teknik Pengumpulan Data: [Wawancara mendalam, observasi, dokumentasi.]\n4. Teknik Analisis Data: [Kondensasi data, penyajian data, penarikan/verifikasi kesimpulan.]\n5. Keabsahan Data: [Triangulasi sumber/teknik, member check, dokumen pendukung.]" },
      { chapterGroup: "BAGIAN UTAMA PROPOSAL PENELITIAN", sectionTitle: "K. Rancangan Evaluasi/Indikator Capaian", content: "1. [Indikator capaian 1.]\n2. [Indikator capaian 2.]\n3. Tersusunnya artikel ilmiah yang siap disubmit pada jurnal nasional terakreditasi." },
      {
        chapterGroup: "BAGIAN UTAMA PROPOSAL PENELITIAN",
        sectionTitle: "L. Rencana dan Jadwal Kerja",
        content: [
          "| No. | Kegiatan | Bulan I | Bulan II | Bulan III | Bulan IV |",
          "|---|---|---|---|---|---|",
          "| 1 | Persiapan, perizinan, dan penyusunan instrumen | ✓ | | | |",
          "| 2 | Wawancara dan observasi lapangan | ✓ | ✓ | | |",
          "| 3 | Pengumpulan dan verifikasi dokumen | | ✓ | | |",
          "| 4 | Analisis dan triangulasi data | | | ✓ | |",
          "| 5 | Penyusunan laporan dan artikel ilmiah | | | ✓ | ✓ |",
          "| 6 | Finalisasi dan submit artikel | | | | ✓ |"
        ].join("\n")
      },
      { chapterGroup: "BAGIAN UTAMA PROPOSAL PENELITIAN", sectionTitle: "M. Rencana Anggaran", content: "[Uraikan komponen biaya utama sesuai pagu LP2M: transportasi dan pengumpulan data, bahan habis pakai/ATK, dokumentasi dan transkripsi, pengolahan data, FGD/seminar validasi, serta publikasi luaran.]" }
    ];
  }
  if (tpl === "PROPOSAL_PKM_IAZ") {
    return [
      { chapterGroup: "BAGIAN UTAMA PROPOSAL PKM", sectionTitle: "A. Judul", content: "\"[Tuliskan judul lengkap kegiatan pengabdian kepada masyarakat.]\"" },
      { chapterGroup: "BAGIAN UTAMA PROPOSAL PKM", sectionTitle: "B. Analisis Situasi", content: "[Uraikan latar belakang kebutuhan masyarakat di lokasi mitra, permasalahan nyata yang dihadapi, serta pendekatan partisipatif yang akan ditawarkan.]" },
      { chapterGroup: "BAGIAN UTAMA PROPOSAL PKM", sectionTitle: "C. Landasan Teori", content: "[Uraikan konsep pemberdayaan masyarakat, regulasi/undang-undang yang mendasari kegiatan, serta metode pendampingan.]" },
      { chapterGroup: "BAGIAN UTAMA PROPOSAL PKM", sectionTitle: "D. Identifikasi dan Perumusan Masalah", content: "1. Identifikasi Masalah\n1. [Masalah 1 yang dihadapi masyarakat mitra.]\n2. [Masalah 2 yang dihadapi masyarakat mitra.]\n3. [Masalah 3 yang dihadapi masyarakat mitra.]\n\n2. Rumusan Masalah\n1. Bagaimana memetakan permasalahan [objek kegiatan] di [lokasi]?\n2. Bagaimana meningkatkan pemahaman masyarakat mengenai [topik]?\n3. Bagaimana melaksanakan pendampingan yang efektif agar [target kegiatan] tercapai?" },
      { chapterGroup: "BAGIAN UTAMA PROPOSAL PKM", sectionTitle: "E. Tujuan Kegiatan", content: "1. Mengidentifikasi dan memetakan sasaran kegiatan.\n2. Meningkatkan pemahaman dan kesadaran masyarakat mengenai [topik].\n3. Mendampingi dan memfasilitasi penyelesaian masalah mitra." },
      { chapterGroup: "BAGIAN UTAMA PROPOSAL PKM", sectionTitle: "F. Manfaat Kegiatan", content: "1. Bagi masyarakat: [manfaat langsung].\n2. Bagi pemerintah desa/mitra: [manfaat kelembagaan].\n3. Bagi perguruan tinggi: implementasi tridharma.\n4. Bagi tim pelaksana: pengalaman dan model pendampingan." },
      { chapterGroup: "BAGIAN UTAMA PROPOSAL PKM", sectionTitle: "G. Kerangka Pemecahan Masalah", content: "1. Koordinasi awal dengan mitra dan tokoh masyarakat.\n2. Pemetaan sasaran dan verifikasi awal masalah.\n3. Sosialisasi dan edukasi kepada peserta.\n4. Pendampingan teknis / klinik / pelatihan langsung.\n5. Monitoring status dan evaluasi hasil kegiatan." },
      { chapterGroup: "BAGIAN UTAMA PROPOSAL PKM", sectionTitle: "H. Literatur Review (Pengabdian/Penelitian Terdahulu)", content: "[Ringkas kajian atau program pengabdian terdahulu yang relevan dan jelaskan kebaruan/gap pendekatan kegiatan Anda.]" },
      { chapterGroup: "BAGIAN UTAMA PROPOSAL PKM", sectionTitle: "I. Khalayak Sasaran Antara yang Strategis", content: "[Sebutkan kelompok masyarakat sasaran dan mitra strategis (pemerintah desa, RT/RW, kader, tokoh masyarakat).]" },
      { chapterGroup: "BAGIAN UTAMA PROPOSAL PKM", sectionTitle: "J. Metode Kegiatan", content: "1. Koordinasi dan penemuan masalah secara partisipatif.\n2. Pemetaan komunitas dan pendataan sasaran.\n3. Sosialisasi, edukasi, dan pendampingan langsung.\n4. Fasilitasi tindak lanjut, monitoring, dan pelaporan." },
      { chapterGroup: "BAGIAN UTAMA PROPOSAL PKM", sectionTitle: "K. Rancangan Evaluasi", content: "1. Sekurang-kurangnya [80%] sasaran yang terdata mengikuti tahapan sosialisasi/pendampingan.\n2. Seluruh kasus/sasaran berhasil dipetakan sesuai kebutuhan.\n3. Tersedia daftar monitoring status dan umpan balik kepuasan peserta serta mitra." },
      {
        chapterGroup: "BAGIAN UTAMA PROPOSAL PKM",
        sectionTitle: "L. Rencana dan Jadwal Kerja",
        content: [
          "| No | Kegiatan | Bulan I | Bulan II | Bulan III | Bulan IV |",
          "|---|---|---|---|---|---|",
          "| 1 | Koordinasi awal, persiapan, dan pemetaan sasaran | ✓ | | | |",
          "| 2 | Pendataan dan verifikasi awal | ✓ | ✓ | | |",
          "| 3 | Sosialisasi dan edukasi | | ✓ | | |",
          "| 4 | Pendampingan langsung | | ✓ | ✓ | |",
          "| 5 | Monitoring dan evaluasi | | | ✓ | ✓ |",
          "| 6 | Dokumentasi dan penyusunan laporan | | | | ✓ |"
        ].join("\n")
      },
      {
        chapterGroup: "BAGIAN UTAMA PROPOSAL PKM",
        sectionTitle: "M. Rencana Anggaran",
        content: [
          "| NO | KOMPONEN | VOLUME | SATUAN | KETERANGAN |",
          "|---|---|---|---|---|",
          "| 1 | Persiapan dan koordinasi | 1 | paket | Rapat, surat, koordinasi |",
          "| 2 | Bahan sosialisasi dan ATK | 1 | paket | Materi, formulir, fotokopi |",
          "| 3 | Pelaksanaan kegiatan | 1 | paket | Konsumsi dan perlengkapan |",
          "| 4 | Transportasi lokal | 1 | paket | Mobilitas tim |",
          "| 5 | Monitoring dan tindak lanjut | 1 | paket | Pemantauan hasil |",
          "| 6 | Dokumentasi dan pelaporan | 1 | paket | Cetak dan penjilidan |"
        ].join("\n")
      },
      {
        chapterGroup: "BAGIAN UTAMA PROPOSAL PKM",
        sectionTitle: "N. Tim Pelaksana dan Pembagian Tugas",
        content: [
          "| NO | NAMA | KEDUDUKAN | TUGAS UTAMA |",
          "|---|---|---|---|",
          "| 1 | [Nama Ketua, Gelar] | Ketua Tim Pelaksana | Koordinasi mitra, supervisi, monev, dan laporan. |",
          "| 2 | [Nama Anggota, Gelar] | Anggota | Pendataan, sosialisasi, pendampingan, dokumentasi. |"
        ].join("\n")
      },
      { chapterGroup: "BAGIAN UTAMA PROPOSAL PKM", sectionTitle: "O. Luaran yang Diharapkan", content: "1. Tersusunnya data pemetaan sasaran kegiatan.\n2. Meningkatnya pemahaman dan kapasitas masyarakat mitra.\n3. Tersusunnya laporan pengabdian kepada masyarakat beserta dokumentasi kegiatan." }
    ];
  }
  if (tpl === "PROPOSAL_SKRIPSI_IAZ") {
    return [
      {
        chapterGroup: "AWAL",
        sectionTitle: "Surat Keterangan Layak Seminar Proposal",
        content: [
          "YAYASAN PONDOK PESANTREN ISLAM SALAFIYAH ABU ZAIRI",
          "INSTITUT KH. ABU ZAIRI BONDOWOSO",
          "Jln. Raya Pakisan Rt 06 Rw 01 Pakisan – Tlogosari – Bondowoso 68272",
          "Telp. +6285238077775 | Website: www.abuzairi.ac.id | Email: admin@abuzairi.ac.id",
          "",
          "SURAT KETERANGAN",
          "",
          "Kami yang bertanda tangan di bawah ini menerangkan bahwa:",
          "- Nama : [Nama Mahasiswa]",
          "- NIM : [Nomor]",
          "- Program Studi : [Nama Program Studi]",
          "- Judul Skripsi : [Judul Lengkap Skripsi]",
          "",
          "Benar-benar telah menyelesaikan bimbingan Proposal Penelitian Skripsi, mohon diperkenankan untuk mendaftar dan mengikuti Ujian Seminar Proposal. Demikian atas perhatiannya disampaikan terima kasih.",
          "",
          "Bondowoso, [Tanggal Bulan Tahun]",
          "",
          "| Pembimbing I | Pembimbing II |",
          "|---|---|",
          "| [Nama Pembimbing I, Gelar] — NUPTK. [Nomor] | [Nama Pembimbing II, Gelar] — NUPTK. [Nomor] |",
          "",
          "Mengetahui, Ketua Program Studi: [Nama Kaprodi, Gelar] (NUPTK. [Nomor])"
        ].join("\n")
      },
      { chapterGroup: "BAB I PENDAHULUAN", sectionTitle: "Latar Belakang Masalah", content: "[Uraikan konteks global, nasional, hingga lokasi objek penelitian dengan data pendukung yang relevan.]" },
      { chapterGroup: "BAB I PENDAHULUAN", sectionTitle: "Identifikasi Masalah", content: "1. [Poin identifikasi masalah 1.]\n2. [Poin identifikasi masalah 2.]" },
      { chapterGroup: "BAB I PENDAHULUAN", sectionTitle: "Batasan Masalah", content: "[Tentukan ruang lingkup objek, fokus kajian, pendekatan, dan periode penelitian.]" },
      { chapterGroup: "BAB I PENDAHULUAN", sectionTitle: "Rumusan Masalah", content: "1. Apa saja [rumusan masalah 1]?\n2. Bagaimana [rumusan masalah 2]?" },
      { chapterGroup: "BAB I PENDAHULUAN", sectionTitle: "Tujuan Penelitian", content: "1. Menganalisis [tujuan 1].\n2. Merumuskan [tujuan 2]." },
      { chapterGroup: "BAB I PENDAHULUAN", sectionTitle: "Manfaat Penelitian", content: "Manfaat Teoritis: [Kontribusi keilmuan.]\nManfaat Praktis: [Kontribusi bagi objek/pemerintah/praktisi.]" },
      { chapterGroup: "BAB I PENDAHULUAN", sectionTitle: "Definisi Operasional", content: "[Jelaskan batasan operasional dari setiap variabel/konsep utama yang diteliti.]" },
      {
        chapterGroup: "BAB II KAJIAN PUSTAKA",
        sectionTitle: "Penelitian Terdahulu",
        content: [
          "| No | Peneliti (Tahun) — Judul | Metode | Hasil Penelitian | Persamaan | Perbedaan |",
          "|---|---|---|---|---|---|",
          "| 1 | [Nama (Tahun) — Judul] | [Metode] | [Ringkasan] | [Persamaan] | [Perbedaan] |",
          "| 2 | [Nama (Tahun) — Judul] | [Metode] | [Ringkasan] | [Persamaan] | [Perbedaan] |",
          "| 3 | [Nama (Tahun) — Judul] | [Metode] | [Ringkasan] | [Persamaan] | [Perbedaan] |"
        ].join("\n")
      },
      { chapterGroup: "BAB II KAJIAN PUSTAKA", sectionTitle: "Kajian Teori", content: "[Uraikan teori-teori utama dari para ahli yang relevan dengan variabel penelitian serta buat tabel ringkasan perbandingan teori jika diperlukan.]" },
      { chapterGroup: "BAB II KAJIAN PUSTAKA", sectionTitle: "Kerangka Berfikir", content: "[Sisipkan Bagan / Diagram Kerangka Berfikir Penelitian di Sini]" },
      { chapterGroup: "BAB III METODE PENELITIAN", sectionTitle: "Pendekatan dan Jenis Penelitian", content: "[Jelaskan pendekatan (kualitatif/kuantitatif) dan jenis/desain penelitian (studi kasus, dll.).]" },
      { chapterGroup: "BAB III METODE PENELITIAN", sectionTitle: "Lokasi Penelitian & Jadwal", content: "[Sebutkan lokasi penelitian dan lampirkan tabel jadwal pelaksanaan penelitian.]" },
      { chapterGroup: "BAB III METODE PENELITIAN", sectionTitle: "Subjek Penelitian", content: "[Jelaskan kriteria informan kunci (purposive sampling) dan perkiraan jumlah informan.]" },
      { chapterGroup: "BAB III METODE PENELITIAN", sectionTitle: "Sumber Data", content: "[Sebutkan Data Primer dan Data Sekunder yang digunakan.]" },
      { chapterGroup: "BAB III METODE PENELITIAN", sectionTitle: "Teknik Pengumpulan Data", content: "[Jelaskan teknik wawancara mendalam (sertakan ringkasan kisi-kisi pertanyaan), FGD, observasi, dan studi dokumentasi.]" },
      { chapterGroup: "BAB III METODE PENELITIAN", sectionTitle: "Metode Analisis Data", content: "[Jelaskan tahapan analisis data: persiapan/transkripsi, reduksi data, penyajian data (data display), penarikan kesimpulan, serta triangulasi/validasi.]" }
    ];
  }
  if (tpl === "RPS_OBE_DOSEN") {
    return [
      {
        chapterGroup: "1. KONTRAK PERKULIAHAN",
        sectionTitle: "Identitas & Kontrak Perkuliahan",
        content: [
          "KEMENTERIAN AGAMA REPUBLIK INDONESIA",
          "INSTITUT KIAI HAJI ABU ZAIRI BONDOWOSO",
          "FAKULTAS EKONOMI DAN BISNIS ISLAM — PROGRAM STUDI EKONOMI SYARIAH (S1)",
          "Jl. Raya Pakisan Rt. 006/Rw. 001 Bondowoso 68272 | website: abuzairi.ac.id",
          "Kode Dokumen: [Kode] | Semester [Gasal/Genap] TA. [XXXX/XXXX]",
          "",
          "| Komponen | Keterangan | Komponen | Keterangan |",
          "|---|---|---|---|",
          "| Mata Kuliah (MK) | Ekonomi Kepesantrenan | Dosen Pengampu | [Nama Lengkap Dosen, Gelar] |",
          "| Kode / Bobot | [Kode MK] / [2/3] SKS | NIDN / NIP | [Nomor] |",
          "",
          "DESKRIPSI MATA KULIAH",
          "Mata kuliah Ekonomi Kepesantrenan membekali mahasiswa S1 Ekonomi Syariah dengan pemahaman historis, kelembagaan, dan kebijakan pesantren; konsep serta pengelolaan sumber daya dan keuangan pesantren; penguatan wakaf produktif, model bisnis, kewirausahaan, digitalisasi, serta strategi keberlanjutan ekonomi pesantren yang berlandaskan nilai dan etika Islam.",
          "",
          "CAPAIAN PEMBELAJARAN LULUSAN (CPL PRODI)",
          "- CPL-1: Mahasiswa mampu menunjukkan sikap religius dalam praktik ekonomi pesantren berdasarkan ajaran Islam, moral, dan etika dalam kehidupan bermasyarakat.",
          "- CPL-2: Mahasiswa mampu menguasai ruang lingkup pesantren dan ekonomi yang relevan dengan ajaran Islam.",
          "- CPL-3: Mahasiswa mampu mengidentifikasi berbagai upaya pembangunan pesantren dan keberlanjutan ekonomi.",
          "- CPL-4: Mahasiswa mampu menganalisis nilai-nilai pesantren dan kewirausahaan yang berlandaskan etika Islam, inovasi, dan kemandirian.",
          "",
          "STRATEGI PEMBELAJARAN",
          "Pembelajaran dilaksanakan dalam 16 pertemuan (termasuk UTS di minggu ke-8 dan UAS di minggu ke-16) dengan mode blended learning (luring & daring), menggunakan metode ceramah interaktif, diskusi kelompok, Case Study (mengcover minggu ke-2 s.d. ke-5), Problem Based Learning, dan Project Based Learning (minggu ke-14 mengcover minggu ke-9 s.d. ke-13).",
          "",
          "ETIKA PERKULIAHAN",
          "Kedisiplinan: Hadir tepat waktu (toleransi keterlambatan 15 menit), kehadiran minimal 75% untuk mengikuti UAS, serta mengumpulkan tugas sesuai jadwal.",
          "Etika Berpakaian: Berpakaian sopan, rapi, sesuai norma kesusilaan kampus, dan bersepatu."
        ].join("\n")
      },
      {
        chapterGroup: "2. ANALISIS PEMBELAJARAN",
        sectionTitle: "Pemetaan Alur CPL ke CPMK (Minggu 1–16)",
        content: [
          "Pemetaan CPL ke CPMK Mata Kuliah:",
          "CPL-1 & CPL-2 -> CPMK-1 (Minggu 1–3) | CPL-2 & CPL-3 -> CPMK-2 (Minggu 4–7) | CPL-3 -> CPMK-3 (Minggu 9–11) | CPL-4 -> CPMK-4 (Minggu 12–15)",
          "",
          "Alur Pencapaian Kompetensi:",
          "1. CPMK-1 (Minggu 1–3): Sejarah & Perkembangan Pesantren, Tipologi & Struktur Pesantren, serta Peran & Kebijakan tentang Pesantren.",
          "2. CPMK-2 (Minggu 4–7): Konsep Dasar Ekonomi Pesantren, Sumber Daya, Perencanaan, Manajemen Keuangan, dan Wakaf Produktif (termasuk Case Study 1 mencakup Minggu 2–5).",
          "3. MINGGU 8: EVALUASI / UJIAN TENGAH SEMESTER (UTS) — Menguji CPMK 1 & CPMK 2 (Bobot 15%).",
          "4. CPMK-3 (Minggu 9–11): Model Bisnis Ekonomi Berbasis Pesantren, Kewirausahaan Pesantren, dan Digitalisasi Ekonomi Pesantren.",
          "5. CPMK-4 (Minggu 12–15): Pesantren & Ekonomi Berkelanjutan, Tantangan/Solusi, Keberlanjutan Ekonomi (PjBL di Minggu 14), dan Studi Kasus Ekonomi Pesantren Sukses.",
          "6. MINGGU 16: EVALUASI / UJIAN AKHIR SEMESTER (UAS) — Menguji CPMK 3 & CPMK 4 (Bobot 15%)."
        ].join("\n")
      },
      {
        chapterGroup: "3. RENCANA PEMBELAJARAN SEMESTER (RPS)",
        sectionTitle: "Identitas RPS & Otorisasi",
        content: [
          "| Mata Kuliah | Kode | Rumpun MK | Bobot (SKS) | Semester | Tgl Penyusunan |",
          "|---|---|---|---|---|---|",
          "| Ekonomi Kepesantrenan | [Kode MK] | Ekonomi Syariah | T=[2] / P=[0/1] | [Ganjil/Genap] | [Tanggal] |",
          "",
          "Otorisasi Dokumen:",
          "- Pengembang RPS: [Nama Dosen]",
          "- Koordinator RMK: [Nama Koordinator]",
          "- Ka. Prodi Ekonomi Syariah: [Nama Kaprodi]"
        ].join("\n")
      },
      {
        chapterGroup: "3. RENCANA PEMBELAJARAN SEMESTER (RPS)",
        sectionTitle: "Matriks Rencana Pembelajaran (16 Minggu)",
        content: [
          "| Mg | Sub-CPMK | Indikator Penilaian | Kriteria & Teknik | Bentuk, Metode & Media | Materi [Referensi] | Bobot (%) |",
          "|---|---|---|---|---|---|---|",
          "| 1 | Sub-CPMK 1 (CPMK 1): Menjelaskan sejarah dan perkembangan pesantren secara kronologis. | Ketepatan menguraikan fase sejarah dan transformasi pesantren di Indonesia. | Tes: Kuis tertulis singkat. Non-tes: Partisipasi diskusi. | Kuliah luring, ceramah interaktif, diskusi kelas (PPT & LMS). | Sejarah & Perkembangan Pesantren [Dhofier, 2011; Ziemek, 1986] | 5 |",
          "| 2 | Sub-CPMK 2 (CPMK 1): Membedakan tipologi dan struktur organisasi pesantren. | Ketepatan memetakan pesantren salafiyah, khalafiyah, dan struktur kepemimpinannya. | Non-tes: Resume kelompok & bagian awal Case Study 1. | Small Group Discussion & penelusuran literatur daring. | Tipologi & Struktur Pesantren [Dhofier, 2011; Kemenag RI, 2020] | 5 |",
          "| 3 | Sub-CPMK 3 (CPMK 1): Menjelaskan peran dan kebijakan negara tentang pesantren. | Ketepatan menganalisis UU Pesantren dan peran ekonomi pesantren. | Tes: Pertanyaan lisan/kuis. Non-tes: Diskusi regulasi. | Blended Learning, bedah regulasi UU No. 18/2019. | Peran & Kebijakan Pesantren [UU No. 18/2019; Kemenag RI, 2020] | 5 |",
          "| 4 | Sub-CPMK 4 (CPMK 2): Menguraikan konsep dasar ekonomi pesantren berbasis syariah. | Ketepatan menjelaskan prinsip, tujuan, dan nilai religius ekonomi pesantren. | Non-tes: Peta konsep & analisis lanjutan Case Study 1. | Contextual Learning, diskusi kelas, kajian artikel jurnal di LMS. | Konsep Dasar Ekonomi Pesantren [Aziz, 2016; Bank Indonesia, 2020] | 5 |",
          "| 5 | Sub-CPMK 5 (CPMK 2): Mengidentifikasi sumber daya ekonomi pesantren. | Ketepatan memetakan SDM, aset lahan, jaringan alumni, dan modal sosial. | Non-tes: Laporan & presentasi Case Study 1 (mengcover Mg 2–5). | Case Method (diskusi kelompok & presentasi kajian kasus). | Sumber Daya Ekonomi Pesantren [Aziz, 2016; BI, 2020] | 10 |",
          "| 6 | Sub-CPMK 6 (CPMK 2): Menyusun konsep perencanaan ekonomi pesantren. | Ketepatan merumuskan rencana strategis pengembangan unit usaha pesantren. | Non-tes: PBL \"Solusi Masalah Perencanaan Ekonomi pada Pesantren Pemula\". | Problem Based Learning (PBL), konsultasi daring. | Perencanaan & Manajemen Keuangan [BI, 2020; Antonio, 2011] | 5 |",
          "| 7 | Sub-CPMK 7 (CPMK 2): Menganalisis pengelolaan wakaf produktif dalam ekonomi pesantren. | Ketepatan menjelaskan akad, model, dan tata kelola wakaf produktif pesantren. | Tes: Kuis review pra-UTS. Non-tes: Diskusi kelas. | Kuliah luring, diskusi kasus wakaf produktif, video pembelajaran. | Wakaf Produktif Ekonomi Pesantren [Antonio, 2011; BWI, 2021] | 5 |",
          "| 8 | UTS — Evaluasi Tengah Semester | Menguji capaian CPMK 1 & CPMK 2 (Minggu 1–7). | Ujian Tertulis / Studi Kasus Terstruktur | Evaluasi Tengah Semester | Materi Minggu 1–7 | 15 |",
          "| 9 | Sub-CPMK 8 (CPMK 3): Mengidentifikasi model bisnis ekonomi berbasis pesantren. | Ketepatan membandingkan model bisnis koperasi, agribisnis, dan ritel pesantren. | Non-tes: Lembar kerja Business Model Canvas (BMC) pesantren. | Cooperative Learning, bedah model bisnis. | Model Bisnis Ekonomi Pesantren [BI, 2020; Osterwalder, 2010] | 5 |",
          "| 10 | Sub-CPMK 9 (CPMK 3): Menganalisis nilai-nilai kewirausahaan pesantren. | Ketepatan mengaitkan etika Islam, kemandirian, dan inovasi santri. | Non-tes: Diskusi kelompok & analisis profil sociopreneur pesantren. | Discovery Learning, kuliah daring asinkron di LMS. | Kewirausahaan Pesantren [Alma, 2018; Aziz, 2016] | 5 |",
          "| 11 | Sub-CPMK 10 (CPMK 3): Menganalisis digitalisasi ekonomi pesantren. | Ketepatan merancang pemanfaatan e-commerce, QRIS, dan pencatatan digital. | Tes: Kuis tertulis. Non-tes: Simulasi alat digital UMKM pesantren. | Blended Learning, demonstrasi aplikasi kasir/keuangan syariah digital. | Digitalisasi Ekonomi Pesantren [BI, 2020; OJK, 2022] | 5 |",
          "| 12 | Sub-CPMK 11 (CPMK 4): Menguraikan konsep pesantren dengan ekonomi berkelanjutan. | Ketepatan menghubungkan ekonomi pesantren dengan SDGs dan lingkungan. | Non-tes: Resume kritis & diskusi kelompok. | Contextual Learning, kajian jurnal keberlanjutan ekonomi syariah. | Ekonomi Berkelanjutan [Bappenas, 2020; BI, 2020] | 5 |",
          "| 13 | Sub-CPMK 12 (CPMK 4): Menganalisis tantangan dan solusi pengelolaan ekonomi pesantren. | Ketepatan mengidentifikasi kendala manajerial, modal, SDM, serta solusinya. | Non-tes: Matriks SWOT & rekomendasi solusi. | Small Group Discussion, persiapan akhir proyek kelompok. | Tantangan & Solusi Ekonomi Pesantren [Aziz, 2016; Kemenag RI, 2020] | 5 |",
          "| 14 | Sub-CPMK 13 (CPMK 4): Merancang model keberlanjutan ekonomi pesantren. | Ketepatan menghasilkan rancangan proyek yang aplikatif, inovatif, dan islami. | Non-tes: Project Based Learning (PjBL) Model Bisnis Digital & Keberlanjutan (Mg 9–13). | Project Based Learning (PjBL), presentasi produk proyek & umpan balik. | Keberlanjutan Ekonomi Pesantren [BI, 2020; BWI, 2021] | 10 |",
          "| 15 | Sub-CPMK 14 (CPMK 4): Mengevaluasi studi kasus ekonomi pesantren sukses. | Ketepatan menarik pelajaran praktik terbaik (best practice) pesantren mandiri. | Non-tes: Case Study 2 \"Analisis Faktor Kunci Keberhasilan Ekonomi Pesantren Mandiri\". | Case Method, presentasi kelompok & refleksi akhir perkuliahan. | Studi Kasus Ekonomi Pesantren Sukses [BI, 2020; Kemenag RI, 2020] | 5 |",
          "| 16 | UAS — Evaluasi Akhir Semester | Menguji capaian CPMK 3 & CPMK 4 (Minggu 9–15). | Ujian Akhir Semester / Portofolio Proyek | Evaluasi Akhir Semester | Materi Minggu 9–15 (Total Bobot 100%) | 15 |"
        ].join("\n")
      },
      {
        chapterGroup: "3. RENCANA PEMBELAJARAN SEMESTER (RPS)",
        sectionTitle: "Daftar Referensi Utama (Format APA)",
        content: [
          "- Alma, B. (2018). Kewirausahaan. Bandung: Alfabeta.",
          "- Antonio, M. S. (2011). Bank Syariah: Dari Teori ke Praktik. Jakarta: Gema Insani.",
          "- Aziz, A. (2016). Ekonomi Pesantren: Menggali Potensi Kemandirian. Jakarta: RajaGrafindo Persada.",
          "- Bank Indonesia. (2020). Pedoman Kemandirian Ekonomi Pesantren. Jakarta: Departemen Ekonomi dan Keuangan Syariah BI.",
          "- Dhofier, Z. (2011). Tradisi Pesantren: Studi Pandangan Hidup Kyai dan Visinya Mengenai Masa Depan Indonesia. Jakarta: LP3ES.",
          "- Kementerian Agama RI. (2020). Peta Jalan Kemandirian Pesantren. Jakarta: Direktorat Jenderal Pendidikan Islam.",
          "- Republik Indonesia. (2019). Undang-Undang Nomor 18 Tahun 2019 tentang Pesantren. Jakarta: Sekretariat Negara."
        ].join("\n")
      },
      {
        chapterGroup: "4. RUBRIK PENILAIAN PENCAPAIAN CPMK",
        sectionTitle: "Rubrik Penilaian CPMK (Skala 0–100)",
        content: [
          "Rubrik penilaian ini digunakan untuk mengukur pencapaian tugas, studi kasus, dan proyek mahasiswa pada mata kuliah yang diampu:",
          "",
          "| Kriteria | Beginning (0–30) | Developing (31–50) | Proficient (51–79) | Exemplary (80–100) |",
          "|---|---|---|---|---|",
          "| Deskripsi | Deskripsi konsep tidak jelas, tidak terstruktur, dan banyak kekeliruan. | Deskripsi cukup terbaca namun belum lengkap dan kurang sistematis. | Deskripsi jelas, runtut, dan sesuai dengan ruang lingkup materi. | Deskripsi sangat jelas, sistematis, mendalam, dan kaya contoh kontekstual. |",
          "| Pemahaman | Pemahaman sangat terbatas terhadap teori dan nilai Islam terkait. | Memahami konsep dasar namun kesulitan mengaitkan dengan praktik lapangan. | Memahami teori dan prinsip syariah dengan baik serta mampu menerapkannya. | Menguasai teori, regulasi, dan praktik ekonomi pesantren secara komprehensif. |",
          "| Kelengkapan | Komponen analisis/tugas sangat kurang (banyak bagian utama hilang). | Hanya memenuhi sebagian kecil komponen tugas yang diminta. | Seluruh komponen utama terpenuhi sesuai instruksi tugas. | Sangat lengkap dengan data pendukung, referensi mutakhir, dan solusi kreatif. |",
          "| Relevansi | Isi tidak relevan dengan topik dan target CPMK. | Sebagian kecil isi relevan, namun fokus kajian masih melebar. | Relevan dengan studi kasus, masalah, dan CPMK yang ditargetkan. | Sangat relevan, tajam, aplikatif, serta memberikan nilai tambah strategis. |"
        ].join("\n")
      },
      {
        chapterGroup: "5. RENCANA TUGAS MAHASISWA (RTM) — PJBL",
        sectionTitle: "Rencana Tugas Mahasiswa (Project Based Learning)",
        content: [
          "| Komponen RTM | Uraian Tugas |",
          "|---|---|",
          "| Mata Kuliah / Kode | Ekonomi Kepesantrenan / [Kode] |",
          "| Bentuk Tugas | Project Based Learning (PjBL) |",
          "| Judul Tugas | Rancangan Model Bisnis Digital dan Keberlanjutan Ekonomi Pesantren (Minggu ke-14) |",
          "| Sub-CPMK | Mengcover materi Minggu ke-9 s.d. Minggu ke-13 (Model Bisnis, Kewirausahaan, Digitalisasi, Ekonomi Berkelanjutan, Tantangan & Solusi). |",
          "| Format Luaran | Proposal model bisnis pesantren (format dokumen PDF) + Business Model Canvas (BMC) + slide presentasi kelompok. |",
          "| Indikator Penilaian | Ketepatan analisis model bisnis (30%), inovasi digital & prinsip syariah (30%), kelayakan keberlanjutan (20%), kualitas presentasi (20%). |"
        ].join("\n")
      }
    ];
  }
  if (docType === "MAKALAH" && tpl === "IAZ_MAKALAH_WAJIB") {
    return [
      { chapterGroup: "AWAL", sectionTitle: "Kata Pengantar" },
      { chapterGroup: "BAB I PENDAHULUAN", sectionTitle: "1.1 Latar Belakang" },
      { chapterGroup: "BAB I PENDAHULUAN", sectionTitle: "1.2 Rumusan Masalah" },
      { chapterGroup: "BAB I PENDAHULUAN", sectionTitle: "1.3 Tujuan Penulisan" },
      { chapterGroup: "BAB I PENDAHULUAN", sectionTitle: "1.4 Metode Penulisan" },
      { chapterGroup: "BAB II PEMBAHASAN", sectionTitle: "2.1 Pembahasan Pertama" },
      { chapterGroup: "BAB II PEMBAHASAN", sectionTitle: "2.2 Pembahasan Kedua" },
      { chapterGroup: "BAB II PEMBAHASAN", sectionTitle: "2.3 Pembahasan Ketiga" },
      { chapterGroup: "BAB III PENUTUP", sectionTitle: "3.1 Kesimpulan" },
      { chapterGroup: "BAB III PENUTUP", sectionTitle: "3.2 Saran" },
      { chapterGroup: "LAMPIRAN", sectionTitle: "Lampiran" }
    ];
  }
  if (docType === "SKRIPSI" && tpl === "LAPORAN_PENELITIAN") {
    return [
      {
        chapterGroup: "AWAL",
        sectionTitle: "Kata Pengantar",
        content: "Assalamu'alaikum Warahmatullahi Wabarakatuh\n\nPenulis ucapkan hamdan wa syukron lillah atas limpahan rahmat dan bimbingan Allah SWT, penelitian ini dapat selesai dengan baik. Semoga hasil penelitian ini bermanfaat bagi semuanya. Sholawat dan salam semoga tetap tercurahkan kepada junjungan kita Nabi Agung Muhammad SAW yang telah membimbing kita minadz al dzulum ila an-nur."
      },
      {
        chapterGroup: "AWAL",
        sectionTitle: "Abstrak & Abstract",
        content: "Abstrak:\n[Ringkasan penelitian dalam satu paragraf 150-250 kata memuat latar belakang masalah, tujuan penelitian, metode penelitian, hasil/temuan utama, serta kesimpulan dan rekomendasi singkat.]\nKata Kunci: [kata kunci 1], [kata kunci 2], [kata kunci 3], [kata kunci 4]\n\nAbstract:\n[Write an English translation of the Indonesian abstract in one paragraph covering background, research purpose, methodology, main findings, and brief recommendations.]\nKeywords: [keyword 1], [keyword 2], [keyword 3], [keyword 4]"
      },
      { chapterGroup: "BAB I PENDAHULUAN", sectionTitle: "A. Latar Belakang" },
      { chapterGroup: "BAB I PENDAHULUAN", sectionTitle: "B. Rumusan Masalah" },
      { chapterGroup: "BAB I PENDAHULUAN", sectionTitle: "C. Tujuan Penelitian" },
      { chapterGroup: "BAB I PENDAHULUAN", sectionTitle: "D. Kajian Terdahulu" },
      { chapterGroup: "BAB II KAJIAN PUSTAKA", sectionTitle: "A. Konsep Topik Utama 1" },
      { chapterGroup: "BAB II KAJIAN PUSTAKA", sectionTitle: "B. Konsep Topik Utama 2" },
      { chapterGroup: "BAB II KAJIAN PUSTAKA", sectionTitle: "C. Perspektif Hukum/Teori A" },
      { chapterGroup: "BAB II KAJIAN PUSTAKA", sectionTitle: "D. Perspektif Hukum/Teori B" },
      { chapterGroup: "BAB II KAJIAN PUSTAKA", sectionTitle: "E. Kerangka Berfikir Penelitian" },
      { chapterGroup: "BAB III METODOLOGI PENELITIAN", sectionTitle: "A. Pendekatan dan Jenis Penelitian" },
      { chapterGroup: "BAB III METODOLOGI PENELITIAN", sectionTitle: "B. Kehadiran Peneliti" },
      { chapterGroup: "BAB III METODOLOGI PENELITIAN", sectionTitle: "C. Jenis dan Sumber Data" },
      { chapterGroup: "BAB III METODOLOGI PENELITIAN", sectionTitle: "D. Teknik Pengumpulan Data" },
      { chapterGroup: "BAB III METODOLOGI PENELITIAN", sectionTitle: "E. Teknik Analisis Data" },
      { chapterGroup: "BAB III METODOLOGI PENELITIAN", sectionTitle: "F. Rencana Pembahasan" },
      { chapterGroup: "BAB III METODOLOGI PENELITIAN", sectionTitle: "G. Pengecekan Keabsahan Data" },
      { chapterGroup: "BAB IV HASIL DAN PEMBAHASAN", sectionTitle: "A. Dampak dan Kondisi Aktual Masalah Penelitian" },
      { chapterGroup: "BAB IV HASIL DAN PEMBAHASAN", sectionTitle: "B. Hasil Penelitian" },
      { chapterGroup: "BAB V PEMBAHASAN", sectionTitle: "A. Pengertian Topik Utama" },
      { chapterGroup: "BAB V PEMBAHASAN", sectionTitle: "B. Dampak Topik terhadap Objek Penelitian" },
      { chapterGroup: "BAB V PEMBAHASAN", sectionTitle: "C. Perspektif Hukum/Teori A" },
      { chapterGroup: "BAB V PEMBAHASAN", sectionTitle: "D. Perspektif Hukum/Teori B" },
      { chapterGroup: "BAB V PEMBAHASAN", sectionTitle: "E. Problematika dan Tantangan" },
      { chapterGroup: "BAB V PEMBAHASAN", sectionTitle: "F. Upaya Solusi dan Perlindungan" },
      { chapterGroup: "BAB VI PENUTUP", sectionTitle: "A. Kesimpulan" },
      { chapterGroup: "BAB VI PENUTUP", sectionTitle: "B. Saran" },
      { chapterGroup: "LAMPIRAN", sectionTitle: "Lampiran 1 Dokumentasi Penelitian" }
    ];
  }
  if (docType === "JURNAL" && tpl === "ABDI_UNISAP") {
    return [
      { chapterGroup: "ABSTRAK", sectionTitle: "Abstrak" },
      { chapterGroup: "PENDAHULUAN", sectionTitle: "Pendahuluan" },
      { chapterGroup: "METODE PELAKSANAAN", sectionTitle: "Metode Pelaksanaan" },
      { chapterGroup: "HASIL DAN PEMBAHASAN", sectionTitle: "Hasil dan Pembahasan" },
      { chapterGroup: "PENUTUP", sectionTitle: "Penutup" },
      { chapterGroup: "UCAPAN TERIMA KASIH", sectionTitle: "Ucapan Terima Kasih" },
      { chapterGroup: "PERNYATAAN", sectionTitle: "Pernyataan Penggunaan AI" },
      { chapterGroup: "PERNYATAAN", sectionTitle: "Kontribusi Penulis" },
      { chapterGroup: "PERNYATAAN", sectionTitle: "Pendanaan" },
      { chapterGroup: "PERNYATAAN", sectionTitle: "Konflik Kepentingan" }
    ];
  }
  if (docType === "JURNAL" && tpl === "ICHES_CONFERENCE") {
    return [
      { chapterGroup: "ABSTRAK", sectionTitle: "Abstract & Abstrak" },
      { chapterGroup: "A. PENDAHULUAN/ INTRODUCTION", sectionTitle: "A. Pendahuluan/ Introduction" },
      { chapterGroup: "B. METODE/ RESEARCH METHOD", sectionTitle: "B. Metode/ Research Method" },
      { chapterGroup: "C. HASIL DAN PEMBAHASAN/ RESULTS AND DISCUSSION", sectionTitle: "1. Hasil/ Results" },
      { chapterGroup: "C. HASIL DAN PEMBAHASAN/ RESULTS AND DISCUSSION", sectionTitle: "2. Pembahasan/ Discussion" },
      { chapterGroup: "D. KESIMPULAN/ CONCLUSION", sectionTitle: "D. Kesimpulan/ Conclusion" }
    ];
  }
  if (docType === "JURNAL") {
    return [
      { chapterGroup: "ABSTRAK", sectionTitle: "Abstract & Abstrak" },
      { chapterGroup: "PENDAHULUAN", sectionTitle: "Pendahuluan" },
      { chapterGroup: "METODE PENELITIAN", sectionTitle: "Metode Penelitian" },
      { chapterGroup: "HASIL DAN PEMBAHASAN", sectionTitle: "Hasil dan Pembahasan" },
      { chapterGroup: "KESIMPULAN", sectionTitle: "Kesimpulan" }
    ];
  }
  if (docType === "SKRIPSI") {
    return [
      { chapterGroup: "AWAL", sectionTitle: "Abstrak" },
      { chapterGroup: "AWAL", sectionTitle: "Kata Pengantar" },
      { chapterGroup: "BAB I PENDAHULUAN", sectionTitle: "1.1 Latar Belakang" },
      { chapterGroup: "BAB I PENDAHULUAN", sectionTitle: "1.2 Rumusan Masalah" },
      { chapterGroup: "BAB I PENDAHULUAN", sectionTitle: "1.3 Tujuan Penelitian" },
      { chapterGroup: "BAB I PENDAHULUAN", sectionTitle: "1.4 Manfaat Penelitian" },
      { chapterGroup: "BAB II TINJAUAN PUSTAKA", sectionTitle: "2.1 Landasan Teori" },
      { chapterGroup: "BAB II TINJAUAN PUSTAKA", sectionTitle: "2.2 Penelitian Terdahulu" },
      { chapterGroup: "BAB II TINJAUAN PUSTAKA", sectionTitle: "2.3 Kerangka Pemikiran" },
      { chapterGroup: "BAB III METODOLOGI PENELITIAN", sectionTitle: "3.1 Jenis dan Pendekatan Penelitian" },
      { chapterGroup: "BAB III METODOLOGI PENELITIAN", sectionTitle: "3.2 Metode Pengumpulan Data" },
      { chapterGroup: "BAB III METODOLOGI PENELITIAN", sectionTitle: "3.3 Teknik Analisis Data" },
      { chapterGroup: "BAB IV HASIL DAN PEMBAHASAN", sectionTitle: "4.1 Hasil Penelitian" },
      { chapterGroup: "BAB IV HASIL DAN PEMBAHASAN", sectionTitle: "4.2 Pembahasan" },
      { chapterGroup: "BAB V PENUTUP", sectionTitle: "5.1 Kesimpulan" },
      { chapterGroup: "BAB V PENUTUP", sectionTitle: "5.2 Saran" }
    ];
  }
  // MAKALAH (tanpa abstrak sesuai EYD V SkripsiKu)
  return [
    { chapterGroup: "AWAL", sectionTitle: "Kata Pengantar" },
    { chapterGroup: "BAB I PENDAHULUAN", sectionTitle: "1.1 Latar Belakang" },
    { chapterGroup: "BAB I PENDAHULUAN", sectionTitle: "1.2 Rumusan Masalah" },
    { chapterGroup: "BAB I PENDAHULUAN", sectionTitle: "1.3 Tujuan Penulisan" },
    { chapterGroup: "BAB I PENDAHULUAN", sectionTitle: "1.4 Metode Penulisan" },
    { chapterGroup: "BAB II PEMBAHASAN", sectionTitle: "2.1 Pembahasan" },
    { chapterGroup: "BAB III PENUTUP", sectionTitle: "3.1 Kesimpulan" },
    { chapterGroup: "BAB III PENUTUP", sectionTitle: "3.2 Saran" }
  ];
}

// ---------------- Citation Formatter ----------------
export function formatInTextCitation(ref, style = "APA7", index = 1) {
  const firstAuthor = String(ref.authors || "Anonim")
    .split(";")[0]
    .split(",")[0]
    .trim();
  const year = ref.year || "t.t.";
  if (style === "IEEE") return `[${index}]`;
  if (style === "CHICAGO") return `(${firstAuthor} ${year})`;
  if (style === "HARVARD") return `(${firstAuthor}, ${year})`;
  return `(${firstAuthor}, ${year})`;
}

export function formatBibliographyEntry(ref, style = "APA7", index = 1) {
  const authors = ref.authors || "Penulis Tidak Tercantum";
  const year = ref.year || "t.t.";
  const title = ref.title || "Tanpa Judul";
  const journal = ref.journalName || "";
  const vol = ref.volume ? `${ref.volume}` : "";
  const issue = ref.issue ? `(${ref.issue})` : "";
  const pages = ref.pages && !ref.pages.includes("Belum") ? ref.pages : "";
  const doi = ref.doi ? `https://doi.org/${String(ref.doi).replace(/^https?:\/\/doi\.org\//i, "")}` : "";

  if (style === "IEEE") {
    return `[${index}] ${authors}, "${title}," ${journal ? journal + ", " : ""}${vol ? "vol. " + vol + ", " : ""}${issue ? "no. " + ref.issue + ", " : ""}${pages ? "pp. " + pages + ", " : ""}${year}.${doi ? " doi: " + ref.doi : ""}`.replace(/\s+/g, " ").trim();
  }
  if (style === "CHICAGO") {
    return `${authors}. "${title}." ${journal}${vol ? " " + vol : ""}${ref.issue ? ", no. " + ref.issue : ""} (${year})${pages ? ": " + pages : ""}.${doi ? " " + doi : ""}`.replace(/\s+/g, " ").trim();
  }
  if (style === "HARVARD") {
    return `${authors} (${year}) '${title}', ${journal}${vol ? ", " + vol + issue : ""}${pages ? ", pp. " + pages : ""}.${doi ? " Available at: " + doi : ""}`.replace(/\s+/g, " ").trim();
  }
  // APA 7
  return `${authors} (${year}). ${title}. ${journal}${vol ? ", " + vol + issue : ""}${pages ? ", " + pages : ""}.${doi ? " " + doi : ""}`.replace(/\s+/g, " ").trim();
}

export function buildBibliographyText(refs, style = "APA7") {
  if (!refs.length) return "Belum ada referensi tersimpan.";
  return refs.map((r, i) => formatBibliographyEntry(r, style, i + 1)).join("\n\n");
}

// ---------------- EYD V Text Cleanup ----------------
export function cleanIndonesianAcademicText(raw) {
  let t = String(raw ?? "");
  t = t.replace(/\r\n/g, "\n");
  t = t.replace(/^#{1,6}\s*/gm, "");
  t = t.replace(/\*\*/g, "").replace(/__/g, "").replace(/```/g, "");
  t = t.replace(/[ \t]+/g, " ");
  t = t.replace(/\s+([,.;:!?])/g, "$1");
  t = t.replace(/([,.;:!?])([^\s\d"\')\]])/g, "$1 $2");
  t = t.replace(/\bdi\s+(atas|bawah|dalam|luar|samping|antara|mana|sana|sini|situ|rumah|kampus|sekolah|indonesia)\b/gi, "di $1");
  t = t.replace(/\b(tersebut|yaitu|yakni|adalah)\s*,/gi, "$1");
  t = t.replace(/\n{3,}/g, "\n\n");
  return t.trim();
}

// ---------------- Pure-JS Real .DOCX Exporter ----------------
function cmToTwips(cm) {
  return Math.round((Number(cm) || 3) * 566.929);
}

function docParagraphXml(text, opts = {}) {
  const font = xmlEsc(opts.font || "Times New Roman");
  const sz = Math.round((Number(opts.sizePt) || 12) * 2);
  const line = Math.round((Number(opts.lineSpacing) || 1.5) * 240);
  const align = opts.align || "both";
  const bold = opts.bold ? "<w:b/>" : "";
  const italic = opts.italic ? "<w:i/>" : "";
  const spaceAfter = opts.spaceAfter ?? 120;
  const firstLine = opts.firstLine ? ` w:firstLine="${opts.firstLine}"` : "";
  const hanging = opts.hanging ? ` w:left="720" w:hanging="720"` : "";
  const pageBreakBefore = opts.pageBreakBefore ? "<w:pageBreakBefore/>" : "";

  return `<w:p>
    <w:pPr>
      ${pageBreakBefore}
      <w:spacing w:after="${spaceAfter}" w:line="${line}" w:lineRule="auto"/>
      ${hanging || opts.firstLine ? `<w:ind${hanging || firstLine}/>` : ""}
      <w:jc w:val="${align}"/>
    </w:pPr>
    <w:r>
      <w:rPr>
        <w:rFonts w:ascii="${font}" w:hAnsi="${font}" w:cs="${font}"/>
        ${bold}${italic}
        <w:sz w:val="${sz}"/>
        <w:szCs w:val="${sz}"/>
      </w:rPr>
      <w:t xml:space="preserve">${xmlEsc(text)}</w:t>
    </w:r>
  </w:p>`;
}

function parsePipeTable(block) {
  const lines = String(block || "").split("\n").map((l) => l.trim()).filter(Boolean);
  if (lines.length < 2 || !lines.every((l) => l.startsWith("|") && l.endsWith("|"))) return null;
  const rows = [];
  lines.forEach((line, idx) => {
    const rawCells = line.slice(1, -1).split("|").map((c) => c.trim());
    const isSeparator = idx === 1 && rawCells.every((c) => /^:?-+:?$/.test(c));
    if (!isSeparator) rows.push(rawCells);
  });
  return rows.length ? rows : null;
}

function docTableXml(rows, font, sizePt) {
  if (!rows.length) return "";
  const sz = Math.max(16, Math.round((Number(sizePt) || 12) * 2) - 2);
  const escFont = xmlEsc(font || "Times New Roman");
  const trs = rows.map((row, rIdx) => {
    const isHeader = rIdx === 0;
    const tcs = row.map((cell) => `
      <w:tc>
        <w:tcPr>
          ${isHeader ? `<w:shd w:val="clear" w:color="auto" w:fill="E8F0ED"/>` : ""}
          <w:tcMar>
            <w:top w:w="90" w:type="dxa"/><w:left w:w="120" w:type="dxa"/>
            <w:bottom w:w="90" w:type="dxa"/><w:right w:w="120" w:type="dxa"/>
          </w:tcMar>
        </w:tcPr>
        <w:p>
          <w:pPr><w:spacing w:after="40" w:line="260" w:lineRule="auto"/></w:pPr>
          <w:r>
            <w:rPr>
              <w:rFonts w:ascii="${escFont}" w:hAnsi="${escFont}" w:cs="${escFont}"/>
              ${isHeader ? "<w:b/>" : ""}
              <w:sz w:val="${sz}"/><w:szCs w:val="${sz}"/>
            </w:rPr>
            <w:t xml:space="preserve">${xmlEsc(cell)}</w:t>
          </w:r>
        </w:p>
      </w:tc>`).join("");
    return `<w:tr>${tcs}</w:tr>`;
  }).join("");
  return `<w:tbl>
    <w:tblPr>
      <w:tblW w:w="9000" w:type="dxa"/>
      <w:tblBorders>
        <w:top w:val="single" w:sz="4" w:space="0" w:color="444444"/>
        <w:left w:val="single" w:sz="4" w:space="0" w:color="444444"/>
        <w:bottom w:val="single" w:sz="4" w:space="0" w:color="444444"/>
        <w:right w:val="single" w:sz="4" w:space="0" w:color="444444"/>
        <w:insideH w:val="single" w:sz="4" w:space="0" w:color="888888"/>
        <w:insideV w:val="single" w:sz="4" w:space="0" w:color="888888"/>
      </w:tblBorders>
    </w:tblPr>
    ${trs}
  </w:tbl>`;
}

function getCoverHeadingLabel(docObj) {
  switch (String(docObj.campusTemplate || "").toUpperCase()) {
    case "LAPORAN_PKM_IAZ":
      return "LAPORAN KEGIATAN PENGABDIAN KEPADA MASYARAKAT (PKM)";
    case "PROPOSAL_PENELITIAN_IKHAS":
      return "PROPOSAL PENELITIAN";
    case "PROPOSAL_PKM_IAZ":
      return "PROPOSAL PENGABDIAN KEPADA MASYARAKAT";
    case "PROPOSAL_SKRIPSI_IAZ":
      return "PROPOSAL SKRIPSI";
    case "RPS_OBE_DOSEN":
      return "PERANGKAT PEMBELAJARAN BERBASIS OBE";
    default:
      if (docObj.docType === "SKRIPSI") return "SKRIPSI";
      if (docObj.docType === "JURNAL") return "ARTIKEL JURNAL ILMIAH";
      return "MAKALAH";
  }
}

export function exportDocumentToDocx(docObj, sections, refs) {
  const font = docObj.fontName || "Times New Roman";
  const sizePt = Number(docObj.fontSizePt) || 12;
  const lineSpacing = Number(docObj.lineSpacing) || 1.5;
  const topT = cmToTwips(docObj.marginTopCm ?? 4);
  const leftT = cmToTwips(docObj.marginLeftCm ?? 4);
  const rightT = cmToTwips(docObj.marginRightCm ?? 3);
  const bottomT = cmToTwips(docObj.marginBottomCm ?? 3);

  const paras = [];
  // Cover Page (for MAKALAH / SKRIPSI)
  if (docObj.docType !== "JURNAL") {
    paras.push(docParagraphXml(getCoverHeadingLabel(docObj), { font, sizePt: sizePt + 2, bold: true, align: "center", spaceAfter: 240 }));
    paras.push(docParagraphXml((docObj.title || "Judul Naskah").toUpperCase(), { font, sizePt: sizePt + 2, bold: true, align: "center", spaceAfter: 160 }));
    if (docObj.subtitle) {
      paras.push(docParagraphXml(docObj.subtitle, { font, sizePt, italic: true, align: "center", spaceAfter: 240 }));
    }
    if (docObj.courseName) {
      paras.push(docParagraphXml(`Mata Kuliah: ${docObj.courseName}`, { font, sizePt, align: "center", spaceAfter: 240 }));
    }
    if (docObj.lecturerName) {
      paras.push(docParagraphXml(`Dosen Pengampu: ${docObj.lecturerName}`, { font, sizePt, align: "center", spaceAfter: 360 }));
    }
    paras.push(docParagraphXml("Disusun oleh:", { font, sizePt, align: "center", spaceAfter: 80 }));
    paras.push(docParagraphXml(`${docObj.authorName || "Penulis"}${docObj.nim ? " — " + docObj.nim : ""}`, { font, sizePt, bold: true, align: "center", spaceAfter: 520 }));
    if (docObj.studyProgram) paras.push(docParagraphXml(docObj.studyProgram.toUpperCase(), { font, sizePt, bold: true, align: "center", spaceAfter: 60 }));
    if (docObj.faculty) paras.push(docParagraphXml(docObj.faculty.toUpperCase(), { font, sizePt, bold: true, align: "center", spaceAfter: 60 }));
    if (docObj.campusName) paras.push(docParagraphXml(docObj.campusName.toUpperCase(), { font, sizePt, bold: true, align: "center", spaceAfter: 60 }));
    paras.push(docParagraphXml(String(docObj.year || new Date().getFullYear()), { font, sizePt, bold: true, align: "center", spaceAfter: 200 }));
  } else {
    paras.push(docParagraphXml(docObj.title || "Judul Artikel Jurnal", { font, sizePt: sizePt + 3, bold: true, align: "center", spaceAfter: 100 }));
    paras.push(docParagraphXml(`${docObj.authorName || "Penulis"}${docObj.campusName ? " • " + docObj.campusName : ""}`, { font, sizePt: sizePt - 1, align: "center", spaceAfter: 180 }));
  }

  let lastChapter = "";
  const sorted = [...sections].sort((a, b) => (a.orderIndex ?? 0) - (b.orderIndex ?? 0));
  sorted.forEach((sec, idx) => {
    const isNewChapter = sec.chapterGroup && sec.chapterGroup !== lastChapter;
    if (isNewChapter) {
      const breakPage = docObj.docType !== "JURNAL" && (idx === 0 || sec.chapterGroup.startsWith("BAB") || /^\d+\.\s/.test(sec.chapterGroup) || sec.chapterGroup === "BAGIAN AWAL" || sec.chapterGroup === "AWAL");
      paras.push(docParagraphXml(sec.chapterGroup, { font, sizePt: sizePt + 1, bold: true, align: "center", spaceAfter: 120, pageBreakBefore: breakPage }));
      lastChapter = sec.chapterGroup;
    }
    if (sec.sectionTitle && sec.sectionTitle !== sec.chapterGroup) {
      paras.push(docParagraphXml(sec.sectionTitle, { font, sizePt, bold: true, align: "left", spaceAfter: 80 }));
    }
    const blocks = String(sec.content || "").split(/\n\s*\n/).map((b) => b.trim()).filter(Boolean);
    if (!blocks.length) {
      paras.push(docParagraphXml("(Bagian ini belum diisi)", { font, sizePt, italic: true, align: "left", spaceAfter: 120 }));
    } else {
      blocks.forEach((p) => {
        const tbl = parsePipeTable(p);
        if (tbl) {
          paras.push(docTableXml(tbl, font, sizePt));
          paras.push(docParagraphXml("", { font, sizePt, spaceAfter: 80 }));
        } else {
          const lines = p.split("\n").map((l) => l.trim()).filter(Boolean);
          if (lines.length > 1 && lines.some((l) => /^(\d+\.|-|\*|[A-Z][A-Z\s/]+:?)$/.test(l) || l.includes(" : "))) {
            lines.forEach((line) => {
              paras.push(docParagraphXml(line, { font, sizePt, lineSpacing, align: "left", spaceAfter: 60 }));
            });
          } else {
            paras.push(docParagraphXml(p.replace(/\n+/g, " "), { font, sizePt, lineSpacing, align: "both", firstLine: 720, spaceAfter: 120 }));
          }
        }
      });
    }
  });

  if (refs && refs.length) {
    paras.push(docParagraphXml("DAFTAR PUSTAKA", { font, sizePt: sizePt + 1, bold: true, align: "center", spaceAfter: 160, pageBreakBefore: docObj.docType !== "JURNAL" }));
    refs.forEach((r, i) => {
      paras.push(docParagraphXml(formatBibliographyEntry(r, docObj.citationStyle || "APA7", i + 1), { font, sizePt, lineSpacing: 1.0, align: "both", hanging: true, spaceAfter: 140 }));
    });
  }

  const documentXml = `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:body>
    ${paras.join("\n")}
    <w:sectPr>
      <w:pgSz w:w="11906" w:h="16838"/>
      <w:pgMar w:top="${topT}" w:right="${rightT}" w:bottom="${bottomT}" w:left="${leftT}" w:header="708" w:footer="708" w:gutter="0"/>
      ${Number(docObj.journalColumns) === 2 ? `<w:cols w:num="2" w:space="420"/>` : `<w:cols w:space="708"/>`}
    </w:sectPr>
  </w:body>
</w:document>`;

  const entries = [
    {
      name: "[Content_Types].xml",
      content: `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
</Types>`
    },
    {
      name: "_rels/.rels",
      content: `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
</Relationships>`
    },
    {
      name: "word/document.xml",
      content: documentXml
    }
  ];

  const blob = buildStoredZip(entries, "application/vnd.openxmlformats-officedocument.wordprocessingml.document");
  const safeName = (docObj.title || "SkripsiKu_Naskah").replace(/[^a-zA-Z0-9_-]+/g, "_").slice(0, 55);
  downloadBlob(blob, `${safeName}.docx`);
}

export function buildAcademicHtmlDocument(docObj, sections, refs) {
  const esc = (s) => xmlEsc(s);
  const sorted = [...sections].sort((a, b) => (a.orderIndex ?? 0) - (b.orderIndex ?? 0));
  let lastChapter = "";
  const bodyHtml = sorted.map((s) => {
    let chunk = "";
    if (s.chapterGroup && s.chapterGroup !== lastChapter) {
      chunk += `<h2 style="text-align:center;margin-top:26px">${esc(s.chapterGroup)}</h2>`;
      lastChapter = s.chapterGroup;
    }
    if (s.sectionTitle && s.sectionTitle !== s.chapterGroup) {
      chunk += `<h3>${esc(s.sectionTitle)}</h3>`;
    }
    const paras = String(s.content || "").split(/\n\s*\n/).map((b) => b.trim()).filter(Boolean);
    chunk += paras.length
      ? paras.map((p) => {
          const tbl = parsePipeTable(p);
          if (tbl) {
            const thead = `<thead><tr>${tbl[0].map((c) => `<th>${esc(c)}</th>`).join("")}</tr></thead>`;
            const tbody = `<tbody>${tbl.slice(1).map((r) => `<tr>${r.map((c) => `<td>${esc(c)}</td>`).join("")}</tr>`).join("")}</tbody>`;
            return `<table style="width:100%;border-collapse:collapse;margin:10px 0;font-size:${Math.max(9, (Number(docObj.fontSizePt) || 12) - 1)}pt">${thead}${tbody}</table>`;
          }
          const lines = p.split("\n").map((l) => l.trim()).filter(Boolean);
          if (lines.length > 1) {
            return `<div style="margin:0 0 10px">${lines.map((l) => `<p style="margin:0 0 4px;text-align:justify">${esc(l)}</p>`).join("")}</div>`;
          }
          return `<p style="text-align:justify;text-indent:1.25cm;margin:0 0 10px">${esc(p)}</p>`;
        }).join("")
      : `<p style="color:#666;font-style:italic">(Belum diisi)</p>`;
    return chunk;
  }).join("\n");

  const refsHtml = refs?.length
    ? `<h2 style="text-align:center;margin-top:32px;page-break-before:always">DAFTAR PUSTAKA</h2>` +
      refs.map((r, i) => `<p style="padding-left:1.25cm;text-indent:-1.25cm;margin:0 0 10px;text-align:justify">${esc(formatBibliographyEntry(r, docObj.citationStyle || "APA7", i + 1))}</p>`).join("")
    : "";

  return `<!DOCTYPE html><html lang="id"><head><meta charset="UTF-8"/><title>${esc(docObj.title)}</title>
  <style>body{font-family:"${esc(docObj.fontName || "Times New Roman")}",serif;font-size:${Number(docObj.fontSizePt) || 12}pt;line-height:${Number(docObj.lineSpacing) || 1.5};max-width:21cm;margin:0 auto;padding:${docObj.marginTopCm ?? 4}cm ${docObj.marginRightCm ?? 3}cm ${docObj.marginBottomCm ?? 3}cm ${docObj.marginLeftCm ?? 4}cm;color:#000}table th,table td{border:1px solid #333;padding:6px 8px;vertical-align:top;text-align:left}table th{background:#E8F0ED;font-weight:700}@media print{body{padding:0}@page{size:A4;margin:${docObj.marginTopCm ?? 4}cm ${docObj.marginRightCm ?? 3}cm ${docObj.marginBottomCm ?? 3}cm ${docObj.marginLeftCm ?? 4}cm}}</style>
  </head><body>
  <div style="text-align:center;margin-bottom:28px;${docObj.docType !== "JURNAL" ? "page-break-after:always;padding-top:40px;" : ""}">
    <p><strong>${esc(getCoverHeadingLabel(docObj))}</strong></p>
    <h1 style="font-size:15pt">${esc(docObj.title)}</h1>
    ${docObj.subtitle ? `<p><em>${esc(docObj.subtitle)}</em></p>` : ""}
    ${/(IAZ|IKHAS|ABU ZAIRI|RPS_OBE_DOSEN)/i.test(`${docObj.campusTemplate || ""} ${docObj.campusName || ""}`) ? `<img src="./assets/iaz-logo.png" alt="Logo Institut KH. Abu Zairi" style="width:130px;height:auto;margin:20px auto;display:block"/>` : ""}
    ${docObj.courseName ? `<p>Mata Kuliah: ${esc(docObj.courseName)}</p>` : ""}
    ${docObj.lecturerName ? `<p>Dosen Pengampu: ${esc(docObj.lecturerName)}</p>` : ""}
    <p style="margin-top:24px"><strong>${esc(docObj.authorName || "")}${docObj.nim ? " (" + esc(docObj.nim) + ")" : ""}</strong></p>
    <p>${esc([docObj.studyProgram, docObj.faculty, docObj.campusName, docObj.year].filter(Boolean).join(" • "))}</p>
  </div>
  ${bodyHtml}
  ${refsHtml}
  </body></html>`;
}

export function exportDocumentToHtml(docObj, sections, refs) {
  const html = buildAcademicHtmlDocument(docObj, sections, refs);
  const safeName = (docObj.title || "SkripsiKu_Naskah").replace(/[^a-zA-Z0-9_-]+/g, "_").slice(0, 55);
  downloadBlob(new Blob([html], { type: "text/html;charset=utf-8" }), `${safeName}.html`);
}

export function exportDocumentToTxt(docObj, sections, refs) {
  const lines = [
    `${docObj.docType}: ${docObj.title}`,
    docObj.subtitle || "",
    `Penulis: ${docObj.authorName || "-"} ${docObj.nim ? "(" + docObj.nim + ")" : ""}`,
    `Kampus: ${docObj.campusName || "-"} • Tahun: ${docObj.year || ""}`,
    "========================================",
    ""
  ];
  [...sections].sort((a, b) => (a.orderIndex ?? 0) - (b.orderIndex ?? 0)).forEach((s) => {
    lines.push(`[${s.chapterGroup}] ${s.sectionTitle}`);
    lines.push(s.content || "(Kosong)");
    lines.push("");
  });
  if (refs?.length) {
    lines.push("DAFTAR PUSTAKA");
    lines.push(buildBibliographyText(refs, docObj.citationStyle || "APA7"));
  }
  const safeName = (docObj.title || "SkripsiKu_Naskah").replace(/[^a-zA-Z0-9_-]+/g, "_").slice(0, 55);
  downloadBlob(new Blob([lines.join("\n")], { type: "text/plain;charset=utf-8" }), `${safeName}.txt`);
}

export function printDocumentAsPdf(docObj, sections, refs) {
  const html = buildAcademicHtmlDocument(docObj, sections, refs);
  const win = window.open("", "_blank");
  if (win) {
    win.document.open();
    win.document.write(html);
    win.document.close();
    setTimeout(() => {
      win.focus();
      win.print();
    }, 250);
    return;
  }
  // Popup blocked fallback (iOS Safari): print inline container.
  const container = document.getElementById("printDeckContainer");
  if (container) {
    const match = html.match(/<body>([\s\S]*?)<\/body>/i);
    container.innerHTML = `<div class="print-slide-page" style="border:none">${match ? match[1] : html}</div>`;
    setTimeout(() => window.print(), 120);
  }
}

// ---------------- Diagram SVG Generator ----------------
export function buildDiagramSvg(title, rawSteps, diagramType = "ALUR_PENELITIAN") {
  const steps = String(rawSteps || "")
    .split("\n")
    .map((l) => l.trim())
    .filter(Boolean)
    .slice(0, 12);
  const list = steps.length ? steps : ["Identifikasi Masalah", "Kajian Pustaka", "Metodologi", "Hasil & Analisis", "Kesimpulan"];
  const width = 760;
  const boxW = diagramType === "KERANGKA_PEMIKIRAN" ? 420 : 380;
  const boxH = 60;
  const gap = 36;
  const startY = 82;
  const height = startY + list.length * (boxH + gap) + 30;
  const cx = width / 2;
  const bx = cx - boxW / 2;

  const nodesSvg = list.map((label, i) => {
    const y = startY + i * (boxH + gap);
    const arrow = i < list.length - 1
      ? `<line x1="${cx}" y1="${y + boxH}" x2="${cx}" y2="${y + boxH + gap - 4}" stroke="#1B8A6B" stroke-width="3" marker-end="url(#skArrow)"/>`
      : "";
    return `
      <rect x="${bx}" y="${y}" width="${boxW}" height="${boxH}" rx="14" fill="#E8F0ED" stroke="#1B8A6B" stroke-width="2.2"/>
      <text x="${cx}" y="${y + 36}" text-anchor="middle" fill="#0E2D29" font-family="Plus Jakarta Sans, Arial, sans-serif" font-size="14" font-weight="700">${xmlEsc(label.slice(0, 52))}</text>
      ${arrow}`;
  }).join("\n");

  return {
    svg: `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${width} ${height}" width="${width}" height="${height}">
  <defs>
    <linearGradient id="skBg" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0%" stop-color="#26433E"/>
      <stop offset="100%" stop-color="#18312D"/>
    </linearGradient>
    <marker id="skArrow" markerWidth="10" markerHeight="10" refX="8" refY="3.5" orient="auto">
      <polygon points="0 0, 10 3.5, 0 7" fill="#1B8A6B"/>
    </marker>
  </defs>
  <rect width="${width}" height="${height}" rx="22" fill="url(#skBg)"/>
  <text x="${cx}" y="44" text-anchor="middle" fill="#F3F8F6" font-family="Playfair Display, Georgia, serif" font-size="20" font-weight="700">${xmlEsc((title || "Diagram Akademik").slice(0, 64))}</text>
  ${nodesSvg}
</svg>`,
    nodesCount: list.length
  };
}

// ---------------- Live Academic Search (OpenAlex + Crossref CORS) ----------------
export async function searchAcademicPapers(queryText, filter = "ALL") {
  const q = String(queryText || "").trim();
  if (!q) return [];
  const results = [];
  const seen = new Set();

  const tasks = [];
  if (filter === "ALL" || filter === "OPENALEX" || filter === "SINTA_GARUDA") {
    const flt = filter === "SINTA_GARUDA" ? "&filter=primary_location.source.country_code:ID,has_doi:true" : "&filter=has_doi:true";
    tasks.push(
      fetch(`https://api.openalex.org/works?search=${encodeURIComponent(q)}${flt}&per-page=10`)
        .then((r) => (r.ok ? r.json() : { results: [] }))
        .then((data) => {
          (data.results || []).forEach((item) => {
            const title = String(item.title || "").trim();
            const doi = String(item.doi || "").replace(/^https?:\/\/doi\.org\//i, "").trim();
            if (!title || !doi) return;
            const authors = (item.authorships || []).slice(0, 4).map((a) => a?.author?.display_name).filter(Boolean).join("; ") || "Penulis Tidak Tercantum";
            const src = item.primary_location?.source;
            const bib = item.biblio || {};
            const pages = bib.first_page ? (bib.last_page && bib.last_page !== bib.first_page ? `${bib.first_page}-${bib.last_page}` : String(bib.first_page)) : "";
            results.push({
              title,
              authors,
              year: item.publication_year ? String(item.publication_year) : "",
              journalName: String(src?.display_name || "Jurnal Ilmiah"),
              publisherCity: src?.country_code === "ID" ? "Indonesia" : "",
              volume: bib.volume && bib.volume !== "null" ? String(bib.volume) : "",
              issue: bib.issue && bib.issue !== "null" ? String(bib.issue) : "",
              pages: pages || "Belum tersedia",
              doi,
              doiVerified: true,
              sourceDb: filter === "SINTA_GARUDA" || src?.country_code === "ID" ? "SINTA/Garuda" : "OpenAlex",
              directQuote: "",
              quotePageNote: pages ? `Rentang halaman: ${pages}` : "Halaman belum tersedia"
            });
          });
        })
        .catch(() => {})
    );
  }
  if (filter === "ALL" || filter === "CROSSREF") {
    tasks.push(
      fetch(`https://api.crossref.org/works?query=${encodeURIComponent(q)}&filter=type:journal-article&rows=8`)
        .then((r) => (r.ok ? r.json() : { message: { items: [] } }))
        .then((data) => {
          (data.message?.items || []).forEach((item) => {
            const title = Array.isArray(item.title) ? String(item.title[0] || "").trim() : "";
            const doi = String(item.DOI || "").trim();
            if (!title || !doi) return;
            const authors = (item.author || []).slice(0, 4).map((a) => [a.family, a.given].filter(Boolean).join(", ")).filter(Boolean).join("; ") || "Penulis Tidak Tercantum";
            const yr = item["published-print"]?.["date-parts"]?.[0]?.[0] || item["published-online"]?.["date-parts"]?.[0]?.[0] || item.issued?.["date-parts"]?.[0]?.[0] || "";
            results.push({
              title,
              authors,
              year: yr ? String(yr) : "",
              journalName: Array.isArray(item["container-title"]) ? String(item["container-title"][0] || "Crossref") : "Crossref",
              publisherCity: String(item["publisher-location"] || ""),
              volume: String(item.volume || ""),
              issue: String(item.issue || ""),
              pages: String(item.page || "Belum tersedia"),
              doi,
              doiVerified: true,
              sourceDb: "Crossref",
              directQuote: "",
              quotePageNote: item.page ? `Rentang halaman: ${item.page}` : "Halaman belum tersedia"
            });
          });
        })
        .catch(() => {})
    );
  }

  await Promise.all(tasks);
  return results.filter((item) => {
    const key = (item.doi || item.title).toLowerCase();
    if (seen.has(key)) return false;
    seen.add(key);
    return true;
  }).slice(0, 20);
}

export async function verifyDoiLive(rawDoi) {
  const clean = String(rawDoi || "").replace(/^https?:\/\/doi\.org\//i, "").replace(/^doi:/i, "").trim();
  if (!clean.startsWith("10.")) return false;
  try {
    const res = await fetch(`https://api.crossref.org/works/${encodeURIComponent(clean)}`);
    return res.ok;
  } catch {
    return false;
  }
}

export function recalcDocStats(sections) {
  let words = 0;
  let done = 0;
  sections.forEach((s) => {
    words += countWords(s.content || "");
    if (s.completed) done += 1;
  });
  return { wordCount: words, sectionCount: sections.length, completedSections: done };
}
