(function () {
  const cfg = window.SKRIPSIKU_CONFIG || {};
  const STORAGE_KEY = "skripsiku_custom_apk_url";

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
      summary: "Manajemen bab utuh dari Abstrak hingga Bab V Penutup lengkap dengan Studio Diagram SVG.",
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

  function getGithubReleasesFallback() {
    const host = window.location.hostname;
    if (host.endsWith(".github.io")) {
      const owner = host.split(".")[0];
      const segs = window.location.pathname.split("/").filter(Boolean);
      const repo = segs[0] || "";
      if (owner && repo) {
        return `https://github.com/${owner}/${repo}/releases/latest/download/${cfg.defaultFileName || "SkripsiKu-v1.0.apk"}`;
      }
    }
    return "";
  }

  function resolveInitialApkUrl() {
    const saved = localStorage.getItem(STORAGE_KEY);
    if (saved && saved.trim()) return saved.trim();
    if (cfg.apkUrl && cfg.apkUrl.trim()) return cfg.apkUrl.trim();
    return `./downloads/${cfg.defaultFileName || "SkripsiKu-v1.0.apk"}`;
  }

  function toAbsoluteUrl(url) {
    try { return new URL(url, window.location.href).href; } catch { return url; }
  }

  function formatBytes(bytes) {
    if (!bytes || isNaN(bytes)) return "";
    const mb = bytes / (1024 * 1024);
    return mb >= 1 ? `${mb.toFixed(1)} MB` : `${Math.round(bytes / 1024)} KB`;
  }

  const downloadBtn = document.getElementById("downloadApkBtn");
  const copyLinkBtn = document.getElementById("copyLinkBtn");
  const shareBtn = document.getElementById("sharePortalBtn");
  const statusBanner = document.getElementById("apkStatusBanner");
  const statusText = document.getElementById("apkStatusText");
  const sizeValue = document.getElementById("apkSizeValue");
  const directLinkText = document.getElementById("directLinkText");
  const qrCaption = document.getElementById("qrCaption");
  const toastEl = document.getElementById("toast");

  const linkModal = document.getElementById("linkModal");
  const openModalBtn = document.getElementById("openLinkModalBtn");
  const closeModalBtn = document.getElementById("closeLinkModalBtn");
  const customUrlInput = document.getElementById("customApkUrlInput");
  const saveCustomUrlBtn = document.getElementById("saveCustomUrlBtn");
  const resetCustomUrlBtn = document.getElementById("resetCustomUrlBtn");

  let activeApkUrl = resolveInitialApkUrl();

  function showToast(msg) {
    toastEl.textContent = msg;
    toastEl.classList.add("show");
    clearTimeout(window.__toastTimer);
    window.__toastTimer = setTimeout(() => toastEl.classList.remove("show"), 2600);
  }

  async function refreshApkState(url) {
    activeApkUrl = url;
    const absUrl = toAbsoluteUrl(url);
    downloadBtn.href = url;
    downloadBtn.setAttribute("download", cfg.defaultFileName || "SkripsiKu-v1.0.apk");
    directLinkText.textContent = absUrl;
    if (qrCaption) qrCaption.textContent = absUrl;

    statusBanner.className = "status-banner";
    statusText.textContent = "Memeriksa ketersediaan file APK...";
    sizeValue.textContent = "Mengecek...";

    if (window.location.protocol === "file:") {
      statusBanner.className = "status-banner pending";
      statusText.textContent = "Mode lokal: host folder web/ ke HTTPS untuk tautan publik.";
      sizeValue.textContent = "Lokal";
      return;
    }

    try {
      const res = await fetch(url, { method: "HEAD" });
      if (res.ok) {
        const len = Number(res.headers.get("Content-Length") || 0);
        const sizeLabel = len ? formatBytes(len) : "Siap";
        statusBanner.className = "status-banner ready";
        statusText.textContent = `APK resmi tersedia dan siap diunduh langsung (${sizeLabel}).`;
        sizeValue.textContent = sizeLabel;
        return;
      }
    } catch (_) {
      if (/^https?:\/\//i.test(url) && !url.startsWith(window.location.origin)) {
        statusBanner.className = "status-banner ready";
        statusText.textContent = "Tautan unduhan eksternal aktif.";
        sizeValue.textContent = "Eksternal";
        return;
      }
    }

    const ghFallback = getGithubReleasesFallback();
    if (ghFallback && url !== ghFallback && !localStorage.getItem(STORAGE_KEY)) {
      activeApkUrl = ghFallback;
      downloadBtn.href = ghFallback;
      directLinkText.textContent = ghFallback;
      if (qrCaption) qrCaption.textContent = ghFallback;
      statusBanner.className = "status-banner ready";
      statusText.textContent = "Tersambung ke GitHub Releases terbaru.";
      sizeValue.textContent = "Release";
      return;
    }

    statusBanner.className = "status-banner pending";
    statusText.textContent = "File APK belum terpasang. Atur tautan melalui tombol Atur Link APK.";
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
        await navigator.share({ title: "Unduh SkripsiKu APK", url: shareUrl });
      } catch (_) {}
    } else {
      try {
        await navigator.clipboard.writeText(shareUrl);
        showToast("Link halaman web disalin");
      } catch { showToast(shareUrl); }
    }
  });

  openModalBtn.addEventListener("click", () => {
    customUrlInput.value = localStorage.getItem(STORAGE_KEY) || cfg.apkUrl || "";
    linkModal.classList.add("open");
  });
  closeModalBtn.addEventListener("click", () => linkModal.classList.remove("open"));
  linkModal.addEventListener("click", (e) => { if (e.target === linkModal) linkModal.classList.remove("open"); });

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
  selectDocTab("makalah");

  if ("serviceWorker" in navigator && window.location.protocol.startsWith("http")) {
    navigator.serviceWorker.register("./sw.js").catch(() => {});
  }

  refreshApkState(activeApkUrl);
})();
