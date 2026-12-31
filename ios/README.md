# KALAM iOS (SwiftUI + Firebase)

Folder ini **terpisah sepenuhnya** dari aplikasi Android (`app/` dan `admin-android/`), sehingga tidak memengaruhi maupun memperbarui APK Android Anda.

## Isi Proyek
- `GoogleService-Info.plist` — konfigurasi Firebase iOS (`gen-lang-client-0014780412`, bundle ID `com.aistudio.skripsiku.mqzwrk`)
- `project.yml` — spesifikasi **XcodeGen** dengan dependensi Swift Package Manager:
  - `https://github.com/firebase/firebase-ios-sdk` (`FirebaseAuth`, `FirebaseFirestore`)
  - `https://github.com/google/GoogleSignIn-iOS` (`GoogleSignIn`)
- `KalamIOS/` — kode **SwiftUI** dengan:
  - Login **Google Sign-In** (Firebase Auth)
  - Pembaca **Dokumen / Skripsi / Jurnal** tersinkron langsung dari database Firestore yang sama
  - Tab **KALAM Web Lengkap** (`WKWebView`)
  - **Mode Terang & Gelap**

## Cara Build `.ipa` Otomatis di GitHub Actions
1. *Push* folder `ios/` dan file `.github/workflows/build-ios-ipa.yml` ke branch `main`.
2. Buka tab **Actions** di GitHub → pilih workflow **Build KALAM iOS (IPA)**.
3. Tunggu build macOS selesai. Workflow otomatis menerbitkan pre-release permanen **`ios-latest`** (tanpa mengubah rilis Android `latest`) dan juga menyimpan artifact **`KALAM-iOS-Unsigned-IPA`** (berisi `KALAM-iOS-Unsigned-v1.1.0.ipa`).

## Tautan Unduhan
- Portal Web (gabung dengan Android): `https://subhandeomukti.github.io/Skripsiku-new/`
- Tautan langsung `.ipa`: `https://github.com/subhandeomukti/Skripsiku-new/releases/download/ios-latest/KALAM-iOS-Unsigned-v1.1.0.ipa`

## Cara Memasang di iPhone
Karena file hasil build belum ditandatangani sertifikat Apple (*unsigned*):
- Gunakan **Sideloadly** atau **AltStore** di laptop (Windows/Mac) dengan Apple ID Anda untuk menandatangani & memasang `KALAM-iOS-Unsigned-v1.1.0.ipa` ke iPhone, **atau**
- Buka `ios/` di **Xcode** (Mac) setelah menjalankan `xcodegen generate`, aktifkan *Signing & Capabilities* dengan akun Apple Developer, lalu pasang langsung atau kirim ke **TestFlight / App Store**.
