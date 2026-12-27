import {
  $,
  db,
  collection,
  doc,
  getDoc,
  setDoc,
  updateDoc,
  deleteDoc,
  query,
  orderBy,
  onSnapshot,
  writeBatch,
  serverTimestamp,
  escapeHtml,
  showToast,
  countWords,
  safeId,
  generateAcademicAiText
} from "./firebase-core.js";
import {
  DOC_TYPES,
  CAMPUS_PRESETS,
  BUILTIN_TEMPLATES,
  getDefaultSections,
  formatInTextCitation,
  formatBibliographyEntry,
  buildBibliographyText,
  cleanIndonesianAcademicText,
  exportDocumentToDocx,
  exportDocumentToHtml,
  exportDocumentToTxt,
  printDocumentAsPdf,
  buildDiagramSvg,
  searchAcademicPapers,
  verifyDoiLive,
  recalcDocStats
} from "./academic-data.js";

const studio = {
  user: null,
  role: "MAHASISWA",
  isAdmin: false,
  profile: null,
  documents: [],
  activeDocId: "",
  sections: [],
  activeSectionId: "",
  references: [],
  diagrams: [],
  searchResults: [],
  lastSvg: "",
  lastSvgNodes: 0,
  dirtyTimer: null,
  unsubsUser: [],
  unsubsDoc: [],
  onOpenSection: null
};

function clearList(arr) {
  while (arr.length) {
    try { arr.pop()(); } catch (_) {}
  }
}

export function getStudioContext() {
  const activeDoc = studio.documents.find((d) => d.id === studio.activeDocId) || null;
  return {
    activeDoc,
    sections: studio.sections,
    references: studio.references,
    profile: studio.profile
  };
}

export function getActiveDocumentTitle() {
  const d = studio.documents.find((x) => x.id === studio.activeDocId);
  return d ? d.title : "";
}

export async function insertTextIntoActiveSection(text) {
  if (!studio.user || !studio.activeDocId || !studio.activeSectionId) {
    showToast("Pilih naskah dan bab di Editor terlebih dahulu.");
    return false;
  }
  const ta = $("editorContentInput");
  const base = ta ? ta.value : (studio.sections.find((s) => s.id === studio.activeSectionId)?.content || "");
  const next = base ? `${base}\n\n${text}` : text;
  if (ta) ta.value = next;
  await saveCurrentSection(false, next);
  showToast("Teks disisipkan ke bab aktif di Editor.");
  return true;
}

export function subscribeStudioForUser(user, role, isAdmin) {
  studio.user = user;
  studio.role = role;
  studio.isAdmin = isAdmin;
  clearList(studio.unsubsUser);
  clearList(studio.unsubsDoc);
  studio.documents = [];
  studio.sections = [];
  studio.references = [];
  studio.diagrams = [];
  if (!user) return;

  const uid = user.uid;
  const profRef = doc(db, "users", uid);
  studio.unsubsUser.push(
    onSnapshot(profRef, (snap) => {
      if (snap.exists()) {
        studio.profile = snap.data();
        renderProfileSummary();
      } else {
        const initProf = {
          userId: uid,
          displayName: (user.displayName || user.email?.split("@")[0] || "Pengguna").slice(0, 100),
          email: (user.email || "").toLowerCase().slice(0, 150),
          university: "",
          studyProgram: "",
          nim: "",
          dailyWordGoal: 500,
          totalWordsWritten: 0,
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp()
        };
        setDoc(profRef, initProf).catch(() => {});
        studio.profile = initProf;
        renderProfileSummary();
      }
    }, () => {})
  );

  studio.unsubsUser.push(
    onSnapshot(
      query(collection(db, "users", uid, "documents"), orderBy("updatedAt", "desc")),
      (snap) => {
        studio.documents = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
        if (!studio.activeDocId || !studio.documents.some((d) => d.id === studio.activeDocId)) {
          selectDocument(studio.documents[0]?.id || "");
        } else {
          renderAllStudio();
        }
      },
      (err) => console.warn("docs stream:", err)
    )
  );
}

function isDosenOrAdmin() {
  return Boolean(studio.isAdmin || studio.role === "DOSEN" || studio.role === "ADMIN");
}

function isDosenOnlyPreset(campusTemplate, preset = null) {
  const tpl = String(campusTemplate || preset?.campusTemplate || "").toUpperCase();
  return Boolean(preset?.isDosenOnly || preset?.dosenOnly || preset?.category === "RPS_DOSEN" || tpl === "RPS_OBE_DOSEN");
}

function syncDosenTemplateControls() {
  const allowed = isDosenOrAdmin();
  const rpsOpt = $("docSetupRpsOption");
  if (rpsOpt) {
    rpsOpt.disabled = !allowed;
    rpsOpt.hidden = !allowed;
    rpsOpt.classList.toggle("hidden", !allowed);
  }
  const campusSel = $("docSetupCampusSelect");
  if (!allowed && campusSel && String(campusSel.value || "").toUpperCase() === "RPS_OBE_DOSEN") {
    campusSel.value = "SN-Dikti";
  }
  const menuStrip = $("dosenMenuStrip");
  if (menuStrip) menuStrip.classList.toggle("hidden", !allowed);
  const berandaRpsTile = $("berandaRpsObeTile");
  if (berandaRpsTile) berandaRpsTile.classList.toggle("hidden", !allowed);
  const berandaAiBar = $("berandaIazAiBar");
  if (berandaAiBar) berandaAiBar.classList.toggle("hidden", !allowed);
}

export function updateStudioRole(role, isAdmin) {
  studio.role = role;
  studio.isAdmin = isAdmin;
  syncDosenTemplateControls();
}

export function selectDocument(docId) {
  studio.activeDocId = docId;
  clearList(studio.unsubsDoc);
  studio.sections = [];
  studio.references = [];
  studio.diagrams = [];
  studio.activeSectionId = "";
  if (!studio.user || !docId) {
    renderAllStudio();
    return;
  }
  const uid = studio.user.uid;
  studio.unsubsDoc.push(
    onSnapshot(
      query(collection(db, "users", uid, "documents", docId, "sections"), orderBy("orderIndex", "asc")),
      (snap) => {
        studio.sections = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
        if (!studio.activeSectionId || !studio.sections.some((s) => s.id === studio.activeSectionId)) {
          studio.activeSectionId = studio.sections[0]?.id || "";
        }
        renderEditor();
        renderDashboardStats();
      },
      () => {}
    ),
    onSnapshot(
      query(collection(db, "users", uid, "documents", docId, "references"), orderBy("createdAt", "desc")),
      (snap) => {
        studio.references = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
        renderReferences();
      },
      () => {}
    ),
    onSnapshot(
      query(collection(db, "users", uid, "documents", docId, "diagrams"), orderBy("createdAt", "desc")),
      (snap) => {
        studio.diagrams = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
        renderDiagrams();
      },
      () => {}
    )
  );
  renderAllStudio();
}

