package com.example.data.model

data class SectionBlueprint(
    val chapterGroup: String,
    val sectionTitle: String,
    val guidanceHint: String
)

object DefaultTemplates {

    fun sectionsFor(docType: DocumentType): List<SectionBlueprint> = when (docType) {
        // Makalah: TANPA Abstrak sesuai standar tugas perkuliahan
        DocumentType.MAKALAH -> listOf(
            SectionBlueprint(
                "Kata Pengantar",
                "Kata Pengantar",
                "Ucapan syukur, maksud penyusunan makalah, penghargaan kepada dosen pengampu, serta harapan kritik konstruktif."
            ),
            SectionBlueprint(
                "BAB I PENDAHULUAN",
                "1.1 Latar Belakang",
                "Konteks permasalahan secara deduktif, urgensi topik, fenomena aktual, dan kesenjangan penelitian."
            ),
            SectionBlueprint(
                "BAB I PENDAHULUAN",
                "1.2 Rumusan Masalah",
                "Daftar pertanyaan penelitian bernomor yang terukur dan relevan dengan judul makalah."
            ),
            SectionBlueprint(
                "BAB I PENDAHULUAN",
                "1.3 Tujuan Penulisan",
                "Daftar tujuan bernomor yang koresponden 1:1 dengan rumusan masalah."
            ),
            SectionBlueprint(
                "BAB II PEMBAHASAN",
                "2.1 Landasan Teori dan Kajian Pustaka",
                "Definisi konseptual, teori utama para ahli, dan sintesis pustaka primer berbahasa baku."
            ),
            SectionBlueprint(
                "BAB II PEMBAHASAN",
                "2.2 Penelitian Terdahulu",
                "Uraian studi empiris terdahulu beserta perbandingan metode, konteks, dan kesenjangannya."
            ),
            SectionBlueprint(
                "BAB II PEMBAHASAN",
                "2.3 Rekomendasi Penelitian yang Relevan",
                "Daftar rekomendasi penelitian bereputasi lengkap dengan peneliti, tahun, judul, metode, temuan, dan DOI aktif."
            ),
            SectionBlueprint(
                "BAB II PEMBAHASAN",
                "2.4 Analisis Pembahasan Sesuai Judul",
                "Analisis mendalam dan kritis yang menjawab seluruh rumusan masalah secara runtut."
            ),
            SectionBlueprint(
                "BAB III PENUTUP",
                "3.1 Kesimpulan",
                "Sintesis jawaban atas rumusan masalah secara ringkas, tegas, dan berbasis temuan pembahasan."
            ),
            SectionBlueprint(
                "BAB III PENUTUP",
                "3.2 Saran",
                "Rekomendasi praktis dan akademis yang spesifik bagi mahasiswa, praktisi, dan peneliti berikutnya."
            )
        )

        // Artikel Jurnal Ilmiah
        DocumentType.JURNAL -> listOf(
            SectionBlueprint(
                "Abstrak & Kata Kunci",
                "Abstrak & Kata Kunci",
                "Ringkasan terstruktur (latar belakang singkat, tujuan, metode, temuan utama, simpulan) 150-250 kata diikuti 3-5 Kata Kunci."
            ),
            SectionBlueprint(
                "Pendahuluan",
                "Pendahuluan",
                "Urgensi masalah, state of the art, research gap dari jurnal ber-DOI, dan tujuan penelitian."
            ),
            SectionBlueprint(
                "Metode Penelitian",
                "Metode Penelitian",
                "Desain penelitian, populasi/sampel atau objek kajian, instrumen, prosedur pengumpulan, dan teknik analisis data."
            ),
            SectionBlueprint(
                "Hasil dan Pembahasan",
                "Hasil dan Pembahasan",
                "Temuan utama yang dikaitkan dengan penelitian terdahulu serta rekomendasi penelitian relevan ber-DOI aktif."
            ),
            SectionBlueprint(
                "Kesimpulan dan Saran",
                "Kesimpulan dan Saran",
                "Simpulan teoretis dan praktis yang menjawab tujuan penelitian beserta saran penelitian lanjutan."
            )
        )

        // Skripsi Lengkap
        DocumentType.SKRIPSI -> listOf(
            SectionBlueprint("Abstrak", "Abstrak", "Ringkasan penelitian lengkap 200-250 kata beserta Kata Kunci."),
            SectionBlueprint("BAB I PENDAHULUAN", "1.1 Latar Belakang Masalah", "Fenomena empiris, data pendukung, dan research gap."),
            SectionBlueprint("BAB I PENDAHULUAN", "1.2 Identifikasi dan Batasan Masalah", "Fokus dan ruang lingkup masalah yang diteliti."),
            SectionBlueprint("BAB I PENDAHULUAN", "1.3 Rumusan Masalah", "Pertanyaan penelitian utama bernomor."),
            SectionBlueprint("BAB I PENDAHULUAN", "1.4 Tujuan dan Manfaat Penelitian", "Tujuan penelitian serta manfaat teoretis dan praktis."),
            SectionBlueprint("BAB II TINJAUAN PUSTAKA", "2.1 Landasan Teori", "Grand theory, middle-range theory, dan kajian variabel."),
            SectionBlueprint("BAB II TINJAUAN PUSTAKA", "2.2 Penelitian Terdahulu yang Relevan", "Matriks dan sintesis studi terdahulu ber-DOI aktif."),
            SectionBlueprint("BAB II TINJAUAN PUSTAKA", "2.3 Kerangka Pemikiran dan Hipotesis", "Alur logis hubungan antarvariabel dan dugaan sementara."),
            SectionBlueprint("BAB III METODOLOGI PENELITIAN", "3.1 Jenis dan Desain Penelitian", "Pendekatan kuantitatif/kualitatif/campuran beserta justifikasi."),
            SectionBlueprint("BAB III METODOLOGI PENELITIAN", "3.2 Populasi, Sampel, dan Instrumen", "Teknik sampling, operasionalisasi variabel, dan uji instrumen."),
            SectionBlueprint("BAB III METODOLOGI PENELITIAN", "3.3 Teknik Analisis Data", "Tahapan pengolahan dan pengujian data."),
            SectionBlueprint("BAB IV HASIL DAN PEMBAHASAN", "4.1 Deskripsi Data dan Hasil Penelitian", "Penyajian temuan empiris secara objektif dan sistematis."),
            SectionBlueprint("BAB IV HASIL DAN PEMBAHASAN", "4.2 Pembahasan dan Diskusi Temuan", "Komparasi temuan dengan teori dan penelitian terdahulu."),
            SectionBlueprint("BAB V PENUTUP", "5.1 Kesimpulan", "Jawaban tegas terhadap rumusan masalah penelitian."),
            SectionBlueprint("BAB V PENUTUP", "5.2 Saran dan Implikasi", "Rekomendasi kebijakan, praktis, dan riset masa depan.")
        )
    }

    fun countWords(text: String): Int {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return 0
        return trimmed.split(Regex("\\s+")).count { it.isNotBlank() }
    }
}
