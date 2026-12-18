import {
  AcademicDocument,
  CampusTemplateKey,
  DiagramItem,
  DocumentSection,
  DocumentStatus,
  ReferenceItem,
  UserProfile,
} from "../types/academic";
import { countWords, sectionsFor } from "./templates";

const KEY_SESSION = "skripsiku_session_v1";
const KEY_PROFILES = "skripsiku_profiles_v1";
const KEY_DOCS = "skripsiku_docs_v1";
const KEY_SECTIONS = "skripsiku_sections_v1";
const KEY_REFS = "skripsiku_refs_v1";
const KEY_DIAGRAMS = "skripsiku_diagrams_v1";
const KEY_TEMPLATE_PREFIX = "skripsiku_tpl_v1_";

export interface SessionUser {
  uid: string;
  displayName: string;
  email: string;
}

function readJson<T>(key: string, fallback: T): T {
  try {
    const raw = localStorage.getItem(key);
    if (!raw) return fallback;
    return JSON.parse(raw) as T;
  } catch {
    return fallback;
  }
}

function writeJson(key: string, value: unknown) {
  localStorage.setItem(key, JSON.stringify(value));
}

function uidGen(prefix: string): string {
  if (typeof crypto !== "undefined" && crypto.randomUUID) {
    return `${prefix}_${crypto.randomUUID().slice(0, 12)}`;
  }
  return `${prefix}_${Date.now()}_${Math.random().toString(36).slice(2, 8)}`;
}

export function getSessionUser(): SessionUser | null {
  return readJson<SessionUser | null>(KEY_SESSION, null);
}

export function signInUser(displayName: string, email: string): SessionUser {
  const cleanEmail = email.trim() || "mahasiswa@kampus.ac.id";
  const cleanName = displayName.trim() || cleanEmail.split("@")[0] || "Mahasiswa";
  const uid = `user_${btoa(unescape(encodeURIComponent(cleanEmail.toLowerCase()))).replace(/[^a-zA-Z0-9]/g, "").slice(0, 16) || "demo"}`;
  const user: SessionUser = { uid, displayName: cleanName, email: cleanEmail };
  writeJson(KEY_SESSION, user);
  ensureProfileInitialized(user);
  return user;
}

export function signOutUser() {
  localStorage.removeItem(KEY_SESSION);
}

export function ensureProfileInitialized(user: SessionUser): UserProfile {
  const all = readJson<Record<string, UserProfile>>(KEY_PROFILES, {});
  if (all[user.uid]) return all[user.uid];
  const now = Date.now();
  const profile: UserProfile = {
    userId: user.uid,
    displayName: user.displayName || "Mahasiswa",
    email: user.email || "",
    university: "",
    studyProgram: "",
    nim: "",
    dailyWordGoal: 500,
    totalWordsWritten: 0,
    createdAt: now,
    updatedAt: now,
  };
  all[user.uid] = profile;
  writeJson(KEY_PROFILES, all);
  return profile;
}

export function getUserProfile(userId: string): UserProfile | null {
  const all = readJson<Record<string, UserProfile>>(KEY_PROFILES, {});
  return all[userId] ?? null;
}

export function updateUserProfile(
  userId: string,
  displayName: string,
  university: string,
  studyProgram: string,
  nim: string,
  dailyWordGoal: number
): UserProfile {
  const all = readJson<Record<string, UserProfile>>(KEY_PROFILES, {});
  const existing = all[userId];
  const now = Date.now();
  const updated: UserProfile = {
    userId,
    displayName: displayName.trim().slice(0, 100) || "Mahasiswa",
    email: existing?.email ?? "",
    university: university.trim().slice(0, 150),
    studyProgram: studyProgram.trim().slice(0, 150),
    nim: nim.trim().slice(0, 40),
    dailyWordGoal: Math.max(100, Math.min(50000, dailyWordGoal || 500)),
    totalWordsWritten: existing?.totalWordsWritten ?? 0,
    createdAt: existing?.createdAt ?? now,
    updatedAt: now,
  };
  all[userId] = updated;
  writeJson(KEY_PROFILES, all);
  return updated;
}

export function listDocuments(userId: string): AcademicDocument[] {
  const all = readJson<AcademicDocument[]>(KEY_DOCS, []);
  return all
    .filter((d) => d.userId === userId)
    .sort((a, b) => b.updatedAt - a.updatedAt);
}

