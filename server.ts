import express from "express";
import path from "node:path";
import { fileURLToPath } from "node:url";
import { GoogleGenAI } from "@google/genai";
import { createServer as createViteServer } from "vite";

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

const PORT = Number(process.env.PORT || 3000);
const PRIMARY_MODEL = "gemini-4-hydrogen";
const FALLBACK_MODEL = "gemini-3.5-flash-lite";

function getAiClient(): GoogleGenAI {
  const apiKey = process.env.GEMINI_API_KEY;
  if (!apiKey) {
    throw new Error("GEMINI_API_KEY belum tersedia di konfigurasi server.");
  }
  return new GoogleGenAI({
    apiKey,
    httpOptions: { headers: { "User-Agent": "aistudio-build" } },
  });
}

function stripMarkdownArtifacts(text: string): string {
  return text
    .replace(/^#{1,6}\s*/gm, "")
    .replace(/\*\*/g, "")
    .replace(/__/g, "")
    .replace(/```/g, "");
}

function isTransientError(err: unknown): boolean {
  const msg = (err instanceof Error ? err.message : String(err)).toLowerCase();
  if (/\b(?:400|401|403)\b/.test(msg)) return false;
  return (
    /\b(?:429|503|504)\b/.test(msg) ||
    [
      "unavailable",
      "overloaded",
      "high demand",
      "resource exhausted",
      "resource_exhausted",
      "quota",
      "rate limit",
      "too many requests",
      "deadline exceeded",
      "timeout",
    ].some((phrase) => msg.includes(phrase))
  );
}

function formatGeminiError(err: unknown): { status: number; message: string } {
  const raw = err instanceof Error ? err.message : String(err);
  const low = raw.toLowerCase();
  if (low.includes("gemini_api_key")) {
    return { status: 500, message: raw };
  }
  if (low.includes("403") || low.includes("permission_denied") || low.includes("api_key_invalid")) {
    return {
      status: 403,
      message: "Kunci API Gemini tidak valid atau belum memiliki izin. Periksa Settings > Secrets.",
    };
  }
  if (low.includes("429") || low.includes("resource_exhausted") || low.includes("quota")) {
    return {
      status: 429,
      message: "Kuota Gemini API sedang penuh atau mencapai batas sementara. Coba lagi sebentar lagi.",
    };
  }
  return { status: 500, message: raw || "Terjadi kesalahan pada layanan Gemini AI." };
}

function escapeXml(s: string): string {
  return s
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&apos;");
}

interface DiagramNode {
  id: string;
  label: string;
  layer: number;
  detail: string;
}

interface DiagramEdge {
  fromId: string;
  toId: string;
  label: string;
}

function buildSvgFromSpec(title: string, nodes: DiagramNode[], edges: DiagramEdge[]): string {
  const width = 800;
  const layerMap = new Map<number, DiagramNode[]>();
  for (const node of nodes) {
    const layer = Math.max(0, Math.min(3, Number.isFinite(node.layer) ? node.layer : 0));
    const list = layerMap.get(layer) ?? [];
    list.push({ ...node, layer });
    layerMap.set(layer, list);
  }
  const sortedLayers = Array.from(layerMap.entries()).sort((a, b) => a[0] - b[0]);
  const rowHeight = 135;
  const height = Math.max(360, sortedLayers.length * rowHeight + 110);
  const positions = new Map<string, { x: number; y: number }>();

  const lines: string[] = [];
  lines.push(`<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${width} ${height}" width="${width}" height="${height}">`);
  lines.push(
    `  <defs><linearGradient id="bg" x1="0" y1="0" x2="0" y2="1"><stop offset="0%" stop-color="#3C5954"/><stop offset="100%" stop-color="#18312D"/></linearGradient><marker id="arrow" markerWidth="10" markerHeight="10" refX="8" refY="3" orient="auto"><path d="M0,0 L0,6 L9,3 z" fill="#6EE7B7"/></marker></defs>`
  );
  lines.push(`  <rect width="${width}" height="${height}" rx="20" fill="url(#bg)"/>`);
  lines.push(
    `  <text x="400" y="42" text-anchor="middle" fill="#E8F0ED" font-family="Plus Jakarta Sans, sans-serif" font-size="18" font-weight="bold">${escapeXml(title)}</text>`
  );

  sortedLayers.forEach(([, rowNodes], rowIdx) => {
    const count = Math.max(1, rowNodes.length);
    const boxW = count >= 3 ? 210 : 260;
    const boxH = 74;
    const gap = (width - count * boxW) / (count + 1);
    const y = 78 + rowIdx * rowHeight;

    rowNodes.forEach((node, colIdx) => {
      const x = Math.round(gap + colIdx * (boxW + gap));
      positions.set(node.id, { x: Math.round(x + boxW / 2), y });
      lines.push(`  <rect x="${x}" y="${y}" width="${boxW}" height="${boxH}" rx="14" fill="#E8F0ED" stroke="#6EE7B7" stroke-width="2"/>`);
      lines.push(
        `  <text x="${Math.round(x + boxW / 2)}" y="${y + 32}" text-anchor="middle" fill="#0E2D29" font-family="Plus Jakarta Sans, sans-serif" font-size="14" font-weight="bold">${escapeXml(node.label)}</text>`
      );
      lines.push(
        `  <text x="${Math.round(x + boxW / 2)}" y="${y + 53}" text-anchor="middle" fill="#3C5E58" font-family="Plus Jakarta Sans, sans-serif" font-size="11">${escapeXml(node.detail)}</text>`
      );
    });
  });

  edges.forEach((edge) => {
    const from = positions.get(edge.fromId);
    const to = positions.get(edge.toId);
    if (from && to) {
      const x1 = from.x;
      const y1 = from.y + 74;
      const x2 = to.x;
      const y2 = to.y;
      lines.push(`  <line x1="${x1}" y1="${y1}" x2="${x2}" y2="${y2}" stroke="#6EE7B7" stroke-width="2.2" marker-end="url(#arrow)"/>`);
    }
  });

  lines.push(`</svg>`);
  return lines.join("\n");
}

function reconstructOpenAlexAbstract(inv: Record<string, number[]> | null | undefined): string {
  if (!inv) return "";
  const wordPositions: Array<[number, string]> = [];
  for (const [word, positions] of Object.entries(inv)) {
    if (!Array.isArray(positions)) continue;
    for (const pos of positions) {
      wordPositions.push([pos, word]);
    }
  }
  if (wordPositions.length === 0) return "";
  wordPositions.sort((a, b) => a[0] - b[0]);
  return wordPositions.map(([, w]) => w).join(" ");
}

function extractBestQuoteSentence(abstractText: string, query: string): string {
  if (!abstractText.trim()) return "";
  const sentences = abstractText
    .split(/(?<=[.!?])\s+/)
    .map((s) => s.trim())
    .filter((s) => s.length >= 30);
  if (sentences.length === 0) return abstractText.slice(0, 280);
  const keywords = query
    .toLowerCase()
    .split(/\s+/)
    .filter((w) => w.length > 3);
  let best = sentences[0];
  let bestScore = -1;
  for (const s of sentences) {
    const low = s.toLowerCase();
    const score = keywords.reduce((acc, kw) => acc + (low.includes(kw) ? 1 : 0), 0);
    if (score > bestScore) {
      bestScore = score;
      best = s;
    }
  }
  return best.slice(0, 360);
}

interface SearchPaperResult {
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

async function queryOpenAlex(query: string, indonesianOnly: boolean): Promise<SearchPaperResult[]> {
  try {
    const filterParam = indonesianOnly
      ? "&filter=primary_location.source.country_code:ID,has_doi:true"
      : "&filter=has_doi:true";
    const url = `https://api.openalex.org/works?search=${encodeURIComponent(query)}${filterParam}&per-page=10`;
    const resp = await fetch(url, {
      headers: { "User-Agent": "SkripsiKuApp/1.0 (mailto:support@skripsiku.app)" },
      signal: AbortSignal.timeout(15000),
    });
    if (!resp.ok) return [];
    const data = (await resp.json()) as { results?: Array<Record<string, any>> };
    const results = data.results ?? [];
    const out: SearchPaperResult[] = [];

    for (const item of results) {
      const title = String(item.title ?? "").trim();
      const rawDoi = String(item.doi ?? "")
        .replace(/^https?:\/\/doi\.org\//i, "")
        .trim();
      if (!title || !rawDoi) continue;

      const pubYear = Number(item.publication_year ?? 0);
      const year = pubYear > 0 ? String(pubYear) : "";

      const authorships = Array.isArray(item.authorships) ? item.authorships : [];
      const authorsList = authorships
        .slice(0, 5)
        .map((a: Record<string, any>) => String(a?.author?.display_name ?? "").trim())
        .filter(Boolean);
      const authors = authorsList.length > 0 ? authorsList.join("; ") : "Penulis Tidak Tercantum";

      const primarySource = item.primary_location?.source;
      const journalName = String(primarySource?.display_name ?? "").trim();
      const countryCode = String(primarySource?.country_code ?? "").toUpperCase();

      const biblio = item.biblio ?? {};
      const volume = biblio.volume && biblio.volume !== "null" ? String(biblio.volume) : "";
      const issue = biblio.issue && biblio.issue !== "null" ? String(biblio.issue) : "";
      const firstPage = biblio.first_page && biblio.first_page !== "null" ? String(biblio.first_page) : "";
      const lastPage = biblio.last_page && biblio.last_page !== "null" ? String(biblio.last_page) : "";
      const pages =
        firstPage && lastPage && firstPage !== lastPage
          ? `${firstPage}-${lastPage}`
          : firstPage || "";

      const abstractText = reconstructOpenAlexAbstract(item.abstract_inverted_index);
      const directQuote = extractBestQuoteSentence(abstractText, query);
      const quotePageNote = pages
        ? `Rentang halaman artikel sumber: ${pages} (nomor halaman kutipan spesifik ikuti PDF asli)`
        : "Halaman belum tersedia pada metadata sumber";

      out.push({
        title,
        authors,
        year,
        journalName: journalName || "Jurnal Ilmiah",
        publisherCity: countryCode === "ID" ? "Indonesia (kota tidak tercantum)" : "",
        volume,
        issue,
        pages: pages || "Belum tersedia pada metadata sumber",
        doi: rawDoi,
        doiVerified: true,
        sourceDb: indonesianOnly || countryCode === "ID" ? "SINTA/Garuda" : "OpenAlex",
        abstractText,
        directQuote,
        quotePageNote,
      });
    }
    return out;
  } catch (err) {
    console.warn("OpenAlex query warning:", err);
    return [];
  }
}

function extractCrossrefYear(item: Record<string, any>): string {
  for (const key of ["published-print", "published-online", "issued", "created"]) {
    const parts = item[key]?.["date-parts"]?.[0];
    const year = Array.isArray(parts) ? Number(parts[0] ?? 0) : 0;
    if (year > 1900) return String(year);
  }
  return "";
}

async function queryCrossref(query: string): Promise<SearchPaperResult[]> {
  try {
    const url = `https://api.crossref.org/works?query=${encodeURIComponent(query)}&filter=type:journal-article&rows=10`;
    const resp = await fetch(url, {
      headers: { "User-Agent": "SkripsiKuApp/1.0 (mailto:support@skripsiku.app)" },
      signal: AbortSignal.timeout(15000),
    });
    if (!resp.ok) return [];
    const data = (await resp.json()) as { message?: { items?: Array<Record<string, any>> } };
    const items = data.message?.items ?? [];
    const out: SearchPaperResult[] = [];

    for (const item of items) {
      const title = Array.isArray(item.title) ? String(item.title[0] ?? "").trim() : "";
      const doi = String(item.DOI ?? "").trim();
      if (!title || !doi) continue;

      const authorsArr = Array.isArray(item.author) ? item.author : [];
      const authorsList = authorsArr
        .slice(0, 5)
        .map((au: Record<string, any>) => {
          const family = String(au.family ?? "").trim();
          const given = String(au.given ?? "").trim();
          return [family, given].filter(Boolean).join(", ");
        })
        .filter(Boolean);
      const authors = authorsList.length > 0 ? authorsList.join("; ") : "Penulis Tidak Tercantum";

      const year = extractCrossrefYear(item);
      const journalName = Array.isArray(item["container-title"])
        ? String(item["container-title"][0] ?? "").trim()
        : "";
      const publisherCity = String(item["publisher-location"] ?? "").trim();
      const volume = String(item.volume ?? "").trim();
      const issue = String(item.issue ?? "").trim();
      const rawPages = String(item.page ?? "").trim();
      const cleanAbstract = String(item.abstract ?? "")
        .replace(/<[^>]+>/g, " ")
        .replace(/\s+/g, " ")
        .trim();

      const directQuote = extractBestQuoteSentence(cleanAbstract, query);
      const quotePageNote = rawPages
        ? `Rentang halaman artikel sumber: ${rawPages}`
        : "Halaman belum tersedia pada metadata sumber";

      out.push({
        title,
        authors,
        year,
        journalName: journalName || String(item.publisher ?? "Crossref"),
        publisherCity,
        volume,
        issue,
        pages: rawPages || "Belum tersedia pada metadata sumber",
        doi,
        doiVerified: true,
        sourceDb: "Crossref",
        abstractText: cleanAbstract,
        directQuote,
        quotePageNote,
      });
    }
    return out;
  } catch (err) {
    console.warn("Crossref query warning:", err);
    return [];
  }
}

async function streamInteractionWithFallback(
  res: express.Response,
  params: {
    input: string;
    systemInstruction?: string;
  }
) {
  const ai = getAiClient();
  res.setHeader("Content-Type", "text/event-stream; charset=utf-8");
  res.setHeader("Cache-Control", "no-cache, no-transform");
  res.setHeader("Connection", "keep-alive");

  const runStream = async (model: string, thinkingLevel?: "low" | "minimal") => {
    const stream = await ai.interactions.create({
      model,
      input: params.input,
      ...(params.systemInstruction ? { system_instruction: params.systemInstruction } : {}),
      ...(thinkingLevel ? { generation_config: { thinking_level: thinkingLevel } } : {}),
      stream: true,
      store: false,
    });

    let accumulated = "";
    for await (const event of stream) {
      if (event.event_type === "step.delta" && event.delta?.type === "text" && event.delta.text) {
        accumulated += event.delta.text;
        const cleaned = stripMarkdownArtifacts(accumulated);
        res.write(`data: ${JSON.stringify({ text: cleaned })}\n\n`);
      }
    }
    return stripMarkdownArtifacts(accumulated);
  };

  try {
    await runStream(PRIMARY_MODEL, "low");
    res.write(`data: ${JSON.stringify({ done: true })}\n\n`);
    res.end();
  } catch (err) {
    if (isTransientError(err)) {
      try {
        await runStream(FALLBACK_MODEL, "minimal");
        res.write(`data: ${JSON.stringify({ done: true })}\n\n`);
        res.end();
        return;
      } catch (fallbackErr) {
        const formatted = formatGeminiError(fallbackErr);
        res.write(`data: ${JSON.stringify({ error: formatted.message })}\n\n`);
        res.end();
        return;
      }
    }
    const formatted = formatGeminiError(err);
    res.write(`data: ${JSON.stringify({ error: formatted.message })}\n\n`);
    res.end();
  }
}

async function startServer() {
  const app = express();
  app.use(express.json({ limit: "25mb" }));

  // Academic Search & DOI Verification routes
  app.get("/api/academic/search", async (req, res) => {
    const q = String(req.query.q ?? "").trim();
    const filter = String(req.query.filter ?? "ALL").toUpperCase();
    if (!q) {
      res.json({ results: [] });
      return;
    }

    try {
      const wantOa = filter === "ALL" || filter === "OPENALEX" || filter === "SINTA_GARUDA";
      const wantCr = filter === "ALL" || filter === "CROSSREF" || filter === "SINTA_GARUDA";

      const [oa, cr] = await Promise.all([
        wantOa ? queryOpenAlex(q, filter === "SINTA_GARUDA") : Promise.resolve([]),
        wantCr ? queryCrossref(filter === "SINTA_GARUDA" ? `${q} Indonesia jurnal` : q) : Promise.resolve([]),
      ]);

      const combined = [...oa, ...cr];
      const seen = new Set<string>();
      const deduplicated: SearchPaperResult[] = [];
      for (const item of combined) {
        const key = (item.doi || item.title).toLowerCase();
        if (seen.has(key)) continue;
        seen.add(key);
        deduplicated.push(item);
        if (deduplicated.length >= 20) break;
      }
      res.json({ results: deduplicated });
    } catch (err) {
      res.status(500).json({ error: err instanceof Error ? err.message : "Pencarian jurnal gagal." });
    }
  });

  app.get("/api/academic/verify-doi", async (req, res) => {
    const rawDoi = String(req.query.doi ?? "");
    const cleanDoi = rawDoi
      .replace(/^https?:\/\/doi\.org\//i, "")
      .replace(/^doi:/i, "")
      .trim();
    if (!cleanDoi || !cleanDoi.startsWith("10.")) {
      res.json({ verified: false });
      return;
    }
    try {
      const resp = await fetch(`https://api.crossref.org/works/${encodeURIComponent(cleanDoi)}`, {
        headers: { "User-Agent": "SkripsiKuApp/1.0 (mailto:support@skripsiku.app)" },
        signal: AbortSignal.timeout(10000),
      });
      res.json({ verified: resp.ok });
    } catch {
      res.json({ verified: false });
    }
  });

  // Gemini AI Streaming: Section Draft
  app.post("/api/ai/section-draft", async (req, res) => {
    const {
      docTypeLabel,
      docType,
      title,
      subtitle,
      courseName,
      studyProgram,
      lecturerName,
      year,
      citationStyleLabel,
      citationModeLabel,
      chapterGroup,
      sectionTitle,
      rumusanMasalahText,
      extraInstruction,
      refContext,
    } = req.body ?? {};

    const promptLines = [
      "Anda adalah penulis akademik Indonesia senior yang ahli menulis sesuai EYD V (Ejaan Yang Disempurnakan Edisi V).",
      "Tugas: Tulis isi bagian dokumen berikut dalam Bahasa Indonesia baku, alami seperti tulisan manusia akademisi, mendalam, dan runtut.",
      "",
      "INFORMASI DOKUMEN:",
      `- Jenis Dokumen: ${docTypeLabel ?? "Makalah"}`,
      `- Judul: ${title ?? ""}`,
    ];
    if (subtitle) promptLines.push(`- Subjudul: ${subtitle}`);
    if (courseName) promptLines.push(`- Mata Kuliah: ${courseName}`);
    if (studyProgram) promptLines.push(`- Program Studi: ${studyProgram}`);
    promptLines.push(`- Gaya Sitasi: ${citationStyleLabel ?? "APA 7"} (${citationModeLabel ?? "Sitasi Dalam Teks"})`);
    promptLines.push(`- Bab Utama: ${chapterGroup ?? ""}`);
    promptLines.push(`- Subbab Target: ${sectionTitle ?? ""}`);
    if (rumusanMasalahText) {
      promptLines.push(`- Rumusan Masalah Dokumen:\n${rumusanMasalahText}`);
    }
    if (extraInstruction) {
      promptLines.push(`- Instruksi Tambahan Pengguna: ${extraInstruction}`);
    }
    promptLines.push("");
    promptLines.push("REFERENSI TERVERIFIKASI DOI (GUNAKAN HANYA SUMBER INI, DILARANG MENGARANG PENULIS/DOI PALSU):");
    promptLines.push(refContext || "Belum ada referensi tersimpan. Jangan mengarang DOI atau nama peneliti fiktif.");
    promptLines.push("");
    promptLines.push("ATURAN FORMAT & GAYA PENULISAN KETAT:");
    promptLines.push("1. DILARANG menggunakan simbol Markdown seperti **, ##, ###, *, atau blok kode ```.");
    promptLines.push(`2. JANGAN mengulang judul bab utama (misal '${chapterGroup ?? ""}') atau judul subbab ('${sectionTitle ?? ""}') di awal teks.`);
    promptLines.push("3. Pecah pembahasan menjadi 3 sampai 5 paragraf yang seimbang (masing-masing 4-6 kalimat), dipisahkan dengan satu baris kosong.");
    promptLines.push("4. Hindari frasa klise AI seperti 'Dalam era digital saat ini', 'Sebagai kesimpulan dapat dikatakan bahwa', atau 'Penting untuk dicatat bahwa'.");

    const lowerTitle = String(sectionTitle ?? "").toLowerCase();
    if (lowerTitle.includes("rumusan masalah") || lowerTitle.includes("tujuan")) {
      promptLines.push("5. Gunakan daftar bernomor ke bawah (1., 2., 3.) yang formal dan spesifik sesuai judul.");
    }
    if (
      lowerTitle.includes("penelitian terdahulu") ||
      lowerTitle.includes("rekomendasi penelitian") ||
      lowerTitle.includes("hasil dan pembahasan")
    ) {
      promptLines.push("5. Wajib menguraikan peneliti, tahun, judul penelitian, metode, temuan utama, serta DOI aktif dari daftar referensi terverifikasi di atas.");
    }
    if (docType === "MAKALAH" && lowerTitle.includes("kata pengantar")) {
      promptLines.push(
        `5. Sertakan ucapan syukur, tujuan penulisan makalah mata kuliah '${courseName ?? ""}', ucapan terima kasih kepada '${lecturerName || "dosen pengampu"}', dan tempat/tahun '${year || "2026"}'.`
      );
    }

    await streamInteractionWithFallback(res, { input: promptLines.join("\n") });
  });

  // Gemini AI Streaming: Paraphrase
  app.post("/api/ai/paraphrase", async (req, res) => {
    const { originalText, modeLabel } = req.body ?? {};
    if (!String(originalText ?? "").trim()) {
      res.status(400).json({ error: "Teks asli tidak boleh kosong." });
      return;
    }
    const input = [
      "Parafrasekan teks akademik berikut ke dalam Bahasa Indonesia baku sesuai EYD V agar bebas plagiasi, tetap mempertahankan makna ilmiah asli, alami seperti tulisan dosen/peneliti manusia, dan tanpa simbol Markdown (** atau ###).",
      `Mode Parafrase: ${modeLabel || "Baku Akademik (EYD V)"}`,
      "",
      "Teks Asli:",
      String(originalText).trim(),
    ].join("\n");

    await streamInteractionWithFallback(res, { input });
  });

  // Gemini AI Streaming: Bibliography Audit
  app.post("/api/ai/audit-bibliography", async (req, res) => {
    const { citationStyleLabel, citationModeLabel, bibText, bodyPreview } = req.body ?? {};
    const input = [
      `Lakukan Audit Daftar Pustaka Akademik (EYD V & gaya sitasi ${citationStyleLabel || "APA 7"}, mode ${citationModeLabel || "Sitasi Dalam Teks"}).`,
      "Periksa hal berikut secara jujur dan objektif tanpa simbol Markdown (** atau ###):",
      "1. Kelengkapan metadata (penulis, tahun, nama jurnal, DOI aktif, catatan ketersediaan halaman/kota).",
      `2. Kesesuaian format dengan standar ${citationStyleLabel || "APA 7"}.`,
      "3. Kecocokan sitasi di naskah dengan daftar pustaka (apakah ada referensi yang belum disitir di bab pembahasan).",
      "4. Saran perbaikan konkret untuk setiap item yang kurang lengkap.",
      "",
      "Daftar Referensi:",
      bibText || "(Belum ada referensi)",
      "",
      "Cuplikan Naskah:",
      bodyPreview || "(Naskah masih kosong)",
    ].join("\n");

    await streamInteractionWithFallback(res, { input });
  });

  // Gemini AI JSON: Extract Cover Metadata (text, image, or PDF)
  app.post("/api/ai/extract-cover", async (req, res) => {
    const { rawText, fileBase64, mimeType } = req.body ?? {};
    try {
      const ai = getAiClient();
      const coverSchema = {
        type: "object",
        properties: {
          title: { type: "string", description: "Judul makalah atau karya ilmiah" },
          courseName: { type: "string", description: "Nama mata kuliah jika ada" },
          authorName: { type: "string", description: "Nama mahasiswa/penulis" },
          nim: { type: "string", description: "NIM / NPM mahasiswa" },
          lecturerName: { type: "string", description: "Nama dosen pengampu" },
          studyProgram: { type: "string", description: "Program studi" },
          faculty: { type: "string", description: "Fakultas" },
          campusName: { type: "string", description: "Nama universitas/kampus" },
          year: { type: "string", description: "Tahun penulisan" },
        },
        required: [
          "title",
          "courseName",
          "authorName",
          "nim",
          "lecturerName",
          "studyProgram",
          "faculty",
          "campusName",
          "year",
        ],
      };

      const promptText = [
        "Ekstrak informasi halaman sampul (Cover Makalah) berikut menjadi JSON terstruktur.",
        'Jika suatu informasi tidak ada di sumber, isi dengan string kosong "". Jangan mengarang data.',
        rawText ? `\nTeks dari file cover:\n${String(rawText).slice(0, 6000)}` : "",
      ].join("\n");

      const contentBlocks: Array<Record<string, any>> = [];
      if (fileBase64 && mimeType) {
        if (String(mimeType).startsWith("image/")) {
          contentBlocks.push({ type: "image", mime_type: mimeType, data: fileBase64 });
        } else if (mimeType === "application/pdf") {
          contentBlocks.push({ type: "document", mime_type: "application/pdf", data: fileBase64 });
        }
      }
      contentBlocks.push({ type: "text", text: promptText });

      const runCover = async (model: string, thinkingLevel: "low" | "minimal") => {
        const interaction = await ai.interactions.create({
          model,
          input: contentBlocks.length === 1 ? promptText : (contentBlocks as any),
          generation_config: { thinking_level: thinkingLevel },
          response_format: {
            type: "text",
            mime_type: "application/json",
            schema: coverSchema,
          },
          store: false,
        });
        return JSON.parse(interaction.output_text?.trim() || "{}");
      };

      let result: Record<string, string>;
      try {
        result = await runCover(PRIMARY_MODEL, "low");
      } catch (err) {
        if (!isTransientError(err)) throw err;
        result = await runCover(FALLBACK_MODEL, "minimal");
      }

      res.json({
        title: String(result.title ?? ""),
        courseName: String(result.courseName ?? ""),
        authorName: String(result.authorName ?? ""),
        nim: String(result.nim ?? ""),
        lecturerName: String(result.lecturerName ?? ""),
        studyProgram: String(result.studyProgram ?? ""),
        faculty: String(result.faculty ?? ""),
        campusName: String(result.campusName ?? ""),
        year: String(result.year ?? ""),
      });
    } catch (err) {
      const formatted = formatGeminiError(err);
      res.status(formatted.status).json({ error: formatted.message });
    }
  });

  // Gemini AI JSON: Generate Layered Diagram SVG
  app.post("/api/ai/generate-diagram", async (req, res) => {
    const { topic, diagramTypeLabel } = req.body ?? {};
    if (!String(topic ?? "").trim()) {
      res.status(400).json({ error: "Topik diagram tidak boleh kosong." });
      return;
    }

    try {
      const ai = getAiClient();
      const diagramSchema = {
        type: "object",
        properties: {
          title: { type: "string", description: "Judul diagram" },
          nodes: {
            type: "array",
            items: {
              type: "object",
              properties: {
                id: { type: "string", description: "ID singkat misal N1" },
                label: { type: "string", description: "Label utama kotak maks 5 kata" },
                layer: { type: "integer", description: "Indeks lapis vertikal 0, 1, 2, atau 3" },
                detail: { type: "string", description: "Subteks singkat maks 6 kata" },
              },
              required: ["id", "label", "layer", "detail"],
            },
          },
          edges: {
            type: "array",
            items: {
              type: "object",
              properties: {
                fromId: { type: "string", description: "ID node asal" },
                toId: { type: "string", description: "ID node tujuan" },
                label: { type: "string", description: "Label panah singkat" },
              },
              required: ["fromId", "toId", "label"],
            },
          },
        },
        required: ["title", "nodes", "edges"],
      };

      const prompt = [
        `Buat spesifikasi JSON untuk diagram ${diagramTypeLabel || "Kerangka Pemikiran"} berbahasa Indonesia baku untuk topik penelitian:`,
        `"${String(topic).trim()}"`,
        "Aturan: Buat 4 sampai 7 node yang terdistribusi pada layer 0, 1, 2, dan 3 secara logis dari atas ke bawah, beserta edges penghubung antar node.",
      ].join("\n");

      const runDiagram = async (model: string, thinkingLevel: "low" | "minimal") => {
        const interaction = await ai.interactions.create({
          model,
          input: prompt,
          generation_config: { thinking_level: thinkingLevel },
          response_format: {
            type: "text",
            mime_type: "application/json",
            schema: diagramSchema,
          },
          store: false,
        });
        return JSON.parse(interaction.output_text?.trim() || "{}");
      };

      let parsed: Record<string, any>;
      try {
        parsed = await runDiagram(PRIMARY_MODEL, "low");
      } catch (err) {
        if (!isTransientError(err)) throw err;
        parsed = await runDiagram(FALLBACK_MODEL, "minimal");
      }

      const title = String(parsed.title || String(topic).slice(0, 60));
      const nodes: DiagramNode[] = Array.isArray(parsed.nodes)
        ? parsed.nodes.map((n: any, idx: number) => ({
            id: String(n.id || `N${idx + 1}`),
            label: String(n.label || `Tahap ${idx + 1}`),
            layer: Math.max(0, Math.min(3, Number(n.layer ?? idx % 4))),
            detail: String(n.detail || ""),
          }))
        : [];
      const edges: DiagramEdge[] = Array.isArray(parsed.edges)
        ? parsed.edges.map((e: any) => ({
            fromId: String(e.fromId || ""),
            toId: String(e.toId || ""),
            label: String(e.label || ""),
          }))
        : [];

      const svgContent = buildSvgFromSpec(title, nodes, edges);
      res.json({ title, nodes, edges, svgContent });
    } catch (err) {
      const formatted = formatGeminiError(err);
      res.status(formatted.status).json({ error: formatted.message });
    }
  });

  if (process.env.NODE_ENV !== "production") {
    const vite = await createViteServer({
      server: { middlewareMode: true },
      appType: "spa",
    });
    app.use(vite.middlewares);
  } else {
    const distDir = path.join(__dirname, "dist");
    app.use(express.static(distDir));
    app.get("*", (_req, res) => {
      res.sendFile(path.join(distDir, "index.html"));
    });
  }

  app.listen(PORT, "0.0.0.0", () => {
    console.log(`SkripsiKu server running on http://0.0.0.0:${PORT}`);
  });
}

startServer();
