package com.example.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import org.json.JSONArray
import org.json.JSONObject

enum class UserRole(val label: String, val firestoreRole: String) {
    ADMIN("Admin & Founder", "ADMIN"),
    DOSEN("Dosen Terverifikasi", "DOSEN"),
    MAHASISWA("Mahasiswa", "MAHASISWA");

    val isDosenOrAdmin: Boolean get() = this == DOSEN || this == ADMIN
}

enum class SlideTemplateStyle(val label: String, val description: String) {
    CAMPURAN("Campuran Akademik", "Struktur lengkap per pertemuan (Tujuan -> Konsep -> Kasus -> Kuis -> Ringkasan)"),
    TUJUAN_BELAJAR("Tujuan Belajar", "Kompetensi dasar, capaian mata kuliah, dan peta materi"),
    POIN_KONSEP("Poin Konsep", "1 ide pokok per slide dengan maksimal 4 poin ringkas agar terbaca jelas"),
    STUDI_KASUS("Studi Kasus", "Konteks kasus nyata, pertanyaan diskusi, dan poin analisis kelas"),
    KUIS("Kuis Interaktif", "Soal formatif singkat kelas + kunci pembahasan untuk dosen"),
    RINGKASAN("Ringkasan", "Intisari pertemuan, tugas lanjutan, dan referensi utama");

    companion object {
        fun fromRaw(raw: String): SlideTemplateStyle =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CAMPURAN
    }
}

enum class StudentDeckPurpose(val label: String, val subtitle: String) {
    SEMPRO("Seminar Proposal", "Fokus Latar Belakang, Rumusan Masalah, Teori, dan Metode"),
    SIDANG("Sidang Skripsi / Tugas Akhir", "Fokus Temuan Utama, Pembahasan, Kontribusi, dan Simpulan"),
    KELOMPOK("Presentasi Kelompok / Kuliah", "Fokus Poin Inti Makalah, Analisis Singkat, dan Tanya Jawab");

    companion object {
        fun fromRaw(raw: String): StudentDeckPurpose =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SEMPRO
    }
}

enum class RoomType(val label: String) {
    KULIAH("Ruang Kuliah"),
    BIMBINGAN("Ruang Bimbingan");

    companion object {
        fun fromRaw(raw: String): RoomType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: KULIAH
    }
}

enum class GuidanceStatus(val label: String) {
    MENUNGGU("Menunggu Review"),
    REVISI("Perlu Revisi"),
    ACC("ACC / Disetujui");

    companion object {
        fun fromRaw(raw: String): GuidanceStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MENUNGGU
    }
}

enum class SlideCommentStatus(val label: String) {
    TERBUKA("Terbuka"),
    SELESAI("Selesai");

    companion object {
        fun fromRaw(raw: String): SlideCommentStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: TERBUKA
    }
}

data class PresentationSlide(
    val slideNumber: Int = 1,
    val layoutType: String = SlideTemplateStyle.POIN_KONSEP.name,
    val title: String = "",
    val bullets: List<String> = emptyList(),
    val speakerNotes: String = ""
) {
    val parsedLayout: SlideTemplateStyle get() = SlideTemplateStyle.fromRaw(layoutType)

    companion object {
        fun encodeList(slides: List<PresentationSlide>): String {
            val arr = JSONArray()
            slides.forEachIndexed { idx, s ->
                val o = JSONObject()
                o.put("slideNumber", if (s.slideNumber > 0) s.slideNumber else idx + 1)
                o.put("layoutType", s.parsedLayout.name)
                o.put("title", s.title.trim().take(160))
                val bArr = JSONArray()
                s.bullets.take(5).forEach { b ->
                    val clean = b.trim().take(240)
                    if (clean.isNotBlank()) bArr.put(clean)
                }
                o.put("bullets", bArr)
                o.put("speakerNotes", s.speakerNotes.trim().take(1000))
                arr.put(o)
            }
            return arr.toString()
        }

        fun decodeList(raw: String): List<PresentationSlide> {
            if (raw.isBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val bArr = obj.optJSONArray("bullets")
                        val bullets = buildList {
                            if (bArr != null) {
                                for (j in 0 until bArr.length()) {
                                    val txt = bArr.optString(j).trim()
                                    if (txt.isNotBlank()) add(txt)
                                }
                            }
                        }
                        add(
                            PresentationSlide(
                                slideNumber = obj.optInt("slideNumber", i + 1),
                                layoutType = obj.optString("layoutType", SlideTemplateStyle.POIN_KONSEP.name),
                                title = obj.optString("title", "Slide ${i + 1}"),
                                bullets = bullets,
                                speakerNotes = obj.optString("speakerNotes", "")
                            )
                        )
                    }
                }
            }.getOrDefault(emptyList())
        }
    }
}

