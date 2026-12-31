import Foundation
import FirebaseFirestore

struct AcademicDocumentItem: Identifiable, Hashable {
    let id: String
    let docType: String
    let title: String
    let subtitle: String
    let authorName: String
    let campusName: String
    let status: String
    let wordCount: Int
    let sectionCount: Int
    let updatedAt: Date?

    var typeLabel: String {
        switch docType.uppercased() {
        case "JURNAL": return "Jurnal / Artikel"
        case "MAKALAH": return "Makalah"
        case "SKRIPSI": return "Skripsi"
        default: return docType.isEmpty ? "Dokumen" : docType
        }
    }

    var statusLabel: String {
        switch status.uppercased() {
        case "COMPLETED": return "Selesai"
        case "REVIEW": return "Proses"
        default: return "Draf"
        }
    }

    static func from(document: QueryDocumentSnapshot) -> AcademicDocumentItem {
        let data = document.data()
        return AcademicDocumentItem(
            id: document.documentID,
            docType: data["docType"] as? String ?? "DOKUMEN",
            title: (data["title"] as? String)?.trimmingCharacters(in: .whitespacesAndNewlines).nonEmpty ?? "Naskah Tanpa Judul",
            subtitle: data["subtitle"] as? String ?? "",
            authorName: data["authorName"] as? String ?? "",
            campusName: data["campusName"] as? String ?? "",
            status: data["status"] as? String ?? "DRAFT",
            wordCount: (data["wordCount"] as? NSNumber)?.intValue ?? 0,
            sectionCount: (data["sectionCount"] as? NSNumber)?.intValue ?? 0,
            updatedAt: (data["updatedAt"] as? Timestamp)?.dateValue()
        )
    }
}

struct DocumentSectionItem: Identifiable, Hashable {
    let id: String
    let orderIndex: Int
    let chapterGroup: String
    let sectionTitle: String
    let content: String
    let wordCount: Int
    let completed: Bool

    static func from(document: QueryDocumentSnapshot) -> DocumentSectionItem {
        let data = document.data()
        return DocumentSectionItem(
            id: document.documentID,
            orderIndex: (data["orderIndex"] as? NSNumber)?.intValue ?? 0,
            chapterGroup: data["chapterGroup"] as? String ?? "",
            sectionTitle: data["sectionTitle"] as? String ?? "Bagian",
            content: data["content"] as? String ?? "",
            wordCount: (data["wordCount"] as? NSNumber)?.intValue ?? 0,
            completed: data["completed"] as? Bool ?? false
        )
    }
}

private extension String {
    var nonEmpty: String? {
        isEmpty ? nil : self
    }
}
