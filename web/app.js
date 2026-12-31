(function () {
  const cfg = window.SKRIPSIKU_CONFIG || {};
  const STORAGE_KEY = "skripsiku_custom_apk_url";

  const DEVICE_GUIDES = {
    android: [
      { num: "1", title: "Unduh APK Resmi", desc: "Ketuk tombol Unduh KALAM APK (Android) di atas." },
      { num: "2", title: "Buka Berkas Unduhan", desc: "Buka KALAM-v1.1.0.apk dari panel notifikasi atau folder Downloads." },
      { num: "3", title: "Izinkan Sumber", desc: "Aktifkan opsi Izinkan dari sumber ini saat sistem Android meminta izin." },
      { num: "4", title: "Pasang & Masuk Google", desc: "Instal APK atau pakai langsung Ruang Kuliah Web tanpa instalasi." }
    ],
    iphone: [
      { num: "1", title: "Opsi Cepat: Safari PWA", desc: "Buka portal KALAM ini di Safari → ketuk Bagikan → Tambah ke Layar Utama (tanpa laptop)." },
      { num: "2", title: "Opsi Aplikasi: Unduh .IPA", desc: "Ketuk Unduh KALAM IPA (iPhone / iOS) untuk mendapatkan file KALAM-iOS-Unsigned-v1.1.0.ipa." },
      { num: "3", title: "Pasang via Sideloadly / AltStore", desc: "Hubungkan iPhone ke laptop (Windows/Mac), lalu tanda tangani & pasang file .ipa memakai Apple ID Anda." },
      { num: "4", title: "Atau Lewat Xcode (Mac)", desc: "Pengembang Mac dapat membuka folder ios/ di Xcode untuk memasang langsung atau ke TestFlight." }
    ],
    desktop: [
      { num: "1", title: "Buka di Chrome / Edge", desc: "Buka halaman ini atau Ruang Kuliah Web melalui Google Chrome atau Microsoft Edge." },
      { num: "2", title: "Klik Pasang / Install App", desc: "Klik tombol Pasang ke Layar / Desktop di atas atau ikon instal di ujung kanan bilah alamat." },
      { num: "3", title: "Webcam & Mikrofon Laptop", desc: "Izinkan akses kamera dan mikrofon browser untuk kuliah tatap muka & presentasi slide." },
      { num: "4", title: "Sinkron dengan HP Android", desc: "Gunakan akun Google yang sama agar kelas, chat, materi 1–16, dan ACC bimbingan selalu sinkron." }
    ]
  };

  const DOC_BLUEPRINTS = {
    makalah: {
      title: "Makalah Akademik (Tanpa Abstrak)",
      badge: "A4 • Margin 4-3-3-3 cm • Times New Roman 12 pt • Spasi 1,5",
      summary: "Mendukung unggah cover otomatis (.docx, .pdf, foto) dan logo kampus tanpa halaman Abstrak.",
      sections: [
        "Halaman Cover + Logo Kampus (Ekstraksi AI Otomatis)",
        "Kata Pengantar & Daftar Isi Otomatis",
        "BAB I PENDAHULUAN (1.1 Latar Belakang, 1.2 Rumusan Masalah, 1.3 Tujuan)",
        "BAB II PEMBAHASAN (2.1 Landasan Teori, 2.2 Penelitian Terdahulu, 2.3 Rekomendasi, 2.4 Analisis)",
        "BAB III PENUTUP (3.1 Kesimpulan, 3.2 Saran)",
        "Daftar Pustaka (APA 7 / IEEE / Chicago / Harvard)"
      ]
    },
    jurnal: {
      title: "Artikel Jurnal Ilmiah (Injeksi Template)",
      badge: "1 atau 2 Kolom • Pertahankan Header, Footer & Tabel Template .docx",
      summary: "Mengikuti susunan jurnal ilmiah dan mampu membaca template .docx/.pdf/.txt dari kampus atau penerbit.",
      sections: [
        "Abstrak & Kata Kunci (EYD V)",
        "Pendahuluan",
        "Metode Penelitian",
        "Hasil dan Pembahasan (Referensi Ber-DOI Aktif)",
        "Kesimpulan dan Saran",
        "Daftar Pustaka Terverifikasi"
      ]
    },
    skripsi: {
      title: "Skripsi Lengkap (SN-Dikti & Kampus)",
      badge: "Preset SN-Dikti, UI, UGM, ITB, UB, IPB, atau Template Kustom",
      summary: "Manajemen bab utuh dari Abstrak hingga Bab V Penutup lengkap dengan Studio Diagram SVG dan Antrean ACC.",
      sections: [
        "Abstrak, Kata Pengantar & Daftar Isi",
        "BAB I Pendahuluan & BAB II Tinjauan Pustaka",
        "BAB III Metodologi Penelitian",
        "BAB IV Hasil dan Pembahasan",
        "BAB V Kesimpulan dan Saran",
        "Daftar Pustaka + Audit Pustaka AI"
      ]
    }
  };

  function detectPlatform() {
    const ua = navigator.userAgent || "";
    const isIOS = /iPhone|iPad|iPod/i.test(ua) || (navigator.platform === "MacIntel" && navigator.maxTouchPoints > 1);
    const isAndroid = /Android/i.test(ua);
    if (isIOS) return "iphone";
    if (isAndroid) return "android";
    return "desktop";
  }

  function getGithubReleasesFallback() {
    const host = window.location.hostname;
    if (host.endsWith(".github.io")) {
      const owner = host.split(".")[0];
      const segs = window.location.pathname.split("/").filter(Boolean);
      const repo = segs[0] || "";
      if (owner && repo) {
        return `https://github.com/${owner}/${repo}/releases/latest/download/${cfg.defaultFileName || "KALAM-v1.1.0.apk"}`;
      }
    }
    return "";
  }

  function resolveInitialApkUrl() {
    const saved = localStorage.getItem(STORAGE_KEY);
    if (saved && saved.trim()) return saved.trim();
    if (cfg.apkUrl && cfg.apkUrl.trim()) return cfg.apkUrl.trim();
    return `./downloads/${cfg.defaultFileName || "KALAM-v1.1.0.apk"}`;
  }

  function toAbsoluteUrl(url) {
    try { return new URL(url, window.location.href).href; } catch { return url; }
  }

  function formatBytes(bytes) {
    if (!bytes || isNaN(bytes)) return "";
    const mb = bytes / (1024 * 1024);
    return mb >= 1 ? `${mb.toFixed(1)} MB` : `${Math.round(bytes / 1024)} KB`;
  }

  function resolveIosIpaUrl() {
    if (cfg.iosIpaUrl && cfg.iosIpaUrl.trim()) return cfg.iosIpaUrl.trim();
    const host = window.location.hostname;
    const iosFile = cfg.iosFileName || "KALAM-iOS-Unsigned-v1.1.0.ipa";
    if (host.endsWith(".github.io")) {
      const owner = host.split(".")[0];
      const segs = window.location.pathname.split("/").filter(Boolean);
      const repo = segs[0] || "";
      if (owner && repo) {
        return `https://github.com/${owner}/${repo}/releases/download/ios-latest/${iosFile}`;
      }
    }
    return `https://github.com/subhandeomukti/Skripsiku-new/releases/download/ios-latest/${iosFile}`;
  }

  const downloadBtn = document.getElementById("downloadApkBtn");
  const downloadIosIpaBtn = document.getElementById("downloadIosIpaBtn");
  const installPwaBtn = document.getElementById("installPwaBtn");
  const copyLinkBtn = document.getElementById("copyLinkBtn");
  const shareBtn = document.getElementById("sharePortalBtn");
  const deviceDetectedBanner = document.getElementById("deviceDetectedBanner");
  const statusBanner = document.getElementById("apkStatusBanner");
  const statusText = document.getElementById("apkStatusText");
  const sizeValue = document.getElementById("apkSizeValue");
  const directLinkText = document.getElementById("directLinkText");
  const webAppLinkBox = document.getElementById("webAppLinkBox");
  const qrCaption = document.getElementById("qrCaption");
  const toastEl = document.getElementById("toast");

  const linkModal = document.getElementById("linkModal");
  const openModalBtn = document.getElementById("openLinkModalBtn");
  const closeModalBtn = document.getElementById("closeLinkModalBtn");
  const customUrlInput = document.getElementById("customApkUrlInput");
  const saveCustomUrlBtn = document.getElementById("saveCustomUrlBtn");
  const resetCustomUrlBtn = document.getElementById("resetCustomUrlBtn");

  let activeApkUrl = resolveInitialApkUrl();
  let deferredPrompt = null;
  const platform = detectPlatform();

  function showToast(msg) {
    toastEl.textContent = msg;
    toastEl.classList.add("show");
    clearTimeout(window.__toastTimer);
    window.__toastTimer = setTimeout(() => toastEl.classList.remove("show"), 2800);
  }

  function renderDeviceDetection() {
    if (webAppLinkBox) {
      webAppLinkBox.textContent = toAbsoluteUrl("./ruang-kuliah.html");
    }
    if (platform === "iphone") {
      deviceDetectedBanner.textContent =
        "Perangkat terdeteksi: iPhone / iPad (iOS). Gunakan tombol Unduh KALAM IPA (via Sideloadly/AltStore) atau buka langsung Ruang Kuliah Web / Safari PWA.";
      installPwaBtn.classList.remove("hidden");
      installPwaBtn.textContent = "Cara Pasang di iPhone";
    } else if (platform === "desktop") {
      deviceDetectedBanner.textContent =
        "Perangkat terdeteksi: Laptop / Komputer. File .apk khusus Android — ketuk Buka Ruang Kuliah Web untuk langsung memakai KALAM di browser atau pasang sebagai aplikasi desktop.";
      installPwaBtn.classList.remove("hidden");
      installPwaBtn.textContent = "Cara Pasang di Laptop";
    } else {
      deviceDetectedBanner.textContent =
        "Perangkat terdeteksi: HP Android. Anda bisa langsung mengunduh file .apk di bawah atau masuk lewat Ruang Kuliah Web.";
    }
  }

  window.addEventListener("beforeinstallprompt", (e) => {
    e.preventDefault();
    deferredPrompt = e;
    installPwaBtn.classList.remove("hidden");
    installPwaBtn.textContent = "Pasang Aplikasi Desktop / Web";
  });

  installPwaBtn.addEventListener("click", async () => {
    if (deferredPrompt) {
      deferredPrompt.prompt();
      try {
        await deferredPrompt.userChoice;
      } catch (_) {}
      deferredPrompt = null;
      return;
    }
    if (platform === "iphone") {
      document.getElementById("perangkat")?.scrollIntoView({ behavior: "smooth" });
      selectDeviceTab("iphone");
      showToast("Di Safari iPhone: ketuk Bagikan lalu pilih Tambah ke Layar Utama");
    } else {
      document.getElementById("perangkat")?.scrollIntoView({ behavior: "smooth" });
      selectDeviceTab("desktop");
      showToast("Di Chrome/Edge laptop: klik ikon Install di bilah alamat");
    }
  });

  async function refreshApkState(url) {
    activeApkUrl = url;
    const absUrl = toAbsoluteUrl(url);
    downloadBtn.href = url;
    downloadBtn.setAttribute("download", cfg.defaultFileName || "KALAM-v1.1.0.apk");
    if (directLinkText) directLinkText.textContent = absUrl;
    if (qrCaption) qrCaption.textContent = absUrl;

    statusBanner.className = "status-banner";
    statusText.textContent = "Memeriksa ketersediaan file APK Android...";
    sizeValue.textContent = "Mengecek...";

    if (window.location.protocol === "file:") {
      statusBanner.className = "status-banner pending";
      statusText.textContent = "Mode lokal: host folder web/ ke HTTPS agar login Google & unduhan publik aktif.";
      sizeValue.textContent = "Lokal";
      return;
    }

    try {
      const res = await fetch(url, { method: "HEAD" });
      if (res.ok) {
        const len = Number(res.headers.get("Content-Length") || 0);
        const sizeLabel = len ? formatBytes(len) : "Siap";
        statusBanner.className = "status-banner ready";
        statusText.textContent = `APK Android resmi tersedia dan siap diunduh langsung (${sizeLabel}).`;
        sizeValue.textContent = sizeLabel;
        return;
      }
    } catch (_) {
      if (/^https?:\/\//i.test(url) && !url.startsWith(window.location.origin)) {
        statusBanner.className = "status-banner ready";
        statusText.textContent = "Tautan unduhan APK eksternal aktif.";
        sizeValue.textContent = "Eksternal";
        return;
      }
    }

    const ghFallback = getGithubReleasesFallback();
    if (ghFallback && url !== ghFallback && !localStorage.getItem(STORAGE_KEY)) {
      activeApkUrl = ghFallback;
      downloadBtn.href = ghFallback;
      if (directLinkText) directLinkText.textContent = ghFallback;
      if (qrCaption) qrCaption.textContent = ghFallback;
      statusBanner.className = "status-banner ready";
      statusText.textContent = "APK Android tersambung ke GitHub Releases terbaru.";
      sizeValue.textContent = "Release";
      return;
    }

    statusBanner.className = "status-banner pending";
    statusText.textContent = "File APK belum terpasang. Atur tautan via Atur Link APK atau pakai Ruang Kuliah Web.";
    sizeValue.textContent = "Menunggu APK";
  }

  copyLinkBtn.addEventListener("click", async () => {
    const abs = toAbsoluteUrl(activeApkUrl);
    try {
      await navigator.clipboard.writeText(abs);
      showToast("Tautan unduhan APK berhasil disalin");
    } catch { showToast(abs); }
  });

  shareBtn.addEventListener("click", async () => {
    const shareUrl = window.location.href;
    if (navigator.share) {
      try {
        await navigator.share({
          title: "KALAM — Android, iPhone & Laptop",
          text: "Unduh APK Android atau buka Ruang Kuliah Online KALAM dari iPhone dan Laptop:",
          url: shareUrl
        });
      } catch (_) {}
    } else {
      try {
        await navigator.clipboard.writeText(shareUrl);
        showToast("Link portal KALAM disalin");
      } catch { showToast(shareUrl); }
    }
  });

  openModalBtn.addEventListener("click", () => {
    customUrlInput.value = localStorage.getItem(STORAGE_KEY) || cfg.apkUrl || "";
    linkModal.classList.add("open");
  });
  closeModalBtn.addEventListener("click", () => linkModal.classList.remove("open"));
  linkModal.addEventListener("click", (e) => { if (e.target === linkModal) linkModal.classList.remove("open"); });
  document.addEventListener("keydown", (e) => {
    if (e.key === "Escape") linkModal.classList.remove("open");
  });
  downloadBtn.addEventListener("click", (e) => {
    if (platform === "iphone") {
      e.preventDefault();
      showToast("File .apk khusus Android. Gunakan tombol Unduh KALAM IPA (iPhone / iOS) atau Buka Ruang Kuliah Web.");
      document.getElementById("downloadIosIpaBtn")?.focus();
    }
  });

  saveCustomUrlBtn.addEventListener("click", () => {
    const val = customUrlInput.value.trim();
    if (!val) { showToast("Masukkan URL APK yang valid"); return; }
    localStorage.setItem(STORAGE_KEY, val);
    linkModal.classList.remove("open");
    refreshApkState(val);
    showToast("Tautan APK berhasil diperbarui");
  });

  resetCustomUrlBtn.addEventListener("click", () => {
    localStorage.removeItem(STORAGE_KEY);
    linkModal.classList.remove("open");
    refreshApkState(resolveInitialApkUrl());
    showToast("Tautan dikembalikan ke default");
  });

  const deviceTabBtns = document.querySelectorAll("[data-device-tab]");
  const deviceStepsEl = document.getElementById("deviceGuideSteps");

  function selectDeviceTab(key) {
    const steps = DEVICE_GUIDES[key] || DEVICE_GUIDES.android;
    deviceTabBtns.forEach((btn) => btn.classList.toggle("active", btn.dataset.deviceTab === key));
    deviceStepsEl.innerHTML = steps
      .map((s) => `<article class="step-card"><span class="step-num">${s.num}</span><div><h3>${s.title}</h3><p>${s.desc}</p></div></article>`)
      .join("");
  }
  deviceTabBtns.forEach((btn) => btn.addEventListener("click", () => selectDeviceTab(btn.dataset.deviceTab)));

  const tabBtns = document.querySelectorAll("[data-doc-tab]");
  const docTitleEl = document.getElementById("docTabTitle");
  const docBadgeEl = document.getElementById("docTabBadge");
  const docSummaryEl = document.getElementById("docTabSummary");
  const docOutlineEl = document.getElementById("docTabOutline");

  function selectDocTab(key) {
    const bp = DOC_BLUEPRINTS[key] || DOC_BLUEPRINTS.makalah;
    tabBtns.forEach((btn) => btn.classList.toggle("active", btn.dataset.docTab === key));
    docTitleEl.textContent = bp.title;
    docBadgeEl.textContent = bp.badge;
    docSummaryEl.textContent = bp.summary;
    docOutlineEl.innerHTML = bp.sections.map((s) => `<li>${s}</li>`).join("");
  }
  tabBtns.forEach((btn) => btn.addEventListener("click", () => selectDocTab(btn.dataset.docTab)));

  renderDeviceDetection();
  selectDeviceTab(platform);
  selectDocTab("makalah");

  if ("serviceWorker" in navigator && window.location.protocol.startsWith("http")) {
    navigator.serviceWorker
      .register("./sw.js")
      .then((reg) => reg.update().catch(() => {}))
      .catch(() => {});
  }

  if (downloadIosIpaBtn) {
    const iosUrl = resolveIosIpaUrl();
    downloadIosIpaBtn.href = iosUrl;
    downloadIosIpaBtn.setAttribute("download", cfg.iosFileName || "KALAM-iOS-Unsigned-v1.1.0.ipa");
  }

  refreshApkState(activeApkUrl);
})();
