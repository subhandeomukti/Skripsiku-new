import { CitationMode, CitationStyle, ReferenceItem } from "../types/academic";

export function formatBibliographyEntry(
  ref: ReferenceItem,
  style: CitationStyle,
  index: number
): string {
  const authors = ref.authors.trim() || "Penulis Tidak Tercantum";
  const year = ref.year.trim() || "t.t.";
  const title = ref.title.trim().replace(/\.$/, "");
  const journal = ref.journalName.trim();
  const cityPrefix =
    ref.publisherCity.trim() &&
    !/tidak tercantum/i.test(ref.publisherCity)
      ? `${ref.publisherCity.trim()}: `
      : "";
  const volIssue = [
    ref.volume.trim() ? ref.volume.trim() : "",
    ref.issue.trim() ? `(${ref.issue.trim()})` : "",
  ].join("");
  const validPages =
    ref.pages.trim() && !/belum tersedia/i.test(ref.pages)
      ? ref.pages.trim()
      : "";
  const doiSuffix = ref.doi.trim() ? ` https://doi.org/${ref.doi.trim()}` : "";

  let raw = "";
  switch (style) {
    case "APA7": {
      raw = `${authors} (${year}). ${title}.`;
      if (journal) {
        raw += ` ${journal}`;
        if (volIssue) raw += `, ${volIssue}`;
        if (validPages) raw += `, ${validPages}`;
        raw += ".";
      }
      raw += doiSuffix;
      break;
    }
    case "IEEE": {
      raw = `[${index}] ${authors}, "${title},"`;
      if (journal) raw += ` ${journal},`;
      if (ref.volume.trim()) raw += ` vol. ${ref.volume.trim()},`;
      if (ref.issue.trim()) raw += ` no. ${ref.issue.trim()},`;
      if (validPages) raw += ` hlm. ${validPages},`;
      raw += ` ${year}.`;
      if (ref.doi.trim()) raw += ` doi: ${ref.doi.trim()}.`;
      break;
    }
    case "CHICAGO": {
      raw = `${authors}. ${year}. "${title}."`;
      if (journal) raw += ` ${cityPrefix}${journal}`;
      if (volIssue) raw += ` ${volIssue}`;
      if (validPages) raw += `: ${validPages}`;
      raw += `.${doiSuffix}`;
      break;
    }
    case "HARVARD": {
      raw = `${authors} (${year}) '${title}',`;
      if (journal) raw += ` ${cityPrefix}${journal},`;
      if (volIssue) raw += ` ${volIssue},`;
      if (validPages) raw += ` hlm. ${validPages}.`;
      raw += doiSuffix;
      break;
    }
  }

  return raw.replace(/\s+/g, " ").trim();
}

export function formatInTextOrFootnote(
  ref: ReferenceItem,
  style: CitationStyle,
  mode: CitationMode,
  index: number
): string {
  const firstAuthor =
    ref.authors.split(/[;,]/)[0]?.trim() || "Penulis";
  const year = ref.year.trim() || "t.t.";
  const validPages =
    ref.pages.trim() && !/belum tersedia/i.test(ref.pages)
      ? ref.pages.trim()
      : "";
  const pagePart = validPages ? `, hlm. ${validPages}` : "";

  if (mode === "FOOTNOTE") {
    const entry = formatBibliographyEntry(ref, style, index);
    return `[${index}] ${entry}`;
  }
  if (style === "IEEE") {
    return `[${index}]`;
  }
  return `(${firstAuthor}, ${year}${pagePart})`;
}
