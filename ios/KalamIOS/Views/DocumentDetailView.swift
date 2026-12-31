import SwiftUI
import UIKit

struct DocumentDetailView: View {
    let uid: String
    let document: AcademicDocumentItem
    let isDarkMode: Bool

    @EnvironmentObject private var firestoreService: FirestoreService
    @State private var sections: [DocumentSectionItem] = []
    @State private var isLoading = true
    @State private var errorMessage: String?
    @State private var copiedNotice = false

    var body: some View {
        let palette = KalamPalette(isDark: isDarkMode)

        ZStack {
            palette.background.ignoresSafeArea()

            ScrollView {
                VStack(alignment: .leading, spacing: 14) {
                    VStack(alignment: .leading, spacing: 6) {
                        Text(document.typeLabel.uppercased())
                            .font(.caption.weight(.bold))
                            .foregroundColor(palette.accent)
                        Text(document.title)
                            .font(.title3.weight(.heavy))
                            .foregroundColor(palette.inkPrimary)
                        if !document.subtitle.isEmpty {
                            Text(document.subtitle)
                                .font(.subheadline)
                                .foregroundColor(palette.inkSecondary)
                        }
                        Text("\(document.wordCount) kata • \(document.statusLabel)")
                            .font(.caption)
                            .foregroundColor(palette.inkSecondary)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(18)
                    .neuCard(palette: palette, cornerRadius: 20)

                    if isLoading {
                        HStack {
                            Spacer()
                            ProgressView("Memuat isi naskah...")
                                .tint(palette.accent)
                            Spacer()
                        }
                        .padding(.vertical, 32)
                    } else if let errorMessage {
                        Text(errorMessage)
                            .font(.footnote)
                            .foregroundColor(.red)
                            .padding(14)
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .background(RoundedRectangle(cornerRadius: 12).fill(Color.red.opacity(0.10)))
                    } else if sections.isEmpty {
                        Text("Belum ada isi bab/bagian pada dokumen ini.")
                            .font(.subheadline)
                            .foregroundColor(palette.inkSecondary)
                            .padding(18)
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .neuCard(palette: palette, cornerRadius: 18)
                    } else {
                        ForEach(sections) { sec in
                            VStack(alignment: .leading, spacing: 8) {
                                HStack {
                                    Text(sec.chapterGroup.isEmpty ? "BAGIAN \(sec.orderIndex + 1)" : sec.chapterGroup.uppercased())
                                        .font(.caption2.weight(.bold))
                                        .foregroundColor(palette.accent)
                                    Spacer()
                                    Text("\(sec.wordCount) kata")
                                        .font(.caption2)
                                        .foregroundColor(palette.inkSecondary)
                                }
                                Text(sec.sectionTitle)
                                    .font(.headline)
                                    .foregroundColor(palette.inkPrimary)
                                Text(sec.content.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ? "(Belum ada teks.)" : sec.content)
                                    .font(.body)
                                    .foregroundColor(palette.inkPrimary)
                                    .textSelection(.enabled)
                            }
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .padding(16)
                            .neuCard(palette: palette, cornerRadius: 18)
                        }
                    }
                }
                .padding(16)
            }
        }
        .navigationTitle(document.typeLabel)
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItem(placement: .navigationBarTrailing) {
                Button {
                    copyAllText()
                } label: {
                    Image(systemName: copiedNotice ? "checkmark" : "doc.on.doc")
                        .foregroundColor(palette.accent)
                }
                .disabled(sections.isEmpty)
                .accessibilityLabel("Salin seluruh isi naskah")
            }
        }
        .task {
            await loadSections()
        }
    }

    private func loadSections() async {
        isLoading = true
        errorMessage = nil
        do {
            sections = try await firestoreService.fetchSections(uid: uid, docId: document.id)
        } catch {
            errorMessage = "Gagal memuat isi naskah: \(error.localizedDescription)"
        }
        isLoading = false
    }

    private func copyAllText() {
        var parts = ["# \(document.title)"]
        for sec in sections {
            parts.append("## \(sec.sectionTitle)\n\n\(sec.content)")
        }
        UIPasteboard.general.string = parts.joined(separator: "\n\n")
        copiedNotice = true
        Task {
            try? await Task.sleep(nanoseconds: 1_500_000_000)
            copiedNotice = false
        }
    }
}
