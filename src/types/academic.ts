export type DocumentType = "MAKALAH" | "JURNAL" | "SKRIPSI";

export const DOCUMENT_TYPE_META: Record<
  DocumentType,
  { label: string; shortDesc: string; cardSubtitle: string }
> = {
  MAKALAH: {
    label: "Makalah",
    shortDesc: "Tanpa Abstrak • A4 4-3-3-3 cm • Times New Roman 12",
    cardSubtitle: "Tanpa Abstrak • Cover & Logo • A4 4-3-3-3",
  },
  JURNAL: {
    label: "Artikel Jurnal",
    shortDesc: "IMRAD • Support Template 1/2 Kolom (.docx)",
    cardSubtitle: "Abstrak-IMRAD • Template 1/2 Kolom",
  },
  SKRIPSI: {
    label: "Skripsi Lengkap",
    shortDesc: "Abstrak s.d. Bab V • Pedoman Kampus Nasional",
    cardSubtitle: "SN-Dikti, UI, UGM, ITB, UB, IPB",
  },
};

export type CitationStyle = "APA7" | "IEEE" | "CHICAGO" | "HARVARD";

export const CITATION_STYLE_LABELS: Record<CitationStyle, string> = {
  APA7: "APA 7",
  IEEE: "IEEE",
  CHICAGO: "Chicago",
  HARVARD: "Harvard",
};

export type CitationMode = "IN_TEXT" | "FOOTNOTE";

export const CITATION_MODE_LABELS: Record<CitationMode, string> = {
  IN_TEXT: "Sitasi Dalam Teks",
  FOOTNOTE: "Catatan Kaki (Footnote)",
};

export type LogoPosition = "ABOVE_TITLE" | "BELOW_TITLE" | "BELOW_AUTHOR";

export const LOGO_POSITION_LABELS: Record<LogoPosition, string> = {
  ABOVE_TITLE: "Di Atas Judul",
  BELOW_TITLE: "Di Bawah Judul",
  BELOW_AUTHOR: "Di Bawah Nama Penulis",
};

export type DocumentStatus = "DRAFT" | "REVIEW" | "COMPLETED";

export const DOCUMENT_STATUS_LABELS: Record<DocumentStatus, string> = {
  DRAFT: "Draf",
  REVIEW: "Tinjauan",
  COMPLETED: "Siap Cetak",
};

export type CampusTemplateKey =
  | "STANDAR_MAKALAH"
  | "SN_DIKTI"
  | "UI"
  | "UGM"
  | "ITB"
  | "UB"
  | "IPB"
  | "CUSTOM_TEMPLATE";

export interface CampusTemplateSpec {
  key: CampusTemplateKey;
  label: string;
  fontName: string;
  fontSizePt: number;
  lineSpacing: number;
  topCm: number;
  leftCm: number;
  rightCm: number;
  bottomCm: number;
}

export const CAMPUS_TEMPLATES: Record<CampusTemplateKey, CampusTemplateSpec> = {
  STANDAR_MAKALAH: {
    key: "STANDAR_MAKALAH",
    label: "Standar Makalah",
    fontName: "Times New Roman",
    fontSizePt: 12,
    lineSpacing: 1.5,
    topCm: 4.0,
    leftCm: 3.0,
    rightCm: 3.0,
    bottomCm: 3.0,
  },
  SN_DIKTI: {
    key: "SN_DIKTI",
    label: "SN-Dikti Nasional",
    fontName: "Times New Roman",
    fontSizePt: 12,
    lineSpacing: 1.5,
    topCm: 4.0,
    leftCm: 4.0,
    rightCm: 3.0,
    bottomCm: 3.0,
  },
  UI: {
    key: "UI",
    label: "Universitas Indonesia (UI)",
    fontName: "Times New Roman",
    fontSizePt: 12,
    lineSpacing: 1.5,
    topCm: 4.0,
    leftCm: 4.0,
    rightCm: 3.0,
    bottomCm: 3.0,
  },
  UGM: {
    key: "UGM",
    label: "Universitas Gadjah Mada (UGM)",
    fontName: "Times New Roman",
    fontSizePt: 12,
    lineSpacing: 1.5,
    topCm: 4.0,
    leftCm: 4.0,
    rightCm: 3.0,
    bottomCm: 3.0,
  },
  ITB: {
    key: "ITB",
    label: "Institut Teknologi Bandung (ITB)",
    fontName: "Times New Roman",
    fontSizePt: 12,
    lineSpacing: 1.5,
    topCm: 3.0,
    leftCm: 3.5,
    rightCm: 2.5,
    bottomCm: 3.0,
  },
  UB: {
    key: "UB",
    label: "Universitas Brawijaya (UB)",
    fontName: "Times New Roman",
    fontSizePt: 12,
    lineSpacing: 1.5,
    topCm: 4.0,
    leftCm: 4.0,
    rightCm: 3.0,
    bottomCm: 3.0,
  },
  IPB: {
    key: "IPB",
    label: "IPB University",
    fontName: "Times New Roman",
    fontSizePt: 12,
    lineSpacing: 1.5,
    topCm: 3.0,
    leftCm: 3.5,
    rightCm: 2.5,
    bottomCm: 3.0,
  },
  CUSTOM_TEMPLATE: {
    key: "CUSTOM_TEMPLATE",
    label: "Template Kustom Unggahan",
    fontName: "Times New Roman",
    fontSizePt: 12,
    lineSpacing: 1.5,
    topCm: 3.0,
    leftCm: 3.0,
    rightCm: 3.0,
    bottomCm: 3.0,
  },
};

