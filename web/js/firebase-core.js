import { initializeApp } from "https://www.gstatic.com/firebasejs/11.10.0/firebase-app.js";
import {
  getAuth,
  GoogleAuthProvider,
  signInWithPopup,
  signInWithRedirect,
  getRedirectResult,
  setPersistence,
  browserLocalPersistence,
  browserSessionPersistence,
  inMemoryPersistence,
  signOut,
  onAuthStateChanged
} from "https://www.gstatic.com/firebasejs/11.10.0/firebase-auth.js";
import {
  getFirestore,
  collection,
  doc,
  getDoc,
  getDocs,
  setDoc,
  updateDoc,
  deleteDoc,
  query,
  where,
  orderBy,
  limit,
  onSnapshot,
  writeBatch,
  serverTimestamp
} from "https://www.gstatic.com/firebasejs/11.10.0/firebase-firestore.js";

export const FOUNDER_EMAIL = "subhandeomukti@gmail.com";
export const APP_BRAND = (typeof window !== "undefined" && window.__APP_BRAND) ? String(window.__APP_BRAND) : "SkripsiKu";
export const FIRESTORE_DB_ID = "ai-studio-android-skripsik-bece95be-c0e1-4bb0-8451-082563aff5e2";
export const QUOTA_LIMIT_WORDS = 10000;
export const QUOTA_WINDOW_MS = 24 * 60 * 60 * 1000;

export const firebaseConfig = {
  apiKey: "AIzaSyDuTZcIawzr9CzsHHTYER61T212xIsxFto",
  authDomain: "gen-lang-client-0014780412.firebaseapp.com",
  projectId: "gen-lang-client-0014780412",
  storageBucket: "gen-lang-client-0014780412.firebasestorage.app",
  messagingSenderId: "791594979252",
  appId: "1:791594979252:web:skripsikuweb001"
};

export const app = initializeApp(firebaseConfig);
export const auth = getAuth(app);
export const db = getFirestore(app, FIRESTORE_DB_ID);
export const googleProvider = new GoogleAuthProvider();
googleProvider.setCustomParameters({ prompt: "select_account" });

export const authPersistenceReady = setPersistence(auth, browserLocalPersistence)
  .catch(() => setPersistence(auth, browserSessionPersistence))
  .catch(() => setPersistence(auth, inMemoryPersistence))
  .catch(() => {});

export {
  signInWithPopup,
  signInWithRedirect,
  getRedirectResult,
  signOut,
  onAuthStateChanged,
  collection,
  doc,
  getDoc,
  getDocs,
  setDoc,
  updateDoc,
  deleteDoc,
  query,
  where,
  orderBy,
  limit,
  onSnapshot,
  writeBatch,
  serverTimestamp
};

// ---------------- DOM & Text Utilities ----------------
export const $ = (id) => document.getElementById(id);

export function showToast(msg) {
  const el = $("toast");
  if (!el) return;
  el.textContent = msg;
  el.classList.add("show");
  clearTimeout(window.__skToastTimer);
  window.__skToastTimer = setTimeout(() => el.classList.remove("show"), 3600);
}

