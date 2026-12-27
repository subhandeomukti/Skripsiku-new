import {
  $,
  APP_BRAND,
  db,
  collection,
  doc,
  setDoc,
  updateDoc,
  deleteDoc,
  query,
  where,
  orderBy,
  onSnapshot,
  serverTimestamp,
  escapeHtml,
  showToast,
  countWords,
  safeId,
  formatDateTime,
  getQuotaStatus,
  consumeQuotaWords,
  generateAcademicAiText
} from "./firebase-core.js";
import { createDocumentFromTemplate, insertTextIntoActiveSection } from "./studio-view.js";
import { BUILTIN_TEMPLATES } from "./academic-data.js";

function sortTemplates(list) {
  return [...list].sort((a, b) => (Number(b.popularityScore || 0) - Number(a.popularityScore || 0)));
}

function mergeTemplates(cloudList) {
  const cloudIds = new Set(cloudList.map((t) => t.id));
  const merged = [
    ...cloudList,
    ...BUILTIN_TEMPLATES.filter((t) => !cloudIds.has(t.id))
  ];
  return sortTemplates(merged);
}

const ext = {
  user: null,
  role: "MAHASISWA",
  isAdmin: false,
  isFounder: false,
  chats: [],
  activeChatId: "",
  messages: [],
  aiMode: "CHAT", // CHAT | AUTOWRITER
  templates: sortTemplates(BUILTIN_TEMPLATES),
  reports: [],
  activityLogs: [],
  maintenance: { isMaintenance: false, maintenanceMessage: "" },
  unsubs: [],
  unsubChatMsgs: null,
  prayerTimer: null,
  prayerTimings: null
};

function clearUnsubs() {
  while (ext.unsubs.length) {
    try { ext.unsubs.pop()(); } catch (_) {}
  }
  if (ext.unsubChatMsgs) {
    try { ext.unsubChatMsgs(); } catch (_) {}
    ext.unsubChatMsgs = null;
  }
}

export function subscribeExtendedModules(user, role, isAdmin, isFounder) {
  ext.user = user;
  ext.role = role;
  ext.isAdmin = isAdmin;
  ext.isFounder = isFounder;
  clearUnsubs();
  if (!user) return;

  const uid = user.uid;
  // AI chats synced with Android
  ext.unsubs.push(
    onSnapshot(
      query(collection(db, "users", uid, "ai_chats"), orderBy("updatedAt", "desc")),
      (snap) => {
        ext.chats = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
        if (!ext.activeChatId && ext.chats.length) {
          selectAiChat(ext.chats[0].id);
        } else {
          renderAiChats();
        }
      },
      () => {}
    )
  );

  // Published Library Templates (merge Cloud + Built-in Android catalog)
  renderTemplates();
  ext.unsubs.push(
    onSnapshot(
      query(collection(db, "library_templates"), where("isPublished", "==", true)),
      (snap) => {
        const cloud = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
        ext.templates = mergeTemplates(cloud);
        renderTemplates();
      },
      () => {
        ext.templates = sortTemplates(BUILTIN_TEMPLATES);
        renderTemplates();
      }
    )
  );

  // Template reports (Admin sees all, others see own)
  const repQ = isAdmin
    ? collection(db, "template_reports")
    : query(collection(db, "template_reports"), where("submittedByUid", "==", uid));
  ext.unsubs.push(
    onSnapshot(
      repQ,
      (snap) => {
        ext.reports = snap.docs
          .map((d) => ({ id: d.id, ...d.data() }))
          .sort((a, b) => (b.updatedAt?.seconds || 0) - (a.updatedAt?.seconds || 0));
        renderAdminReports();
      },
      () => {}
    )
  );

  // Maintenance config notice
  ext.unsubs.push(
    onSnapshot(doc(db, "app_config", "maintenance"), (snap) => {
      if (snap.exists()) {
        ext.maintenance = snap.data();
        const banner = $("globalMaintenanceBanner");
        if (banner) {
          banner.classList.toggle("hidden", !ext.maintenance.isMaintenance || isFounder);
          banner.textContent = `Pemeliharaan Sistem: ${ext.maintenance.maintenanceMessage || "Sebagian layanan sedang diperbarui."}`;
        }
        const chk = $("adminMaintenanceCheck");
        const msg = $("adminMaintenanceMsg");
        if (chk) chk.checked = Boolean(ext.maintenance.isMaintenance);
        if (msg && document.activeElement !== msg) msg.value = ext.maintenance.maintenanceMessage || "";
      }
    }, () => {})
  );

  // Founder-only activity logs
  if (isFounder) {
    ext.unsubs.push(
      onSnapshot(collection(db, "user_activity_logs"), (snap) => {
        ext.activityLogs = snap.docs
          .map((d) => ({ id: d.id, ...d.data() }))
          .sort((a, b) => (b.lastActiveAt?.seconds || 0) - (a.lastActiveAt?.seconds || 0));
        renderAdminActivity();
      }, () => {})
    );
  }

  renderQuotaBanner();
  updateAiModeButtons();
}

