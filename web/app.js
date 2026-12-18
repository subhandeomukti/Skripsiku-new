(function () {
  const cfg = window.SKRIPSIKU_CONFIG || {};
  const STORAGE_KEY = "skripsiku_custom_apk_url";

  const DOC_BLUEPRINTS = {
    makalah: {
      title: "Makalah Akademik (Tanpa Abstrak)",
      badge: "A4 • Margin 4-3-3-3 cm • Times New Roman 12 pt • Spasi 1,5",
      summary:
        "Mendukung unggah cover otomatis (.docx, .pdf, foto) dan logo kampus dengan pilihan posisi (atas judul, bawah judul, atau bawah penulis) tanpa halaman Abstrak.",
      sections: [
        "Halaman Cover + Logo Kampus (Ekstraksi AI Otomatis)",
        "Kata Pengantar & Daftar Isi Otomatis",
        "BAB I PENDAHULUAN (1.1 Latar Belakang, 1.2 Rumusan Masalah, 1.3 Tujuan)",
        "BAB II PEMBAHASAN (2.1 Landasan Teori, 2.2 Penelitian Terdahulu, 2.3 Rekomendasi Penelitian Relevan, 2.4 Analisis)",
        "BAB III PENUTUP (3.1 Kesimpulan, 3.2 Saran)",
        "Daftar Pustaka (APA 7 / IEEE / Chicago / Harvard)"
      ]
    },
    jurnal: {
      title: "Artikel Jurnal Ilmiah (Injeksi Template)",
      badge: "1 atau 2 Kolom • Pertahankan Header, Footer & Tabel Template .docx",
      summary:
        "Mengikuti susunan jurnal ilmiah dan mampu membaca template .docx/.pdf/.txt dari kampus atau penerbit lalu menyuntikkan naskah langsung saat ekspor Word.",
      sections: [
        "Abstrak & Kata Kunci (Bahasa Indonesia Baku EYD V)",
        "Pendahuluan (Kesenjangan Riset & Kebaruan)",
        "Metode Penelitian",
        "Hasil dan Pembahasan (Terhubung Referensi Ber-DOI Aktif)",
        "Kesimpulan dan Saran",
        "Daftar Pustaka Terverifikasi"
      ]
    },
    skripsi: {
      title: "Skripsi Lengkap (SN-Dikti & Kampus)",
      badge: "Preset SN-Dikti, UI, UGM, ITB, UB, IPB, atau Template Kustom",
      summary:
        "Manajemen bab utuh dari Abstrak hingga Bab V Penutup lengkap dengan asisten AI per bab, parafrase anti-plagiasi, serta Studio Diagram Kerangka Pemikiran SVG.",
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

  // --- Minimal Pure-JS ISO/IEC 18004 QR Code Generator (Version 1-6, ECC L) ---
  const QR = (() => {
    const EXP = new Uint8Array(512);
    const LOG = new Uint8Array(256);
    let x = 1;
    for (let i = 0; i < 255; i++) {
      EXP[i] = x;
      LOG[x] = i;
      x <<= 1;
      if (x & 0x100) x ^= 0x11d;
    }
    for (let i = 255; i < 512; i++) EXP[i] = EXP[i - 255];

    const mul = (a, b) => (a === 0 || b === 0 ? 0 : EXP[LOG[a] + LOG[b]]);

    function rsGenPoly(ecCount) {
      let poly = [1];
      for (let i = 0; i < ecCount; i++) {
        const next = new Array(poly.length + 1).fill(0);
        const factor = EXP[i];
        for (let j = 0; j < poly.length; j++) {
          next[j] ^= poly[j];
          next[j + 1] ^= mul(poly[j], factor);
        }
        poly = next;
      }
      return poly;
    }

    function rsRemainder(data, ecCount) {
      const gen = rsGenPoly(ecCount);
      const buf = new Array(data.length + ecCount).fill(0);
      for (let i = 0; i < data.length; i++) buf[i] = data[i];
      for (let i = 0; i < data.length; i++) {
        const coef = buf[i];
        if (coef !== 0) {
          for (let j = 0; j < gen.length; j++) {
            buf[i + j] ^= mul(gen[j], coef);
          }
        }
      }
      return buf.slice(data.length);
    }

    // Version specs for ECC Level L: [version, totalDataBytes, blocks, ecPerBlock, alignCoords]
    const SPECS = [
      { v: 1, dataBytes: 19, blocks: 1, ec: 7, align: [] },
      { v: 2, dataBytes: 34, blocks: 1, ec: 10, align: [6, 18] },
      { v: 3, dataBytes: 55, blocks: 1, ec: 15, align: [6, 22] },
      { v: 4, dataBytes: 80, blocks: 1, ec: 20, align: [6, 26] },
      { v: 5, dataBytes: 108, blocks: 1, ec: 26, align: [6, 30] },
      { v: 6, dataBytes: 136, blocks: 2, ec: 18, align: [6, 34] }
    ];

    function bchFormat(mask) {
      const data = (1 << 3) | mask; // ECC L = 01
      let d = data << 10;
      const g = 0x537;
      for (let bit = 14; bit >= 10; bit--) {
        if (d & (1 << bit)) d ^= g << (bit - 10);
      }
      return ((data << 10) | d) ^ 0x5412;
    }

    function encode(text) {
      const bytes = Array.from(new TextEncoder().encode(text));
      const spec = SPECS.find((s) => bytes.length + 2 <= s.dataBytes);
      if (!spec) return null;

      const bits = [];
      const pushBits = (val, len) => {
        for (let i = len - 1; i >= 0; i--) bits.push((val >> i) & 1);
      };

      pushBits(0b0100, 4); // Byte mode
      pushBits(bytes.length, 8);
      for (const b of bytes) pushBits(b, 8);
      for (let i = 0; i < 4 && bits.length < spec.dataBytes * 8; i++) bits.push(0);
      while (bits.length % 8 !== 0) bits.push(0);

      const codewords = [];
      for (let i = 0; i < bits.length; i += 8) {
        let v = 0;
        for (let b = 0; b < 8; b++) v = (v << 1) | bits[i + b];
        codewords.push(v);
      }
      const pad = [0xec, 0x11];
      let pIdx = 0;
      while (codewords.length < spec.dataBytes) {
        codewords.push(pad[pIdx % 2]);
        pIdx++;
      }

      const blockSize = spec.dataBytes / spec.blocks;
      const dataBlocks = [];
      const ecBlocks = [];
      for (let b = 0; b < spec.blocks; b++) {
        const slice = codewords.slice(b * blockSize, (b + 1) * blockSize);
        dataBlocks.push(slice);
        ecBlocks.push(rsRemainder(slice, spec.ec));
      }

      const interleaved = [];
      for (let i = 0; i < blockSize; i++) {
        for (let b = 0; b < spec.blocks; b++) interleaved.push(dataBlocks[b][i]);
      }
      for (let i = 0; i < spec.ec; i++) {
        for (let b = 0; b < spec.blocks; b++) interleaved.push(ecBlocks[b][i]);
      }

      const stream = [];
      for (const cw of interleaved) {
        for (let bit = 7; bit >= 0; bit--) stream.push((cw >> bit) & 1);
      }

      const size = 17 + spec.v * 4;
      const base = Array.from({ length: size }, () => new Int8Array(size).fill(-1));
      const fixed = Array.from({ length: size }, () => new Uint8Array(size));

      const setFixed = (r, c, val) => {
        if (r >= 0 && r < size && c >= 0 && c < size) {
          base[r][c] = val ? 1 : 0;
          fixed[r][c] = 1;
        }
      };

      const placeFinder = (r0, c0) => {
        for (let dr = -1; dr <= 7; dr++) {
          for (let dc = -1; dc <= 7; dc++) {
            const r = r0 + dr;
            const c = c0 + dc;
            if (r < 0 || r >= size || c < 0 || c >= size) continue;
            const inOuter = dr >= 0 && dr <= 6 && dc >= 0 && dc <= 6;
            const dark =
              inOuter &&
              (dr === 0 || dr === 6 || dc === 0 || dc === 6 || (dr >= 2 && dr <= 4 && dc >= 2 && dc <= 4));
            setFixed(r, c, dark ? 1 : 0);
          }
        }
      };

      placeFinder(0, 0);
      placeFinder(0, size - 7);
      placeFinder(size - 7, 0);

      for (const r of spec.align) {
        for (const c of spec.align) {
          if (fixed[r][c]) continue;
          for (let dr = -2; dr <= 2; dr++) {
            for (let dc = -2; dc <= 2; dc++) {
              const dark = Math.abs(dr) === 2 || Math.abs(dc) === 2 || (dr === 0 && dc === 0);
              setFixed(r + dr, c + dc, dark ? 1 : 0);
            }
          }
        }
      }

      for (let i = 8; i < size - 8; i++) {
        if (!fixed[6][i]) setFixed(6, i, i % 2 === 0 ? 1 : 0);
        if (!fixed[i][6]) setFixed(i, 6, i % 2 === 0 ? 1 : 0);
      }

      setFixed(4 * spec.v + 9, 8, 1);

      // Reserve format info cells
      for (let i = 0; i < 9; i++) {
        if (i !== 6) {
          fixed[8][i] = 1;
          fixed[i][8] = 1;
        }
      }
      for (let i = 0; i < 8; i++) {
        fixed[8][size - 1 - i] = 1;
        fixed[size - 1 - i][8] = 1;
      }

      // Place stream bits in zigzag
      let bitIdx = 0;
      let up = true;
      for (let col = size - 1; col > 0; col -= 2) {
        if (col === 6) col--;
        for (let step = 0; step < size; step++) {
          const r = up ? size - 1 - step : step;
          for (let dx = 0; dx < 2; dx++) {
            const c = col - dx;
            if (!fixed[r][c]) {
              base[r][c] = bitIdx < stream.length ? stream[bitIdx++] : 0;
            }
          }
        }
        up = !up;
      }

      const maskFns = [
        (r, c) => (r + c) % 2 === 0,
        (r) => r % 2 === 0,
        (_, c) => c % 3 === 0,
        (r, c) => (r + c) % 3 === 0,
        (r, c) => (Math.floor(r / 2) + Math.floor(c / 3)) % 2 === 0,
        (r, c) => ((r * c) % 2) + ((r * c) % 3) === 0,
        (r, c) => (((r * c) % 2) + ((r * c) % 3)) % 2 === 0,
        (r, c) => (((r + c) % 2) + ((r * c) % 3)) % 2 === 0
      ];

      function buildMasked(mask) {
        const m = base.map((row) => Array.from(row));
        const fn = maskFns[mask];
        for (let r = 0; r < size; r++) {
          for (let c = 0; c < size; c++) {
            if (!fixed[r][c] && fn(r, c)) {
              m[r][c] ^= 1;
            }
          }
        }
        const fmt = bchFormat(mask);
        const fBit = (i) => (fmt >> i) & 1;
        // Horizontal & vertical format placement
        const hCols = [0, 1, 2, 3, 4, 5, 7, 8];
        for (let i = 0; i < 8; i++) m[8][hCols[i]] = fBit(14 - i);
        for (let i = 0; i < 7; i++) m[8][size - 7 + i] = fBit(6 - i);
        const vRows = [0, 1, 2, 3, 4, 5, 7, 8];
        for (let i = 0; i < 8; i++) m[vRows[i]][8] = fBit(i);
        for (let i = 0; i < 7; i++) m[size - 1 - i][8] = fBit(14 - i);
        return m;
      }

      function penalty(m) {
        let score = 0;
        for (let r = 0; r < size; r++) {
          let run = 1;
          for (let c = 1; c < size; c++) {
            if (m[r][c] === m[r][c - 1]) run++;
            else {
              if (run >= 5) score += 3 + (run - 5);
              run = 1;
            }
          }
          if (run >= 5) score += 3 + (run - 5);
        }
        for (let c = 0; c < size; c++) {
          let run = 1;
          for (let r = 1; r < size; r++) {
            if (m[r][c] === m[r - 1][c]) run++;
            else {
              if (run >= 5) score += 3 + (run - 5);
              run = 1;
            }
          }
          if (run >= 5) score += 3 + (run - 5);
        }
        for (let r = 0; r < size - 1; r++) {
          for (let c = 0; c < size - 1; c++) {
            const v = m[r][c];
            if (v === m[r + 1][c] && v === m[r][c + 1] && v === m[r + 1][c + 1]) score += 3;
          }
        }
        return score;
      }

      let bestMask = 0;
      let bestMatrix = buildMasked(0);
      let bestScore = penalty(bestMatrix);
      for (let mask = 1; mask < 8; mask++) {
        const cand = buildMasked(mask);
        const s = penalty(cand);
        if (s < bestScore) {
          bestScore = s;
          bestMatrix = cand;
          bestMask = mask;
        }
      }
      return { size, matrix: bestMatrix, mask: bestMask };
    }

    function toSvg(text) {
      const encoded = encode(text);
      if (!encoded) return null;
      const { size, matrix } = encoded;
      const quiet = 2;
      const full = size + quiet * 2;
      let paths = "";
      for (let r = 0; r < size; r++) {
        for (let c = 0; c < size; c++) {
          if (matrix[r][c] === 1) {
            paths += `M${c + quiet},${r + quiet}h1v1h-1z`;
          }
        }
      }
      return `<svg viewBox="0 0 ${full} ${full}" xmlns="http://www.w3.org/2000/svg" role="img" aria-label="QR Code tautan unduhan SkripsiKu APK"><rect width="${full}" height="${full}" fill="#ffffff"/><path d="${paths}" fill="#0E2D29"/></svg>`;
    }

    return { toSvg };
  })();

  // --- Resolve Active APK URL ---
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
    try {
      return new URL(url, window.location.href).href;
    } catch {
      return url;
    }
  }

  function formatBytes(bytes) {
    if (!bytes || isNaN(bytes)) return "";
    const mb = bytes / (1024 * 1024);
    return mb >= 1 ? `${mb.toFixed(1)} MB` : `${Math.round(bytes / 1024)} KB`;
  }

  // --- DOM Refs ---
  const downloadBtn = document.getElementById("downloadApkBtn");
  const copyLinkBtn = document.getElementById("copyLinkBtn");
  const shareBtn = document.getElementById("sharePortalBtn");
  const statusBanner = document.getElementById("apkStatusBanner");
  const statusText = document.getElementById("apkStatusText");
  const sizeValue = document.getElementById("apkSizeValue");
  const directLinkText = document.getElementById("directLinkText");
  const qrContainer = document.getElementById("qrSvgContainer");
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

  function renderQr(urlForQr) {
    const abs = toAbsoluteUrl(urlForQr);
    // Keep QR URL under ~125 chars for crisp scanning; fallback to page URL if very long
    const target = abs.length <= 125 ? abs : window.location.href;
    const svg = QR.toSvg(target) || QR.toSvg(window.location.origin);
    if (svg) qrContainer.innerHTML = svg;
    qrCaption.textContent = target;
  }

  async function refreshApkState(url) {
    activeApkUrl = url;
    const absUrl = toAbsoluteUrl(url);
    downloadBtn.href = url;
    downloadBtn.setAttribute("download", cfg.defaultFileName || "SkripsiKu-v1.0.apk");
    directLinkText.textContent = absUrl;
    renderQr(url);

    statusBanner.className = "status-banner";
    statusText.textContent = "Memeriksa ketersediaan file APK...";
    sizeValue.textContent = "Mengecek...";

    if (window.location.protocol === "file:") {
      statusBanner.className = "status-banner pending";
      statusText.textContent = "Mode file lokal: host folder web/ ke server HTTPS untuk tautan publik.";
      sizeValue.textContent = "Lokal";
      return;
    }

    try {
      const res = await fetch(url, { method: "HEAD" });
      if (res.ok) {
        const len = Number(res.headers.get("Content-Length") || 0);
        const sizeLabel = len ? formatBytes(len) : "Siap";
        statusBanner.className = "status-banner ready";
        statusText.textContent = `APK resmi tersedia dan siap diunduh langsung (${sizeLabel || "verified"}).`;
        sizeValue.textContent = sizeLabel;
        return;
      }
    } catch (_) {
      // Cross-origin external link (e.g. Google Drive / GitHub Releases) might block HEAD CORS
      if (/^https?:\/\//i.test(url) && !url.startsWith(window.location.origin)) {
        statusBanner.className = "status-banner ready";
        statusText.textContent = "Tautan unduhan eksternal aktif. Ketuk tombol Unduh APK untuk memulai.";
        sizeValue.textContent = "Eksternal";
        return;
      }
    }

    const ghFallback = getGithubReleasesFallback();
    if (ghFallback && url !== ghFallback && !localStorage.getItem(STORAGE_KEY)) {
      activeApkUrl = ghFallback;
      downloadBtn.href = ghFallback;
      directLinkText.textContent = ghFallback;
      renderQr(ghFallback);
      statusBanner.className = "status-banner ready";
      statusText.textContent = "Tersambung ke GitHub Releases terbaru untuk unduhan APK.";
      sizeValue.textContent = "Release";
      return;
    }

    statusBanner.className = "status-banner pending";
    statusText.textContent =
      "File APK belum terpasang di web/downloads/. Unggah APK atau atur tautan unduhan melalui tombol Atur Link.";
    sizeValue.textContent = "Menunggu APK";
  }

  // --- Event Listeners ---
  copyLinkBtn.addEventListener("click", async () => {
    const abs = toAbsoluteUrl(activeApkUrl);
    try {
      await navigator.clipboard.writeText(abs);
      showToast("Tautan unduhan APK berhasil disalin");
    } catch {
      showToast(abs);
    }
  });

  shareBtn.addEventListener("click", async () => {
    const shareUrl = window.location.href;
    if (navigator.share) {
      try {
        await navigator.share({
          title: "Unduh SkripsiKu APK",
          text: "Unduh aplikasi SkripsiKu untuk menyusun Makalah, Jurnal Ilmiah, dan Skripsi EYD V langsung di Android.",
          url: shareUrl
        });
      } catch (_) {}
    } else {
      try {
        await navigator.clipboard.writeText(shareUrl);
        showToast("Link halaman web disalin untuk dibagikan");
      } catch {
        showToast(shareUrl);
      }
    }
  });

  openModalBtn.addEventListener("click", () => {
    customUrlInput.value = localStorage.getItem(STORAGE_KEY) || cfg.apkUrl || "";
    linkModal.classList.add("open");
  });

  closeModalBtn.addEventListener("click", () => linkModal.classList.remove("open"));
  linkModal.addEventListener("click", (e) => {
    if (e.target === linkModal) linkModal.classList.remove("open");
  });

  saveCustomUrlBtn.addEventListener("click", () => {
    const val = customUrlInput.value.trim();
    if (!val) {
      showToast("Masukkan URL APK yang valid terlebih dahulu");
      return;
    }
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

  // --- Document Blueprint Tabs ---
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

  tabBtns.forEach((btn) => {
    btn.addEventListener("click", () => selectDocTab(btn.dataset.docTab));
  });
  selectDocTab("makalah");

  // --- Mobile Dock Active Tracking & IME Hide ---
  const dockItems = document.querySelectorAll(".dock-item");
  const navLinks = document.querySelectorAll(".nav-link");
  const trackedSections = ["unduh", "instal", "fitur", "hosting"].map((id) =>
    document.getElementById(id)
  );

  function updateActiveNav() {
    const scrollY = window.scrollY + 140;
    let current = "unduh";
    for (const sec of trackedSections) {
      if (sec && sec.offsetTop <= scrollY) current = sec.id;
    }
    dockItems.forEach((el) => el.classList.toggle("active", el.getAttribute("href") === `#${current}`));
    navLinks.forEach((el) => el.classList.toggle("active", el.getAttribute("href") === `#${current}`));
  }

  window.addEventListener("scroll", updateActiveNav, { passive: true });
  updateActiveNav();

  const bottomDock = document.getElementById("bottomDock");
  if (window.visualViewport && bottomDock) {
    const baseHeight = window.visualViewport.height;
    window.visualViewport.addEventListener("resize", () => {
      const shrink = baseHeight - window.visualViewport.height > 150;
      bottomDock.classList.toggle("hidden-ime", shrink);
    });
  }

  // Register Service Worker
  if ("serviceWorker" in navigator && window.location.protocol.startsWith("http")) {
    navigator.serviceWorker.register("./sw.js").catch(() => {});
  }

  refreshApkState(activeApkUrl);
})();
