import Foundation
import FirebaseFirestore

@MainActor
final class FirestoreService: ObservableObject {
    @Published private(set) var documents: [AcademicDocumentItem] = []
    @Published private(set) var isLoadingDocuments: Bool = false
    @Published var errorMessage: String?

    private let db: Firestore
    private var docsListener: ListenerRegistration?

    init() {
        self.db = Firestore.firestore(database: KalamConfig.firestoreDatabaseId)
    }

    deinit {
        docsListener?.remove()
    }

    func startObservingDocuments(for uid: String) {
        stopObserving()
        guard !uid.isEmpty else { return }
        isLoadingDocuments = true
        errorMessage = nil

        docsListener = db.collection("users")
            .document(uid)
            .collection("documents")
            .order(by: "updatedAt", descending: true)
            .addSnapshotListener { [weak self] snapshot, error in
                Task { @MainActor in
                    guard let self else { return }
                    self.isLoadingDocuments = false
                    if let error {
                        self.errorMessage = "Gagal memuat dokumen: \(error.localizedDescription)"
                        return
                    }
                    self.documents = snapshot?.documents.map(AcademicDocumentItem.from(document:)) ?? []
                }
            }
    }

    func stopObserving() {
        docsListener?.remove()
        docsListener = nil
        documents = []
    }

    func fetchSections(uid: String, docId: String) async throws -> [DocumentSectionItem] {
        guard !uid.isEmpty, !docId.isEmpty else { return [] }
        let snapshot = try await db.collection("users")
            .document(uid)
            .collection("documents")
            .document(docId)
            .collection("sections")
            .order(by: "orderIndex", descending: false)
            .getDocuments()
        return snapshot.documents.map(DocumentSectionItem.from(document:))
    }
}