@IgnoreExtraProperties
data class LecturerRoleRecord(
    @DocumentId val id: String = "",
    val email: String = "",
    val displayName: String = "",
    val institution: String = "",
    val status: String = "ACTIVE",
    val assignedByUid: String = "",
    val assignedByEmail: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val isActive: Boolean get() = status.equals("ACTIVE", ignoreCase = true)
}

@IgnoreExtraProperties
data class RoleAuditLogItem(
    @DocumentId val id: String = "",
    val targetEmail: String = "",
    val action: String = "GRANT_DOSEN",
    val actorUid: String = "",
    val actorEmail: String = "",
    val reason: String = "",
    val createdAt: Timestamp? = null
)

@IgnoreExtraProperties
data class TeachingDeck(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val ownerEmail: String = "",
    val ownerName: String = "",
    val courseCode: String = "",
    val courseName: String = "",
    val meetingNumber: Long = 1L,
    val title: String = "",
    val templateStyle: String = SlideTemplateStyle.CAMPURAN.name,
    val version: Long = 1L,
    val slidesJson: String = "[]",
    val slideCount: Long = 0L,
    val isPublished: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val parsedStyle: SlideTemplateStyle get() = SlideTemplateStyle.fromRaw(templateStyle)
    val parsedSlides: List<PresentationSlide> get() = PresentationSlide.decodeList(slidesJson)
}

@IgnoreExtraProperties
data class TeachingDeckVersion(
    @DocumentId val id: String = "",
    val version: Long = 1L,
    val slidesJson: String = "[]",
    val editedByUid: String = "",
    val note: String = "",
    val createdAt: Timestamp? = null
)

@IgnoreExtraProperties
data class StudentSlideDeck(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sourceDocId: String = "",
    val sourceDocTitle: String = "",
    val deckPurpose: String = StudentDeckPurpose.SEMPRO.name,
    val title: String = "",
    val slidesJson: String = "[]",
    val slideCount: Long = 0L,
    val sharedInRoomId: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val parsedPurpose: StudentDeckPurpose get() = StudentDeckPurpose.fromRaw(deckPurpose)
    val parsedSlides: List<PresentationSlide> get() = PresentationSlide.decodeList(slidesJson)
}

@IgnoreExtraProperties
data class ClassRoom(
    @DocumentId val id: String = "",
    val roomCode: String = "",
    val title: String = "",
    val courseName: String = "",
    val roomType: String = RoomType.KULIAH.name,
    val hostUid: String = "",
    val hostEmail: String = "",
    val hostName: String = "",
    val activeDeckId: String = "",
    val activeDeckTitle: String = "",
    val activeSlidesJson: String = "[]",
    val currentSlideIndex: Long = 0L,
    val presenterUid: String = "",
    val presenterName: String = "",
    val isLocked: Boolean = false,
    val isLive: Boolean = true,
    val dataSaverDefault: Boolean = false,
    val externalCallUrl: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val parsedType: RoomType get() = RoomType.fromRaw(roomType)
    val parsedSlides: List<PresentationSlide> get() = PresentationSlide.decodeList(activeSlidesJson)
}

@IgnoreExtraProperties
data class RoomParticipant(
    @DocumentId val id: String = "",
    val userId: String = "",
    val roomId: String = "",
    val displayName: String = "",
    val email: String = "",
    val role: String = "MAHASISWA",
    val cameraOn: Boolean = false,
    val micOn: Boolean = false,
    val handRaised: Boolean = false,
    val audioOnlyMode: Boolean = false,
    val canPresent: Boolean = false,
    val isMutedByHost: Boolean = false,
    val isRemoved: Boolean = false,
    val joinedAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class RoomChatMessage(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val userId: String = "",
    val senderName: String = "",
    val senderRole: String = "MAHASISWA",
    val text: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class RtcSignal(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val fromUid: String = "",
    val toUid: String = "",
    val type: String = "",
    val sdp: String = "",
    val candidate: String = "",
    val sdpMid: String = "",
    val sdpMLineIndex: Long = 0L,
    val createdAt: Timestamp? = null
)

@IgnoreExtraProperties
data class SlideCommentItem(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val slideNumber: Long = 1L,
    val authorUid: String = "",
    val authorName: String = "",
    val authorRole: String = "DOSEN",
    val comment: String = "",
    val status: String = SlideCommentStatus.TERBUKA.name,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val parsedStatus: SlideCommentStatus get() = SlideCommentStatus.fromRaw(status)
}

@IgnoreExtraProperties
data class GuidanceSubmission(
    @DocumentId val id: String = "",
    val studentUid: String = "",
    val studentName: String = "",
    val studentEmail: String = "",
    val dosenEmail: String = "",
    val docId: String = "",
    val docTitle: String = "",
    val docType: String = DocumentType.SKRIPSI.name,
    val targetChapter: String = "",
    val studentNote: String = "",
    val status: String = GuidanceStatus.MENUNGGU.name,
    val dosenFeedback: String = "",
    val reviewedByUid: String = "",
    val reviewedByName: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val parsedStatus: GuidanceStatus get() = GuidanceStatus.fromRaw(status)
}