export function escapeHtml(str) {
  return String(str ?? "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

export function xmlEsc(str) {
  return String(str ?? "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&apos;");
}

export function stripMarkdown(text) {
  return String(text ?? "")
    .replace(/^#{1,6}\s*/gm, "")
    .replace(/\*\*/g, "")
    .replace(/__/g, "")
    .replace(/```/g, "")
    .replace(/^\s*\*\s+/gm, "- ")
    .trim();
}

export function countWords(text) {
  const clean = String(text ?? "").trim();
  if (!clean) return 0;
  return clean.split(/\s+/).filter(Boolean).length;
}

export function safeId(prefix = "id") {
  const rand = Math.random().toString(36).slice(2, 8);
  return `${prefix}_${Date.now()}_${rand}`.replace(/[^a-zA-Z0-9_-]/g, "_").slice(0, 120);
}

export function formatDateTime(ts) {
  if (!ts) return "-";
  const d = ts.toDate ? ts.toDate() : ts instanceof Date ? ts : new Date(ts);
  if (isNaN(d.getTime())) return "-";
  return d.toLocaleString("id-ID", { dateStyle: "medium", timeStyle: "short" });
}

export function isInAppBrowser() {
  const ua = navigator.userAgent || "";
  return /FBAN|FBAV|Instagram|Line\/|TikTok|BytedanceWebview|musical_ly|MicroMessenger|WhatsApp|Snapchat|Twitter/i.test(ua);
}

export function formatAuthError(err) {
  const code = err?.code || "";
  if (code === "auth/unauthorized-domain") {
    return `Domain "${window.location.hostname}" belum diizinkan untuk Login Google. Tambahkan domain ini di Firebase Console → Authentication → Settings → Authorized Domains.`;
  }
  if (code === "auth/operation-not-allowed") {
    return "Provider Login Google belum diaktifkan di Firebase Console → Authentication → Sign-in method.";
  }
  if (code === "auth/popup-blocked") {
    return "Jendela login diblokir oleh browser. Izinkan pop-up untuk situs ini atau tekan Alternatif Login Redirect.";
  }
  if (code === "auth/popup-closed-by-user") {
    return "Jendela login Google ditutup sebelum selesai. Silakan coba lagi.";
  }
  if (code === "auth/network-request-failed") {
    return "Koneksi ke layanan login Google gagal. Periksa internet atau nonaktifkan pemblokir pelacak sementara.";
  }
  if (code === "auth/web-storage-unsupported") {
    return "Penyimpanan browser diblokir (mis. Mode Privat Safari). Matikan Mode Privat atau izinkan cookie untuk login.";
  }
  return "Login Google gagal: " + (err?.message || code || "Terjadi kesalahan.");
}

// ---------------- Stored ZIP Builder (PPTX & DOCX) ----------------
const CRC_TABLE = (() => {
  const table = new Uint32Array(256);
  for (let n = 0; n < 256; n++) {
    let c = n;
    for (let k = 0; k < 8; k++) {
      c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1;
    }
    table[n] = c >>> 0;
  }
  return table;
})();

function crc32(bytes) {
  let c = 0xffffffff;
  for (let i = 0; i < bytes.length; i++) {
    c = CRC_TABLE[(c ^ bytes[i]) & 0xff] ^ (c >>> 8);
  }
  return (c ^ 0xffffffff) >>> 0;
}

export function buildStoredZip(entries, mimeType = "application/zip") {
  const enc = new TextEncoder();
  const localParts = [];
  const centralParts = [];
  let offset = 0;

  entries.forEach(({ name, content }) => {
    const nameBytes = enc.encode(name);
    const dataBytes = typeof content === "string" ? enc.encode(content) : content;
    const sum = crc32(dataBytes);

    const local = new Uint8Array(30 + nameBytes.length + dataBytes.length);
    const lv = new DataView(local.buffer);
    lv.setUint32(0, 0x04034b50, true);
    lv.setUint16(4, 20, true);
    lv.setUint16(8, 0, true);
    lv.setUint16(10, 0, true);
    lv.setUint16(12, 0, true);
    lv.setUint32(14, sum, true);
    lv.setUint32(18, dataBytes.length, true);
    lv.setUint32(22, dataBytes.length, true);
    lv.setUint16(26, nameBytes.length, true);
    lv.setUint16(28, 0, true);
    local.set(nameBytes, 30);
    local.set(dataBytes, 30 + nameBytes.length);
    localParts.push(local);

    const central = new Uint8Array(46 + nameBytes.length);
    const cv = new DataView(central.buffer);
    cv.setUint32(0, 0x02014b50, true);
    cv.setUint16(4, 20, true);
    cv.setUint16(6, 20, true);
    cv.setUint16(10, 0, true);
    cv.setUint16(12, 0, true);
    cv.setUint32(16, sum, true);
    cv.setUint32(20, dataBytes.length, true);
    cv.setUint32(24, dataBytes.length, true);
    cv.setUint16(28, nameBytes.length, true);
    cv.setUint16(30, 0, true);
    cv.setUint16(32, 0, true);
    cv.setUint32(42, offset, true);
    central.set(nameBytes, 46);
    centralParts.push(central);

    offset += local.length;
  });

  const centralSize = centralParts.reduce((acc, p) => acc + p.length, 0);
  const eocd = new Uint8Array(22);
  const ev = new DataView(eocd.buffer);
  ev.setUint32(0, 0x06054b50, true);
  ev.setUint16(8, entries.length, true);
  ev.setUint16(10, entries.length, true);
  ev.setUint32(12, centralSize, true);
  ev.setUint32(16, offset, true);

  return new Blob([...localParts, ...centralParts, eocd], { type: mimeType });
}

export function downloadBlob(blob, fileName) {
  const url = URL.createObjectURL(blob);
  try {
    const a = document.createElement("a");
    a.href = url;
    a.download = fileName;
    a.rel = "noopener";
    document.body.appendChild(a);
    a.click();
    a.remove();
    // Keep URL alive 60s for iOS Safari's download confirmation dialog.
    setTimeout(() => URL.revokeObjectURL(url), 60000);
    showToast(`Mengunduh ${fileName}`);
  } catch {
    window.open(url, "_blank", "noopener");
    setTimeout(() => URL.revokeObjectURL(url), 60000);
  }
}

// ---------------- Word Quota Manager (10.000 words / 24h) ----------------
export function getQuotaStatus(uid, isUnlimited = false) {
  if (isUnlimited) {
    return { used: 0, remaining: Infinity, limit: Infinity, resetAt: null, unlimited: true };
  }
  const key = `sk_ai_quota_${uid || "anon"}`;
  const now = Date.now();
  let rec = { used: 0, windowStart: now };
  try {
    const raw = JSON.parse(localStorage.getItem(key) || "null");
    if (raw && typeof raw.windowStart === "number" && now - raw.windowStart < QUOTA_WINDOW_MS) {
      rec = { used: Math.max(0, Number(raw.used || 0)), windowStart: raw.windowStart };
    }
  } catch (_) {}
  const remaining = Math.max(0, QUOTA_LIMIT_WORDS - rec.used);
  return {
    used: rec.used,
    remaining,
    limit: QUOTA_LIMIT_WORDS,
    resetAt: new Date(rec.windowStart + QUOTA_WINDOW_MS),
    unlimited: false
  };
}

export function consumeQuotaWords(uid, words, isUnlimited = false) {
  if (isUnlimited || words <= 0) return getQuotaStatus(uid, isUnlimited);
  const key = `sk_ai_quota_${uid || "anon"}`;
  const now = Date.now();
  let rec = { used: 0, windowStart: now };
  try {
    const raw = JSON.parse(localStorage.getItem(key) || "null");
    if (raw && typeof raw.windowStart === "number" && now - raw.windowStart < QUOTA_WINDOW_MS) {
      rec = { used: Math.max(0, Number(raw.used || 0)), windowStart: raw.windowStart };
    }
  } catch (_) {}
  rec.used += Math.max(0, Math.round(words));
  try { localStorage.setItem(key, JSON.stringify(rec)); } catch (_) {}
  return getQuotaStatus(uid, false);
}

// ---------------- Firebase AI Logic (Web Gemini SDK) ----------------
let cachedAiMod = null;
async function loadAiModule() {
  if (cachedAiMod) return cachedAiMod;
  cachedAiMod = await import("https://www.gstatic.com/firebasejs/11.10.0/firebase-ai.js");
  return cachedAiMod;
}

const AI_MODELS = [
  "gemini-4-hydrogen",
  "gemini-3.5-flash-lite",
  "gemini-3.8-flash",
  "gemini-2.5-flash"
];

export async function generateAcademicAiText(prompt, systemInstruction = "") {
  const aiMod = await loadAiModule();
  const { getAI, getGenerativeModel, GoogleAIBackend } = aiMod;
  const ai = getAI(app, { backend: new GoogleAIBackend() });

  let lastErr = null;
  for (const modelName of AI_MODELS) {
    try {
      const cfg = { model: modelName };
      if (systemInstruction) cfg.systemInstruction = systemInstruction;
      const model = getGenerativeModel(ai, cfg);
      const res = await model.generateContent(prompt);
      const text = res?.response?.text?.() || "";
      if (text.trim()) {
        return { text: stripMarkdown(text), model: modelName };
      }
    } catch (err) {
      lastErr = err;
      const msg = String(err?.message || "").toLowerCase();
      // If AI Logic API itself is disabled / unauthorized, fail fast with a helpful message.
      if (
        msg.includes("firebaseai") ||
        msg.includes("api has not been used") ||
        msg.includes("app check") ||
        msg.includes("permission") ||
        msg.includes("403")
      ) {
        break;
      }
    }
  }
  throw lastErr || new Error("Tidak ada respons dari model Gemini.");
}

// ---------------- Activity Logger (Synced with Admin Panel) ----------------
export async function recordUserWebLogin(user) {
  if (!user) return;
  try {
    const ref = doc(db, "user_activity_logs", user.uid);
    const snap = await getDoc(ref);
    const email = (user.email || "").toLowerCase();
    const displayName = (user.displayName || email.split("@")[0] || "Pengguna").slice(0, 120);
    const ua = navigator.userAgent || "Web Browser";
    const deviceLabel = /iPhone|iPad|iPod/i.test(ua)
      ? "iOS Safari Web"
      : /Mac/i.test(ua)
        ? "macOS Web"
        : /Windows/i.test(ua)
          ? "Windows Web"
          : /Android/i.test(ua)
            ? "Android Web"
            : "Linux/Desktop Web";

    if (snap.exists()) {
      const prev = snap.data() || {};
      await updateDoc(ref, {
        email,
        displayName,
        deviceModel: deviceLabel,
        appVersion: "Web-1.0",
        loginCount: Math.max(1, Number(prev.loginCount || 0) + 1),
        lastLoginAt: serverTimestamp(),
        lastActiveAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
    } else {
      await setDoc(ref, {
        userId: user.uid,
        email,
        displayName,
        deviceModel: deviceLabel,
        appVersion: "Web-1.0",
        loginCount: 1,
        totalUsageSeconds: 0,
        lastSessionSeconds: 0,
        aiQuotaUsedWords: 0,
        aiQuotaResetCount: 0,
        aiQuotaResetByEmail: "",
        firstLoginAt: serverTimestamp(),
        lastLoginAt: serverTimestamp(),
        lastActiveAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
    }
  } catch (_) {
    // Non-blocking best-effort activity logging.
  }
}