export function createDocumentWithSections(
  userId: string,
  input: Omit<
    AcademicDocument,
    | "id"
    | "userId"
    | "wordCount"
    | "targetWords"
    | "sectionCount"
    | "completedSections"
    | "status"
    | "createdAt"
    | "updatedAt"
  >
): { doc: AcademicDocument; sections: DocumentSection[] } {
  const now = Date.now();
  const docId = uidGen("doc");
  const blueprints = sectionsFor(input.docType);

  const newSections: DocumentSection[] = blueprints.map((bp, idx) => ({
    id: uidGen("sec"),
    userId,
    docId,
    orderIndex: idx,
    chapterGroup: bp.chapterGroup,
    sectionTitle: bp.sectionTitle,
    content: "",
    wordCount: 0,
    completed: false,
    createdAt: now,
    updatedAt: now,
  }));

  const newDoc: AcademicDocument = {
    ...input,
    id: docId,
    userId,
    title: input.title.trim().slice(0, 300) || "Naskah Akademik Baru",
    subtitle: input.subtitle.trim().slice(0, 300),
    courseName: input.courseName.trim().slice(0, 150),
    authorName: input.authorName.trim().slice(0, 120),
    nim: input.nim.trim().slice(0, 40),
    lecturerName: input.lecturerName.trim().slice(0, 120),
    studyProgram: input.studyProgram.trim().slice(0, 120),
    faculty: input.faculty.trim().slice(0, 120),
    campusName: input.campusName.trim().slice(0, 150),
    year: input.year.trim().slice(0, 10) || "2026",
    campusTemplate: (input.campusTemplate || "STANDAR_MAKALAH") as CampusTemplateKey,
    wordCount: 0,
    targetWords: 3500,
    sectionCount: newSections.length,
    completedSections: 0,
    status: "DRAFT",
    createdAt: now,
    updatedAt: now,
  };

  const docs = readJson<AcademicDocument[]>(KEY_DOCS, []);
  docs.unshift(newDoc);
  writeJson(KEY_DOCS, docs);

  const allSecs = readJson<DocumentSection[]>(KEY_SECTIONS, []);
  allSecs.push(...newSections);
  writeJson(KEY_SECTIONS, allSecs);

  // Move any draft template to this docId
  const draftTpl = getStoredTemplateBase64("draft");
  if (draftTpl && input.customTemplateAttached) {
    saveStoredTemplateBase64(docId, draftTpl);
    localStorage.removeItem(`${KEY_TEMPLATE_PREFIX}draft`);
  }

  return { doc: newDoc, sections: newSections };
}

export function updateDocumentMetadata(updated: AcademicDocument): AcademicDocument {
  const docs = readJson<AcademicDocument[]>(KEY_DOCS, []);
  const now = Date.now();
  const nextDoc = { ...updated, updatedAt: now };
  const next = docs.map((d) => (d.id === updated.id ? nextDoc : d));
  writeJson(KEY_DOCS, next);
  return nextDoc;
}

export function deleteDocument(docId: string) {
  const docs = readJson<AcademicDocument[]>(KEY_DOCS, []);
  writeJson(
    KEY_DOCS,
    docs.filter((d) => d.id !== docId)
  );
  const secs = readJson<DocumentSection[]>(KEY_SECTIONS, []);
  writeJson(
    KEY_SECTIONS,
    secs.filter((s) => s.docId !== docId)
  );
  const refs = readJson<ReferenceItem[]>(KEY_REFS, []);
  writeJson(
    KEY_REFS,
    refs.filter((r) => r.docId !== docId)
  );
  const diags = readJson<DiagramItem[]>(KEY_DIAGRAMS, []);
  writeJson(
    KEY_DIAGRAMS,
    diags.filter((dg) => dg.docId !== docId)
  );
  localStorage.removeItem(`${KEY_TEMPLATE_PREFIX}${docId}`);
}

export function listSections(userId: string, docId: string): DocumentSection[] {
  const secs = readJson<DocumentSection[]>(KEY_SECTIONS, []);
  return secs
    .filter((s) => s.userId === userId && s.docId === docId)
    .sort((a, b) => a.orderIndex - b.orderIndex);
}