export async function createDocumentFromTemplate(preset) {
  if (isDosenOnlyPreset(preset?.campusTemplate, preset) && !isDosenOrAdmin()) {
    showToast("Template RPS OBE hanya dapat digunakan oleh akun Dosen terverifikasi.");
    return;
  }
  openNewDocModal(preset?.docType || "MAKALAH", preset || null);
}

function renderAllStudio() {
  renderProfileSummary();
  renderDashboardStats();
  renderDocumentsGrid();
  renderEditor();
  renderReferences();
  renderDiagrams();
  renderExportSummary();
}

function renderProfileSummary() {
  const p = studio.profile;
  const sub = $("berandaProfileLine");
  if (sub && p) {
    sub.textContent = [p.university, p.studyProgram, p.nim ? `NIM ${p.nim}` : ""].filter(Boolean).join(" • ") || "Lengkapi profil kampus Anda di tombol Profil Akademik.";
  }
  const activeDoc = studio.documents.find((d) => d.id === studio.activeDocId);
  const sideDoc = $("sidebarActiveDoc");
  if (sideDoc) {
    sideDoc.innerHTML = activeDoc
      ? `<div style="font-size:0.7rem;color:var(--accent-mint);font-weight:700;text-transform:uppercase">Naskah Aktif</div>
         <div style="font-size:0.84rem;font-weight:700;margin-top:2px;word-break:break-word">${escapeHtml(activeDoc.title)}</div>
         <div style="font-size:0.74rem;color:var(--ink-light-muted);margin-top:2px">${Number(activeDoc.wordCount || 0).toLocaleString("id-ID")} kata • ${Number(activeDoc.completedSections || 0)}/${Number(activeDoc.sectionCount || 0)} bab</div>`
      : `<div style="font-size:0.76rem;color:var(--ink-light-muted)">Belum ada naskah aktif.</div>`;
  }
}

function renderDashboardStats() {
  const totalDocs = studio.documents.length;
  const totalWords = studio.documents.reduce((acc, d) => acc + Number(d.wordCount || 0), 0);
  const doneSec = studio.documents.reduce((acc, d) => acc + Number(d.completedSections || 0), 0);
  const allSec = studio.documents.reduce((acc, d) => acc + Number(d.sectionCount || 0), 0);
  const goal = Number(studio.profile?.dailyWordGoal || 500);
  const elDocs = $("statDocCount");
  const elWords = $("statWordCount");
  const elSec = $("statSectionProgress");
  const elGoal = $("statDailyGoal");
  if (elDocs) elDocs.textContent = String(totalDocs);
  if (elWords) elWords.textContent = totalWords.toLocaleString("id-ID");
  if (elSec) elSec.textContent = `${doneSec}/${allSec}`;
  if (elGoal) elGoal.textContent = `${goal.toLocaleString("id-ID")} kata`;
}

function renderDocumentsGrid() {
  const grid = $("berandaDocsGrid");
  if (!grid) return;
  if (!studio.documents.length) {
    grid.innerHTML = `<div class="status-banner">Belum ada naskah. Pilih <strong>+ Makalah</strong>, <strong>+ Jurnal</strong>, atau <strong>+ Skripsi</strong> di atas untuk mulai menulis — semua otomatis tersinkron ke APK Android.</div>`;
    return;
  }
  grid.innerHTML = studio.documents.map((d) => {
    const isAct = d.id === studio.activeDocId;
    const pct = d.sectionCount ? Math.round(((d.completedSections || 0) / d.sectionCount) * 100) : 0;
    return `
      <article class="item-card" style="${isAct ? "border:1.5px solid rgba(255,255,255,0.45);" : ""}">
        <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap">
          <span class="badge-pill">${escapeHtml(d.docType)} • ${escapeHtml(d.citationStyle || "APA7")}</span>
          <span class="item-meta">${isAct ? "AKTIF • " : ""}${pct}% selesai</span>
        </div>
        <h4>${escapeHtml(d.title)}</h4>
        <div class="item-meta">
          ${escapeHtml(d.campusName || d.campusTemplate || "SN-Dikti")} • ${Number(d.wordCount || 0).toLocaleString("id-ID")} kata (${Number(d.completedSections || 0)}/${Number(d.sectionCount || 0)} bab)
        </div>
        <div class="cta-row">
          <button type="button" class="btn-primary btn-sm" data-sk-open-doc="${escapeHtml(d.id)}">Buka Editor</button>
          <button type="button" class="btn-secondary btn-sm" data-sk-docx-doc="${escapeHtml(d.id)}">.DOCX</button>
          <button type="button" class="btn-danger btn-sm" data-sk-del-doc="${escapeHtml(d.id)}">Hapus</button>
        </div>
      </article>`;
  }).join("");
}

function renderEditor() {
  const emptyBox = $("editorEmptyNotice");
  const workBox = $("editorWorkspaceBody");
  const docObj = studio.documents.find((d) => d.id === studio.activeDocId);
  if (!docObj) {
    emptyBox?.classList.remove("hidden");
    workBox?.classList.add("hidden");
    return;
  }
  emptyBox?.classList.add("hidden");
  workBox?.classList.remove("hidden");

  $("editorDocTitle").textContent = docObj.title;
  $("editorDocMeta").textContent = `${docObj.docType} • ${docObj.campusTemplate} • ${docObj.fontName} ${docObj.fontSizePt}pt • Spasi ${docObj.lineSpacing} • Margin ${docObj.marginTopCm}-${docObj.marginLeftCm}-${docObj.marginRightCm}-${docObj.marginBottomCm} cm • ${docObj.citationStyle}`;

  const docSel = $("editorDocSelect");
  if (docSel) {
    docSel.innerHTML = studio.documents
      .map((d) => `<option value="${escapeHtml(d.id)}" ${d.id === docObj.id ? "selected" : ""}>${escapeHtml(d.docType)}: ${escapeHtml(d.title.slice(0, 48))}</option>`)
      .join("");
  }

  const listEl = $("editorSectionList");
  if (listEl) {
    listEl.innerHTML = studio.sections.map((s) => `
      <button type="button" class="sk-section-item ${s.id === studio.activeSectionId ? "active" : ""}" data-sk-pick-sec="${escapeHtml(s.id)}">
        <span style="min-width:0;overflow:hidden;text-overflow:ellipsis;white-space:nowrap">${s.completed ? "✓ " : ""}${escapeHtml(s.sectionTitle)}</span>
        <span style="font-size:0.72rem;opacity:0.8;flex-shrink:0">${Number(s.wordCount || 0)}w</span>
      </button>`).join("");
  }

  const activeSec = studio.sections.find((s) => s.id === studio.activeSectionId);
  const ta = $("editorContentInput");
  if (activeSec) {
    $("editorActiveChapter").textContent = activeSec.chapterGroup;
    $("editorActiveSectionTitle").textContent = activeSec.sectionTitle;
    if (ta && document.activeElement !== ta) {
      ta.value = activeSec.content || "";
    }
    $("editorSectionWordCount").textContent = `${countWords(ta ? ta.value : activeSec.content)} kata`;
    $("editorCompleteCheckbox").checked = Boolean(activeSec.completed);
  }
  renderExportSummary();
}