function isDosenOrAdminRole(role = ext.role, isAdmin = ext.isAdmin) {
  return Boolean(isAdmin || role === "DOSEN" || role === "ADMIN");
}

function isDosenOnlyTemplate(t) {
  return Boolean(
    t?.isDosenOnly ||
    t?.category === "RPS_DOSEN" ||
    String(t?.campusTemplate || "").toUpperCase() === "RPS_OBE_DOSEN"
  );
}

export function updateExtendedRole(role, isAdmin, isFounder) {
  ext.role = role;
  ext.isAdmin = isAdmin;
  ext.isFounder = isFounder;
  renderQuotaBanner();
  updateAiModeButtons();
  const canDosen = isDosenOrAdminRole(role, isAdmin);
  const rpsOpt = $("tplCatRpsOption");
  if (rpsOpt) {
    rpsOpt.classList.toggle("hidden", !canDosen);
    rpsOpt.disabled = !canDosen;
  }
  const catSel = $("templateCategoryFilter");
  if (!canDosen && catSel && catSel.value === "RPS_DOSEN") {
    catSel.value = "ALL";
  }
  renderTemplates();
  const founderCard = $("adminFounderSection");
  if (founderCard) founderCard.classList.toggle("hidden", !isFounder);
}

// ---------------- Deo AI ----------------
function renderQuotaBanner() {
  const el = $("aiQuotaBanner");
  if (!el || !ext.user) return;
  const q = getQuotaStatus(ext.user.uid, ext.isAdmin);
  if (q.unlimited) {
    el.textContent = `Kuota Deo AI: Tanpa Batas (Founder / Admin)`;
  } else {
    const resetLabel = q.resetAt ? q.resetAt.toLocaleTimeString("id-ID", { hour: "2-digit", minute: "2-digit" }) : "-";
    el.textContent = `Kuota AI (${ext.role}): Sisa ${q.remaining.toLocaleString("id-ID")} / ${q.limit.toLocaleString("id-ID")} kata (reset 24 jam ~${resetLabel})`;
  }
}

function updateAiModeButtons() {
  const canAuto = ext.role === "DOSEN" || ext.role === "ADMIN";
  const autoBtn = $("aiModeAutoWriterBtn");
  const chatBtn = $("aiModeChatBtn");
  const quickBar = $("aiAutoWriterQuickPrompts");
  if (autoBtn) autoBtn.classList.toggle("hidden", !canAuto);
  if (!canAuto && ext.aiMode === "AUTOWRITER") ext.aiMode = "CHAT";
  if (chatBtn) chatBtn.classList.toggle("active", ext.aiMode === "CHAT");
  if (autoBtn) autoBtn.classList.toggle("active", ext.aiMode === "AUTOWRITER");
  if (quickBar) quickBar.classList.toggle("hidden", !(canAuto && ext.aiMode === "AUTOWRITER"));
}

function selectAiChat(chatId) {
  ext.activeChatId = chatId;
  if (ext.unsubChatMsgs) {
    try { ext.unsubChatMsgs(); } catch (_) {}
    ext.unsubChatMsgs = null;
  }
  ext.messages = [];
  if (!ext.user || !chatId) {
    renderAiChats();
    renderAiMessages();
    return;
  }
  ext.unsubChatMsgs = onSnapshot(
    query(collection(db, "users", ext.user.uid, "ai_chats", chatId, "messages"), orderBy("orderIndex", "asc")),
    (snap) => {
      ext.messages = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
      renderAiMessages();
    },
    () => {}
  );
  renderAiChats();
}

function renderAiChats() {
  const list = $("aiChatHistoryList");
  if (!list) return;
  if (!ext.chats.length) {
    list.innerHTML = `<div class="item-meta">Belum ada riwayat chat. Mulai percakapan baru!</div>`;
    return;
  }
  list.innerHTML = ext.chats.map((c) => `
    <button type="button" class="sk-section-item ${c.id === ext.activeChatId ? "active" : ""}" data-sk-open-chat="${escapeHtml(c.id)}">
      <span style="min-width:0;overflow:hidden;text-overflow:ellipsis;white-space:nowrap">${escapeHtml(c.title || "Chat AI")}</span>
      <span style="font-size:0.7rem;opacity:0.75">${Number(c.messageCount || 0)}</span>
    </button>`).join("");
}

