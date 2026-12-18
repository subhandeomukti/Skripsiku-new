import { DocumentType } from "../types/academic";

export interface SectionBlueprint {
  chapterGroup: string;
  sectionTitle: string;
  guidanceHint: string;
}

export function sectionsFor(docType: DocumentType): SectionBlueprint[] {
  switch (docType) {
    // Makalah: TANPA Abstrak sesuai standar tugas perkuliahan
    case "MAKALAH":
      return [
        {
          chapterGroup: "Kata Pengantar",
          sectionTitle: "Kata Pengantar",
          guidanceHint:
            "Ucapan syukur, maksud penyusunan makalah, penghargaan kepada dosen pengampu, serta harapan kritik konstruktif.",
        },
        {
          chapterGroup: "BAB I PENDAHULUAN",
          sectionTitle: "1.1 Latar Belakang",
          guidanceHint:
            "Konteks permasalahan secara deduktif, urgensi topik, fenomena aktual, dan kesenjangan penelitian.",
        },
        {
          chapterGroup: "BAB I PENDAHULUAN",
          sectionTitle: "1.2 Rumusan Masalah",
          guidanceHint:
            "Daftar pertanyaan penelitian bernomor yang terukur dan relevan dengan judul makalah.",
        },
        {
          chapterGroup: "BAB I PENDAHULUAN",
          sectionTitle: "1.3 Tujuan Penulisan",
          guidanceHint:
            "Daftar tujuan bernomor yang koresponden 1:1 dengan rumusan masalah.",
        },
        {
          chapterGroup: "BAB II PEMBAHASAN",
          sectionTitle: "2.1 Landasan Teori dan Kajian Pustaka",
          guidanceHint:
            "Definisi konseptual, teori utama para ahli, dan sintesis pustaka primer berbahasa baku.",
        },
        {
          chapterGroup: "BAB II PEMBAHASAN",
          sectionTitle: "2.2 Penelitian Terdahulu",
          guidanceHint:
            "Uraian studi empiris terdahulu beserta perbandingan metode, konteks, dan kesenjangannya.",
        },
        {
          chapterGroup: "BAB II PEMBAHASAN",
          sectionTitle: "2.3 Rekomendasi Penelitian yang Relevan",
          guidanceHint:
            "Daftar rekomendasi penelitian bereputasi lengkap dengan peneliti, tahun, judul, metode, temuan, dan DOI aktif.",
        },
        {
          chapterGroup: "BAB II PEMBAHASAN",
          sectionTitle: "2.4 Analisis Pembahasan Sesuai Judul",
          guidanceHint:
            "Analisis mendalam dan kritis yang menjawab seluruh rumusan masalah secara runtut.",
        },
        {
          chapterGroup: "BAB III PENUTUP",
          sectionTitle: "3.1 Kesimpulan",
          guidanceHint:
            "Sintesis jawaban atas rumusan masalah secara ringkas, tegas, dan berbasis temuan pembahasan.",
        },
        {
          chapterGroup: "BAB III PENUTUP",
          sectionTitle: "3.2 Saran",
          guidanceHint:
            "Rekomendasi praktis dan akademis yang spesifik bagi mahasiswa, praktisi, dan peneliti berikutnya.",
        },
      ];

    // Artikel Jurnal Ilmiah
    case "JURNAL":
      return [
        {
          chapterGroup: "Abstrak & Kata Kunci",
          sectionTitle: "Abstrak & Kata Kunci",
          guidanceHint:
            "Ringkasan terstruktur (latar belakang singkat, tujuan, metode, temuan utama, simpulan) 150-250 kata diikuti 3-5 Kata Kunci.",
        },
        {
          chapterGroup: "Pendahuluan",
          sectionTitle: "Pendahuluan",
          guidanceHint:
            "Urgensi masalah, state of the art, research gap dari jurnal ber-DOI, dan tujuan penelitian.",
        },
        {
          chapterGroup: "Metode Penelitian",
          sectionTitle: "Metode Penelitian",
          guidanceHint:
            "Desain penelitian, populasi/sampel atau objek kajian, instrumen, prosedur pengumpulan, dan teknik analisis data.",
        },
        {
          chapterGroup: "Hasil dan Pembahasan",
          sectionTitle: "Hasil dan Pembahasan",
          guidanceHint:
            "Temuan utama yang dikaitkan dengan penelitian terdahulu serta rekomendasi penelitian relevan ber-DOI aktif.",
        },
        {
          chapterGroup: "Kesimpulan dan Saran",
          sectionTitle: "Kesimpulan dan Saran",
          guidanceHint:
            "Simpulan teoretis dan praktis yang menjawab tujuan penelitian beserta saran penelitian lanjutan.",
        },
      ];

    // Skripsi Lengkap
    case "SKRIPSI":
      return [
        {
          chapterGroup: "Abstrak",
          sectionTitle: "Abstrak",
          guidanceHint:
            "Ringkasan penelitian lengkap 200-250 kata beserta Kata Kunci.",
        },
        {
          chapterGroup: "BAB I PENDAHULUAN",
          sectionTitle: "1.1 Latar Belakang Masalah",
          guidanceHint: "Fenomena empiris, data pendukung, dan research gap.",
        },
        {
          chapterGroup: "BAB I PENDAHULUAN",
          sectionTitle: "1.2 Identifikasi dan Batasan Masalah",
          guidanceHint: "Fokus dan ruang lingkup masalah yang diteliti.",
        },
        {
          chapterGroup: "BAB I PENDAHULUAN",
          sectionTitle: "1.3 Rumusan Masalah",
          guidanceHint: "Pertanyaan penelitian utama bernomor.",
        },
        {
          chapterGroup: "BAB I PENDAHULUAN",
          sectionTitle: "1.4 Tujuan dan Manfaat Penelitian",
          guidanceHint: "Tujuan penelitian serta manfaat teoretis dan praktis.",
        },
        {
          chapterGroup: "BAB II TINJAUAN PUSTAKA",
          sectionTitle: "2.1 Landasan Teori",
          guidanceHint:
            "Grand theory, middle-range theory, dan kajian variabel.",
        },
        {
          chapterGroup: "BAB II TINJAUAN PUSTAKA",
          sectionTitle: "2.2 Penelitian Terdahulu yang Relevan",
          guidanceHint: "Matriks dan sintesis studi terdahulu ber-DOI aktif.",
        },
        {
          chapterGroup: "BAB II TINJAUAN PUSTAKA",
          sectionTitle: "2.3 Kerangka Pemikiran dan Hipotesis",
          guidanceHint: "Alur logis hubungan antarvariabel dan dugaan sementara.",
        },
        {
          chapterGroup: "BAB III METODOLOGI PENELITIAN",
          sectionTitle: "3.1 Jenis dan Desain Penelitian",
          guidanceHint:
            "Pendekatan kuantitatif/kualitatif/campuran beserta justifikasi.",
        },
        {
          chapterGroup: "BAB III METODOLOGI PENELITIAN",
          sectionTitle: "3.2 Populasi, Sampel, dan Instrumen",
          guidanceHint:
            "Teknik sampling, operasionalisasi variabel, dan uji instrumen.",
        },
        {
          chapterGroup: "BAB III METODOLOGI PENELITIAN",
          sectionTitle: "3.3 Teknik Analisis Data",
          guidanceHint: "Tahapan pengolahan dan pengujian data.",
        },
        {
          chapterGroup: "BAB IV HASIL DAN PEMBAHASAN",
          sectionTitle: "4.1 Deskripsi Data dan Hasil Penelitian",
          guidanceHint:
            "Penyajian temuan empiris secara objektif dan sistematis.",
        },
        {
          chapterGroup: "BAB IV HASIL DAN PEMBAHASAN",
          sectionTitle: "4.2 Pembahasan dan Diskusi Temuan",
          guidanceHint:
            "Komparasi temuan dengan teori dan penelitian terdahulu.",
        },
        {
          chapterGroup: "BAB V PENUTUP",
          sectionTitle: "5.1 Kesimpulan",
          guidanceHint: "Jawaban tegas terhadap rumusan masalah penelitian.",
        },
        {
          chapterGroup: "BAB V PENUTUP",
          sectionTitle: "5.2 Saran dan Implikasi",
          guidanceHint:
            "Rekomendasi kebijakan, praktis, dan riset masa depan.",
        },
      ];
  }
}

export function countWords(text: string): number {
  const trimmed = text.trim();
  if (!trimmed) return 0;
  return trimmed.split(/\s+/).filter(Boolean).length;
}