export function saveSectionContent(
  userId: string,
  docId: string,
  sectionId: string,
  content: string,
  completed: boolean
): { doc: AcademicDocument | null; sections: DocumentSection[] } {
  const allSecs = readJson<DocumentSection[]>(KEY_SECTIONS, []);
  const now = Date.now();
  const safeContent = content.slice(0, 150000);
  const secWordCount = countWords(safeContent);

  const nextAllSecs = allSecs.map((s) =>
    s.id === sectionId && s.docId === docId && s.userId === userId
      ? { ...s, content: safeContent, wordCount: secWordCount, completed, updatedAt: now }
      : s
  );
  writeJson(KEY_SECTIONS, nextAllSecs);

  const docSecs = nextAllSecs
    .filter((s) => s.docId === docId && s.userId === userId)
    .sort((a, b) => a.orderIndex - b.orderIndex);

  const totalWords = docSecs.reduce((acc, s) => acc + s.wordCount, 0);
  const completedCount = docSecs.filter((s) => s.completed).length;
  const newStatus: DocumentStatus =
    docSecs.length > 0 && completedCount >= docSecs.length
      ? "COMPLETED"
      : totalWords > 100
        ? "REVIEW"
        : "DRAFT";

  const docs = readJson<AcademicDocument[]>(KEY_DOCS, []);
  let updatedDoc: AcademicDocument | null = null;
  const nextDocs = docs.map((d) => {
    if (d.id === docId && d.userId === userId) {
      updatedDoc = {
        ...d,
        wordCount: totalWords,
        sectionCount: docSecs.length,
        completedSections: completedCount,
        status: newStatus,
        updatedAt: now,
      };
      return updatedDoc;
    }
    return d;
  });
  writeJson(KEY_DOCS, nextDocs);

  return { doc: updatedDoc, sections: docSecs };
}

export function listReferences(userId: string, docId: string): ReferenceItem[] {
  const refs = readJson<ReferenceItem[]>(KEY_REFS, []);
  return refs
    .filter((r) => r.userId === userId && r.docId === docId)
    .sort((a, b) => b.createdAt - a.createdAt);
}

export function addReference(
  userId: string,
  docId: string,
  item: Omit<ReferenceItem, "id" | "userId" | "docId" | "createdAt" | "updatedAt">
): ReferenceItem {
  const now = Date.now();
  const ref: ReferenceItem = {
    ...item,
    id: uidGen("ref"),
    userId,
    docId,
    title: item.title.trim().slice(0, 400) || "Referensi Ilmiah",
    authors: item.authors.trim().slice(0, 300) || "Penulis Tidak Tercantum",
    createdAt: now,
    updatedAt: now,
  };
  const all = readJson<ReferenceItem[]>(KEY_REFS, []);
  all.unshift(ref);
  writeJson(KEY_REFS, all);
  return ref;
}

export function deleteReference(userId: string, docId: string, refId: string) {
  const all = readJson<ReferenceItem[]>(KEY_REFS, []);
  writeJson(
    KEY_REFS,
    all.filter((r) => !(r.id === refId && r.docId === docId && r.userId === userId))
  );
}

export function listDiagrams(userId: string, docId: string): DiagramItem[] {
  const all = readJson<DiagramItem[]>(KEY_DIAGRAMS, []);
  return all
    .filter((d) => d.userId === userId && d.docId === docId)
    .sort((a, b) => b.createdAt - a.createdAt);
}

export function saveDiagram(
  userId: string,
  docId: string,
  item: Omit<DiagramItem, "id" | "userId" | "docId" | "createdAt" | "updatedAt">
): DiagramItem {
  const now = Date.now();
  const diag: DiagramItem = {
    ...item,
    id: uidGen("diag"),
    userId,
    docId,
    createdAt: now,
    updatedAt: now,
  };
  const all = readJson<DiagramItem[]>(KEY_DIAGRAMS, []);
  all.unshift(diag);
  writeJson(KEY_DIAGRAMS, all);
  return diag;
}

export function deleteDiagram(userId: string, docId: string, diagramId: string) {
  const all = readJson<DiagramItem[]>(KEY_DIAGRAMS, []);
  writeJson(
    KEY_DIAGRAMS,
    all.filter((d) => !(d.id === diagramId && d.docId === docId && d.userId === userId))
  );
}

export function saveStoredTemplateBase64(docKey: string, base64: string) {
  try {
    localStorage.setItem(`${KEY_TEMPLATE_PREFIX}${docKey}`, base64);
  } catch (err) {
    console.warn("Template too large for localStorage:", err);
  }
}

export function getStoredTemplateBase64(docKey: string): string | null {
  return localStorage.getItem(`${KEY_TEMPLATE_PREFIX}${docKey}`);
}
