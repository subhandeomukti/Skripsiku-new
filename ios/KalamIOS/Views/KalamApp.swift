import SwiftUI
import FirebaseCore
import GoogleSignIn

final class AppDelegate: NSObject, UIApplicationDelegate {
    func application(
        _ application: UIApplication,
        didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil
    ) -> Bool {
        FirebaseApp.configure()
        return true
    }

    func application(
        _ app: UIApplication,
        open url: URL,
        options: [UIApplication.OpenURLOptionsKey: Any] = [:]
    ) -> Bool {
        GIDSignIn.sharedInstance.handle(url)
    }
}

@main
struct KalamApp: App {
    @UIApplicationDelegateAdaptor(AppDelegate.self) private var delegate
    @StateObject private var authService = AuthService()
    @StateObject private var firestoreService = FirestoreService()
    @AppStorage("kalam_ios_dark_mode") private var isDarkMode: Bool = false

    var body: some Scene {
        WindowGroup {
            ContentView(isDarkMode: $isDarkMode)
                .environmentObject(authService)
                .environmentObject(firestoreService)
                .preferredColorScheme(isDarkMode ? .dark : .light)
                .onOpenURL { url in
                    GIDSignIn.sharedInstance.handle(url)
                }
        }
    }
}
