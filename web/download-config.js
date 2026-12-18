// Konfigurasi tautan unduhan APK SkripsiKu.
// Secara default mengarah ke file lokal ./downloads/SkripsiKu-v1.0.apk
// atau otomatis ke GitHub Releases terbaru jika di-host di GitHub Pages.
// Anda dapat mengganti `apkUrl` dengan tautan langsung Google Drive / Dropbox / GitHub Release / server Anda sendiri.
window.SKRIPSIKU_CONFIG = {
  appName: "SkripsiKu",
  versionName: "1.0",
  versionCode: 1,
  packageId: "com.aistudio.skripsiku.mqzwrk",
  minAndroid: "Android 7.0 (API 24)",
  targetAndroid: "Android 16+ (API 37)",
  defaultFileName: "SkripsiKu-v1.0.apk",
  // Biarkan kosong "" untuk deteksi otomatis ./downloads/SkripsiKu-v1.0.apk & GitHub Releases
  apkUrl: "",
  // Opsional: isi SHA-256 checksum setelah merilis APK
  sha256: ""
};
