import { initializeApp } from "https://www.gstatic.com/firebasejs/11.4.0/firebase-app.js";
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
} from "https://www.gstatic.com/firebasejs/11.4.0/firebase-auth.js";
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
} from "https://www.gstatic.com/firebasejs/11.4.0/firebase-firestore.js";

const FOUNDER_EMAIL = "subhandeomukti@gmail.com";
const FIRESTORE_DB_ID = "ai-studio-android-skripsik-bece95be-c0e1-4bb0-8451-082563aff5e2";

const firebaseConfig = {
  apiKey: "AIzaSyDuTZcIawzr9CzsHHTYER61T212xIsxFto",
  authDomain: "gen-lang-client-0014780412.firebaseapp.com",
  projectId: "gen-lang-client-0014780412",
  storageBucket: "gen-lang-client-0014780412.firebasestorage.app",
  messagingSenderId: "791594979252",
  appId: "1:791594979252:web:skripsikuweb001"
};

const app = initializeApp(firebaseConfig);
const auth = getAuth(app);
const db = getFirestore(app, FIRESTORE_DB_ID);
const googleProvider = new GoogleAuthProvider();
googleProvider.setCustomParameters({ prompt: "select_account" });

// Ensure Auth works on iOS Safari Private Mode & strict laptop storage partitioning.
const authPersistenceReady = setPersistence(auth, browserLocalPersistence)
  .catch(() => setPersistence(auth, browserSessionPersistence))
  .catch(() => setPersistence(auth, inMemoryPersistence))
  .catch(() => {});

const state = {
  user: null,
  role: "MAHASISWA", // MAHASISWA | DOSEN | ADMIN
  isAdmin: false,
  isLecturer: false,
  myTeachingDecks: [],
  publishedDecks: [],
  studentDecks: [],
  rooms: [],
  guidanceList: [],
  lecturerRoles: [],
  activeRoomId: "",
  activeRoom: null,
  participants: [],
  messages: [],
  slideComments: [],
  localStream: null,
  audioCtx: null,
  analyserTimer: null,
  cameraOn: false,
  micOn: false,
  handRaised: false,
  audioOnlyMode: false,
  editingDeckMode: "TEACHING", // TEACHING | STUDENT
  editingDeckId: ""
};

let unsubsRole = [];
let unsubsHub = [];
let unsubsRoom = [];

// ---------------- Helpers ----------------
const $ = (id) => document.getElementById(id);

function showToast(msg) {
  const el = $("toast");
  if (!el) return;
  el.textContent = msg;
  el.classList.add("show");
  clearTimeout(window.__skToastTimer);
  window.__skToastTimer = setTimeout(() => el.classList.remove("show"), 3600);
}

function showAuthNotice(msg, isError = false) {
  const el = $("authNoticeBanner");
  if (!el) return;
  if (!msg) {
    el.classList.add("hidden");
    el.textContent = "";
    return;
  }
  el.className = isError ? "status-banner error" : "status-banner info";
  el.textContent = msg;
}

function showHubError(msg) {
  const el = $("hubErrorBanner");
  if (!el) return;
  if (!msg) {
    el.classList.add("hidden");
    el.textContent = "";
    return;
  }
  el.classList.remove("hidden");
  el.textContent = msg;
}

function isInAppBrowser() {
  const ua = navigator.userAgent || "";
  return /FBAN|FBAV|Instagram|Line\/|TikTok|BytedanceWebview|musical_ly|MicroMessenger|WhatsApp|Snapchat|Twitter/i.test(ua);
}

