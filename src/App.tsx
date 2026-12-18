import React, { useCallback, useEffect, useMemo, useState } from "react";
import {
  BookOpen,
  Edit3,
  FileDown,
  Home,
  Search,
  Sparkles,
  X,
} from "lucide-react";
import {
  AcademicDocument,
  CitationMode,
  CitationStyle,
  DiagramItem,
  DocumentSection,
  DocumentType,
  ReferenceItem,
  UserProfile,
} from "./types/academic";
import {
  SessionUser,
  addReference,
  createDocumentWithSections,
  deleteDiagram,
  deleteDocument,
  deleteReference,
  ensureProfileInitialized,
  getSessionUser,
  getUserProfile,
  listDiagrams,
  listDocuments,
  listReferences,
  listSections,
  saveDiagram,
  saveSectionContent,
  signInUser,
  signOutUser,
  updateDocumentMetadata,
  updateUserProfile,
} from "./lib/storage";
import { AuthScreen } from "./components/AuthScreen";
import { DashboardScreen } from "./components/DashboardScreen";
import { DocumentSetupScreen } from "./components/DocumentSetupScreen";
import { EditorScreen } from "./components/EditorScreen";
import { ResearchScreen } from "./components/ResearchScreen";
import { StudioScreen } from "./components/StudioScreen";
import { ExportShareScreen } from "./components/ExportShareScreen";

type NavRoute = "dashboard" | "editor" | "research" | "studio" | "export";

const NAV_ITEMS: Array<{
  route: NavRoute;
  label: string;
  Icon: React.FC<{ className?: string }>;
}> = [
  { route: "dashboard", label: "Beranda", Icon: Home },
  { route: "editor", label: "Editor", Icon: Edit3 },
  { route: "research", label: "Riset", Icon: Search },
  { route: "studio", label: "Studio", Icon: Sparkles },
  { route: "export", label: "Ekspor", Icon: FileDown },
];

