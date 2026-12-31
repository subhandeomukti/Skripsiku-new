import SwiftUI

struct ContentView: View {
    @EnvironmentObject private var authService: AuthService
    @EnvironmentObject private var firestoreService: FirestoreService
    @Binding var isDarkMode: Bool

    var body: some View {
        let palette = KalamPalette(isDark: isDarkMode)

        Group {
            if authService.isLoading {
                ZStack {
                    palette.background.ignoresSafeArea()
                    VStack(spacing: 14) {
                        ProgressView()
                            .tint(palette.accent)
                            .scaleEffect(1.2)
                        Text("Menyiapkan \(KalamConfig.appDisplayName)...")
                            .font(.subheadline.weight(.medium))
                            .foregroundColor(palette.inkSecondary)
                    }
                }
            } else if let user = authService.user {
                DashboardView(user: user, isDarkMode: $isDarkMode)
                    .id(user.uid)
                    .onAppear {
                        firestoreService.startObservingDocuments(for: user.uid)
                    }
                    .onDisappear {
                        firestoreService.stopObserving()
                    }
            } else {
                AuthView(isDarkMode: $isDarkMode)
            }
        }
        .animation(.easeInOut(duration: 0.25), value: authService.user?.uid)
    }
}
