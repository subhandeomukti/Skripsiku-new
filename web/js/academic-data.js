import { buildStoredZip, downloadBlob, xmlEsc, countWords } from "./firebase-core.js";

export const DOC_TYPES = [
  { id: "MAKALAH", label: "Makalah Akademik", short: "Makalah", desc: "A4 • Margin 4-3-3-3 cm • Tanpa Abstrak" },
  { id: "JURNAL", label: "Artikel Jurnal Ilmiah", short: "Jurnal", desc: "Abstrak, IMRaD & Daftar Pustaka DOI" },
  { id: "SKRIPSI", label: "Skripsi Lengkap", short: "Skripsi", desc: "SN-Dikti BAB I–V & Lampiran" }
];

export const CAMPUS_PRESETS = [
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
    paras.push(docParagraphXml(docObj.docType === "SKRIPSI" ? "SKRIPSI" : "MAKALAH", { font, sizePt: sizePt + 2, bold: true, align: "center", spaceAfter: 240 }));
    paras.push(docParagraphXml((docObj.title || "Judul Naskah").toUpperCase(), { font, sizePt: sizePt + 2, bold: true, align: "center", spaceAfter: 160 }));
    if (docObj.subtitle) {
      paras.push(docParagraphXml(docObj.subtitle, { font, sizePt, italic: true, align: "center", spaceAfter: 240 }));
    }
    if (docObj.courseName) {
      paras.push(docParagraphXml(`Diajukan untuk memenuhi tugas mata kuliah ${docObj.courseName}`, { font, sizePt, align: "center", spaceAfter: 360 }));
    }
    if (docObj.lecturerName) {
      paras.push(docParagraphXml(`Dosen Pengampu: ${docObj.lecturerName}`, { font, sizePt, align: "center", spaceAfter: 480 }));
    }
    paras.push(docParagraphXml("Disusun oleh:", { font, sizePt, align: "center", spaceAfter: 80 }));
    paras.push(docParagraphXml(`${docObj.authorName || "Penulis"}${docObj.nim ? " — NIM: " + docObj.nim : ""}`, { font, sizePt, bold: true, align: "center", spaceAfter: 600 }));
    if (docObj.studyProgram) paras.push(docParagraphXml(`PROGRAM STUDI ${docObj.studyProgram.toUpperCase()}`, { font, sizePt, bold: true, align: "center", spaceAfter: 60 }));
    if (docObj.faculty) paras.push(docParagraphXml(`FAKULTAS ${docObj.faculty.toUpperCase()}`, { font, sizePt, bold: true, align: "center", spaceAfter: 60 }));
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
      const breakPage = docObj.docType !== "JURNAL" && (idx === 0 || sec.chapterGroup.startsWith("BAB") || sec.chapterGroup === "BAGIAN AWAL");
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
        paras.push(docParagraphXml(p.replace(/\n+/g, " "), { font, sizePt, lineSpacing, align: "both", firstLine: 720, spaceAfter: 120 }));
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
      ? paras.map((p) => `<p style="text-align:justify;text-indent:1.25cm;margin:0 0 10px">${esc(p)}</p>`).join("")
      : `<p style="color:#666;font-style:italic">(Belum diisi)</p>`;
    return chunk;
  }).join("\n");

  const refsHtml = refs?.length
    ? `<h2 style="text-align:center;margin-top:32px;page-break-before:always">DAFTAR PUSTAKA</h2>` +
      refs.map((r, i) => `<p style="padding-left:1.25cm;text-indent:-1.25cm;margin:0 0 10px;text-align:justify">${esc(formatBibliographyEntry(r, docObj.citationStyle || "APA7", i + 1))}</p>`).join("")
    : "";

  return `<!DOCTYPE html><html lang="id"><head><meta charset="UTF-8"/><title>${esc(docObj.title)}</title>
  <style>body{font-family:"${esc(docObj.fontName || "Times New Roman")}",serif;font-size:${Number(docObj.fontSizePt) || 12}pt;line-height:${Number(docObj.lineSpacing) || 1.5};max-width:21cm;margin:0 auto;padding:${docObj.marginTopCm ?? 4}cm ${docObj.marginRightCm ?? 3}cm ${docObj.marginBottomCm ?? 3}cm ${docObj.marginLeftCm ?? 4}cm;color:#000}@media print{body{padding:0}@page{size:A4;margin:${docObj.marginTopCm ?? 4}cm ${docObj.marginRightCm ?? 3}cm ${docObj.marginBottomCm ?? 3}cm ${docObj.marginLeftCm ?? 4}cm}}</style>
  </head><body>
  <div style="text-align:center;margin-bottom:28px;${docObj.docType !== "JURNAL" ? "page-break-after:always;padding-top:40px;" : ""}">
    <p><strong>${docObj.docType === "SKRIPSI" ? "SKRIPSI" : docObj.docType === "JURNAL" ? "ARTIKEL JURNAL ILMIAH" : "MAKALAH"}</strong></p>
    <h1 style="font-size:15pt">${esc(docObj.title)}</h1>
    ${docObj.subtitle ? `<p><em>${esc(docObj.subtitle)}</em></p>` : ""}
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
