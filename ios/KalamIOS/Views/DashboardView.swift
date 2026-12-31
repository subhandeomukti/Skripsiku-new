import SwiftUI
import FirebaseAuth

struct DashboardView: View {
    let user: User
    @Binding var isDarkMode: Bool

    @EnvironmentObject private var authService: AuthService
    @EnvironmentObject private var firestoreService: FirestoreService
    @State private var searchText = ""

    private var filteredDocuments: [AcademicDocumentItem] {
        let trimmed = searchText.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else { return firestoreService.documents }
        return firestoreService.documents.filter {
            $0.title.localizedCaseInsensitiveContains(trimmed) ||
            $0.typeLabel.localizedCaseInsensitiveContains(trimmed)
        }
    }

    var body: some View {
        let palette = KalamPalette(isDark: isDarkMode)

        TabView {
            NavigationStack {
                ZStack {
                    palette.background.ignoresSafeArea()

                    ScrollView {
                        VStack(spacing: 14) {
                            if let error = firestoreService.errorMessage, !error.isEmpty {
                                Text(error)
                                    .font(.footnote)
                                    .foregroundColor(.red)
                                    .frame(maxWidth: .infinity, alignment: .leading)
                                    .padding(14)
                                    .background(RoundedRectangle(cornerRadius: 14).fill(Color.red.opacity(0.10)))
                            }

                            if firestoreService.isLoadingDocuments && firestoreService.documents.isEmpty {
                                ProgressView("Memuat naskah Anda...")
                                    .padding(.top, 40)
                                    .tint(palette.accent)
                            } else if filteredDocuments.isEmpty {
                                VStack(spacing: 10) {
                                    Image(systemName: "doc.text")
                                        .font(.system(size: 36))
                                        .foregroundColor(palette.inkSecondary)
                                    Text(firestoreService.documents.isEmpty ? "Belum ada naskah tersimpan" : "Tidak ada judul yang cocok")
                                        .font(.headline)
                                        .foregroundColor(palette.inkPrimary)
                                    Text("Naskah dari KALAM Android & Web akan muncul otomatis di sini.")
                                        .font(.subheadline)
                                        .foregroundColor(palette.inkSecondary)
                                        .multilineTextAlignment(.center)
                                }
                                .padding(28)
                                .frame(maxWidth: .infinity)
                                .neuCard(palette: palette, cornerRadius: 22)
                                .padding(.top, 20)
                            } else {
                                ForEach(filteredDocuments) { doc in
                                    NavigationLink {
                                        DocumentDetailView(uid: user.uid, document: doc, isDarkMode: isDarkMode)
                                    } label: {
                                        documentCard(doc: doc, palette: palette)
                                    }
                                    .buttonStyle(.plain)
                                }
                            }
                        }
                        .padding(16)
                    }
                }
                .navigationTitle("KALAM")
                .searchable(text: $searchText, prompt: "Cari judul naskah...")
                .toolbar {
                    ToolbarItem(placement: .navigationBarTrailing) {
                        Button {
                            isDarkMode.toggle()
                        } label: {
                            Image(systemName: isDarkMode ? "sun.max.fill" : "moon.fill")
                                .foregroundColor(palette.accent)
                        }
                        .accessibilityLabel("Ubah mode terang dan gelap")
                    }
                }
            }
            .tabItem {
                Label("Dokumen", systemImage: "doc.text.fill")
            }

            NavigationStack {
                WebAppView(url: KalamConfig.webAppURL)
                    .navigationTitle("KALAM Web")
                    .navigationBarTitleDisplayMode(.inline)
            }
            .tabItem {
                Label("Web Lengkap", systemImage: "globe")
            }

            NavigationStack {
                ZStack {
                    palette.background.ignoresSafeArea()
                    ScrollView {
                        VStack(spacing: 16) {
                            VStack(alignment: .leading, spacing: 6) {
                                Text(user.displayName ?? "Pengguna KALAM")
                                    .font(.title3.bold())
                                    .foregroundColor(palette.inkPrimary)
                                Text(user.email ?? "-")
                                    .font(.subheadline)
                                    .foregroundColor(palette.inkSecondary)
                                Text("Sinkron database: Firebase Firestore")
                                    .font(.caption)
                                    .foregroundColor(palette.accent)
                                    .padding(.top, 2)
                            }
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .padding(20)
                            .neuCard(palette: palette, cornerRadius: 22)

                            Toggle(isOn: $isDarkMode) {
                                Label(isDarkMode ? "Mode Gelap Aktif" : "Mode Terang Aktif", systemImage: isDarkMode ? "moon.fill" : "sun.max.fill")
                                    .font(.body.weight(.semibold))
                                    .foregroundColor(palette.inkPrimary)
                            }
                            .tint(palette.accent)
                            .padding(18)
                            .neuCard(palette: palette, cornerRadius: 18)

                            Button {
                                authService.signOut()
                            } label: {
                                Label("Keluar Akun", systemImage: "rectangle.portrait.and.arrow.right")
                                    .font(.body.weight(.bold))
                                    .foregroundColor(.red)
                                    .frame(maxWidth: .infinity)
                                    .frame(height: 50)
                            }
                            .neuCard(palette: palette, cornerRadius: 16)
                        }
                        .padding(16)
                    }
                }
                .navigationTitle("Akun & Tema")
            }
            .tabItem {
                Label("Akun", systemImage: "person.circle.fill")
            }
        }
        .tint(palette.accent)
    }

    @ViewBuilder
    private func documentCard(doc: AcademicDocumentItem, palette: KalamPalette) -> some View {
        HStack(spacing: 12) {
            VStack(alignment: .leading, spacing: 6) {
                HStack(spacing: 8) {
                    Text(doc.typeLabel.uppercased())
                        .font(.caption2.weight(.bold))
                        .foregroundColor(palette.accent)
                        .padding(.horizontal, 8)
                        .padding(.vertical, 3)
                        .background(Capsule().fill(palette.accent.opacity(0.14)))

                    Text(doc.statusLabel)
                        .font(.caption2.weight(.semibold))
                        .foregroundColor(palette.inkSecondary)
                }

                Text(doc.title)
                    .font(.headline)
                    .foregroundColor(palette.inkPrimary)
                    .lineLimit(2)
                    .multilineTextAlignment(.leading)

                Text("\(doc.wordCount) kata • \(doc.sectionCount) bagian")
                    .font(.caption)
                    .foregroundColor(palette.inkSecondary)
            }
            Spacer(minLength: 8)
            Image(systemName: "chevron.right")
                .font(.caption.weight(.bold))
                .foregroundColor(palette.accent)
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .neuCard(palette: palette, cornerRadius: 20)
    }
}