function renderAiMessages() {
  const feed = $("aiMessagesFeed");
  if (!feed) return;
  if (!ext.messages.length) {
    feed.innerHTML = `<div class="item-meta" style="margin:auto;text-align:center;max-width:360px">
      Tanyakan apa saja seputar <strong>Skripsi, Makalah, Artikel Jurnal, EYD V, sitasi DOI</strong>, atau susun bahan ajar — riwayat otomatis tersinkron ke APK Android.
    </div>`;
    return;
  }
  feed.innerHTML = ext.messages.map((m) => `
    <div class="sk-ai-bubble ${m.role === "user" ? "user" : "model"}">
      <div>${escapeHtml(m.text)}</div>
      ${m.role === "model" ? `<div style="margin-top:8px;display:flex;gap:6px;flex-wrap:wrap">
        <button type="button" class="btn-secondary" style="min-height:36px;padding:0 10px;font-size:0.74rem" data-sk-copy-ai="${escapeHtml(m.id)}">Salin</button>
        <button type="button" class="btn-accent" style="min-height:36px;padding:0 10px;font-size:0.74rem" data-sk-send-ai-editor="${escapeHtml(m.id)}">Sisip ke Editor</button>
      </div>` : ""}
    </div>`).join("");
  feed.scrollTop = feed.scrollHeight;
}