function renderReferences() {
  const docObj = studio.documents.find((d) => d.id === studio.activeDocId);
  const style = docObj?.citationStyle || "APA7";
  const savedGrid = $("savedRefsGrid");
  if (savedGrid) {
    if (!docObj) {
      savedGrid.innerHTML = `<div class="status-banner">Pilih atau buat naskah di Beranda untuk menyimpan referensi DOI.</div>`;
    } else if (!studio.references.length) {
      savedGrid.innerHTML = `<div class="status-banner">Belum ada referensi tersimpan pada naskah ini. Cari jurnal di atas lalu tekan Simpan ke Naskah.</div>`;
    } else {
      savedGrid.innerHTML = studio.references.map((r, i) => `
        <article class="item-card">
          <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap">
            <span class="badge-pill">${escapeHtml(r.sourceDb || "DOI")} ${r.doiVerified ? "✓ DOI Terverifikasi" : ""}</span>
            <span class="item-meta">${escapeHtml(r.year || "-")}</span>
          </div>
          <h4>${escapeHtml(r.title)}</h4>
          <div class="item-meta">${escapeHtml(r.authors)} • ${escapeHtml(r.journalName || "-")}</div>
          <div style="font-size:0.8rem;background:rgba(255,255,255,0.06);color:#E4E4E7;padding:8px 10px;border-radius:10px">${escapeHtml(formatBibliographyEntry(r, style, i + 1))}</div>
          <div class="cta-row">
            <button type="button" class="btn-secondary btn-sm" data-sk-copy-cite="${escapeHtml(r.id)}">Salin Sitasi</button>
            <button type="button" class="btn-secondary btn-sm" data-sk-insert-cite="${escapeHtml(r.id)}">Sisip ke Editor</button>
            <button type="button" class="btn-danger btn-sm" data-sk-del-ref="${escapeHtml(r.id)}">Hapus</button>
          </div>
        </article>`).join("");
    }
  }
  const bibEl = $("bibPreviewBox");
  if (bibEl) bibEl.textContent = buildBibliographyText(studio.references, style);
}

function renderSearchResults() {
  const grid = $("researchResultsGrid");
  if (!grid) return;
  if (!studio.searchResults.length) {
    grid.innerHTML = `<div class="status-banner">Tidak ada hasil jurnal ditemukan. Coba kata kunci bahasa Indonesia atau Inggris yang lebih umum.</div>`;
    return;
  }
  grid.innerHTML = studio.searchResults.map((r, idx) => `
    <article class="item-card">
      <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap">
        <span class="badge-pill">${escapeHtml(r.sourceDb)}</span>
        <span class="item-meta">${escapeHtml(r.year || "-")}</span>
      </div>
      <h4>${escapeHtml(r.title)}</h4>
      <div class="item-meta">${escapeHtml(r.authors)} • ${escapeHtml(r.journalName)}</div>
      <div class="item-meta mono">DOI: ${escapeHtml(r.doi)}</div>
      <div class="cta-row">
        <button type="button" class="btn-accent btn-sm" data-sk-save-ref="${idx}">+ Simpan ke Naskah</button>
        <a class="btn-secondary btn-sm" href="https://doi.org/${encodeURIComponent(r.doi)}" target="_blank" rel="noopener">Buka DOI</a>
      </div>
    </article>`).join("");
}

function renderDiagrams() {
  const grid = $("savedDiagramsGrid");
  if (!grid) return;
  if (!studio.diagrams.length) {
    grid.innerHTML = `<div class="status-banner">Belum ada diagram tersimpan pada naskah aktif.</div>`;
    return;
  }
  grid.innerHTML = studio.diagrams.map((d) => `
    <article class="item-card">
      <div style="display:flex;justify-content:space-between;align-items:center">
        <span class="badge-pill">${escapeHtml(d.diagramType)}</span>
        <span class="item-meta">${Number(d.nodesCount || 0)} node</span>
      </div>
      <h4>${escapeHtml(d.title)}</h4>
      <div class="sk-diagram-preview" style="min-height:140px">${d.svgContent || ""}</div>
      <div class="cta-row">
        <button type="button" class="btn-secondary btn-sm" data-sk-dl-svg="${escapeHtml(d.id)}">Unduh .SVG</button>
        <button type="button" class="btn-danger btn-sm" data-sk-del-diag="${escapeHtml(d.id)}">Hapus</button>
      </div>
    </article>`).join("");
}

function renderExportSummary() {
  const box = $("exportDocSummary");
  const docObj = studio.documents.find((d) => d.id === studio.activeDocId);
  if (!box) return;
  if (!docObj) {
    box.textContent = "Pilih naskah di Beranda untuk mengekspor ke .DOCX, .PDF, .HTML, atau .TXT.";
    return;
  }
  box.textContent = `${docObj.title} (${docObj.docType}) • ${Number(docObj.wordCount || 0).toLocaleString("id-ID")} kata • ${studio.sections.length} bab/subbab • ${studio.references.length} referensi (${docObj.citationStyle})`;
}

// ---------------- Firestore Writes ----------------
let pendingDocPreset = null;
function openNewDocModal(docType = "MAKALAH", preset = null) {
  if (isDosenOnlyPreset(preset?.campusTemplate, preset) && !isDosenOrAdmin()) {
    showToast("Template RPS OBE hanya dapat digunakan oleh akun Dosen terverifikasi.");
    return;
  }
  syncDosenTemplateControls();
  pendingDocPreset = preset;
  $("docSetupTitle").textContent = preset ? `Terapkan Template: ${preset.name || preset.label}` : `Buat ${docType} Baru`;
  $("docSetupIdInput").value = "";
  $("docSetupTypeSelect").value = preset?.docType || docType;
  $("docSetupCampusSelect").value = preset?.campusTemplate || (docType === "JURNAL" ? "BAITUL_HIKMAH_IAZ" : "SN-Dikti");
  $("docSetupTitleInput").value = preset?.defaultTitle || "";
  $("docSetupSubtitleInput").value = preset?.defaultSubtitle || "";
  $("docSetupCourseInput").value = preset?.defaultCourseName || "";
  $("docSetupAuthorInput").value = studio.profile?.displayName || studio.user?.displayName || "";
  $("docSetupNimInput").value = studio.profile?.nim || "";
  $("docSetupLecturerInput").value = preset?.campusTemplate === "RPS_OBE_DOSEN"
    ? (studio.profile?.displayName || studio.user?.displayName || "")
    : "";
  $("docSetupProdiInput").value = preset?.defaultStudyProgram || studio.profile?.studyProgram || "";
  $("docSetupFacultyInput").value = preset?.defaultFaculty || "";
  const presetInst = preset?.institution && !/^umum\s*\/\s*nasional$/i.test(preset.institution) ? preset.institution : "";
  $("docSetupCampusNameInput").value = presetInst || studio.profile?.university || "";
  $("docSetupYearInput").value = String(new Date().getFullYear());
  $("docSetupCitationSelect").value = preset?.citationStyle || "APA7";
  $("docSetupFontSelect").value = preset?.fontName || "Times New Roman";
  $("docSetupFontSizeInput").value = String(preset?.fontSizePt || (docType === "JURNAL" ? 11 : 12));
  $("docSetupSpacingInput").value = String(preset?.lineSpacing || (docType === "JURNAL" ? 1.15 : 1.5));
  $("docSetupMarginTop").value = String(preset?.marginTopCm ?? 4);
  $("docSetupMarginLeft").value = String(preset?.marginLeftCm ?? 3);
  $("docSetupMarginRight").value = String(preset?.marginRightCm ?? 3);
  $("docSetupMarginBottom").value = String(preset?.marginBottomCm ?? 3);
  $("docSetupColsSelect").value = String(preset?.journalColumns || 1);
  $("docSetupModal").classList.add("open");
}

