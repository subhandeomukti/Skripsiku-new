import SwiftUI

struct AuthView: View {
    @EnvironmentObject private var authService: AuthService
    @Binding var isDarkMode: Bool
    @State private var showWebSheet = false

    var body: some View {
        let palette = KalamPalette(isDark: isDarkMode)

        ZStack {
            palette.background.ignoresSafeArea()

            VStack(spacing: 24) {
                HStack {
                    Spacer()
                    Button {
                        isDarkMode.toggle()
                    } label: {
                        Image(systemName: isDarkMode ? "sun.max.fill" : "moon.fill")
                            .font(.system(size: 18, weight: .semibold))
                            .foregroundColor(palette.accent)
                            .frame(width: 48, height: 48)
                    }
                    .neuCard(palette: palette, cornerRadius: 24)
                    .accessibilityLabel(isDarkMode ? "Ganti ke mode terang" : "Ganti ke mode gelap")
                }

                Spacer()

                VStack(spacing: 18) {
                    Image(systemName: "doc.text.magnifyingglass")
                        .font(.system(size: 46, weight: .semibold))
                        .foregroundColor(palette.accent)
                        .frame(width: 92, height: 92)
                        .neuCard(palette: palette, cornerRadius: 26)

                    Text("KALAM")
                        .font(.system(size: 32, weight: .heavy, design: .rounded))
                        .foregroundColor(palette.inkPrimary)

                    Text("Platform penulisan skripsi, makalah, dan jurnal akademik yang tersinkron langsung dengan akun KALAM Android Anda.")
                        .font(.subheadline)
                        .foregroundColor(palette.inkSecondary)
                        .multilineTextAlignment(.center)
                        .padding(.horizontal, 8)

                    if let error = authService.errorMessage, !error.isEmpty {
                        Text(error)
                            .font(.footnote)
                            .foregroundColor(.red)
                            .multilineTextAlignment(.center)
                            .padding(12)
                            .frame(maxWidth: .infinity)
                            .background(RoundedRectangle(cornerRadius: 12).fill(Color.red.opacity(0.10)))
                    }

                    Button {
                        Task { await authService.signInWithGoogle() }
                    } label: {
                        HStack(spacing: 10) {
                            Image(systemName: "person.badge.key.fill")
                            Text("Masuk dengan Google")
                                .fontWeight(.bold)
                        }
                        .frame(maxWidth: .infinity)
                        .frame(height: 50)
                        .foregroundColor(.white)
                        .background(RoundedRectangle(cornerRadius: 14, style: .continuous).fill(palette.accent))
                    }
                    .disabled(authService.isLoading)

                    Button {
                        showWebSheet = true
                    } label: {
                        HStack(spacing: 8) {
                            Image(systemName: "safari")
                            Text("Buka KALAM Web Lengkap")
                                .fontWeight(.semibold)
                        }
                        .frame(maxWidth: .infinity)
                        .frame(height: 48)
                        .foregroundColor(palette.inkPrimary)
                    }
                    .neuCard(palette: palette, cornerRadius: 14)
                }
                .padding(24)
                .neuCard(palette: palette, cornerRadius: 28)

                Spacer()
            }
            .padding(20)
        }
        .sheet(isPresented: $showWebSheet) {
            NavigationStack {
                WebAppView(url: KalamConfig.webAppURL)
                    .navigationTitle("KALAM Web")
                    .navigationBarTitleDisplayMode(.inline)
                    .toolbar {
                        ToolbarItem(placement: .navigationBarTrailing) {
                            Button("Tutup") { showWebSheet = false }
                        }
                    }
            }
        }
    }
}