async function sendAiPrompt() {
  if (!ext.user) return;
  const input = $("aiPromptInput");
  const text = input?.value.trim() || "";
  if (!text) return;

  const q = getQuotaStatus(ext.user.uid, ext.isAdmin);
  if (!q.unlimited && q.remaining <= 0) {
    showToast("Kuota kata AI 24 jam Anda habis. Akan reset otomatis setelah 24 jam.");
    return;
  }

  input.value = "";
  const sendBtn = $("aiSendBtn");
  sendBtn.disabled = true;
  sendBtn.textContent = "Berpikir...";

  try {
    const uid = ext.user.uid;
    let chatId = ext.activeChatId;
    if (!chatId) {
      chatId = safeId("chat");
      await setDoc(doc(db, "users", uid, "ai_chats", chatId), {
        userId: uid,
        title: text.slice(0, 80) || "Percakapan Akademik",
        lastMessagePreview: text.slice(0, 120),
        messageCount: 0,
        pinnedContextLabel: ext.aiMode === "AUTOWRITER" ? "Auto-Writer Dosen" : "Deo AI",
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
      ext.activeChatId = chatId;
    }

    const baseIdx = ext.messages.length;
    await setDoc(doc(db, "users", uid, "ai_chats", chatId, "messages", safeId("msg")), {
      userId: uid,
      conversationId: chatId,
      role: "user",
      text: text.slice(0, 95000),
      attachmentSummary: "",
      sourcesJson: "[]",
      orderIndex: baseIdx,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    });

    const sysPrompt = ext.aiMode === "AUTOWRITER"
      ? `Anda adalah Deo AI Auto-Writer (${APP_BRAND}) khusus Dosen, Founder, dan Admin Institut KH. Abu Zairi Bondowoso. Susun naskah akademik/bahan ajar lengkap sesuai EYD V, tanpa ** / ### / * (namun boleh menggunakan tabel Markdown | kolom | kolom | untuk matriks/rubrik/jadwal/anggaran). Anda mendukung penuh 5 Template Wajib Institut KH. Abu Zairi: (1) Laporan Kegiatan PKM (Cover, Pengesahan LP2M, SK/Surat Selesai placeholder, Kata Pengantar, BAB I–IV), (2) Proposal Skripsi (Cover, Surat Keterangan Sempro, BAB I–III termasuk Tabel Penelitian Terdahulu 6 kolom), (3) Proposal Penelitian LP2M (A–M + Tabel Jadwal Bulan I–IV + Anggaran), (4) Proposal PKM LP2M (A–P + Jadwal Bulan I–IV + Anggaran 6 komponen + Tim Pelaksana), dan (5) Perangkat Pembelajaran & RPS Berbasis OBE khusus Dosen/Admin (Kontrak Perkuliahan CPL 1–4, Analisis Pembelajaran, Identitas RPS & Otorisasi, Matriks 16 Minggu Mg 1–16 dengan TOTAL BOBOT TEPAT 100%, Referensi APA, Rubrik CPMK 0–100, RTM PjBL). DILARANG mengarang DOI, NIDN, NUPTK, nomor SK, nama pejabat, nominal anggaran, atau data lapangan fiktif — gunakan placeholder [...] bila belum diberikan.`
      : `Anda adalah Deo AI, asisten penulisan akademik Indonesia di aplikasi ${APP_BRAND} (Skripsi, Makalah, Jurnal, Template Wajib Institut KH. Abu Zairi, EYD V, sitasi APA 7/IEEE/Chicago/Harvard). Jawab jelas, terstruktur, ramah, dan tanpa simbol Markdown (**, ###, *).`;

    const historyCtx = ext.messages.slice(-6).map((m) => `${m.role === "user" ? "Pengguna" : "Deo AI"}: ${m.text.slice(0, 600)}`).join("\n");
    const fullPrompt = historyCtx ? `${historyCtx}\nPengguna: ${text}` : text;
    const { text: aiReply } = await generateAcademicAiText(fullPrompt, sysPrompt);

    await setDoc(doc(db, "users", uid, "ai_chats", chatId, "messages", safeId("msg")), {
      userId: uid,
      conversationId: chatId,
      role: "model",
      text: aiReply.slice(0, 95000),
      attachmentSummary: "",
      sourcesJson: "[]",
      orderIndex: baseIdx + 1,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    });
    await updateDoc(doc(db, "users", uid, "ai_chats", chatId), {
      lastMessagePreview: aiReply.slice(0, 120),
      messageCount: baseIdx + 2,
      updatedAt: serverTimestamp()
    });

    consumeQuotaWords(uid, countWords(aiReply), ext.isAdmin);
    renderQuotaBanner();
    selectAiChat(chatId);
  } catch (err) {
    showToast("Gagal memanggil Deo AI: " + (err?.message || "Pastikan Firebase AI Logic aktif di Console."));
  } finally {
    sendBtn.disabled = false;
    sendBtn.textContent = "Kirim";
  }
}

// ---------------- Pustaka Template ----------------
const TEMPLATE_CAT_LABELS = {
  MAKALAH: "Makalah",
  JURNAL: "Jurnal",
  SKRIPSI: "Skripsi",
  LAPORAN_PENELITIAN: "Laporan Penelitian",
  PROPOSAL_PENELITIAN: "Proposal Penelitian",
  ARTIKEL_ILMIAH: "Artikel Ilmiah",
  RPS_DOSEN: "Template RPS (Khusus Dosen)",
  LAINNYA: "Lainnya"
};

function renderTemplates() {
  const grid = $("templatesLibraryGrid");
  if (!grid) return;
  const search = ($("templateSearchInput")?.value || "").trim().toLowerCase();
  const cat = $("templateCategoryFilter")?.value || "ALL";
  const canDosen = isDosenOrAdminRole();
  const list = ext.templates.filter((t) => {
    if (isDosenOnlyTemplate(t) && !canDosen) return false;
    if (cat !== "ALL" && t.category !== cat) return false;
    if (search && !`${t.name} ${t.institution} ${t.description} ${t.creatorOrSource || ""} ${t.sectionsSummary || ""}`.toLowerCase().includes(search)) return false;
    return true;
  });
  if (!list.length) {
    grid.innerHTML = `<div class="status-banner">Tidak ada template yang cocok dengan pencarian Anda.</div>`;
    return;
  }
  grid.innerHTML = list.map((t) => {
    const catLabel = TEMPLATE_CAT_LABELS[t.category] || t.category || t.docType;
    const marginStr = `${t.marginTopCm ?? 4}-${t.marginLeftCm ?? 3}-${t.marginRightCm ?? 3}-${t.marginBottomCm ?? 3} cm`;
    const badgeSrc = t.isBuiltin ? "Bawaan Resmi" : "Cloud";
    const mandatoryIazIds = new Set([
      "LAPORAN_PKM_IAZ",
      "PROPOSAL_SKRIPSI_IAZ",
      "PROPOSAL_PENELITIAN_IKHAS",
      "PROPOSAL_PKM_IAZ",
      "RPS_OBE_DOSEN",
      "IAZ_MAKALAH_WAJIB",
      "BAITUL_HIKMAH_IAZ"
    ]);
    const wajibBadge = mandatoryIazIds.has(String(t.campusTemplate || "").toUpperCase())
      ? `<span class="badge-pill" style="background:rgba(255,255,255,0.12);color:#E4E4E7">Wajib IAZ</span>`
      : "";
    const dosenBadge = isDosenOnlyTemplate(t)
      ? `<span class="badge-pill" style="background:rgba(255,255,255,0.16);color:#FFFFFF">Khusus Dosen</span>`
      : "";
    const previewBlock = (t.rulesSummary || t.previewLines || t.sectionsSummary)
      ? `<details style="margin-top:4px;font-size:0.8rem;color:var(--ink-muted)">
          <summary style="cursor:pointer;font-weight:700;color:#E4E4E7;min-height:36px;display:flex;align-items:center">Lihat Struktur &amp; Aturan</summary>
          ${t.sectionsSummary ? `<div style="margin:6px 0"><strong>Struktur:</strong> ${escapeHtml(t.sectionsSummary)}</div>` : ""}
          ${t.rulesSummary ? `<div style="margin:6px 0"><strong>Aturan:</strong> ${escapeHtml(t.rulesSummary)}</div>` : ""}
          ${t.previewLines ? `<pre style="margin:6px 0 0;padding:8px 10px;border-radius:10px;background:rgba(255,255,255,0.06);color:#E4E4E7;white-space:pre-wrap;font-family:'JetBrains Mono',monospace;font-size:0.74rem;line-height:1.45">${escapeHtml(t.previewLines)}</pre>` : ""}
        </details>`
      : "";
    return `
    <article class="item-card">
      <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap">
        <div style="display:flex;gap:6px;flex-wrap:wrap;align-items:center">
          <span class="badge-pill">${escapeHtml(catLabel)}</span>
          ${wajibBadge}
          ${dosenBadge}
        </div>
        <span class="item-meta">${escapeHtml(badgeSrc)} • ${escapeHtml(t.updatedLabel || "Terbaru")}</span>
      </div>
      <h4>${escapeHtml(t.name)}</h4>
      <div class="item-meta" style="font-weight:600">${escapeHtml(t.institution || "Umum / Nasional")}</div>
      <div class="item-meta">${escapeHtml(t.description || "")}</div>
      <div class="item-meta">Margin ${escapeHtml(marginStr)} • ${escapeHtml(t.fontName)} ${t.fontSizePt}pt • Spasi ${t.lineSpacing} • ${escapeHtml(t.citationStyle)}${t.citationMode === "FOOTNOTE" ? " (Footnote)" : ""} • ${t.journalColumns || 1} kolom</div>
      ${previewBlock}
      <div class="cta-row">
        <button type="button" class="btn-accent btn-sm" data-sk-use-tpl="${escapeHtml(t.id)}">Pakai Template</button>
        ${t.fileUrl ? `<a class="btn-secondary btn-sm" href="${escapeHtml(t.fileUrl)}" target="_blank" rel="noopener">Unduh File</a>` : ""}
      </div>
    </article>`;
  }).join("");
}

// ---------------- Jadwal Sholat (AlAdhan CORS API) ----------------
const PRAYER_CITIES = [
  { label: "Jakarta", lat: -6.2088, lng: 106.8456 },
  { label: "Bandung", lat: -6.9175, lng: 107.6191 },
  { label: "Yogyakarta", lat: -7.7956, lng: 110.3695 },
  { label: "Surabaya", lat: -7.2575, lng: 112.7521 },
  { label: "Semarang", lat: -6.9667, lng: 110.4167 },
  { label: "Medan", lat: 3.5952, lng: 98.6722 },
  { label: "Makassar", lat: -5.1477, lng: 119.4327 },
  { label: "Palembang", lat: -2.9761, lng: 104.7754 },
  { label: "Malang", lat: -7.9666, lng: 112.6326 },
  { label: "Aceh", lat: 5.5483, lng: 95.3238 }
];

async function loadPrayerTimes(lat, lng, cityLabel) {
  const statusEl = $("prayerStatusLabel");
  if (statusEl) statusEl.textContent = `Memuat jadwal sholat ${cityLabel}...`;
  try {
    const res = await fetch(`https://api.aladhan.com/v1/timings?latitude=${lat}&longitude=${lng}&method=20`);
    const json = await res.json();
    const timings = json?.data?.timings;
    if (!timings) throw new Error("Data jadwal tidak tersedia.");
    ext.prayerTimings = timings;
    const hijri = json?.data?.date?.hijri;
    if (statusEl) {
      statusEl.textContent = `${cityLabel} • ${hijri ? `${hijri.day} ${hijri.month?.en} ${hijri.year} H` : ""}`;
    }
    renderPrayerCards();
    if (ext.prayerTimer) clearInterval(ext.prayerTimer);
    ext.prayerTimer = setInterval(renderPrayerCards, 30000);
  } catch (err) {
    if (statusEl) statusEl.textContent = "Gagal memuat jadwal sholat. Periksa koneksi internet.";
  }
}

function renderPrayerCards() {
  const grid = $("prayerTimesGrid");
  const timings = ext.prayerTimings;
  if (!grid || !timings) return;
  const list = [
    { key: "Imsak", label: "Imsak" },
    { key: "Fajr", label: "Subuh" },
    { key: "Dhuhr", label: "Dzuhur" },
    { key: "Asr", label: "Ashar" },
    { key: "Maghrib", label: "Maghrib" },
    { key: "Isha", label: "Isya" }
  ];
  const now = new Date();
  const nowMins = now.getHours() * 60 + now.getMinutes();
  let nextKey = "Fajr";
  let nextDiff = Infinity;
  list.forEach((item) => {
    const raw = String(timings[item.key] || "00:00").slice(0, 5);
    const [h, m] = raw.split(":").map(Number);
    const diff = h * 60 + m - nowMins;
    if (diff > 0 && diff < nextDiff && item.key !== "Imsak") {
      nextDiff = diff;
      nextKey = item.key;
    }
  });
  const nextInfo = $("prayerNextLabel");
  if (nextInfo) {
    if (Number.isFinite(nextDiff)) {
      nextInfo.textContent = `Waktu berikutnya: ${list.find((x) => x.key === nextKey)?.label} dalam ${Math.floor(nextDiff / 60)} jam ${nextDiff % 60} menit`;
    } else {
      nextInfo.textContent = "Semua waktu sholat hari ini telah lewat. Besok dimulai Subuh.";
    }
  }
  grid.innerHTML = list.map((item) => {
    const raw = String(timings[item.key] || "--:--").slice(0, 5);
    const isNext = item.key === nextKey;
    return `<article class="sk-prayer-card ${isNext ? "next" : ""}">
      <div style="font-size:0.82rem;font-weight:700;opacity:${isNext ? "0.95" : "0.75"}">${item.label}${isNext ? " • Berikutnya" : ""}</div>
      <div class="sk-prayer-time">${raw}</div>
    </article>`;
  }).join("");
}

// ---------------- Admin / Founder Extras ----------------
function renderAdminActivity() {
  const grid = $("adminActivityGrid");
  if (!grid) return;
  if (!ext.activityLogs.length) {
    grid.innerHTML = `<div class="item-meta">Belum ada data aktivitas pengguna.</div>`;
    return;
  }
  grid.innerHTML = ext.activityLogs.slice(0, 40).map((u) => `
    <article class="item-card">
      <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap">
        <span class="badge-pill">${escapeHtml(u.deviceModel || "Perangkat")}</span>
        <span class="item-meta">${escapeHtml(u.appVersion || "-")}</span>
      </div>
      <h4>${escapeHtml(u.displayName || u.email || u.id)}</h4>
      <div class="item-meta mono">${escapeHtml(u.email || "-")}</div>
      <div class="item-meta">Login: ${Number(u.loginCount || 0)}x • Aktif: ${escapeHtml(formatDateTime(u.lastActiveAt))} • Kuota AI terpakai: ${Number(u.aiQuotaUsedWords || 0).toLocaleString("id-ID")} kata</div>
      <div class="cta-row">
        <button type="button" class="btn-secondary btn-sm" data-sk-reset-quota="${escapeHtml(u.id)}" data-prev-reset="${Number(u.aiQuotaResetCount || 0)}" data-uemail="${escapeHtml(u.email || "")}">Reset Kuota AI</button>
      </div>
    </article>`).join("");
}

function renderAdminReports() {
  const grid = $("adminReportsGrid");
  if (!grid) return;
  if (!ext.reports.length) {
    grid.innerHTML = `<div class="item-meta">Belum ada usulan atau laporan template.</div>`;
    return;
  }
  grid.innerHTML = ext.reports.slice(0, 30).map((r) => `
    <article class="item-card">
      <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap">
        <span class="badge-pill">${escapeHtml(r.status)} • ${escapeHtml(r.submissionType)}</span>
        <span class="item-meta">${escapeHtml(r.category || "-")}</span>
      </div>
      <h4>${escapeHtml(r.templateName || r.targetTemplateName || "Template")}</h4>
      <div class="item-meta">${escapeHtml(r.submittedByName || r.submittedByEmail)} • ${escapeHtml(r.institution || "-")}</div>
      <div style="font-size:0.84rem">${escapeHtml(r.description || r.reasonOrDetail || "")}</div>
      ${ext.isAdmin ? `<div class="cta-row">
        <button type="button" class="btn-accent btn-sm" data-sk-rep-status="DISETUJUI" data-sk-rep-id="${escapeHtml(r.id)}">Setujui</button>
        <button type="button" class="btn-secondary btn-sm" data-sk-rep-status="PERLU_REVISI" data-sk-rep-id="${escapeHtml(r.id)}">Perlu Revisi</button>
        <button type="button" class="btn-danger btn-sm" data-sk-rep-status="DITOLAK" data-sk-rep-id="${escapeHtml(r.id)}">Tolak</button>
      </div>` : ""}
    </article>`).join("");
}

export function bindExtendedEvents() {
  // AI chat actions
  $("aiNewChatBtn")?.addEventListener("click", () => {
    ext.activeChatId = "";
    ext.messages = [];
    renderAiChats();
    renderAiMessages();
    $("aiPromptInput")?.focus();
  });
  $("aiModeChatBtn")?.addEventListener("click", () => { ext.aiMode = "CHAT"; updateAiModeButtons(); });
  $("aiModeAutoWriterBtn")?.addEventListener("click", () => { ext.aiMode = "AUTOWRITER"; updateAiModeButtons(); });
  window.__SK_OPEN_AUTOWRITER_PROMPT__ = (promptText = "") => {
    if (!(ext.role === "DOSEN" || ext.role === "ADMIN")) {
      showToast("Fitur Auto-Writer Template Wajib IAZ hanya untuk Dosen dan Admin.");
      return;
    }
    ext.aiMode = "AUTOWRITER";
    updateAiModeButtons();
    window.__SK_SWITCH_TAB__?.("ai");
    const input = $("aiPromptInput");
    if (input && promptText) {
      input.value = promptText;
      input.focus();
    }
  };
  $("aiAutoWriterQuickPrompts")?.addEventListener("click", (e) => {
    const btn = e.target.closest("[data-ai-quick-prompt]");
    if (!btn) return;
    if (!(ext.role === "DOSEN" || ext.role === "ADMIN")) {
      showToast("Fitur Auto-Writer Template Wajib IAZ hanya untuk Dosen dan Admin.");
      return;
    }
    const input = $("aiPromptInput");
    if (input) {
      input.value = btn.getAttribute("data-ai-quick-prompt") || "";
      input.focus();
    }
  });
  $("aiSendBtn")?.addEventListener("click", sendAiPrompt);
  $("aiPromptInput")?.addEventListener("keydown", (e) => {
    if (e.key === "Enter" && !e.shiftKey) {
      e.preventDefault();
      sendAiPrompt();
    }
  });

  // Templates filter & report modal
  $("templateSearchInput")?.addEventListener("input", renderTemplates);
  $("templateCategoryFilter")?.addEventListener("change", renderTemplates);
  $("openTemplateReportBtn")?.addEventListener("click", () => $("templateReportModal").classList.add("open"));
  $("confirmTemplateReportBtn")?.addEventListener("click", async () => {
    if (!ext.user) return;
    const name = $("repTplNameInput").value.trim();
    const detail = $("repDetailInput").value.trim();
    if (!name || !detail) {
      showToast("Nama template dan penjelasan wajib diisi.");
      return;
    }
    try {
      await setDoc(doc(db, "template_reports", safeId("rep")), {
        submissionType: $("repTypeSelect").value === "LAPORAN_MASALAH" ? "LAPORAN_MASALAH" : "USULAN_TEMPLATE",
        targetTemplateId: "",
        targetTemplateName: "",
        templateName: name.slice(0, 180),
        institution: $("repInstInput").value.trim().slice(0, 150),
        category: $("repCatSelect").value || "SKRIPSI",
        description: detail.slice(0, 3000),
        reasonOrDetail: detail.slice(0, 3000),
        problemType: "FORMAT_TIDAK_SESUAI",
        attachmentName: "",
        attachmentUrl: "",
        attachmentStoragePath: "",
        attachmentMime: "",
        screenshotName: "",
        screenshotUrl: "",
        screenshotStoragePath: "",
        status: "MENUNGGU",
        adminNote: "",
        aiHint: "",
        publishedTemplateId: "",
        submittedByUid: ext.user.uid,
        submittedByEmail: (ext.user.email || "").toLowerCase().slice(0, 150),
        submittedByName: (ext.user.displayName || "Pengguna").slice(0, 120),
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
      $("templateReportModal").classList.remove("open");
      $("repTplNameInput").value = "";
      $("repDetailInput").value = "";
      showToast("Usulan/laporan template dikirim ke Admin!");
    } catch (err) {
      showToast("Gagal mengirim: " + (err?.message || ""));
    }
  });

  // Prayer city selector & GPS
  const citySel = $("prayerCitySelect");
  if (citySel && !citySel.options.length) {
    citySel.innerHTML = PRAYER_CITIES.map((c, i) => `<option value="${i}">${c.label}</option>`).join("");
  }
  citySel?.addEventListener("change", () => {
    const c = PRAYER_CITIES[Number(citySel.value) || 0];
    if (c) loadPrayerTimes(c.lat, c.lng, c.label);
  });
  $("prayerGpsBtn")?.addEventListener("click", () => {
    if (!navigator.geolocation) {
      showToast("Browser ini tidak mendukung GPS.");
      return;
    }
    navigator.geolocation.getCurrentPosition(
      (pos) => loadPrayerTimes(pos.coords.latitude, pos.coords.longitude, "Lokasi GPS Anda"),
      () => showToast("Izin lokasi ditolak. Pilih kota secara manual.")
    );
  });
  // Load default Jakarta immediately when tab opened
  window.__SK_LOAD_PRAYER__ = () => {
    if (!ext.prayerTimings) loadPrayerTimes(PRAYER_CITIES[0].lat, PRAYER_CITIES[0].lng, PRAYER_CITIES[0].label);
  };

  // Maintenance save (Founder)
  $("saveMaintenanceBtn")?.addEventListener("click", async () => {
    if (!ext.isFounder || !ext.user) return;
    try {
      const ref = doc(db, "app_config", "maintenance");
      const payload = {
        isMaintenance: Boolean($("adminMaintenanceCheck").checked),
        maintenanceMessage: $("adminMaintenanceMsg").value.trim().slice(0, 500),
        updatedByUid: ext.user.uid,
        updatedByEmail: (ext.user.email || "").toLowerCase(),
        updatedAt: serverTimestamp()
      };
      if (ext.maintenance?.createdAt) {
        await updateDoc(ref, payload);
      } else {
        await setDoc(ref, { ...payload, createdAt: serverTimestamp() });
      }
      showToast("Pengaturan maintenance diperbarui.");
    } catch (err) {
      showToast("Gagal memperbarui maintenance: " + (err?.message || ""));
    }
  });

  // Delegated clicks
  document.addEventListener("click", async (e) => {
    const t = e.target.closest("button");
    if (!t) return;

    if (t.dataset.skOpenChat) {
      selectAiChat(t.dataset.skOpenChat);
    } else if (t.dataset.skCopyAi) {
      const m = ext.messages.find((x) => x.id === t.dataset.skCopyAi);
      if (m) {
        try { await navigator.clipboard.writeText(m.text); showToast("Jawaban AI disalin."); } catch { showToast("Gagal menyalin."); }
      }
    } else if (t.dataset.skSendAiEditor) {
      const m = ext.messages.find((x) => x.id === t.dataset.skSendAiEditor);
      if (m) {
        const ok = await insertTextIntoActiveSection(m.text);
        if (ok) window.__SK_SWITCH_TAB__?.("editor");
      }
    } else if (t.dataset.skUseTpl) {
      const tpl = ext.templates.find((x) => x.id === t.dataset.skUseTpl);
      if (tpl) {
        if (isDosenOnlyTemplate(tpl) && !isDosenOrAdminRole()) {
          showToast("Template RPS OBE hanya dapat digunakan oleh akun Dosen terverifikasi.");
          return;
        }
        createDocumentFromTemplate(tpl);
      }
    } else if (t.dataset.skResetQuota && ext.isFounder) {
      const targetUid = t.dataset.skResetQuota;
      const prevReset = Number(t.dataset.prevReset || 0);
      try {
        await updateDoc(doc(db, "user_activity_logs", targetUid), {
          aiQuotaUsedWords: 0,
          aiQuotaResetCount: prevReset + 1,
          aiQuotaResetByEmail: (ext.user.email || "").toLowerCase(),
          updatedAt: serverTimestamp()
        });
        showToast("Kuota AI pengguna berhasil direset.");
      } catch (err) {
        showToast("Gagal mereset kuota: " + (err?.message || ""));
      }
    } else if (t.dataset.skRepStatus && ext.isAdmin) {
      const note = window.prompt("Catatan Admin (opsional):", "") ?? "";
      try {
        await updateDoc(doc(db, "template_reports", t.dataset.skRepId), {
          status: t.dataset.skRepStatus,
          adminNote: note.slice(0, 1500),
          updatedAt: serverTimestamp()
        });
        showToast(`Status laporan diperbarui: ${t.dataset.skRepStatus}`);
      } catch (err) {
        showToast("Gagal memperbarui laporan: " + (err?.message || ""));
      }
    }
  });
}