function openEditDocModal() {
  const d = studio.documents.find((x) => x.id === studio.activeDocId);
  if (!d) return;
  pendingDocPreset = null;
  $("docSetupTitle").textContent = "Pengaturan Cover & Format Naskah";
  $("docSetupIdInput").value = d.id;
  $("docSetupTypeSelect").value = d.docType;
  $("docSetupCampusSelect").value = d.campusTemplate || "SN-Dikti";
  $("docSetupTitleInput").value = d.title || "";
  $("docSetupSubtitleInput").value = d.subtitle || "";
  $("docSetupCourseInput").value = d.courseName || "";
  $("docSetupAuthorInput").value = d.authorName || "";
  $("docSetupNimInput").value = d.nim || "";
  $("docSetupLecturerInput").value = d.lecturerName || "";
  $("docSetupProdiInput").value = d.studyProgram || "";
  $("docSetupFacultyInput").value = d.faculty || "";
  $("docSetupCampusNameInput").value = d.campusName || "";
  $("docSetupYearInput").value = d.year || String(new Date().getFullYear());
  $("docSetupCitationSelect").value = d.citationStyle || "APA7";
  $("docSetupFontSelect").value = d.fontName || "Times New Roman";
  $("docSetupFontSizeInput").value = String(d.fontSizePt || 12);
  $("docSetupSpacingInput").value = String(d.lineSpacing || 1.5);
  $("docSetupMarginTop").value = String(d.marginTopCm ?? 4);
  $("docSetupMarginLeft").value = String(d.marginLeftCm ?? 4);
  $("docSetupMarginRight").value = String(d.marginRightCm ?? 3);
  $("docSetupMarginBottom").value = String(d.marginBottomCm ?? 3);
  $("docSetupColsSelect").value = String(d.journalColumns || 1);
  $("docSetupModal").classList.add("open");
}