function formatAuthError(err) {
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

function escapeHtml(str) {
  return String(str ?? "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

function parseSlidesJson(jsonStr) {
  try {
    const arr = JSON.parse(jsonStr || "[]");
    if (!Array.isArray(arr)) return [];
    return arr.map((s, idx) => ({
      index: Number.isFinite(s.index) ? s.index : idx,
      layout: String(s.layout || "POIN_KONSEP"),
      title: String(s.title || `Slide ${idx + 1}`),
      bullets: Array.isArray(s.bullets) ? s.bullets.map((b) => String(b)) : [],
      speakerNotes: String(s.speakerNotes || s.notes || ""),
      quizQuestion: String(s.quizQuestion || "")
    }));
  } catch {
    return [];
  }
}

function slidesToRawText(slides) {
  return slides
    .map((s) => {
      const lines = [s.title];
      (s.bullets || []).forEach((b) => lines.push(`- ${b}`));
      if (s.quizQuestion) lines.push(`Kuis: ${s.quizQuestion}`);
      if (s.speakerNotes) lines.push(`Catatan: ${s.speakerNotes}`);
      return lines.join("\n");
    })
    .join("\n---\n");
}

function rawTextToSlides(raw, defaultStyle = "CAMPURAN") {
  const blocks = String(raw || "")
    .split(/\n-{3,}\n/)
    .map((b) => b.trim())
    .filter(Boolean);
  if (!blocks.length) {
    return [{
      index: 0,
      layout: defaultStyle,
      title: "Slide Pembuka",
      bullets: ["Materi disusun di SkripsiKu Web"],
      speakerNotes: "",
      quizQuestion: ""
    }];
  }
  return blocks.slice(0, 60).map((block, idx) => {
    const lines = block.split("\n").map((l) => l.trim()).filter(Boolean);
    const title = (lines[0] || `Slide ${idx + 1}`).replace(/^#+\s*/, "").slice(0, 140);
    const bullets = [];
    let notes = "";
    let quiz = "";
    for (let i = 1; i < lines.length; i++) {
      const line = lines[i];
      if (/^catatan\s*:/i.test(line)) {
        notes = line.replace(/^catatan\s*:/i, "").trim();
      } else if (/^kuis\s*:/i.test(line)) {
        quiz = line.replace(/^kuis\s*:/i, "").trim();
      } else {
        bullets.push(line.replace(/^[-*•]\s*/, "").slice(0, 220));
      }
    }
    return {
      index: idx,
      layout: defaultStyle,
      title,
      bullets: bullets.slice(0, 8),
      speakerNotes: notes.slice(0, 600),
      quizQuestion: quiz.slice(0, 250)
    };
  });
}

function generateRoomCode() {
  const chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
  let out = "SK-";
  for (let i = 0; i < 5; i++) {
    out += chars[Math.floor(Math.random() * chars.length)];
  }
  return out;
}

function openModal(id) {
  const el = $(id);
  if (el) el.classList.add("open");
}
function closeModal(id) {
  const el = $(id);
  if (el) el.classList.remove("open");
}

// ---------------- Pure-JS Stored-ZIP PPTX Exporter ----------------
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

function buildStoredZip(entries) {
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

  return new Blob([...localParts, ...centralParts, eocd], {
    type: "application/vnd.openxmlformats-officedocument.presentationml.presentation"
  });
}

function xmlEsc(str) {
  return String(str ?? "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&apos;");
}

function buildSlideXml(slide, idx) {
  const bullets = [...(slide.bullets || [])];
  if (slide.quizQuestion) bullets.push(`Kuis: ${slide.quizQuestion}`);
  if (slide.speakerNotes) bullets.push(`Catatan: ${slide.speakerNotes}`);
  if (!bullets.length) bullets.push("SkripsiKu Bahan Ajar");

  const bulletParas = bullets
    .map(
      (b) =>
        `<a:p><a:r><a:rPr lang="id-ID" sz="1800"/><a:t>• ${xmlEsc(b)}</a:t></a:r></a:p>`
    )
    .join("");

  return `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:sld xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main">
  <p:cSld>
    <p:spTree>
      <p:nvGrpSpPr><p:cNvPr id="1" name=""/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr>
      <p:grpSpPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="0" cy="0"/><a:chOff x="0" y="0"/><a:chExt cx="0" cy="0"/></a:xfrm></p:grpSpPr>
      <p:sp>
        <p:nvSpPr><p:cNvPr id="2" name="Title ${idx + 1}"/><p:cNvSpPr><a:spLocks noGrp="1"/></p:cNvSpPr><p:nvPr><p:ph type="title"/></p:nvPr></p:nvSpPr>
        <p:spPr><a:xfrm><a:off x="685800" y="457200"/><a:ext cx="10820400" cy="1143000"/></a:xfrm></p:spPr>
        <p:txBody><a:bodyPr/><a:lstStyle/><a:p><a:r><a:rPr lang="id-ID" sz="2800" b="1"/><a:t>${xmlEsc(slide.title)}</a:t></a:r></a:p></p:txBody>
      </p:sp>
      <p:sp>
        <p:nvSpPr><p:cNvPr id="3" name="Body ${idx + 1}"/><p:cNvSpPr><a:spLocks noGrp="1"/></p:cNvSpPr><p:nvPr><p:ph idx="1"/></p:nvPr></p:nvSpPr>
        <p:spPr><a:xfrm><a:off x="685800" y="1752600"/><a:ext cx="10820400" cy="4572000"/></a:xfrm></p:spPr>
        <p:txBody><a:bodyPr wrap="square"/>${bulletParas}</p:txBody>
      </p:sp>
    </p:spTree>
  </p:cSld>
</p:sld>`;
}

function exportDeckToPptx(title, slides) {
  const safeSlides = slides.length
    ? slides
    : [{ index: 0, title: title || "SkripsiKu", bullets: ["Tidak ada isi slide"], speakerNotes: "" }];

  const slideOverrides = safeSlides
    .map(
      (_, i) =>
        `<Override PartName="/ppt/slides/slide${i + 1}.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.slide+xml"/>`
    )
    .join("");

  const slideRels = safeSlides
    .map(
      (_, i) =>
        `<Relationship Id="rId${i + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slide" Target="slides/slide${i + 1}.xml"/>`
    )
    .join("");

  const sldIdLst = safeSlides
    .map((_, i) => `<p:sldId id="${256 + i}" r:id="rId${i + 1}"/>`)
    .join("");

  const entries = [
    {
      name: "[Content_Types].xml",
      content: `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/ppt/presentation.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.presentation.main+xml"/>
  ${slideOverrides}
</Types>`
    },
    {
      name: "_rels/.rels",
      content: `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="ppt/presentation.xml"/>
</Relationships>`
    },
    {
      name: "ppt/presentation.xml",
      content: `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:presentation xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main">
  <p:sldIdLst>${sldIdLst}</p:sldIdLst>
  <p:sldSz cx="12192000" cy="6858000"/>
  <p:notesSz cx="6858000" cy="9144000"/>
</p:presentation>`
    },
    {
      name: "ppt/_rels/presentation.xml.rels",
      content: `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">${slideRels}</Relationships>`
    }
  ];

  safeSlides.forEach((s, i) => {
    entries.push({
      name: `ppt/slides/slide${i + 1}.xml`,
      content: buildSlideXml(s, i)
    });
  });

  const blob = buildStoredZip(entries);
  const url = URL.createObjectURL(blob);
  const safeName = (title || "SkripsiKu_Slide").replace(/[^a-zA-Z0-9_\-]+/g, "_").slice(0, 60);
  try {
    const a = document.createElement("a");
    a.href = url;
    a.download = `${safeName}.pptx`;
    a.rel = "noopener";
    document.body.appendChild(a);
    a.click();
    a.remove();
    // Keep Blob URL alive longer for iOS Safari's download confirmation dialog.
    setTimeout(() => URL.revokeObjectURL(url), 60000);
    showToast(`Mengunduh ${safeName}.pptx`);
  } catch {
    window.open(url, "_blank", "noopener");
    setTimeout(() => URL.revokeObjectURL(url), 60000);
  }
}

function exportDeckToPdfPrint(title, slides) {
  const container = $("printDeckContainer");
  const safeSlides = slides.length
    ? slides
    : [{ index: 0, title: title || "SkripsiKu", bullets: ["Kosong"], speakerNotes: "" }];
  container.innerHTML = safeSlides
    .map(
      (s, i) => `
      <div class="print-slide-page">
        <div style="font-size:12px;color:#3A5A54;margin-bottom:6px">${escapeHtml(title)} • Slide ${i + 1}/${safeSlides.length} (${escapeHtml(s.layout)})</div>
        <h2 style="margin:0 0 12px">${escapeHtml(s.title)}</h2>
        <ul>${(s.bullets || []).map((b) => `<li style="margin-bottom:6px">${escapeHtml(b)}</li>`).join("")}</ul>
        ${s.quizQuestion ? `<p><strong>Kuis:</strong> ${escapeHtml(s.quizQuestion)}</p>` : ""}
        ${s.speakerNotes ? `<p style="color:#555;font-size:13px"><em>Catatan: ${escapeHtml(s.speakerNotes)}</em></p>` : ""}
      </div>`
    )
    .join("");
  // Small delay lets iOS Safari flush print layout before opening Save-as-PDF sheet.
  setTimeout(() => window.print(), 100);
}

// ---------------- Role & Auth ----------------
function isLecturerOrAdmin() {
  return state.role === "ADMIN" || state.role === "DOSEN";
}

function clearSubs(arr) {
  while (arr.length) {
    try { arr.pop()(); } catch (_) {}
  }
}

function updateRoleUI() {
  const badge = $("roleBadge");
  const createBtn = $("quickCreateRoomBtn");
  const dosenDeckSection = $("dosenDeckSection");
  const rbacTabBtn = $("rbacAdminTabBtn");
  const guidanceTitle = $("guidanceSectionTitle");

  badge.classList.remove("hidden", "admin", "dosen", "mahasiswa");
  if (state.role === "ADMIN") {
    badge.classList.add("admin");
    badge.textContent = "ADMIN / FOUNDER";
  } else if (state.role === "DOSEN") {
    badge.classList.add("dosen");
    badge.textContent = "DOSEN TERVERIFIKASI";
  } else {
    badge.classList.add("mahasiswa");
    badge.textContent = "MAHASISWA";
  }

  createBtn.classList.toggle("hidden", !isLecturerOrAdmin());
  dosenDeckSection.classList.toggle("hidden", !isLecturerOrAdmin());
  rbacTabBtn.classList.toggle("hidden", !state.isAdmin);
  guidanceTitle.textContent = isLecturerOrAdmin()
    ? "Antrean Bimbingan & ACC Masuk (Tinjauan Dosen)"
    : "Antrean Bimbingan & ACC Saya";

  const name = state.user?.displayName || state.user?.email || "Pengguna";
  $("hubWelcomeBadge").textContent = state.role === "ADMIN"
    ? "Beranda Pengelola & Dosen"
    : state.role === "DOSEN"
      ? "Beranda Dosen Terverifikasi"
      : "Beranda Mahasiswa";
  $("hubGreetingTitle").textContent = `Halo, ${name}`;
  $("hubGreetingSub").textContent = isLecturerOrAdmin()
    ? "Susun PPT bahan ajar Pertemuan 1–16, kelola kelas live, kamera/mic, dan ACC bimbingan mahasiswa."
    : "Gabung kelas kuliah via kode, ubah naskah ke slide Sempro/Sidang, ajukan bimbingan, dan ikut diskusi real-time.";

  if (!state.isAdmin && !$("tabPanelRbac").classList.contains("hidden")) {
    selectHubTab("ruang");
  }
}

function subscribeRoleForUser(user) {
  clearSubs(unsubsRole);
  const email = (user.email || "").trim().toLowerCase();
  const isFounder = email === FOUNDER_EMAIL;
  state.isAdmin = isFounder;
  state.isLecturer = false;

  const recomputeRole = () => {
    const prev = state.role;
    state.role = state.isAdmin ? "ADMIN" : state.isLecturer ? "DOSEN" : "MAHASISWA";
    updateRoleUI();
    if (prev !== state.role) {
      if (state.role === "MAHASISWA" && prev === "DOSEN") {
        showToast("Status Dosen Anda dicabut oleh Admin — antarmuka otomatis diturunkan ke Mahasiswa.");
      }
      subscribeHubStreams();
    }
  };

  if (email) {
    unsubsRole.push(
      onSnapshot(doc(db, "app_admins", email), (snap) => {
        state.isAdmin = isFounder || snap.exists();
        recomputeRole();
      }, () => {
        state.isAdmin = isFounder;
        recomputeRole();
      })
    );
    unsubsRole.push(
      onSnapshot(doc(db, "lecturer_roles", email), (snap) => {
        state.isLecturer = snap.exists() && snap.data()?.status === "ACTIVE";
        recomputeRole();
      }, () => {
        state.isLecturer = false;
        recomputeRole();
      })
    );
  }
  recomputeRole();
}

// ---------------- Hub Realtime Streams ----------------
function handleStreamError(label, err) {
  console.warn(`Firestore stream error (${label}):`, err);
  if (err?.code === "permission-denied") {
    showHubError(`Akses ditolak saat memuat ${label}. Pastikan akun Google Anda terverifikasi dan aturan Firestore sudah aktif.`);
  } else if (err?.code === "unavailable") {
    showHubError(`Koneksi database sedang terganggu saat memuat ${label}. Periksa jaringan internet Anda.`);
  }
}

function subscribeHubStreams() {
  clearSubs(unsubsHub);
  showHubError("");
  if (!state.user) return;
  const uid = state.user.uid;

  // Live class rooms
  unsubsHub.push(
    onSnapshot(
      query(collection(db, "class_rooms"), orderBy("updatedAt", "desc"), limit(40)),
      (snap) => {
        state.rooms = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
        renderRooms();
      },
      (err) => handleStreamError("ruang kuliah", err)
    )
  );

  // Published teaching decks
  unsubsHub.push(
    onSnapshot(
      query(collection(db, "teaching_decks"), where("isPublished", "==", true)),
      (snap) => {
        state.publishedDecks = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
        renderDecks();
      },
      (err) => handleStreamError("materi publik", err)
    )
  );

  // Teaching decks owned by Lecturer/Admin (strictly gated by role to match Firestore Rules)
  if (isLecturerOrAdmin()) {
    unsubsHub.push(
      onSnapshot(
        query(collection(db, "teaching_decks"), where("ownerUid", "==", uid)),
        (snap) => {
          state.myTeachingDecks = snap.docs
            .map((d) => ({ id: d.id, ...d.data() }))
            .sort((a, b) => (a.meetingNumber || 1) - (b.meetingNumber || 1));
          renderDecks();
        },
        (err) => handleStreamError("bank materi dosen", err)
      )
    );
  } else {
    state.myTeachingDecks = [];
  }

  // Student isolated slides
  unsubsHub.push(
    onSnapshot(
      query(collection(db, "users", uid, "student_slides"), orderBy("updatedAt", "desc")),
      (snap) => {
        state.studentDecks = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
        renderDecks();
      },
      (err) => handleStreamError("slide pribadi", err)
    )
  );

  // Guidance queue
  const gQuery = isLecturerOrAdmin()
    ? collection(db, "guidance_submissions")
    : query(collection(db, "guidance_submissions"), where("studentUid", "==", uid));
  unsubsHub.push(
    onSnapshot(
      gQuery,
      (snap) => {
        state.guidanceList = snap.docs
          .map((d) => ({ id: d.id, ...d.data() }))
          .sort((a, b) => (b.updatedAt?.seconds || 0) - (a.updatedAt?.seconds || 0));
        renderGuidance();
      },
      (err) => handleStreamError("antrean bimbingan", err)
    )
  );

  // RBAC Admin list
  if (state.isAdmin) {
    unsubsHub.push(
      onSnapshot(
        collection(db, "lecturer_roles"),
        (snap) => {
          state.lecturerRoles = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
          renderRbacList();
        },
        (err) => handleStreamError("daftar dosen RBAC", err)
      )
    );
  } else {
    state.lecturerRoles = [];
  }
}

// ---------------- Render Hub ----------------
function renderRooms() {
  const grid = $("roomsGrid");
  const empty = $("roomsEmptyBanner");
  const liveRooms = state.rooms.filter((r) => r.isLive !== false);
  empty.classList.toggle("hidden", liveRooms.length > 0);
  grid.innerHTML = liveRooms
    .map((r) => {
      const slideCount = parseSlidesJson(r.activeSlidesJson).length;
      return `
      <article class="item-card">
        <div style="display:flex;justify-content:space-between;align-items:center;gap:8px">
          <span class="badge-pill mono">${escapeHtml(r.roomCode)}</span>
          <span class="badge-pill">${r.isLocked ? "TERKUNCI" : "TERBUKA"} • ${escapeHtml(r.roomType || "KULIAH")}</span>
        </div>
        <h4>${escapeHtml(r.title)}</h4>
        <div class="item-meta">
          ${escapeHtml(r.courseName || "Kelas Akademik")} • Dosen: <strong>${escapeHtml(r.hostName)}</strong><br/>
          Materi: ${escapeHtml(r.activeDeckTitle || "Belum dipilih")} (${slideCount} slide)
        </div>
        <div class="cta-row">
          <button type="button" class="btn-primary btn-sm" data-join-room="${escapeHtml(r.id)}">Masuk Ruang Kuliah</button>
        </div>
      </article>`;
    })
    .join("");
}

function renderDecks() {
  const dosenGrid = $("dosenDecksGrid");
  const studentGrid = $("studentDecksGrid");
  const pubGrid = $("publishedDecksGrid");

  if (isLecturerOrAdmin()) {
    dosenGrid.innerHTML = state.myTeachingDecks.length
      ? state.myTeachingDecks
          .map(
            (d) => `
        <article class="item-card">
          <div style="display:flex;justify-content:space-between;align-items:center;gap:8px">
            <span class="badge-pill">Pertemuan ${Number(d.meetingNumber || 1)} • v${Number(d.version || 1)}</span>
            <span class="badge-pill">${d.isPublished ? "PUBLIK" : "DRAF"}</span>
          </div>
          <h4>${escapeHtml(d.title)}</h4>
          <div class="item-meta">${escapeHtml(d.courseName)} • ${Number(d.slideCount || 0)} slide • ${escapeHtml(d.templateStyle)}</div>
          <div class="cta-row">
            <button type="button" class="btn-accent btn-sm" data-start-deck="${escapeHtml(d.id)}">Mulai Kelas</button>
            <button type="button" class="btn-secondary btn-sm" data-edit-tdeck="${escapeHtml(d.id)}">Edit</button>
            <button type="button" class="btn-secondary btn-sm" data-pptx-tdeck="${escapeHtml(d.id)}">.PPTX</button>
            <button type="button" class="btn-secondary btn-sm" data-pdf-tdeck="${escapeHtml(d.id)}">PDF</button>
          </div>
        </article>`
          )
          .join("")
      : `<div class="status-banner">Belum ada Bank Materi Pertemuan 1–16. Klik + Susun Materi Baru.</div>`;
  }

  studentGrid.innerHTML = state.studentDecks.length
    ? state.studentDecks
        .map(
          (d) => `
      <article class="item-card">
        <span class="badge-pill">${escapeHtml(d.deckPurpose || "SEMPRO")} • Pribadi</span>
        <h4>${escapeHtml(d.title)}</h4>
        <div class="item-meta">${Number(d.slideCount || 0)} slide • Tersimpan terpisah di akun Anda</div>
        <div class="cta-row">
          <button type="button" class="btn-secondary btn-sm" data-edit-sdeck="${escapeHtml(d.id)}">Edit Slide</button>
          <button type="button" class="btn-secondary btn-sm" data-pptx-sdeck="${escapeHtml(d.id)}">.PPTX</button>
          <button type="button" class="btn-secondary btn-sm" data-pdf-sdeck="${escapeHtml(d.id)}">PDF</button>
        </div>
      </article>`
        )
        .join("")
    : `<div class="status-banner">Belum ada slide presentasi pribadi (Sempro/Sidang/Kelompok).</div>`;

  pubGrid.innerHTML = state.publishedDecks.length
    ? state.publishedDecks
        .map(
          (d) => `
      <article class="item-card">
        <span class="badge-pill">Pertemuan ${Number(d.meetingNumber || 1)} • ${escapeHtml(d.ownerName)}</span>
        <h4>${escapeHtml(d.title)}</h4>
        <div class="item-meta">${escapeHtml(d.courseName)} • ${Number(d.slideCount || 0)} slide</div>
        <div class="cta-row">
          <button type="button" class="btn-secondary btn-sm" data-pptx-pub="${escapeHtml(d.id)}">Unduh .PPTX</button>
          <button type="button" class="btn-secondary btn-sm" data-pdf-pub="${escapeHtml(d.id)}">Cetak / PDF</button>
        </div>
      </article>`
        )
        .join("")
    : `<div class="status-banner">Belum ada materi publik dari dosen.</div>`;
}

function renderGuidance() {
  const grid = $("guidanceGrid");
  if (!state.guidanceList.length) {
    grid.innerHTML = `<div class="status-banner">Belum ada antrean bimbingan tercatat.</div>`;
    return;
  }
  grid.innerHTML = state.guidanceList
    .map((g) => {
      const canReview = isLecturerOrAdmin();
      return `
      <article class="item-card">
        <div style="display:flex;justify-content:space-between;align-items:center;gap:8px">
          <span class="badge-pill">${escapeHtml(g.status || "MENUNGGU")}</span>
          <span class="item-meta">${escapeHtml(g.targetChapter || "Umum")}</span>
        </div>
        <h4>${escapeHtml(g.docTitle)}</h4>
        <div class="item-meta">Pengaju: <strong>${escapeHtml(g.studentName)}</strong> (${escapeHtml(g.studentEmail || "-")})</div>
        ${g.studentNote ? `<div style="font-size:0.86rem">Catatan mahasiswa: ${escapeHtml(g.studentNote)}</div>` : ""}
        ${g.dosenFeedback ? `<div class="status-banner ready" style="margin:0">Tanggapan Dosen (${escapeHtml(g.reviewedByName)}): ${escapeHtml(g.dosenFeedback)}</div>` : ""}
        ${
          canReview
            ? `<div class="cta-row">
                 <button type="button" class="btn-accent btn-sm" data-acc-guidance="${escapeHtml(g.id)}">ACC Naskah</button>
                 <button type="button" class="btn-secondary btn-sm" data-revise-guidance="${escapeHtml(g.id)}">Minta Revisi</button>
               </div>`
            : ""
        }
      </article>`;
    })
    .join("");
}

function renderRbacList() {
  const grid = $("rbacListGrid");
  if (!state.lecturerRoles.length) {
    grid.innerHTML = `<div class="status-banner">Belum ada dosen terverifikasi di koleksi RBAC.</div>`;
    return;
  }
  grid.innerHTML = state.lecturerRoles
    .map(
      (r) => `
    <article class="item-card">
      <div style="display:flex;justify-content:space-between;align-items:center">
        <span class="badge-pill">${escapeHtml(r.status)}</span>
        <span class="item-meta">${escapeHtml(r.institution || "-")}</span>
      </div>
      <h4>${escapeHtml(r.displayName || r.email)}</h4>
      <div class="item-meta mono">${escapeHtml(r.email)}</div>
      <div class="cta-row">
        ${
          r.status === "ACTIVE"
            ? `<button type="button" class="btn-danger btn-sm" data-quick-revoke="${escapeHtml(r.email)}">Cabut Hak Dosen</button>`
            : `<button type="button" class="btn-accent btn-sm" data-quick-grant="${escapeHtml(r.email)}">Aktifkan Lagi</button>`
        }
      </div>
    </article>`
    )
    .join("");
}

function selectHubTab(tabName) {
  document.querySelectorAll("[data-hub-tab]").forEach((btn) => {
    btn.classList.toggle("active", btn.dataset.hubTab === tabName);
  });
  $("tabPanelRuang").classList.toggle("hidden", tabName !== "ruang");
  $("tabPanelMateri").classList.toggle("hidden", tabName !== "materi");
  $("tabPanelBimbingan").classList.toggle("hidden", tabName !== "bimbingan");
  $("tabPanelRbac").classList.toggle("hidden", tabName !== "rbac");
}

// ---------------- Live Classroom & Web Media ----------------
async function stopLocalMedia() {
  if (state.analyserTimer) {
    clearInterval(state.analyserTimer);
    state.analyserTimer = null;
  }
  if (state.audioCtx) {
    try { await state.audioCtx.close(); } catch (_) {}
    state.audioCtx = null;
  }
  if (state.localStream) {
    state.localStream.getTracks().forEach((t) => t.stop());
    state.localStream = null;
  }
  state.cameraOn = false;
  state.micOn = false;
  updateMediaButtons();
}

async function syncBrowserMediaDevices(wantCamera, wantMic) {
  const effectiveCam = wantCamera && !state.audioOnlyMode;
  if (!effectiveCam && !wantMic) {
    await stopLocalMedia();
    return;
  }
  if (!navigator.mediaDevices?.getUserMedia) {
    showToast("Browser ini tidak mendukung akses kamera/mikrofon atau halaman bukan HTTPS.");
    return;
  }
  try {
    if (state.localStream) {
      state.localStream.getTracks().forEach((t) => t.stop());
      state.localStream = null;
    }
    let stream;
    let actualCam = effectiveCam;
    let actualMic = wantMic;
    try {
      stream = await navigator.mediaDevices.getUserMedia({
        video: effectiveCam ? { facingMode: "user", width: { ideal: 640 }, height: { ideal: 360 } } : false,
        audio: wantMic
      });
    } catch (firstErr) {
      // Desktop PCs without webcam: fall back cleanly to audio-only if mic was requested.
      if (effectiveCam && wantMic && (firstErr?.name === "NotFoundError" || firstErr?.name === "OverconstrainedError")) {
        stream = await navigator.mediaDevices.getUserMedia({ video: false, audio: true });
        actualCam = false;
        showToast("Webcam tidak ditemukan — mengaktifkan mikrofon saja.");
      } else {
        throw firstErr;
      }
    }
    state.localStream = stream;
    state.cameraOn = actualCam;
    state.micOn = actualMic;

    if (actualMic && stream.getAudioTracks().length > 0) {
      try {
        const AudioCtx = window.AudioContext || window.webkitAudioContext;
        if (AudioCtx) {
          const ctx = new AudioCtx();
          if (ctx.state === "suspended") {
            ctx.resume().catch(() => {});
          }
          const src = ctx.createMediaStreamSource(stream);
          const analyser = ctx.createAnalyser();
          analyser.fftSize = 256;
          src.connect(analyser);
          const data = new Uint8Array(analyser.frequencyBinCount);
          state.audioCtx = ctx;
          state.analyserTimer = setInterval(() => {
            analyser.getByteFrequencyData(data);
            let max = 0;
            for (let i = 0; i < data.length; i++) if (data[i] > max) max = data[i];
            const pct = Math.min(100, Math.round((max / 180) * 100));
            const label = $("localAudioMeterLabel");
            if (label) label.textContent = `Level suara: ${pct}%`;
            const fill = document.getElementById(`meter_${state.user?.uid}`);
            if (fill) fill.style.width = `${pct}%`;
          }, 120);
        }
      } catch (_) {}
    }
    updateMediaButtons();
    renderParticipants();
  } catch (err) {
    state.cameraOn = false;
    state.micOn = false;
    updateMediaButtons();
    const reason = err?.name === "NotFoundError"
      ? "Kamera atau mikrofon tidak ditemukan di perangkat ini."
      : err?.name === "NotReadableError"
        ? "Kamera/mikrofon sedang digunakan aplikasi lain."
        : (err?.message || "Periksa izin kamera/mikrofon di pengaturan browser.");
    showToast("Gagal mengakses kamera/mikrofon: " + reason);
  }
}

function updateMediaButtons() {
  $("toggleCameraBtn").textContent = state.cameraOn ? "Kamera: Menyala" : "Kamera: Mati";
  $("toggleMicBtn").textContent = state.micOn ? "Mic: Menyala" : "Mic: Mati";
  $("toggleHandBtn").textContent = state.handRaised ? "Turunkan Tangan" : "Angkat Tangan";
  $("toggleDataSaverBtn").textContent = state.audioOnlyMode
    ? "Hemat Data (Audio-Only): Aktif"
    : "Hemat Data (Audio-Only): Mati";
}

async function pushParticipantMediaState() {
  if (!state.activeRoomId || !state.user) return;
  try {
    await updateDoc(doc(db, "class_rooms", state.activeRoomId, "participants", state.user.uid), {
      displayName: (state.user.displayName || "Peserta").slice(0, 120),
      cameraOn: state.cameraOn && !state.audioOnlyMode,
      micOn: state.micOn,
      handRaised: state.handRaised,
      audioOnlyMode: state.audioOnlyMode,
      updatedAt: serverTimestamp()
    });
  } catch (_) {}
}

async function enterClassRoom(roomObj) {
  if (!state.user || !roomObj) return;
  if (roomObj.isLive === false) {
    showToast("Sesi kuliah ini sudah berakhir.");
    return;
  }
  const uid = state.user.uid;
  const pRef = doc(db, "class_rooms", roomObj.id, "participants", uid);
  try {
    const existing = await getDoc(pRef);
    const isHost = roomObj.hostUid === uid;
    if (!existing.exists()) {
      await setDoc(pRef, {
        userId: uid,
        roomId: roomObj.id,
        displayName: (state.user.displayName || state.user.email || "Peserta").slice(0, 120),
        email: (state.user.email || "").toLowerCase().slice(0, 150),
        role: state.role,
        cameraOn: false,
        micOn: false,
        handRaised: false,
        audioOnlyMode: Boolean(roomObj.dataSaverDefault),
        canPresent: isHost,
        isMutedByHost: false,
        isRemoved: false,
        joinedAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
    } else if (existing.data()?.isRemoved) {
      showToast("Anda dikeluarkan oleh Host dari ruang kelas ini.");
      return;
    }
  } catch (err) {
    showToast("Gagal masuk ruang (mungkin terkunci oleh Dosen): " + (err?.message || ""));
    return;
  }

  state.activeRoomId = roomObj.id;
  state.activeRoom = roomObj;
  state.audioOnlyMode = Boolean(roomObj.dataSaverDefault);
  state.handRaised = false;
  document.body.classList.add("focus-mode");
  $("hubWorkspace").classList.add("hidden");
  $("liveRoomWorkspace").classList.remove("hidden");
  updateMediaButtons();

  clearSubs(unsubsRoom);
  unsubsRoom.push(
    onSnapshot(doc(db, "class_rooms", roomObj.id), (snap) => {
      if (!snap.exists()) {
        leaveClassRoom();
        return;
      }
      state.activeRoom = { id: snap.id, ...snap.data() };
      renderLiveRoom();
    }, (err) => showToast("Gagal menyinkronkan ruang: " + (err?.message || ""))),
    onSnapshot(collection(db, "class_rooms", roomObj.id, "participants"), (snap) => {
      state.participants = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
      const me = state.participants.find((p) => p.userId === uid);
      if (me?.isRemoved) {
        showToast("Sesi Anda diakhiri oleh Host/Dosen.");
        leaveClassRoom();
        return;
      }
      if (me?.isMutedByHost && state.micOn) {
        state.micOn = false;
        syncBrowserMediaDevices(state.cameraOn, false);
        showToast("Mikrofon Anda dibisukan oleh Host.");
      }
      renderParticipants();
    }, () => {}),
    onSnapshot(
      query(collection(db, "class_rooms", roomObj.id, "messages"), orderBy("createdAt", "asc"), limit(200)),
      (snap) => {
        state.messages = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
        renderMessages();
      },
      () => {}
    ),
    onSnapshot(
      query(collection(db, "class_rooms", roomObj.id, "slide_comments"), orderBy("createdAt", "desc"), limit(100)),
      (snap) => {
        state.slideComments = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
        renderSlideComments();
      },
      () => {}
    )
  );
  renderLiveRoom();
}

async function leaveClassRoom(showHub = true) {
  clearSubs(unsubsRoom);
  await stopLocalMedia();
  state.activeRoomId = "";
  state.activeRoom = null;
  state.participants = [];
  state.messages = [];
  state.slideComments = [];
  document.body.classList.remove("focus-mode");
  $("liveRoomWorkspace").classList.add("hidden");
  if (showHub && state.user) {
    $("hubWorkspace").classList.remove("hidden");
  }
}

function canControlSlides() {
  const r = state.activeRoom;
  if (!r || !state.user) return false;
  return state.isAdmin || r.hostUid === state.user.uid || r.presenterUid === state.user.uid;
}

function isRoomHost() {
  const r = state.activeRoom;
  if (!r || !state.user) return false;
  return state.isAdmin || (r.hostUid === state.user.uid && isLecturerOrAdmin());
}

function renderLiveRoom() {
  const r = state.activeRoom;
  if (!r) return;
  const host = isRoomHost();
  const presenter = canControlSlides();
  const slides = parseSlidesJson(r.activeSlidesJson);
  const idx = Math.max(0, Math.min(Number(r.currentSlideIndex || 0), Math.max(0, slides.length - 1)));
  const slide = slides[idx];

  $("liveRoomCodePill").textContent = `KODE: ${r.roomCode}`;
  $("liveRoomLockPill").textContent = r.isLocked ? "RUANG TERKUNCI" : "TERBUKA";
  $("livePresenterPill").textContent = `Presenter: ${r.presenterName || r.hostName}`;
  $("liveRoomTitle").textContent = r.title || "Ruang Kuliah";
  $("liveRoomSubtitle").textContent = `${r.courseName || "Akademik"} • Materi: ${r.activeDeckTitle || "Belum dipilih"}`;

  $("lockRoomBtn").classList.toggle("hidden", !host);
  $("lockRoomBtn").textContent = r.isLocked ? "Buka Ruang" : "Kunci Ruang";
  $("endRoomBtn").classList.toggle("hidden", !host);
  $("switchDeckInRoomBtn").classList.toggle("hidden", !presenter);

  $("prevSlideBtn").disabled = !presenter || idx <= 0;
  $("nextSlideBtn").disabled = !presenter || idx >= slides.length - 1;
  $("presenterPermissionHint").textContent = presenter
    ? "Anda memegang kendali slide (Synced ke semua peserta)"
    : `Mengikuti slide presenter (${r.presenterName || "Dosen"})`;

  if (slide) {
    $("slideCounterBadge").textContent = `Slide ${idx + 1} / ${slides.length}`;
    $("slideTagLabel").textContent = slide.layout.replace(/_/g, " ");
    $("slideTitleView").textContent = slide.title;
    $("slideBulletsView").innerHTML = (slide.bullets || [])
      .map((b) => `<li>${escapeHtml(b)}</li>`)
      .join("");
    const notesText = [
      slide.quizQuestion ? `Kuis: ${slide.quizQuestion}` : "",
      slide.speakerNotes ? `Catatan: ${slide.speakerNotes}` : ""
    ].filter(Boolean).join(" • ");
    $("slideNotesView").classList.toggle("hidden", !notesText);
    $("slideNotesView").textContent = notesText;
    $("slideCommentHeading").textContent = `Catatan / Komentar Slide ${idx + 1}`;
  } else {
    $("slideCounterBadge").textContent = "Slide 0 / 0";
    $("slideTagLabel").textContent = "MENUNGGU MATERI";
    $("slideTitleView").textContent = "Belum ada materi slide ditayangkan.";
    $("slideBulletsView").innerHTML = "<li>Dosen atau Presenter dapat memilih deck materi di tombol Ganti Materi Slide.</li>";
    $("slideNotesView").classList.add("hidden");
  }
  renderSlideComments();
}

function renderParticipants() {
  const grid = $("participantsGrid");
  const active = state.participants.filter((p) => !p.isRemoved);
  $("participantsHeading").textContent = `Peserta Kelas (${active.length})`;
  const host = isRoomHost();
  const uid = state.user?.uid;

  grid.innerHTML = active
    .map((p) => {
      const isMe = p.userId === uid;
      const showLocalCam = isMe && state.cameraOn && state.localStream && !state.audioOnlyMode;
      return `
      <div class="participant-tile">
        <div style="display:flex;justify-content:space-between;align-items:center;gap:6px">
          <strong>${escapeHtml(p.displayName)}${isMe ? " (Anda)" : ""}</strong>
          <span>${p.handRaised ? "✋" : ""} ${p.canPresent ? "📽️" : ""}</span>
        </div>
        ${
          showLocalCam
            ? `<video id="localCamVideoEl" autoplay muted playsinline webkit-playsinline></video>`
            : `<div style="padding:14px 8px;border-radius:10px;background:rgba(11,27,24,0.6);text-align:center;color:var(--ink-light-muted)">
                 ${p.cameraOn && !state.audioOnlyMode ? "Kamera aktif di perangkat peserta" : p.audioOnlyMode ? "Mode Hemat Data (Audio)" : "Kamera mati"}
               </div>`
        }
        <div style="font-size:0.75rem;color:var(--ink-light-muted)">
          ${escapeHtml(p.role)} • ${p.isMutedByHost ? "Dibisukan Host" : p.micOn ? "Mic Aktif" : "Mic Mati"}
        </div>
        ${isMe ? `<div class="meter-bar"><div class="meter-fill" id="meter_${escapeHtml(p.userId)}"></div></div>` : ""}
        ${
          host && !isMe
            ? `<div style="display:flex;flex-wrap:wrap;gap:6px;margin-top:4px">
                 <button type="button" class="btn-ghost" style="min-height:44px;font-size:0.75rem;padding:0 10px" data-mod-mute="${escapeHtml(p.userId)}" data-muted="${p.isMutedByHost ? "1" : "0"}">${p.isMutedByHost ? "Unmute" : "Mute"}</button>
                 <button type="button" class="btn-ghost" style="min-height:44px;font-size:0.75rem;padding:0 10px" data-mod-present="${escapeHtml(p.userId)}" data-pname="${escapeHtml(p.displayName)}">Jadikan Presenter</button>
                 <button type="button" class="btn-ghost" style="min-height:44px;font-size:0.75rem;padding:0 10px" data-mod-kick="${escapeHtml(p.userId)}">Keluarkan</button>
               </div>`
            : ""
        }
      </div>`;
    })
    .join("");

  const vidEl = $("localCamVideoEl");
  if (vidEl && state.localStream) {
    if (vidEl.srcObject !== state.localStream) {
      vidEl.srcObject = state.localStream;
    }
    vidEl.play?.().catch(() => {});
  }
}

function renderMessages() {
  const feed = $("roomChatFeed");
  feed.innerHTML = state.messages.length
    ? state.messages
        .map(
          (m) => `
      <div class="chat-msg ${m.senderRole === "DOSEN" || m.senderRole === "ADMIN" ? "dosen" : ""}">
        <div class="chat-msg-head">
          <span>${escapeHtml(m.senderName)} (${escapeHtml(m.senderRole)})</span>
        </div>
        <div class="chat-msg-body">${escapeHtml(m.text)}</div>
      </div>`
        )
        .join("")
    : `<div class="item-meta">Belum ada pesan diskusi kelas.</div>`;
  feed.scrollTop = feed.scrollHeight;
}

function renderSlideComments() {
  const r = state.activeRoom;
  if (!r) return;
  const currentNum = Number(r.currentSlideIndex || 0) + 1;
  const feed = $("slideCommentsFeed");
  const filtered = state.slideComments.filter((c) => Number(c.slideNumber) === currentNum);
  const host = isRoomHost();
  feed.innerHTML = filtered.length
    ? filtered
        .map(
          (c) => `
      <div class="chat-msg">
        <div class="chat-msg-head">
          <span>${escapeHtml(c.authorName)} • Slide ${c.slideNumber}</span>
          <span>${escapeHtml(c.status)}</span>
        </div>
        <div class="chat-msg-body">${escapeHtml(c.comment)}</div>
        ${
          host
            ? `<button type="button" class="btn-secondary" style="min-height:44px;margin-top:6px;font-size:0.8rem" data-toggle-cmt="${escapeHtml(c.id)}" data-resolved="${c.status === "SELESAI" ? "1" : "0"}">
                 ${c.status === "SELESAI" ? "Buka Lagi" : "Tandai Selesai"}
               </button>`
            : ""
        }
      </div>`
        )
        .join("")
    : `<div class="item-meta">Belum ada catatan revisi pada slide ${currentNum}.</div>`;
}

// ---------------- Event Handlers ----------------
function bindEvents() {
  document.querySelectorAll("[data-close-modal]").forEach((btn) => {
    btn.addEventListener("click", () => closeModal(btn.dataset.closeModal));
  });
  document.querySelectorAll(".modal-backdrop").forEach((backdrop) => {
    backdrop.addEventListener("click", (e) => {
      if (e.target === backdrop) backdrop.classList.remove("open");
    });
  });
  document.addEventListener("keydown", (e) => {
    if (e.key === "Escape") {
      document.querySelectorAll(".modal-backdrop.open").forEach((m) => m.classList.remove("open"));
    }
  });

  $("copyPageUrlBtn")?.addEventListener("click", async () => {
    const url = window.location.href;
    try {
      await navigator.clipboard.writeText(url);
      showToast("Tautan disalin — tempel di Safari atau Chrome.");
    } catch {
      window.prompt("Salin tautan ini lalu buka di Safari/Chrome:", url);
    }
  });

  const signInBtn = $("googleSignInBtn");
  const redirectBtn = $("googleRedirectBtn");
  const setAuthBusy = (busy) => {
    if (signInBtn) {
      signInBtn.disabled = busy;
      signInBtn.textContent = busy ? "Membuka Login Google..." : "Masuk dengan Google (Laptop & iPhone)";
    }
    if (redirectBtn) redirectBtn.disabled = busy;
  };

  signInBtn.addEventListener("click", async () => {
    showAuthNotice("");
    setAuthBusy(true);
    try {
      await authPersistenceReady;
      await signInWithPopup(auth, googleProvider);
    } catch (err) {
      const code = err?.code || "";
      if (code === "auth/cancelled-popup-request") return;
      if (code === "auth/popup-blocked") {
        showAuthNotice("Jendela pop-up diblokir. Mencoba login redirect...", false);
        try {
          await signInWithRedirect(auth, googleProvider);
          return;
        } catch (rErr) {
          showAuthNotice(formatAuthError(rErr), true);
        }
      } else {
        const msg = formatAuthError(err);
        showAuthNotice(msg, true);
        showToast(msg);
      }
    } finally {
      setAuthBusy(false);
    }
  });

  redirectBtn.addEventListener("click", async () => {
    showAuthNotice("Mengarahkan ke halaman login Google...", false);
    setAuthBusy(true);
    try {
      await authPersistenceReady;
      await signInWithRedirect(auth, googleProvider);
    } catch (err) {
      const msg = formatAuthError(err);
      showAuthNotice(msg, true);
      showToast(msg);
      setAuthBusy(false);
    }
  });

  $("signOutBtn").addEventListener("click", async () => {
    await leaveClassRoom(false);
    await signOut(auth);
  });

  document.querySelectorAll("[data-hub-tab]").forEach((btn) => {
    btn.addEventListener("click", () => selectHubTab(btn.dataset.hubTab));
  });

  // Create room
  $("quickCreateRoomBtn").addEventListener("click", () => {
    const sel = $("newRoomDeckSelect");
    const decks = [...state.myTeachingDecks, ...state.publishedDecks];
    const unique = [];
    const seen = new Set();
    decks.forEach((d) => {
      if (!seen.has(d.id)) {
        seen.add(d.id);
        unique.push(d);
      }
    });
    sel.innerHTML =
      `<option value="">-- Mulai dengan Slide Pembuka --</option>` +
      unique.map((d) => `<option value="${escapeHtml(d.id)}">P${d.meetingNumber || 1}: ${escapeHtml(d.title)}</option>`).join("");
    openModal("createRoomModal");
  });

  $("confirmCreateRoomBtn").addEventListener("click", async () => {
    if (!state.user || !isLecturerOrAdmin()) return;
    const title = $("newRoomTitleInput").value.trim() || "Kuliah Online SkripsiKu";
    const courseName = $("newRoomCourseInput").value.trim() || "Mata Kuliah";
    const roomType = $("newRoomTypeSelect").value === "BIMBINGAN" ? "BIMBINGAN" : "KULIAH";
    const selectedDeckId = $("newRoomDeckSelect").value;
    const chosenDeck = [...state.myTeachingDecks, ...state.publishedDecks].find((d) => d.id === selectedDeckId);
    const slides = chosenDeck
      ? parseSlidesJson(chosenDeck.slidesJson)
      : [{
          index: 0,
          layout: "TUJUAN_BELAJAR",
          title,
          bullets: ["Selamat datang di sesi kuliah sinkron SkripsiKu", "Gunakan chat dan Raise Hand untuk berdiskusi"],
          speakerNotes: "",
          quizQuestion: ""
        }];
    const roomId = `room_${Date.now()}`;
    const roomCode = generateRoomCode();
    const payload = {
      roomCode,
      title: title.slice(0, 200),
      courseName: courseName.slice(0, 150),
      roomType,
      hostUid: state.user.uid,
      hostEmail: (state.user.email || "").toLowerCase(),
      hostName: (state.user.displayName || "Dosen").slice(0, 120),
      activeDeckId: chosenDeck ? chosenDeck.id : "",
      activeDeckTitle: chosenDeck ? chosenDeck.title : title,
      activeSlidesJson: JSON.stringify(slides).slice(0, 295000),
      currentSlideIndex: 0,
      presenterUid: state.user.uid,
      presenterName: (state.user.displayName || "Dosen").slice(0, 120),
      isLocked: false,
      isLive: true,
      dataSaverDefault: false,
      externalCallUrl: "",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    };
    try {
      await setDoc(doc(db, "class_rooms", roomId), payload);
      closeModal("createRoomModal");
      showToast(`Ruang dibuat dengan kode ${roomCode}`);
      await enterClassRoom({ id: roomId, ...payload });
    } catch (err) {
      showToast("Gagal membuat ruang: " + (err?.message || ""));
    }
  });

  // Join by code
  $("quickJoinCodeBtn").addEventListener("click", () => {
    openModal("joinCodeModal");
    setTimeout(() => $("joinCodeInput")?.focus(), 80);
  });
  $("joinCodeInput").addEventListener("keydown", (e) => {
    if (e.key === "Enter") $("confirmJoinCodeBtn").click();
  });
  $("confirmJoinCodeBtn").addEventListener("click", async () => {
    const code = $("joinCodeInput").value.trim().toUpperCase();
    if (code.length < 4) {
      showToast("Masukkan kode ruang yang valid (mis. SK-8X4M2)");
      return;
    }
    try {
      const snap = await getDocs(query(collection(db, "class_rooms"), where("roomCode", "==", code), limit(1)));
      if (snap.empty) {
        showToast("Kode ruang tidak ditemukan atau sudah berakhir.");
        return;
      }
      const d = snap.docs[0];
      closeModal("joinCodeModal");
      await enterClassRoom({ id: d.id, ...d.data() });
    } catch (err) {
      showToast("Gagal mencari kode ruang: " + (err?.message || ""));
    }
  });

  // Deck editors
  $("newTeachingDeckBtn").addEventListener("click", () => {
    state.editingDeckMode = "TEACHING";
    state.editingDeckId = "";
    $("deckEditorTitle").textContent = "Susun Bahan Ajar Dosen (Pertemuan 1–16)";
    $("deckCourseInput").value = "";
    $("deckMeetingInput").value = "1";
    $("deckMeetingInput").classList.remove("hidden");
    $("deckStyleSelect").value = "CAMPURAN";
    $("deckTitleInput").value = "";
    $("deckSlidesRawInput").value =
      "Tujuan Pembelajaran\n- Mahasiswa memahami konsep inti materi\n- Mahasiswa mampu menerapkan studi kasus\nCatatan: Sampaikan pengantar singkat\n---\nPoin Konsep Utama\n- Prinsip dasar 1\n- Prinsip dasar 2\n---\nKuis Singkat\n- Diskusikan jawaban di chat kelas\nKuis: Sebutkan 2 tantangan utama penerapan materi hari ini?";
    $("deckPublishLabel").classList.remove("hidden");
    $("deckPublishCheckbox").checked = true;
    openModal("deckEditorModal");
  });

  $("newStudentDeckBtn").addEventListener("click", () => {
    state.editingDeckMode = "STUDENT";
    state.editingDeckId = "";
    $("deckEditorTitle").textContent = "Buat Slide Presentasi Mahasiswa (Terisolasi)";
    $("deckCourseInput").value = "Presentasi Pribadi";
    $("deckMeetingInput").classList.add("hidden");
    $("deckStyleSelect").value = "SEMPRO";
    $("deckTitleInput").value = "";
    $("deckSlidesRawInput").value =
      "Latar Belakang & Rumusan Masalah\n- Fenomena utama penelitian\n- Rumusan masalah 1 & 2\n---\nMetode Penelitian\n- Pendekatan dan sumber data\n- Teknik analisis data";
    $("deckPublishLabel").classList.add("hidden");
    openModal("deckEditorModal");
  });

  $("saveDeckBtn").addEventListener("click", async () => {
    if (!state.user) return;
    const style = $("deckStyleSelect").value;
    const slides = rawTextToSlides($("deckSlidesRawInput").value, style);
    const slidesJson = JSON.stringify(slides).slice(0, 295000);
    const title = $("deckTitleInput").value.trim() || slides[0].title;

    if (state.editingDeckMode === "TEACHING") {
      if (!isLecturerOrAdmin()) return;
      const isNew = !state.editingDeckId;
      const deckId = state.editingDeckId || `tdeck_${Date.now()}`;
      const existing = state.myTeachingDecks.find((d) => d.id === deckId);
      const nextVersion = isNew ? 1 : Math.min(1000, Number(existing?.version || 1) + 1);
      const meeting = Math.max(1, Math.min(16, Number($("deckMeetingInput").value || 1)));
      const safeStyle = ["TUJUAN_BELAJAR", "POIN_KONSEP", "STUDI_KASUS", "KUIS", "RINGKASAN", "CAMPURAN"].includes(style)
        ? style
        : "CAMPURAN";
      try {
        if (isNew) {
          await setDoc(doc(db, "teaching_decks", deckId), {
            ownerUid: state.user.uid,
            ownerEmail: (state.user.email || "").toLowerCase(),
            ownerName: (state.user.displayName || "Dosen").slice(0, 120),
            courseCode: "",
            courseName: ($("deckCourseInput").value.trim() || "Mata Kuliah").slice(0, 150),
            meetingNumber: meeting,
            title: title.slice(0, 200),
            templateStyle: safeStyle,
            version: 1,
            slidesJson,
            slideCount: slides.length,
            isPublished: $("deckPublishCheckbox").checked,
            createdAt: serverTimestamp(),
            updatedAt: serverTimestamp()
          });
        } else {
          await updateDoc(doc(db, "teaching_decks", deckId), {
            courseCode: existing?.courseCode || "",
            courseName: ($("deckCourseInput").value.trim() || "Mata Kuliah").slice(0, 150),
            meetingNumber: meeting,
            title: title.slice(0, 200),
            templateStyle: safeStyle,
            version: nextVersion,
            slidesJson,
            slideCount: slides.length,
            isPublished: $("deckPublishCheckbox").checked,
            updatedAt: serverTimestamp()
          });
        }
        await setDoc(doc(db, "teaching_decks", deckId, "versions", `v_${nextVersion}_${Date.now()}`), {
          version: nextVersion,
          slidesJson,
          editedByUid: state.user.uid,
          note: isNew ? "Versi awal (Web)" : "Pembaruan (Web)",
          createdAt: serverTimestamp()
        });
        closeModal("deckEditorModal");
        showToast("Bahan ajar berhasil disimpan ke Bank Materi.");
      } catch (err) {
        showToast("Gagal menyimpan deck dosen: " + (err?.message || ""));
      }
    } else {
      const isNew = !state.editingDeckId;
      const deckId = state.editingDeckId || `sdeck_${Date.now()}`;
      const purpose = ["SEMPRO", "SIDANG", "KELOMPOK"].includes(style) ? style : "SEMPRO";
      try {
        if (isNew) {
          await setDoc(doc(db, "users", state.user.uid, "student_slides", deckId), {
            userId: state.user.uid,
            sourceDocId: "",
            sourceDocTitle: ($("deckCourseInput").value.trim() || title).slice(0, 300),
            deckPurpose: purpose,
            title: title.slice(0, 200),
            slidesJson,
            slideCount: slides.length,
            sharedInRoomId: "",
            createdAt: serverTimestamp(),
            updatedAt: serverTimestamp()
          });
        } else {
          await updateDoc(doc(db, "users", state.user.uid, "student_slides", deckId), {
            deckPurpose: purpose,
            title: title.slice(0, 200),
            slidesJson,
            slideCount: slides.length,
            sharedInRoomId: "",
            updatedAt: serverTimestamp()
          });
        }
        closeModal("deckEditorModal");
        showToast("Slide presentasi pribadi berhasil disimpan.");
      } catch (err) {
        showToast("Gagal menyimpan slide mahasiswa: " + (err?.message || ""));
      }
    }
  });

  // Guidance submit
  $("submitGuidanceBtn").addEventListener("click", () => openModal("guidanceSubmitModal"));
  $("confirmSubmitGuidanceBtn").addEventListener("click", async () => {
    if (!state.user) return;
    const docTitle = $("guidanceTitleInput").value.trim();
    if (!docTitle) {
      showToast("Isi judul naskah terlebih dahulu.");
      return;
    }
    const id = `g_${Date.now()}`;
    try {
      await setDoc(doc(db, "guidance_submissions", id), {
        studentUid: state.user.uid,
        studentName: (state.user.displayName || "Mahasiswa").slice(0, 120),
        studentEmail: (state.user.email || "").toLowerCase(),
        dosenEmail: $("guidanceDosenEmailInput").value.trim().toLowerCase(),
        docId: "",
        docTitle: docTitle.slice(0, 300),
        docType: "SKRIPSI",
        targetChapter: $("guidanceChapterInput").value.trim().slice(0, 150),
        studentNote: $("guidanceNoteInput").value.trim().slice(0, 2000),
        status: "MENUNGGU",
        dosenFeedback: "",
        reviewedByUid: "",
        reviewedByName: "",
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
      closeModal("guidanceSubmitModal");
      showToast("Draf bimbingan dikirim ke antrean dosen.");
    } catch (err) {
      showToast("Gagal mengirim bimbingan: " + (err?.message || ""));
    }
  });

  // RBAC Admin actions
  const submitRoleChange = async (active, overrideEmail = null) => {
    if (!state.isAdmin || !state.user) return;
    const email = (overrideEmail || $("rbacEmailInput").value || "").trim().toLowerCase();
    if (!email || !email.includes("@")) {
      showToast("Masukkan email Google yang valid.");
      return;
    }
    try {
      const ref = doc(db, "lecturer_roles", email);
      const snap = await getDoc(ref);
      const actorEmail = (state.user.email || "").toLowerCase();
      if (snap.exists()) {
        await updateDoc(ref, {
          displayName: ($("rbacNameInput").value.trim() || snap.data().displayName || email.split("@")[0]).slice(0, 120),
          institution: ($("rbacInstInput").value.trim() || snap.data().institution || "").slice(0, 150),
          status: active ? "ACTIVE" : "REVOKED",
          assignedByUid: state.user.uid,
          assignedByEmail: actorEmail,
          updatedAt: serverTimestamp()
        });
      } else {
        await setDoc(ref, {
          email,
          displayName: ($("rbacNameInput").value.trim() || email.split("@")[0]).slice(0, 120),
          institution: $("rbacInstInput").value.trim().slice(0, 150),
          status: active ? "ACTIVE" : "REVOKED",
          assignedByUid: state.user.uid,
          assignedByEmail: actorEmail,
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp()
        });
      }
      await setDoc(doc(db, "role_audit_logs", `audit_${Date.now()}`), {
        targetEmail: email,
        action: active ? "GRANT_DOSEN" : "REVOKE_DOSEN",
        actorUid: state.user.uid,
        actorEmail,
        reason: ($("rbacReasonInput").value.trim() || (active ? "Verifikasi dosen via Web Admin" : "Pencabutan akses dosen via Web Admin")).slice(0, 300),
        createdAt: serverTimestamp()
      });
      showToast(active ? `Dosen ${email} diaktifkan.` : `Hak dosen ${email} dicabut.`);
    } catch (err) {
      showToast("Gagal memperbarui RBAC: " + (err?.message || ""));
    }
  };
  $("grantDosenBtn").addEventListener("click", () => submitRoleChange(true));
  $("revokeDosenBtn").addEventListener("click", () => submitRoleChange(false));

  // Delegated click actions on Hub & Live Room
  document.addEventListener("click", async (e) => {
    const t = e.target.closest("button");
    if (!t) return;

    if (t.dataset.joinRoom) {
      const room = state.rooms.find((r) => r.id === t.dataset.joinRoom);
      if (room) await enterClassRoom(room);
    } else if (t.dataset.startDeck) {
      const d = state.myTeachingDecks.find((x) => x.id === t.dataset.startDeck);
      if (!d || !state.user) return;
      const roomId = `room_${Date.now()}`;
      const roomCode = generateRoomCode();
      const payload = {
        roomCode,
        title: d.title,
        courseName: d.courseName || "",
        roomType: "KULIAH",
        hostUid: state.user.uid,
        hostEmail: (state.user.email || "").toLowerCase(),
        hostName: (state.user.displayName || "Dosen").slice(0, 120),
        activeDeckId: d.id,
        activeDeckTitle: d.title,
        activeSlidesJson: d.slidesJson,
        currentSlideIndex: 0,
        presenterUid: state.user.uid,
        presenterName: (state.user.displayName || "Dosen").slice(0, 120),
        isLocked: false,
        isLive: true,
        dataSaverDefault: false,
        externalCallUrl: "",
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      };
      try {
        await setDoc(doc(db, "class_rooms", roomId), payload);
        await enterClassRoom({ id: roomId, ...payload });
      } catch (err) {
        showToast("Gagal memulai kelas: " + (err?.message || ""));
      }
    } else if (t.dataset.editTdeck) {
      const d = state.myTeachingDecks.find((x) => x.id === t.dataset.editTdeck);
      if (!d) return;
      state.editingDeckMode = "TEACHING";
      state.editingDeckId = d.id;
      $("deckEditorTitle").textContent = `Edit Materi v${d.version || 1}`;
      $("deckCourseInput").value = d.courseName || "";
      $("deckMeetingInput").value = String(d.meetingNumber || 1);
      $("deckMeetingInput").classList.remove("hidden");
      $("deckStyleSelect").value = d.templateStyle || "CAMPURAN";
      $("deckTitleInput").value = d.title || "";
      $("deckSlidesRawInput").value = slidesToRawText(parseSlidesJson(d.slidesJson));
      $("deckPublishLabel").classList.remove("hidden");
      $("deckPublishCheckbox").checked = Boolean(d.isPublished);
      openModal("deckEditorModal");
    } else if (t.dataset.editSdeck) {
      const d = state.studentDecks.find((x) => x.id === t.dataset.editSdeck);
      if (!d) return;
      state.editingDeckMode = "STUDENT";
      state.editingDeckId = d.id;
      $("deckEditorTitle").textContent = "Edit Slide Presentasi Pribadi";
      $("deckCourseInput").value = d.sourceDocTitle || "";
      $("deckMeetingInput").classList.add("hidden");
      $("deckStyleSelect").value = d.deckPurpose || "SEMPRO";
      $("deckTitleInput").value = d.title || "";
      $("deckSlidesRawInput").value = slidesToRawText(parseSlidesJson(d.slidesJson));
      $("deckPublishLabel").classList.add("hidden");
      openModal("deckEditorModal");
    } else if (t.dataset.pptxTdeck || t.dataset.pptxSdeck || t.dataset.pptxPub) {
      const id = t.dataset.pptxTdeck || t.dataset.pptxSdeck || t.dataset.pptxPub;
      const d = [...state.myTeachingDecks, ...state.studentDecks, ...state.publishedDecks].find((x) => x.id === id);
      if (d) exportDeckToPptx(d.title, parseSlidesJson(d.slidesJson));
    } else if (t.dataset.pdfTdeck || t.dataset.pdfSdeck || t.dataset.pdfPub) {
      const id = t.dataset.pdfTdeck || t.dataset.pdfSdeck || t.dataset.pdfPub;
      const d = [...state.myTeachingDecks, ...state.studentDecks, ...state.publishedDecks].find((x) => x.id === id);
      if (d) exportDeckToPdfPrint(d.title, parseSlidesJson(d.slidesJson));
    } else if (t.dataset.accGuidance || t.dataset.reviseGuidance) {
      const gId = t.dataset.accGuidance || t.dataset.reviseGuidance;
      const isAcc = Boolean(t.dataset.accGuidance);
      const fb = window.prompt(
        isAcc ? "Catatan persetujuan (ACC) untuk mahasiswa:" : "Tulis catatan revisi untuk mahasiswa:",
        isAcc ? "Disetujui (ACC), lanjutkan ke tahap berikutnya." : "Mohon perbaiki bagian rumusan masalah dan sitasi halaman."
      );
      if (fb === null) return;
      try {
        await updateDoc(doc(db, "guidance_submissions", gId), {
          status: isAcc ? "ACC" : "REVISI",
          dosenFeedback: fb.slice(0, 2000),
          reviewedByUid: state.user.uid,
          reviewedByName: (state.user.displayName || "Dosen").slice(0, 120),
          updatedAt: serverTimestamp()
        });
        showToast(isAcc ? "Bimbingan ditandai ACC." : "Status revisi dikirim ke mahasiswa.");
      } catch (err) {
        showToast("Gagal memperbarui status bimbingan: " + (err?.message || ""));
      }
    } else if (t.dataset.quickRevoke) {
      await submitRoleChange(false, t.dataset.quickRevoke);
    } else if (t.dataset.quickGrant) {
      await submitRoleChange(true, t.dataset.quickGrant);
    } else if (t.dataset.modMute) {
      const muted = t.dataset.muted !== "1";
      const patch = {
        isMutedByHost: muted,
        updatedAt: serverTimestamp()
      };
      if (muted) patch.micOn = false;
      try {
        await updateDoc(doc(db, "class_rooms", state.activeRoomId, "participants", t.dataset.modMute), patch);
      } catch (err) {
        showToast("Gagal mengubah status mic peserta: " + (err?.message || ""));
      }
    } else if (t.dataset.modPresent) {
      const targetUid = t.dataset.modPresent;
      const targetName = t.dataset.pname || "Mahasiswa";
      try {
        await updateDoc(doc(db, "class_rooms", state.activeRoomId), {
          presenterUid: targetUid,
          presenterName: targetName.slice(0, 120),
          updatedAt: serverTimestamp()
        });
        const batch = writeBatch(db);
        state.participants.forEach((p) => {
          batch.update(doc(db, "class_rooms", state.activeRoomId, "participants", p.userId), {
            canPresent: p.userId === targetUid,
            updatedAt: serverTimestamp()
          });
        });
        await batch.commit();
        showToast(`${targetName} diberi izin presentasi slide.`);
      } catch (err) {
        showToast("Gagal mengubah presenter: " + (err?.message || ""));
      }
    } else if (t.dataset.modKick) {
      try {
        await updateDoc(doc(db, "class_rooms", state.activeRoomId, "participants", t.dataset.modKick), {
          isRemoved: true,
          micOn: false,
          cameraOn: false,
          canPresent: false,
          updatedAt: serverTimestamp()
        });
      } catch (err) {
        showToast("Gagal mengeluarkan peserta: " + (err?.message || ""));
      }
    } else if (t.dataset.toggleCmt) {
      const resolved = t.dataset.resolved !== "1";
      try {
        await updateDoc(doc(db, "class_rooms", state.activeRoomId, "slide_comments", t.dataset.toggleCmt), {
          status: resolved ? "SELESAI" : "TERBUKA",
          updatedAt: serverTimestamp()
        });
      } catch (err) {
        showToast("Gagal memperbarui komentar slide: " + (err?.message || ""));
      }
    } else if (t.dataset.pickRoomDeck) {
      const allDecks = [...state.myTeachingDecks, ...state.studentDecks, ...state.publishedDecks];
      const chosen = allDecks.find((d) => d.id === t.dataset.pickRoomDeck);
      if (chosen && state.activeRoomId) {
        try {
          await updateDoc(doc(db, "class_rooms", state.activeRoomId), {
            activeDeckId: chosen.id,
            activeDeckTitle: chosen.title,
            activeSlidesJson: chosen.slidesJson,
            currentSlideIndex: 0,
            updatedAt: serverTimestamp()
          });
          closeModal("switchDeckModal");
          showToast(`Materi diganti ke: ${chosen.title}`);
        } catch (err) {
          showToast("Gagal mengganti materi slide: " + (err?.message || ""));
        }
      }
    }
  });

  // Live room controls
  $("leaveRoomBtn").addEventListener("click", leaveClassRoom);
  $("copyRoomCodeBtn").addEventListener("click", async () => {
    const code = state.activeRoom?.roomCode || "";
    try {
      await navigator.clipboard.writeText(code);
      showToast(`Kode ${code} disalin`);
    } catch { showToast(`Kode: ${code}`); }
  });
  $("recapRoomBtn").addEventListener("click", async () => {
    const r = state.activeRoom;
    if (!r) return;
    const names = state.participants.filter((p) => !p.isRemoved).map((p) => `${p.displayName} (${p.role})`).join(", ");
    const text = `Rekap Kelas ${r.title} (${r.roomCode}) | Peserta (${state.participants.length}): ${names}`;
    try { await navigator.clipboard.writeText(text); showToast("Rekap hadir disalin ke clipboard"); } catch { window.alert(text); }
  });

  $("lockRoomBtn").addEventListener("click", async () => {
    if (!isRoomHost() || !state.activeRoom) return;
    await updateDoc(doc(db, "class_rooms", state.activeRoomId), {
      isLocked: !state.activeRoom.isLocked,
      updatedAt: serverTimestamp()
    });
  });

  $("endRoomBtn").addEventListener("click", async () => {
    if (!isRoomHost() || !state.activeRoom) return;
    await updateDoc(doc(db, "class_rooms", state.activeRoomId), {
      isLive: false,
      updatedAt: serverTimestamp()
    });
    await leaveClassRoom();
    showToast("Sesi kuliah diakhiri.");
  });

  $("prevSlideBtn").addEventListener("click", async () => {
    if (!canControlSlides() || !state.activeRoom) return;
    const nextIdx = Math.max(0, Number(state.activeRoom.currentSlideIndex || 0) - 1);
    await updateDoc(doc(db, "class_rooms", state.activeRoomId), {
      currentSlideIndex: nextIdx,
      updatedAt: serverTimestamp()
    });
  });

  $("nextSlideBtn").addEventListener("click", async () => {
    if (!canControlSlides() || !state.activeRoom) return;
    const slides = parseSlidesJson(state.activeRoom.activeSlidesJson);
    const nextIdx = Math.min(Math.max(0, slides.length - 1), Number(state.activeRoom.currentSlideIndex || 0) + 1);
    await updateDoc(doc(db, "class_rooms", state.activeRoomId), {
      currentSlideIndex: nextIdx,
      updatedAt: serverTimestamp()
    });
  });

  $("exportRoomPptxBtn").addEventListener("click", () => {
    const r = state.activeRoom;
    if (r) exportDeckToPptx(r.activeDeckTitle || r.title, parseSlidesJson(r.activeSlidesJson));
  });
  $("exportRoomPdfBtn").addEventListener("click", () => {
    const r = state.activeRoom;
    if (r) exportDeckToPdfPrint(r.activeDeckTitle || r.title, parseSlidesJson(r.activeSlidesJson));
  });

  $("switchDeckInRoomBtn").addEventListener("click", () => {
    const opts = isLecturerOrAdmin()
      ? [...state.myTeachingDecks, ...state.publishedDecks, ...state.studentDecks]
      : state.studentDecks;
    $("switchDeckOptions").innerHTML = opts.length
      ? opts
          .map(
            (d) =>
              `<button type="button" class="btn-secondary btn-sm" style="justify-content:flex-start" data-pick-room-deck="${escapeHtml(d.id)}">${escapeHtml(d.title)} (${Number(d.slideCount || 0)} slide)</button>`
          )
          .join("")
      : `<div class="item-meta">Belum ada deck slide tersimpan.</div>`;
    openModal("switchDeckModal");
  });

  $("toggleCameraBtn").addEventListener("click", async () => {
    if (state.audioOnlyMode) {
      showToast("Nonaktifkan Mode Hemat Data (Audio-Only) untuk menyalakan kamera.");
      return;
    }
    await syncBrowserMediaDevices(!state.cameraOn, state.micOn);
    await pushParticipantMediaState();
  });

  $("toggleMicBtn").addEventListener("click", async () => {
    const me = state.participants.find((p) => p.userId === state.user?.uid);
    if (me?.isMutedByHost && !state.micOn) {
      showToast("Anda sedang dibisukan oleh Host/Dosen.");
      return;
    }
    await syncBrowserMediaDevices(state.cameraOn, !state.micOn);
    await pushParticipantMediaState();
  });

  $("toggleHandBtn").addEventListener("click", async () => {
    state.handRaised = !state.handRaised;
    updateMediaButtons();
    await pushParticipantMediaState();
  });

  $("toggleDataSaverBtn").addEventListener("click", async () => {
    state.audioOnlyMode = !state.audioOnlyMode;
    if (state.audioOnlyMode && state.cameraOn) {
      await syncBrowserMediaDevices(false, state.micOn);
    }
    updateMediaButtons();
    renderParticipants();
    await pushParticipantMediaState();
  });

  const sendChat = async () => {
    const text = $("chatMessageInput").value.trim();
    if (!text || !state.activeRoomId || !state.user) return;
    $("chatMessageInput").value = "";
    try {
      await setDoc(doc(db, "class_rooms", state.activeRoomId, "messages", `msg_${Date.now()}`), {
        roomId: state.activeRoomId,
        userId: state.user.uid,
        senderName: (state.user.displayName || "Peserta").slice(0, 120),
        senderRole: state.role,
        text: text.slice(0, 2000),
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
    } catch (err) {
      showToast("Gagal mengirim pesan: " + (err?.message || ""));
    }
  };
  $("sendChatBtn").addEventListener("click", sendChat);
  $("chatMessageInput").addEventListener("keydown", (e) => {
    if (e.key === "Enter") sendChat();
  });

  const sendComment = async () => {
    const text = $("slideCommentInput").value.trim();
    if (!text || !state.activeRoomId || !state.user || !state.activeRoom) return;
    $("slideCommentInput").value = "";
    const slideNum = Math.max(1, Number(state.activeRoom.currentSlideIndex || 0) + 1);
    try {
      await setDoc(doc(db, "class_rooms", state.activeRoomId, "slide_comments", `cmt_${Date.now()}`), {
        roomId: state.activeRoomId,
        slideNumber: slideNum,
        authorUid: state.user.uid,
        authorName: (state.user.displayName || "Peserta").slice(0, 120),
        authorRole: state.role,
        comment: text.slice(0, 1500),
        status: "TERBUKA",
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
    } catch (err) {
      showToast("Gagal menambah catatan slide: " + (err?.message || ""));
    }
  };
  $("sendSlideCommentBtn").addEventListener("click", sendComment);
  $("slideCommentInput").addEventListener("keydown", (e) => {
    if (e.key === "Enter") sendComment();
  });
}

// ---------------- Init ----------------
bindEvents();

if (isInAppBrowser()) {
  $("inAppBrowserBanner")?.classList.remove("hidden");
}

authPersistenceReady.then(() => {
  getRedirectResult(auth).catch((err) => {
    if (err && err.code) {
      showAuthNotice(formatAuthError(err), true);
    }
  });
});

let deferredPwaPrompt = null;
window.addEventListener("beforeinstallprompt", (e) => {
  e.preventDefault();
  deferredPwaPrompt = e;
  $("installWebAppBtn").classList.remove("hidden");
});
$("installWebAppBtn").addEventListener("click", async () => {
  if (!deferredPwaPrompt) return;
  deferredPwaPrompt.prompt();
  try { await deferredPwaPrompt.userChoice; } catch (_) {}
  deferredPwaPrompt = null;
});

onAuthStateChanged(auth, (user) => {
  state.user = user;
  if (user) {
    showAuthNotice("");
    $("authGateSection").classList.add("hidden");
    $("hubWorkspace").classList.remove("hidden");
    $("signOutBtn").classList.remove("hidden");
    subscribeRoleForUser(user);
    subscribeHubStreams();
  } else {
    clearSubs(unsubsRole);
    clearSubs(unsubsHub);
    showHubError("");
    leaveClassRoom(false);
    $("authGateSection").classList.remove("hidden");
    $("hubWorkspace").classList.add("hidden");
    $("signOutBtn").classList.add("hidden");
    $("roleBadge").classList.add("hidden");
  }
});

if ("serviceWorker" in navigator && window.location.protocol.startsWith("http")) {
  navigator.serviceWorker
    .register("./sw.js")
    .then((reg) => reg.update().catch(() => {}))
    .catch(() => {});
}