export const App: React.FC = () => {
  const [session, setSession] = useState<SessionUser | null>(() =>
    getSessionUser()
  );
  const [profile, setProfile] = useState<UserProfile | null>(null);
  const [documents, setDocuments] = useState<AcademicDocument[]>([]);
  const [selectedDocId, setSelectedDocId] = useState<string | null>(null);
  const [sections, setSections] = useState<DocumentSection[]>([]);
  const [references, setReferences] = useState<ReferenceItem[]>([]);
  const [diagrams, setDiagrams] = useState<DiagramItem[]>([]);

  const [activeRoute, setActiveRoute] = useState<NavRoute>("dashboard");
  const [setupState, setSetupState] = useState<{
    open: boolean;
    docType: DocumentType;
    editingDoc: AcademicDocument | null;
  }>({ open: false, docType: "MAKALAH", editingDoc: null });

  const [banner, setBanner] = useState<string | null>(null);

  const notify = useCallback((msg: string) => {
    setBanner(msg);
  }, []);

  useEffect(() => {
    if (!banner) return;
    const timer = setTimeout(() => setBanner(null), 4200);
    return () => clearTimeout(timer);
  }, [banner]);

  const refreshAllForUser = useCallback(
    (uid: string, preferDocId?: string | null) => {
      const prof = getUserProfile(uid);
      setProfile(prof);
      const docs = listDocuments(uid);
      setDocuments(docs);

      const targetId =
        preferDocId && docs.some((d) => d.id === preferDocId)
          ? preferDocId
          : docs[0]?.id ?? null;

      setSelectedDocId(targetId);
      if (targetId) {
        setSections(listSections(uid, targetId));
        setReferences(listReferences(uid, targetId));
        setDiagrams(listDiagrams(uid, targetId));
      } else {
        setSections([]);
        setReferences([]);
        setDiagrams([]);
      }
    },
    []
  );

  useEffect(() => {
    if (session) {
      ensureProfileInitialized(session);
      refreshAllForUser(session.uid, selectedDocId);
    }
  }, [session?.uid]);

  const activeDoc = useMemo(
    () => documents.find((d) => d.id === selectedDocId) ?? documents[0] ?? null,
    [documents, selectedDocId]
  );

  const handleSignIn = (displayName: string, email: string) => {
    const user = signInUser(displayName, email);
    setSession(user);
    refreshAllForUser(user.uid, null);
    setActiveRoute("dashboard");
  };

  const handleSignOut = () => {
    signOutUser();
    setSession(null);
    setDocuments([]);
    setSections([]);
    setReferences([]);
    setDiagrams([]);
    setSelectedDocId(null);
    setActiveRoute("dashboard");
  };

  const handleSelectDocument = (docId: string) => {
    if (!session) return;
    setSelectedDocId(docId);
    setSections(listSections(session.uid, docId));
    setReferences(listReferences(session.uid, docId));
    setDiagrams(listDiagrams(session.uid, docId));
  };

  const handleDeleteDocument = (docId: string) => {
    if (!session) return;
    deleteDocument(docId);
    refreshAllForUser(
      session.uid,
      selectedDocId === docId ? null : selectedDocId
    );
    notify("Naskah dihapus.");
  };

  const handleUpdateProfile = (
    name: string,
    university: string,
    studyProgram: string,
    nim: string,
    goal: number
  ) => {
    if (!session) return;
    const updated = updateUserProfile(
      session.uid,
      name,
      university,
      studyProgram,
      nim,
      goal
    );
    setProfile(updated);
    notify("Profil akademik diperbarui.");
  };

  const handleSetupSubmit = (
    payload: Omit<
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
    >,
    existingDocId?: string
  ) => {
    if (!session) return;
    if (existingDocId && activeDoc) {
      const updated = updateDocumentMetadata({
        ...activeDoc,
        ...payload,
      });
      refreshAllForUser(session.uid, updated.id);
      setSetupState((prev) => ({ ...prev, open: false }));
      notify("Pengaturan naskah disimpan.");
    } else {
      const { doc } = createDocumentWithSections(session.uid, payload);
      refreshAllForUser(session.uid, doc.id);
      setSetupState((prev) => ({ ...prev, open: false }));
      setActiveRoute("editor");
      notify(`Naskah "${doc.title}" siap disusun.`);
    }
  };

  const handleSaveSection = (
    sectionId: string,
    content: string,
    completed: boolean
  ) => {
    if (!session || !activeDoc) return;
    const res = saveSectionContent(
      session.uid,
      activeDoc.id,
      sectionId,
      content,
      completed
    );
    setSections(res.sections);
    setDocuments(listDocuments(session.uid));
  };

  const handleAddReference = (
    item: Omit<
      ReferenceItem,
      "id" | "userId" | "docId" | "createdAt" | "updatedAt"
    >
  ): ReferenceItem => {
    if (!session || !activeDoc) {
      throw new Error("Tidak ada naskah aktif.");
    }
    const created = addReference(session.uid, activeDoc.id, item);
    setReferences(listReferences(session.uid, activeDoc.id));
    return created;
  };

  const handleDeleteReference = (refId: string) => {
    if (!session || !activeDoc) return;
    deleteReference(session.uid, activeDoc.id, refId);
    setReferences(listReferences(session.uid, activeDoc.id));
    notify("Referensi dihapus.");
  };

  const handleUpdateCitationFormat = (
    style: CitationStyle,
    mode: CitationMode
  ) => {
    if (!session || !activeDoc) return;
    updateDocumentMetadata({
      ...activeDoc,
      citationStyle: style,
      citationMode: mode,
    });
    setDocuments(listDocuments(session.uid));
    notify("Format sitasi diperbarui.");
  };

  const handleSaveDiagram = (
    item: Omit<
      DiagramItem,
      "id" | "userId" | "docId" | "createdAt" | "updatedAt"
    >
  ): DiagramItem => {
    if (!session || !activeDoc) {
      throw new Error("Tidak ada naskah aktif.");
    }
    const created = saveDiagram(session.uid, activeDoc.id, item);
    setDiagrams(listDiagrams(session.uid, activeDoc.id));
    return created;
  };

  const handleDeleteDiagram = (diagramId: string) => {
    if (!session || !activeDoc) return;
    deleteDiagram(session.uid, activeDoc.id, diagramId);
    setDiagrams(listDiagrams(session.uid, activeDoc.id));
    notify("Diagram dihapus.");
  };

  if (!session) {
    return <AuthScreen onSignIn={handleSignIn} />;
  }

  return (
    <div className="flex min-h-screen w-full">
      {/* Desktop Left Navigation Rail */}
      <aside className="hidden w-64 shrink-0 flex-col justify-between border-r border-white/15 bg-[#18312D]/60 p-4 backdrop-blur-xl md:flex">
        <div className="space-y-6">
          <div className="flex items-center gap-3 px-2 pt-1">
            <div className="h-10 w-10 shrink-0 overflow-hidden rounded-full border border-[#6EE7B7]/70 bg-[#193631]">
              <img
                src="/images/skripsiku-mark.jpg"
                alt="SkripsiKu"
                className="h-full w-full object-cover"
                onError={(e) => {
                  (e.currentTarget as HTMLImageElement).src =
                    "/images/skripsiku-icon.svg";
                }}
              />
            </div>
            <div className="min-w-0">
              <span className="font-display block text-lg font-bold text-[#F0F7F5]">
                SkripsiKu
              </span>
              <span className="block truncate text-[11px] text-[#B7D1CB]">
                Studio Akademik EYD V
              </span>
            </div>
          </div>

          <nav className="space-y-1.5" aria-label="Navigasi Utama">
            {NAV_ITEMS.map(({ route, label, Icon }) => {
              const active = !setupState.open && activeRoute === route;
              return (
                <button
                  key={route}
                  type="button"
                  onClick={() => {
                    setSetupState((prev) => ({ ...prev, open: false }));
                    setActiveRoute(route);
                  }}
                  className={`flex h-11 w-full cursor-pointer items-center gap-3 rounded-2xl px-3.5 text-sm font-semibold transition-colors ${
                    active
                      ? "bg-[#E8F0ED] text-[#0E2D29] shadow-md"
                      : "text-[#B7D1CB] hover:bg-white/10 hover:text-[#F0F7F5]"
                  }`}
                >
                  <Icon className="h-4 w-4 shrink-0" />
                  <span>{label}</span>
                </button>
              );
            })}
          </nav>
        </div>

        {activeDoc && (
          <div className="glass-dark-card space-y-1 p-3.5">
            <div className="flex items-center gap-1.5 text-[11px] font-bold uppercase tracking-wider text-[#6EE7B7]">
              <BookOpen className="h-3.5 w-3.5" />
              <span>Naskah Aktif</span>
            </div>
            <p className="line-clamp-2 text-xs font-semibold text-[#F0F7F5]">
              {activeDoc.title}
            </p>
            <p className="text-[11px] text-[#B7D1CB] tabular-nums">
              {activeDoc.wordCount} kata · {activeDoc.completedSections}/
              {activeDoc.sectionCount} bab
            </p>
          </div>
        )}
      </aside>

      {/* Main Content */}
      <main className="min-w-0 flex-1 overflow-y-auto">
        {setupState.open ? (
          <DocumentSetupScreen
            initialDocType={setupState.docType}
            existingDoc={setupState.editingDoc}
            profile={profile}
            onCancel={() =>
              setSetupState((prev) => ({ ...prev, open: false }))
            }
            onSubmit={handleSetupSubmit}
            onNotify={notify}
          />
        ) : (
          <>
            {activeRoute === "dashboard" && (
              <DashboardScreen
                profile={profile}
                documents={documents}
                selectedDocId={activeDoc?.id ?? null}
                sections={sections}
                onSelectDocument={handleSelectDocument}
                onOpenEditor={(docId) => {
                  handleSelectDocument(docId);
                  setActiveRoute("editor");
                }}
                onOpenNewDoc={(docType) =>
                  setSetupState({
                    open: true,
                    docType,
                    editingDoc: null,
                  })
                }
                onDeleteDocument={handleDeleteDocument}
                onUpdateProfile={handleUpdateProfile}
                onSignOut={handleSignOut}
              />
            )}

            {activeRoute === "editor" && (
              <EditorScreen
                doc={activeDoc}
                sections={sections}
                references={references}
                onBackToDashboard={() => setActiveRoute("dashboard")}
                onOpenSetup={() => {
                  if (activeDoc) {
                    setSetupState({
                      open: true,
                      docType: activeDoc.docType,
                      editingDoc: activeDoc,
                    });
                  }
                }}
                onOpenExport={() => setActiveRoute("export")}
                onSaveSection={handleSaveSection}
                onAddReference={handleAddReference}
                onNotify={notify}
              />
            )}

            {activeRoute === "research" && (
              <ResearchScreen
                doc={activeDoc}
                sections={sections}
                references={references}
                onAddReference={handleAddReference}
                onDeleteReference={handleDeleteReference}
                onUpdateCitationFormat={handleUpdateCitationFormat}
                onNotify={notify}
              />
            )}

            {activeRoute === "studio" && (
              <StudioScreen
                doc={activeDoc}
                diagrams={diagrams}
                onSaveDiagram={handleSaveDiagram}
                onDeleteDiagram={handleDeleteDiagram}
                onNotify={notify}
              />
            )}

            {activeRoute === "export" && (
              <ExportShareScreen
                doc={activeDoc}
                sections={sections}
                references={references}
                diagrams={diagrams}
                onOpenSetup={() => {
                  if (activeDoc) {
                    setSetupState({
                      open: true,
                      docType: activeDoc.docType,
                      editingDoc: activeDoc,
                    });
                  }
                }}
                onGoDashboard={() => setActiveRoute("dashboard")}
                onNotify={notify}
              />
            )}
          </>
        )}
      </main>

      {/* Mobile Floating Capsule Bottom Dock */}
      {!setupState.open && (
        <nav
          aria-label="Navigasi Bawah"
          className="fixed bottom-4 left-1/2 z-40 flex -translate-x-1/2 items-center gap-1 rounded-full border border-white/80 bg-[#F8FBFA]/95 p-1.5 shadow-2xl backdrop-blur-md md:hidden"
        >
          {NAV_ITEMS.map(({ route, label, Icon }) => {
            const active = activeRoute === route;
            return (
              <button
                key={route}
                type="button"
                onClick={() => setActiveRoute(route)}
                className={`flex h-10 cursor-pointer items-center gap-1.5 rounded-full px-3 text-xs font-bold transition-colors ${
                  active
                    ? "bg-[#0D2E2A] text-white"
                    : "text-[#3C5E58] hover:bg-black/5"
                }`}
              >
                <Icon className="h-4 w-4 shrink-0" />
                {active && <span>{label}</span>}
              </button>
            );
          })}
        </nav>
      )}

      {/* Notification Banner */}
      {banner && (
        <div className="fixed right-4 top-4 z-50 flex max-w-sm items-center gap-3 rounded-2xl border border-white/70 bg-[#E8F0ED] px-4 py-3 text-xs font-semibold text-[#0E2D29] shadow-2xl">
          <span className="flex-1">{banner}</span>
          <button
            type="button"
            onClick={() => setBanner(null)}
            className="flex h-6 w-6 shrink-0 items-center justify-center rounded-full text-[#3C5E58] hover:bg-black/10"
            aria-label="Tutup notifikasi"
          >
            <X className="h-3.5 w-3.5" />
          </button>
        </div>
      )}
    </div>
  );
};

export default App;