export type DiagramType =
  | "KERANGKA_PEMIKIRAN"
  | "ALUR_PENELITIAN"
  | "ARSITEKTUR"
  | "CUSTOM";

export const DIAGRAM_TYPE_LABELS: Record<DiagramType, string> = {
  KERANGKA_PEMIKIRAN: "Kerangka Pemikiran",
  ALUR_PENELITIAN: "Alur Penelitian",
  ARSITEKTUR: "Arsitektur Sistem",
  CUSTOM: "Diagram Kustom",
};

export type AcademicSourceFilter =
  | "ALL"
  | "SINTA_GARUDA"
  | "OPENALEX"
  | "CROSSREF";

export const ACADEMIC_SOURCE_FILTER_LABELS: Record<AcademicSourceFilter, string> = {
  ALL: "Semua Sumber",
  SINTA_GARUDA: "SINTA / Garuda (ID)",
  OPENALEX: "OpenAlex",
  CROSSREF: "Crossref",
};

export interface UserProfile {
  userId: string;
  displayName: string;
  email: string;
  university: string;
  studyProgram: string;
  nim: string;
  dailyWordGoal: number;
  totalWordsWritten: number;
  createdAt: number;
  updatedAt: number;
}

export interface AcademicDocument {
  id: string;
  userId: string;
  docType: DocumentType;
  title: string;
  subtitle: string;
  courseName: string;
  authorName: string;
  nim: string;
  lecturerName: string;
  studyProgram: string;
  faculty: string;
  campusName: string;
  year: string;
  campusTemplate: CampusTemplateKey;
  citationStyle: CitationStyle;
  citationMode: CitationMode;
  logoPosition: LogoPosition;
  logoSizeCm: number;
  journalColumns: number;
  fontName: string;
  fontSizePt: number;
  lineSpacing: number;
  marginTopCm: number;
  marginLeftCm: number;
  marginRightCm: number;
  marginBottomCm: number;
  wordCount: number;
  targetWords: number;
  sectionCount: number;
  completedSections: number;
  status: DocumentStatus;
  customTemplateAttached: boolean;
  customTemplateName?: string | null;
  logoDataUrl?: string | null;
  createdAt: number;
  updatedAt: number;
}

export interface DocumentSection {
  id: string;
  userId: string;
  docId: string;
  orderIndex: number;
  chapterGroup: string;
  sectionTitle: string;
  content: string;
  wordCount: number;
  completed: boolean;
  createdAt: number;
  updatedAt: number;
}

export interface ReferenceItem {
  id: string;
  userId: string;
  docId: string;
  title: string;
  authors: string;
  year: string;
  journalName: string;
  publisherCity: string;
  volume: string;
  issue: string;
  pages: string;
  doi: string;
  doiVerified: boolean;
  sourceDb: string;
  directQuote: string;
  quotePageNote: string;
  createdAt: number;
  updatedAt: number;
}

export interface DiagramItem {
  id: string;
  userId: string;
  docId: string;
  title: string;
  diagramType: DiagramType;
  svgContent: string;
  nodesCount: number;
  createdAt: number;
  updatedAt: number;
}

export interface AcademicSearchResult {
  title: string;
  authors: string;
  year: string;
  journalName: string;
  publisherCity: string;
  volume: string;
  issue: string;
  pages: string;
  doi: string;
  doiVerified: boolean;
  sourceDb: string;
  abstractText: string;
  directQuote: string;
  quotePageNote: string;
}

export interface ExtractedCoverMetadata {
  title: string;
  courseName: string;
  authorName: string;
  nim: string;
  lecturerName: string;
  studyProgram: string;
  faculty: string;
  campusName: string;
  year: string;
}

export interface ExtractedTemplateStyle {
  fontName: string;
  fontSizePt: number;
  lineSpacing: number;
  journalColumns: number;
  marginTopCm: number;
  marginLeftCm: number;
  marginRightCm: number;
  marginBottomCm: number;
}

export interface ImportedTemplateResult {
  fileName: string;
  templateBase64: string | null;
  extractedText: string;
  style: ExtractedTemplateStyle;
}

export interface DiagramNode {
  id: string;
  label: string;
  layer: number;
  detail: string;
}

export interface DiagramEdge {
  fromId: string;
  toId: string;
  label: string;
}

export interface LayeredDiagramSpec {
  title: string;
  nodes: DiagramNode[];
  edges: DiagramEdge[];
  svgContent: string;
}

export type AiTaskState =
  | { status: "idle" }
  | { status: "loading"; statusLabel: string }
  | { status: "streaming"; statusLabel: string; text: string }
  | { status: "success"; text: string }
  | { status: "error"; message: string };
