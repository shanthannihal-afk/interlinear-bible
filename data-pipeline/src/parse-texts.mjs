// Parsers for full-verse translations.
import { readFileSync } from 'node:fs';
import { BOOKS, byBsb, byVpl, verseId } from './books.mjs';
import { readZipEntry, readZipEntries } from './unzip.mjs';

const byUsfm = new Map(BOOKS.map((b) => [b.usfm, b]));

/**
 * Book names in the translation's language, from the USFM running header (\h),
 * falling back to the full title (\toc1). \toc2/\toc3 are often abbreviations.
 */
export function* parseUsfmBookNames(zipPath) {
  for (const [, data] of readZipEntries(readFileSync(zipPath), (n) => n.endsWith('.usfm') || n.endsWith('.SFM'))) {
    const text = data.toString('utf8');
    const book = byUsfm.get(/^\\id (\S+)/m.exec(text)?.[1]);
    if (!book) continue; // front matter, glossary, deuterocanon
    const field = (tag) => new RegExp(`^\\\\${tag} (.+)$`, 'm').exec(text)?.[1].trim() || null;
    const name = field('h') ?? field('toc1');
    if (name) yield { bookId: book.id, name };
  }
}

const TELUGU_ORDINALS = { మొదటి: '1', రెండవ: '2', మూడవ: '3' };

/**
 * The Telugu IRV headers use descriptive New Testament titles; shorten them to
 * the conventional forms for lists and titles:
 *   మత్తయి రాసిన సువార్త → మత్తయి సువార్త ("Matthew's Gospel")
 *   కొరింతీయులకు రాసిన మొదటి పత్రిక → 1 కొరింతీయులకు ("1 Corinthians")
 *   యాకోబు రాసిన పత్రిక → యాకోబు; యోహాను రాసిన ప్రకటన గ్రంథం → ప్రకటన గ్రంథం
 */
export function shortTeluguBookName(name) {
  let m;
  if ((m = /^(.+?) రాసిన సువార్త$/.exec(name))) return `${m[1]} సువార్త`;
  if ((m = /^(.+?) రాసిన (మొదటి|రెండవ|మూడవ) పత్రిక$/.exec(name))) return `${TELUGU_ORDINALS[m[2]]} ${m[1]}`;
  if ((m = /^(.+?) రాసిన పత్రిక$/.exec(name))) return m[1];
  if ((m = /^.+ రాసిన (ప్రకటన గ్రంథం)$/.exec(name))) return m[1];
  return name;
}

/** bsb.txt: "Genesis 1:1<TAB>In the beginning..." */
export function* parseBsb(path) {
  for (const line of readFileSync(path, 'utf8').split(/\r?\n/)) {
    const m = /^(.+) (\d+):(\d+)\t(.*)$/.exec(line);
    if (!m) continue;
    const book = byBsb.get(m[1]);
    if (!book) throw new Error(`unknown BSB book ${m[1]}`);
    yield { verseId: verseId(book.id, +m[2], +m[3]), text: m[4].trim() };
  }
}

/** eBible.org VPL (inside the _vpl.zip): "GEN 1:1 text" */
export function* parseVplZip(zipPath, entry) {
  const text = readZipEntry(readFileSync(zipPath), entry).toString('utf8');
  for (const line of text.split(/\r?\n/)) {
    const m = /^(\S+) (\d+):(\d+) (.*)$/.exec(line);
    if (!m) continue;
    const book = byVpl.get(m[1]);
    if (!book) continue; // deuterocanon or other books not in the 66
    yield { verseId: verseId(book.id, +m[2], +m[3]), text: m[4].trim() };
  }
}