async function saveDocSetup() {
  if (!studio.user) return;
  const uid = studio.user.uid;
  const existingId = $("docSetupIdInput").value.trim();
  const title = $("docSetupTitleInput").value.trim();
  if (!title) {
    showToast("Judul naskah wajib diisi.");
    return;
  }
  const docType = ["MAKALAH", "JURNAL", "SKRIPSI"].includes($("docSetupTypeSelect").value)
    ? $("docSetupTypeSelect").value
    : "MAKALAH";
  const clampNum = (val, min, max, fallback) => {
    const n = Number(val);
    return Number.isFinite(n) ? Math.max(min, Math.min(max, n)) : fallback;
  };
  const selectedCampusTpl = ($("docSetupCampusSelect").value || "SN-Dikti").slice(0, 40);
  if (isDosenOnlyPreset(selectedCampusTpl, pendingDocPreset) && !isDosenOrAdmin()) {
    showToast("Template RPS OBE hanya dapat digunakan oleh akun Dosen terverifikasi.");
    return;
  }
  const meta = {
    title: title.slice(0, 300),
    subtitle: $("docSetupSubtitleInput").value.trim().slice(0, 300),
    courseName: $("docSetupCourseInput").value.trim().slice(0, 150),
    authorName: $("docSetupAuthorInput").value.trim().slice(0, 120),
    nim: $("docSetupNimInput").value.trim().slice(0, 40),
    lecturerName: $("docSetupLecturerInput").value.trim().slice(0, 120),
    studyProgram: $("docSetupProdiInput").value.trim().slice(0, 120),
    faculty: $("docSetupFacultyInput").value.trim().slice(0, 120),
    campusName: $("docSetupCampusNameInput").value.trim().slice(0, 150),
    year: ($("docSetupYearInput").value.trim() || String(new Date().getFullYear())).slice(0, 10),
    campusTemplate: selectedCampusTpl,
    citationStyle: ["APA7", "IEEE", "CHICAGO", "HARVARD"].includes($("docSetupCitationSelect").value) ? $("docSetupCitationSelect").value : "APA7",
    citationMode: pendingDocPreset?.citationMode === "FOOTNOTE" ? "FOOTNOTE" : "IN_TEXT",
    logoPosition: "ABOVE_TITLE",
    logoSizeCm: 3.0,
    journalColumns: Number($("docSetupColsSelect").value) === 2 ? 2 : 1,
    fontName: ($("docSetupFontSelect").value || "Times New Roman").slice(0, 60),
    fontSizePt: Math.round(clampNum($("docSetupFontSizeInput").value, 10, 14, 12)),
    lineSpacing: clampNum($("docSetupSpacingInput").value, 1.0, 2.5, 1.5),
    marginTopCm: clampNum($("docSetupMarginTop").value, 1.0, 6.0, 4.0),
    marginLeftCm: clampNum($("docSetupMarginLeft").value, 1.0, 6.0, 3.0),
    marginRightCm: clampNum($("docSetupMarginRight").value, 1.0, 6.0, 3.0),
    marginBottomCm: clampNum($("docSetupMarginBottom").value, 1.0, 6.0, 3.0),
    customTemplateAttached: Boolean(pendingDocPreset?.isCustom),
    customTemplateName: (pendingDocPreset?.name || "").slice(0, 150),
    includeKataPengantar: docType !== "JURNAL" && selectedCampusTpl !== "RPS_OBE_DOSEN",
    updatedAt: serverTimestamp()
  };

  try {
    if (existingId) {
      await updateDoc(doc(db, "users", uid, "documents", existingId), meta);
      $("docSetupModal").classList.remove("open");
      showToast("Pengaturan naskah diperbarui.");
      return;
    }

    const docId = safeId("doc");
    const defaultSecs = getDefaultSections(docType, meta.campusTemplate);
    const totalInitWords = defaultSecs.reduce((acc, sec) => acc + countWords(sec.content || ""), 0);
    const targetWords = docType === "SKRIPSI" ? 12000 : docType === "JURNAL" ? 3500 : 2500;
    const batch = writeBatch(db);
    batch.set(doc(db, "users", uid, "documents", docId), {
      userId: uid,
      docType,
      ...meta,
      wordCount: totalInitWords,
      targetWords,
      sectionCount: defaultSecs.length,
      completedSections: 0,
      status: "DRAFT",
      createdAt: serverTimestamp()
    });
    defaultSecs.forEach((sec, idx) => {
      const secContent = sec.content || "";
      batch.set(doc(db, "users", uid, "documents", docId, "sections", `sec_${idx + 1}`), {
        userId: uid,
        docId,
        orderIndex: idx,
        chapterGroup: sec.chapterGroup,
        sectionTitle: sec.sectionTitle,
        content: secContent,
        wordCount: countWords(secContent),
        completed: false,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
    });
    await batch.commit();
    $("docSetupModal").classList.remove("open");
    selectDocument(docId);
    window.__SK_SWITCH_TAB__?.("editor");
    showToast(`Naskah "${title}" siap ditulis & tersinkron ke Android!`);
  } catch (err) {
    showToast("Gagal menyimpan naskah: " + (err?.message || ""));
  }
}

async function saveCurrentSection(silent = false, overrideText = null) {
  if (!studio.user || !studio.activeDocId || !studio.activeSectionId) return;
  const uid = studio.user.uid;
  const sec = studio.sections.find((s) => s.id === studio.activeSectionId);
  if (!sec) return;
  const content = overrideText !== null ? overrideText : ($("editorContentInput")?.value ?? "");
  const trimmed = content.slice(0, 149000);
  const completed = Boolean($("editorCompleteCheckbox")?.checked);
  const wc = countWords(trimmed);

  try {
    await updateDoc(doc(db, "users", uid, "documents", studio.activeDocId, "sections", sec.id), {
      orderIndex: sec.orderIndex,
      chapterGroup: sec.chapterGroup,
      sectionTitle: sec.sectionTitle,
      content: trimmed,
      wordCount: wc,
      completed,
      updatedAt: serverTimestamp()
    });
    const updatedSections = studio.sections.map((s) => s.id === sec.id ? { ...s, content: trimmed, wordCount: wc, completed } : s);
    const stats = recalcDocStats(updatedSections);
    await updateDoc(doc(db, "users", uid, "documents", studio.activeDocId), {
      wordCount: stats.wordCount,
      targetWords: studio.documents.find((d) => d.id === studio.activeDocId)?.targetWords || 2000,
      sectionCount: stats.sectionCount,
      completedSections: stats.completedSections,
      status: stats.completedSections >= stats.sectionCount && stats.sectionCount > 0 ? "COMPLETED" : "DRAFT",
      updatedAt: serverTimestamp()
    });
    if (!silent) showToast(`Bab disimpan (${wc} kata).`);
  } catch (err) {
    if (!silent) showToast("Gagal menyimpan bab: " + (err?.message || ""));
  }
}

export function bindStudioEvents() {
  const launchDosenRpsDoc = () => {
    if (!isDosenOrAdmin()) {
      showToast("Template RPS OBE hanya dapat digunakan oleh akun Dosen terverifikasi.");
      return;
    }
    openNewDocModal("SKRIPSI", {
      name: "Wajib IAZ — Perangkat Pembelajaran & RPS OBE (Khusus Dosen)",
      category: "RPS_DOSEN",
      isDosenOnly: true,
      docType: "SKRIPSI",
      campusTemplate: "RPS_OBE_DOSEN",
      institution: "Institut KH. Abu Zairi, Bondowoso",
      defaultTitle: "Perangkat Pembelajaran OBE — Ekonomi Kepesantrenan",
      defaultSubtitle: "Kontrak Perkuliahan, Analisis Pembelajaran, RPS 16 Minggu, Rubrik CPMK & RTM (PjBL)",
      defaultCourseName: "Ekonomi Kepesantrenan",
      defaultFaculty: "Fakultas Ekonomi dan Bisnis Islam",
      defaultStudyProgram: "Program Studi Ekonomi Syariah (S1)",
      fontName: "Times New Roman",
      fontSizePt: 11,
      lineSpacing: 1.15,
      marginTopCm: 2.5,
      marginLeftCm: 2.5,
      marginRightCm: 2.5,
      marginBottomCm: 2.5,
      citationStyle: "APA7",
      journalColumns: 1
    });
  };
  $("newDosenRpsDocBtn")?.addEventListener("click", launchDosenRpsDoc);
  $("berandaDosenRpsBtn")?.addEventListener("click", launchDosenRpsDoc);
  $("berandaMandatoryIazGrid")?.addEventListener("click", (e) => {
    const btn = e.target.closest("[data-open-iaz-tpl]");
    if (!btn) return;
    const tplId = btn.getAttribute("data-open-iaz-tpl") || "";
    if (tplId === "RPS_OBE_DOSEN") {
      launchDosenRpsDoc();
      return;
    }
    const found = BUILTIN_TEMPLATES.find((t) => t.campusTemplate === tplId);
    openNewDocModal("SKRIPSI", found || { campusTemplate: tplId, docType: "SKRIPSI" });
  });
  $("berandaIazAiBar")?.addEventListener("click", (e) => {
    const btn = e.target.closest("[data-beranda-iaz-ai]");
    if (!btn) return;
    if (!isDosenOrAdmin()) {
      showToast("Fitur tulis otomatis AI hanya untuk Dosen dan Admin.");
      return;
    }
    window.__SK_OPEN_AUTOWRITER_PROMPT__?.(btn.getAttribute("data-beranda-iaz-ai") || "");
  });

  // Dashboard quick create & profile
  $("btnNewMakalah")?.addEventListener("click", () => openNewDocModal("MAKALAH"));
  $("btnNewJurnal")?.addEventListener("click", () => openNewDocModal("JURNAL"));
  $("btnNewSkripsi")?.addEventListener("click", () => openNewDocModal("SKRIPSI"));
  $("btnEditProfile")?.addEventListener("click", () => {
    const p = studio.profile || {};
    $("profNameInput").value = p.displayName || studio.user?.displayName || "";
    $("profUniInput").value = p.university || "";
    $("profProdiInput").value = p.studyProgram || "";
    $("profNimInput").value = p.nim || "";
    $("profGoalInput").value = String(p.dailyWordGoal || 500);
    $("profileModal").classList.add("open");
  });
  $("saveProfileBtn")?.addEventListener("click", async () => {
    if (!studio.user) return;
    try {
      await updateDoc(doc(db, "users", studio.user.uid), {
        displayName: ($("profNameInput").value.trim() || "Pengguna").slice(0, 100),
        email: (studio.user.email || "").toLowerCase().slice(0, 150),
        university: $("profUniInput").value.trim().slice(0, 150),
        studyProgram: $("profProdiInput").value.trim().slice(0, 150),
        nim: $("profNimInput").value.trim().slice(0, 40),
        dailyWordGoal: Math.max(100, Math.min(50000, Number($("profGoalInput").value) || 500)),
        updatedAt: serverTimestamp()
      });
      $("profileModal").classList.remove("open");
      showToast("Profil akademik disimpan & tersinkron.");
    } catch (err) {
      showToast("Gagal menyimpan profil: " + (err?.message || ""));
    }
  });

  // Campus preset auto-fill inside doc setup modal
  $("docSetupCampusSelect")?.addEventListener("change", (e) => {
    const p = CAMPUS_PRESETS.find((x) => x.id === e.target.value);
    if (!p) return;
    if (p.dosenOnly && !isDosenOrAdmin()) {
      showToast("Template RPS OBE hanya dapat digunakan oleh akun Dosen terverifikasi.");
      e.target.value = "SN-Dikti";
      return;
    }
    $("docSetupMarginTop").value = String(p.top);
    $("docSetupMarginLeft").value = String(p.left);
    $("docSetupMarginRight").value = String(p.right);
    $("docSetupMarginBottom").value = String(p.bottom);
    $("docSetupFontSelect").value = p.font;
    $("docSetupFontSizeInput").value = String(p.size);
    $("docSetupSpacingInput").value = String(p.spacing);
    $("docSetupCitationSelect").value = p.citation;
    $("docSetupColsSelect").value = String(p.cols);
  });
  $("confirmDocSetupBtn")?.addEventListener("click", saveDocSetup);

  // Editor controls
  $("editorDocSelect")?.addEventListener("change", (e) => selectDocument(e.target.value));
  $("editorSettingsBtn")?.addEventListener("click", openEditDocModal);
  $("editorSaveBtn")?.addEventListener("click", () => saveCurrentSection(false));
  $("editorCleanEydBtn")?.addEventListener("click", () => {
    const ta = $("editorContentInput");
    if (!ta) return;
    ta.value = cleanIndonesianAcademicText(ta.value);
    $("editorSectionWordCount").textContent = `${countWords(ta.value)} kata`;
    showToast("Format teks dirapikan sesuai EYD V.");
  });
  $("editorCompleteCheckbox")?.addEventListener("change", () => saveCurrentSection(false));
  $("editorContentInput")?.addEventListener("input", (e) => {
    $("editorSectionWordCount").textContent = `${countWords(e.target.value)} kata`;
    clearTimeout(studio.dirtyTimer);
    studio.dirtyTimer = setTimeout(() => saveCurrentSection(true), 2200);
  });
  $("editorAiAssistBtn")?.addEventListener("click", async () => {
    const docObj = studio.documents.find((d) => d.id === studio.activeDocId);
    const sec = studio.sections.find((s) => s.id === studio.activeSectionId);
    if (!docObj || !sec) return;
    const tplId = String(docObj.campusTemplate || "").trim();
    const isDosenOrAdmin = studio.role === "DOSEN" || studio.role === "ADMIN" || studio.isAdmin;
    if (tplId === "RPS_OBE_DOSEN" && !isDosenOrAdmin) {
      showToast("Template Wajib IAZ RPS OBE hanya dapat diproses dengan AI oleh akun Dosen atau Admin.");
      return;
    }
    const btn = $("editorAiAssistBtn");
    btn.disabled = true;
    btn.textContent = "Menyusun Draf...";
    try {
      const refText = studio.references.length
        ? studio.references.slice(0, 8).map((r, i) => `- ${formatBibliographyEntry(r, docObj.citationStyle || "APA7", i + 1)}`).join("\n")
        : "Belum ada referensi tersimpan. Jangan mengarang nama peneliti atau DOI palsu.";
      let templateNote = "";
      if (tplId === "RPS_OBE_DOSEN") {
        templateNote = "\nKetentuan Template Wajib IAZ — Perangkat Pembelajaran & RPS OBE (Khusus Dosen/Admin): pertahankan format tabel Markdown (| ... |) bila bagian berupa Identitas MK/RPS, Matriks 16 Minggu (WAJIB 16 baris Mg 1–16 dengan TOTAL BOBOT TEPAT 100%, UTS Mg 8 = 15%, UAS Mg 16 = 15%, Case Study Mg 5 = 10%, PjBL Mg 14 = 10%, lainnya 5%), Rubrik Penilaian CPMK skala 0–100, atau RTM PjBL. Jangan mengarang NIDN, nama pejabat, atau DOI palsu.";
      } else if (tplId === "LAPORAN_PKM_IAZ") {
        templateNote = "\nKetentuan Template Wajib IAZ — Laporan Kegiatan PKM (BAB I–IV): tulis formal, aplikatif, tanpa mengarang angka lapangan, tanggal, nominal anggaran, atau nomor SK (gunakan placeholder [...] bila belum diisi).";
      } else if (tplId === "PROPOSAL_SKRIPSI_IAZ") {
        templateNote = "\nKetentuan Template Wajib IAZ — Proposal Skripsi (BAB I–III): gunakan APA 7 hanya dari referensi tersedia. Untuk Penelitian Terdahulu wajib tabel Markdown 6 kolom (No | Peneliti (Tahun) — Judul | Metode | Hasil Penelitian | Persamaan | Perbedaan). Jangan mengarang NUPTK atau data lapangan.";
      } else if (tplId === "PROPOSAL_PENELITIAN_IKHAS") {
        templateNote = "\nKetentuan Template Wajib IAZ — Proposal Penelitian LP2M (A–M): gunakan APA 7 dari referensi tersedia. Untuk Jadwal Kerja wajib tabel Bulan I–IV dengan tanda ✓. Jangan mengarang pagu nominal atau DOI palsu.";
      } else if (tplId === "PROPOSAL_PKM_IAZ") {
        templateNote = "\nKetentuan Template Wajib IAZ — Proposal PKM LP2M (A–P): gunakan APA 7 dari referensi tersedia. Pertahankan tabel Markdown untuk Jadwal Kerja Bulan I–IV, Rencana Anggaran 6 komponen, dan Tim Pelaksana. Jangan mengarang nominal/NIDN palsu.";
      }
      const prompt = `Tulis isi bab akademik Bahasa Indonesia baku (EYD V), alami, tanpa simbol Markdown (**, ###, *). Jika struktur membutuhkan tabel, gunakan tabel Markdown baku (| kolom | kolom |).\nDokumen: ${docObj.docType} — "${docObj.title}"\nBab: ${sec.chapterGroup}\nSubbab: ${sec.sectionTitle}\nGaya Sitasi: ${docObj.citationStyle}${templateNote}\nReferensi tersedia:\n${refText}\n\nTulis isi bagian secara mendalam, terstruktur, dan langsung tanpa mengulang judul bab/subbab.`;
      const { text } = await generateAcademicAiText(prompt);
      await insertTextIntoActiveSection(text);
    } catch (err) {
      showToast("AI belum aktif/gagal: " + (err?.message || "Periksa Firebase AI Logic di Console."));
    } finally {
      btn.disabled = false;
      btn.textContent = "Bantu Draf AI";
    }
  });
  $("editorAddSectionBtn")?.addEventListener("click", async () => {
    if (!studio.user || !studio.activeDocId) return;
    const title = window.prompt("Nama subbab baru:", "Subbab Tambahan");
    if (!title || !title.trim()) return;
    const chapter = window.prompt("Kelompok Bab:", studio.sections[studio.sections.length - 1]?.chapterGroup || "BAB TAMBAHAN") || "LAMPIRAN";
    const secId = safeId("sec");
    try {
      await setDoc(doc(db, "users", studio.user.uid, "documents", studio.activeDocId, "sections", secId), {
        userId: studio.user.uid,
        docId: studio.activeDocId,
        orderIndex: studio.sections.length,
        chapterGroup: chapter.trim().slice(0, 100),
        sectionTitle: title.trim().slice(0, 150),
        content: "",
        wordCount: 0,
        completed: false,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
      studio.activeSectionId = secId;
      showToast("Subbab baru ditambahkan.");
    } catch (err) {
      showToast("Gagal menambah subbab: " + (err?.message || ""));
    }
  });

  // Exporters (Editor & Studio)
  const runExport = (kind) => {
    const docObj = studio.documents.find((d) => d.id === studio.activeDocId);
    if (!docObj) {
      showToast("Pilih naskah terlebih dahulu.");
      return;
    }
    if (kind === "docx") exportDocumentToDocx(docObj, studio.sections, studio.references);
    if (kind === "html") exportDocumentToHtml(docObj, studio.sections, studio.references);
    if (kind === "txt") exportDocumentToTxt(docObj, studio.sections, studio.references);
    if (kind === "pdf") printDocumentAsPdf(docObj, studio.sections, studio.references);
  };
  $("editorExportDocxBtn")?.addEventListener("click", () => runExport("docx"));
  $("editorExportPdfBtn")?.addEventListener("click", () => runExport("pdf"));
  $("studioExportDocxBtn")?.addEventListener("click", () => runExport("docx"));
  $("studioExportPdfBtn")?.addEventListener("click", () => runExport("pdf"));
  $("studioExportHtmlBtn")?.addEventListener("click", () => runExport("html"));
  $("studioExportTxtBtn")?.addEventListener("click", () => runExport("txt"));

  // Research search & DOI verification
  const doSearch = async () => {
    const q = $("researchQueryInput")?.value.trim();
    if (!q) {
      showToast("Masukkan kata kunci pencarian jurnal.");
      return;
    }
    const filter = $("researchFilterSelect")?.value || "ALL";
    const btn = $("researchSearchBtn");
    btn.disabled = true;
    btn.textContent = "Mencari...";
    try {
      studio.searchResults = await searchAcademicPapers(q, filter);
      renderSearchResults();
      showToast(`Ditemukan ${studio.searchResults.length} jurnal ber-DOI.`);
    } catch (err) {
      showToast("Pencarian gagal: " + (err?.message || ""));
    } finally {
      btn.disabled = false;
      btn.textContent = "Cari Jurnal";
    }
  };
  $("researchSearchBtn")?.addEventListener("click", doSearch);
  $("researchQueryInput")?.addEventListener("keydown", (e) => {
    if (e.key === "Enter") doSearch();
  });
  $("verifyDoiBtn")?.addEventListener("click", async () => {
    const doi = $("manualRefDoiInput")?.value.trim();
    if (!doi) return;
    const ok = await verifyDoiLive(doi);
    showToast(ok ? "DOI valid & terverifikasi di Crossref!" : "DOI tidak ditemukan di Crossref.");
  });
  $("addManualRefBtn")?.addEventListener("click", async () => {
    if (!studio.user || !studio.activeDocId) {
      showToast("Pilih naskah terlebih dahulu.");
      return;
    }
    const title = $("manualRefTitleInput").value.trim();
    const authors = $("manualRefAuthorsInput").value.trim();
    if (!title || !authors) {
      showToast("Judul & Penulis referensi wajib diisi.");
      return;
    }
    const doi = $("manualRefDoiInput").value.trim();
    const verified = doi ? await verifyDoiLive(doi) : false;
    try {
      await setDoc(doc(db, "users", studio.user.uid, "documents", studio.activeDocId, "references", safeId("ref")), {
        userId: studio.user.uid,
        docId: studio.activeDocId,
        title: title.slice(0, 400),
        authors: authors.slice(0, 300),
        year: $("manualRefYearInput").value.trim().slice(0, 10),
        journalName: $("manualRefJournalInput").value.trim().slice(0, 250),
        publisherCity: "",
        volume: "",
        issue: "",
        pages: "",
        doi: doi.slice(0, 150),
        doiVerified: verified,
        sourceDb: "Manual",
        directQuote: "",
        quotePageNote: "",
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
      $("manualRefTitleInput").value = "";
      $("manualRefAuthorsInput").value = "";
      $("manualRefDoiInput").value = "";
      showToast("Referensi ditambahkan ke naskah.");
    } catch (err) {
      showToast("Gagal menyimpan referensi: " + (err?.message || ""));
    }
  });
  $("copyBibBtn")?.addEventListener("click", async () => {
    const txt = $("bibPreviewBox")?.textContent || "";
    try {
      await navigator.clipboard.writeText(txt);
      showToast("Daftar Pustaka disalin.");
    } catch { showToast("Gagal menyalin otomatis."); }
  });
  $("auditBibBtn")?.addEventListener("click", () => {
    const issues = [];
    if (!studio.references.length) {
      issues.push("Belum ada referensi tersimpan.");
    } else {
      const fullBody = studio.sections.map((s) => s.content || "").join(" ").toLowerCase();
      studio.references.forEach((r, i) => {
        const miss = [];
        if (!r.year) miss.push("tahun");
        if (!r.journalName) miss.push("nama jurnal");
        if (!r.doi) miss.push("DOI");
        const firstAuthor = String(r.authors || "").split(/[;,]/)[0].trim().toLowerCase();
        const cited = firstAuthor && fullBody.includes(firstAuthor);
        if (miss.length || !cited) {
          issues.push(`${i + 1}. "${r.title.slice(0, 48)}..." → ${miss.length ? "Kurang: " + miss.join(", ") : ""}${!cited ? " (Belum disitir di teks)" : ""}`);
        }
      });
    }
    const box = $("bibAuditOutput");
    if (box) {
      box.classList.remove("hidden");
      box.textContent = issues.length ? issues.join("\n") : "Semua referensi lengkap dan sudah disitir di naskah!";
    }
  });

  // Diagram Studio & Paraphrase
  $("generateDiagramBtn")?.addEventListener("click", () => {
    const title = $("diagramTitleInput")?.value.trim() || "Alur Penelitian";
    const steps = $("diagramStepsInput")?.value || "";
    const type = $("diagramTypeSelect")?.value || "ALUR_PENELITIAN";
    const { svg, nodesCount } = buildDiagramSvg(title, steps, type);
    studio.lastSvg = svg;
    studio.lastSvgNodes = nodesCount;
    const prev = $("diagramPreviewCanvas");
    if (prev) prev.innerHTML = svg;
    showToast(`Diagram dibuat (${nodesCount} node).`);
  });
  $("saveDiagramBtn")?.addEventListener("click", async () => {
    if (!studio.user || !studio.activeDocId) {
      showToast("Pilih naskah terlebih dahulu.");
      return;
    }
    if (!studio.lastSvg) {
      $("generateDiagramBtn")?.click();
    }
    const title = $("diagramTitleInput")?.value.trim() || "Diagram Akademik";
    const type = $("diagramTypeSelect")?.value || "ALUR_PENELITIAN";
    try {
      await setDoc(doc(db, "users", studio.user.uid, "documents", studio.activeDocId, "diagrams", safeId("diag")), {
        userId: studio.user.uid,
        docId: studio.activeDocId,
        title: title.slice(0, 200),
        diagramType: ["KERANGKA_PEMIKIRAN", "ALUR_PENELITIAN", "ARSITEKTUR", "CUSTOM"].includes(type) ? type : "CUSTOM",
        svgContent: studio.lastSvg.slice(0, 99000),
        nodesCount: Math.max(1, Math.min(50, studio.lastSvgNodes || 1)),
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
      showToast("Diagram disimpan ke Firestore & tersinkron ke Android!");
    } catch (err) {
      showToast("Gagal menyimpan diagram: " + (err?.message || ""));
    }
  });
  $("paraphraseCleanBtn")?.addEventListener("click", () => {
    const input = $("paraphraseInput")?.value || "";
    $("paraphraseOutput").value = cleanIndonesianAcademicText(input);
    showToast("Teks dirapikan sesuai kaidah EYD V.");
  });
  $("paraphraseAiBtn")?.addEventListener("click", async () => {
    const input = $("paraphraseInput")?.value.trim();
    if (!input) {
      showToast("Masukkan teks yang ingin diparafrase.");
      return;
    }
    const btn = $("paraphraseAiBtn");
    btn.disabled = true;
    btn.textContent = "Memproses...";
    try {
      const prompt = `Parafrasekan teks akademik berikut ke dalam Bahasa Indonesia baku sesuai EYD V agar bebas plagiasi, tetap mempertahankan makna ilmiah asli, alami seperti tulisan dosen/peneliti manusia, tanpa simbol Markdown (**, ###).\n\nTeks:\n${input}`;
      const { text } = await generateAcademicAiText(prompt);
      $("paraphraseOutput").value = text;
      showToast("Parafrase AI selesai.");
    } catch (err) {
      showToast("AI belum aktif/gagal: " + (err?.message || ""));
    } finally {
      btn.disabled = false;
      btn.textContent = "Parafrase AI";
    }
  });

  // Delegated click actions
  document.addEventListener("click", async (e) => {
    const t = e.target.closest("button");
    if (!t) return;

    if (t.dataset.skOpenDoc) {
      selectDocument(t.dataset.skOpenDoc);
      window.__SK_SWITCH_TAB__?.("editor");
    } else if (t.dataset.skDocxDoc) {
      const id = t.dataset.skDocxDoc;
      if (id !== studio.activeDocId) {
        selectDocument(id);
        setTimeout(() => {
          const d = studio.documents.find((x) => x.id === id);
          if (d) exportDocumentToDocx(d, studio.sections, studio.references);
        }, 650);
      } else {
        const d = studio.documents.find((x) => x.id === id);
        if (d) exportDocumentToDocx(d, studio.sections, studio.references);
      }
    } else if (t.dataset.skDelDoc) {
      if (!window.confirm("Hapus naskah ini beserta semua babnya?")) return;
      try {
        await deleteDoc(doc(db, "users", studio.user.uid, "documents", t.dataset.skDelDoc));
        showToast("Naskah dihapus.");
      } catch (err) {
        showToast("Gagal menghapus: " + (err?.message || ""));
      }
    } else if (t.dataset.skPickSec) {
      await saveCurrentSection(true);
      studio.activeSectionId = t.dataset.skPickSec;
      const ta = $("editorContentInput");
      const next = studio.sections.find((s) => s.id === studio.activeSectionId);
      if (ta && next) ta.value = next.content || "";
      renderEditor();
    } else if (t.dataset.skSaveRef !== undefined) {
      if (!studio.user || !studio.activeDocId) {
        showToast("Pilih atau buat naskah di Beranda terlebih dahulu.");
        return;
      }
      const r = studio.searchResults[Number(t.dataset.skSaveRef)];
      if (!r) return;
      try {
        await setDoc(doc(db, "users", studio.user.uid, "documents", studio.activeDocId, "references", safeId("ref")), {
          userId: studio.user.uid,
          docId: studio.activeDocId,
          ...r,
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp()
        });
        showToast("Referensi DOI disimpan ke naskah!");
      } catch (err) {
        showToast("Gagal menyimpan referensi: " + (err?.message || ""));
      }
    } else if (t.dataset.skCopyCite) {
      const r = studio.references.find((x) => x.id === t.dataset.skCopyCite);
      const docObj = studio.documents.find((d) => d.id === studio.activeDocId);
      if (!r) return;
      const idx = studio.references.indexOf(r) + 1;
      const txt = formatInTextCitation(r, docObj?.citationStyle || "APA7", idx);
      try { await navigator.clipboard.writeText(txt); showToast(`Sitasi disalin: ${txt}`); } catch { showToast(txt); }
    } else if (t.dataset.skInsertCite) {
      const r = studio.references.find((x) => x.id === t.dataset.skInsertCite);
      const docObj = studio.documents.find((d) => d.id === studio.activeDocId);
      if (!r) return;
      const idx = studio.references.indexOf(r) + 1;
      const cite = formatInTextCitation(r, docObj?.citationStyle || "APA7", idx);
      await insertTextIntoActiveSection(cite);
    } else if (t.dataset.skDelRef) {
      try {
        await deleteDoc(doc(db, "users", studio.user.uid, "documents", studio.activeDocId, "references", t.dataset.skDelRef));
        showToast("Referensi dihapus.");
      } catch (err) { showToast("Gagal menghapus: " + (err?.message || "")); }
    } else if (t.dataset.skDlSvg) {
      const d = studio.diagrams.find((x) => x.id === t.dataset.skDlSvg);
      if (!d) return;
      const blob = new Blob([d.svgContent || ""], { type: "image/svg+xml;charset=utf-8" });
      const url = URL.createObjectURL(blob);
      const a = document.createElement("a");
      a.href = url;
      a.download = `${(d.title || "diagram").replace(/[^a-zA-Z0-9_-]+/g, "_")}.svg`;
      a.click();
      setTimeout(() => URL.revokeObjectURL(url), 60000);
    } else if (t.dataset.skDelDiag) {
      try {
        await deleteDoc(doc(db, "users", studio.user.uid, "documents", studio.activeDocId, "diagrams", t.dataset.skDelDiag));
        showToast("Diagram dihapus.");
      } catch (err) { showToast("Gagal menghapus: " + (err?.message || "")); }
    }
  });
}
