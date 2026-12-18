export type AcademicBlock =
  | { type: "chapter"; text: string }
  | { type: "subheading"; text: string }
  | { type: "numbered"; numberPrefix: string; text: string }
  | { type: "paragraph"; text: string }
  | { type: "toc"; title: string; isMajor: boolean };

const subheadingRegex = /^\d+\.\d+(?:\.\d+)?\s+.+/;
const numberedRegex = /^(\d+[.)])\s+(.+)/;
const bulletRegex = /^[-•*]\s+(.+)/;

export function cleanBodyText(
  raw: string,
  chapterGroup: string,
  sectionTitle: string
): string {
  const text = raw
    .replace(/\r\n/g, "\n")
    .replace(/^#{1,6}\s*/gm, "")
    .replace(/\*\*/g, "")
    .replace(/__/g, "")
    .replace(/```/g, "")
    .trim();

  const lines = text.split("\n");
  const grpLower = chapterGroup.trim().toLowerCase();
  const secLower = sectionTitle.trim().toLowerCase();
  const secNoDot = secLower.replace(/\.$/, "");

  while (lines.length > 0) {
    const first = lines[0].trim();
    const firstLower = first.toLowerCase();
    if (
      !first ||
      firstLower === grpLower ||
      firstLower === secLower ||
      firstLower.replace(/\.$/, "") === secNoDot
    ) {
      lines.shift();
    } else {
      break;
    }
  }
  return lines.join("\n").trim();
}

export function normalizeSubheading(title: string): string {
  return title.trim().replace(/\.$/, "");
}

export function splitIntoBalancedParagraphs(rawBody: string): string[] {
  const rawParas = rawBody
    .split(/\n\s*\n+/)
    .map((p) => p.trim())
    .filter(Boolean);

  const out: string[] = [];
  for (const para of rawParas) {
    const singleLines = para
      .split("\n")
      .map((l) => l.trim())
      .filter(Boolean);
    if (
      singleLines.length > 1 &&
      singleLines.every(
        (l) =>
          numberedRegex.test(l) ||
          bulletRegex.test(l) ||
          subheadingRegex.test(l)
      )
    ) {
      out.push(...singleLines);
    } else if (para.length > 950 && !numberedRegex.test(para)) {
      const sentences = para
        .split(/(?<=[.!?])\s+/)
        .filter((s) => s.trim().length > 0);
      if (sentences.length >= 6) {
        const mid = Math.floor(sentences.length / 2);
        out.push(sentences.slice(0, mid).join(" "));
        out.push(sentences.slice(mid).join(" "));
      } else {
        out.push(para.replace(/\n/g, " "));
      }
    } else {
      out.push(para.replace(/\n/g, " "));
    }
  }
  return out;
}

export function parseSectionBlocks(
  chapterGroup: string,
  sectionTitle: string,
  rawContent: string
): AcademicBlock[] {
  const cleaned = cleanBodyText(rawContent, chapterGroup, sectionTitle);
  const blocks: AcademicBlock[] = [];
  if (sectionTitle !== chapterGroup) {
    blocks.push({ type: "subheading", text: normalizeSubheading(sectionTitle) });
  }
  if (!cleaned) {
    blocks.push({ type: "paragraph", text: "(Bagian ini belum diisi.)" });
    return blocks;
  }

  const items = splitIntoBalancedParagraphs(cleaned);
  for (const item of items) {
    const numMatch = item.match(numberedRegex);
    const bulMatch = item.match(bulletRegex);
    if (subheadingRegex.test(item)) {
      blocks.push({ type: "subheading", text: normalizeSubheading(item) });
    } else if (numMatch) {
      blocks.push({
        type: "numbered",
        numberPrefix: numMatch[1],
        text: numMatch[2].trim(),
      });
    } else if (bulMatch) {
      blocks.push({
        type: "numbered",
        numberPrefix: "•",
        text: bulMatch[1].trim(),
      });
    } else {
      blocks.push({ type: "paragraph", text: item });
    }
  }
  return blocks;
}
