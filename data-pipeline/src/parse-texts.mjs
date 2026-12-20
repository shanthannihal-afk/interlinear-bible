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

/**
 * eBible.org VPL (inside the _vpl.zip): "GEN 1:1 text". [clean] tidies one
 * verse's text (see the cleaners below); empty verses (joined to a neighbour) are skipped.
 */
export function* parseVplZip(zipPath, entry, clean = (t) => t) {
  const text = readZipEntry(readFileSync(zipPath), entry).toString('utf8');
  for (const line of text.split(/\r?\n/)) {
    const m = /^(\S+) (\d+):(\d+) ?(.*)$/.exec(line);
    if (!m) continue;
    const book = byVpl.get(m[1]);
    if (!book) continue; // deuterocanon or other books not in the 66
    const t = clean(m[4].trim(), +m[3]);
    if (t) yield { verseId: verseId(book.id, +m[2], +m[3]), text: t };
  }
}

/**
 * The JPS Tanakh (1917) is numbered like English Bibles on eBible.org, with the
 * Hebrew number in front of verses where the two differ: "(32-1) And early in the
 * morning…". The app shows the Hebrew number itself, so the marks go.
 */
export const jpsCleaner = (text) => text.replace(/\(\d+-\d+\)\s*/g, '').trim();

/** The KJV marks new paragraphs with "¶ "; the reader shows one verse per line anyway. */
export const kjvCleaner = (text) => text.replace(/¶\s*/g, '').trim();

/**
 * The Hindi IRV prints cross-references inside the verse: "… की सृष्टि की। (इब्रा. 1:10, इब्रा. 11:3)".
 * The app has its own cross-references, so remove a parenthesis that holds only
 * references (book abbreviations and chapter:verse numbers); translator's notes stay.
 */
export function stripCrossReferences(text) {
  return text.replace(/\s*\(([^()]*)\)/g, (all, inner) => {
    const refs = inner.match(/\d+:\s*\d+/g);
    if (!refs || !/^[\s\d:;,.\-–\p{L}\p{M}]+$/u.test(inner)) return all;
    const words = inner.match(/[\p{L}\p{M}]+/gu) ?? [];
    return words.length <= refs.length && words.every((w) => w.length <= 8) ? '' : all;
  }).replace(/\s{2,}/g, ' ').trim();
}

// Monosyllables that lost their accent in the 1952 Spanish spelling rules.
const RV1909_SPELLING = new Map(Object.entries({
  á: 'a', Á: 'A', ó: 'o', Ó: 'O', é: 'e', É: 'E', ú: 'u', Ú: 'U',
  fué: 'fue', Fué: 'Fue', fuí: 'fui', Fuí: 'Fui', dió: 'dio', Dió: 'Dio', vió: 'vio', Vió: 'Vio',
  dí: 'di', Dí: 'Di', ví: 'vi', Ví: 'Vi', tí: 'ti', pié: 'pie',
}));
const RV1909_WORD = new RegExp(`(?<![\\p{L}])(${[...RV1909_SPELLING.keys()].join('|')})(?![\\p{L}])`, 'gu');

const CAPS_RUN = /(?<![\p{L}])\p{Lu}{2,}(?: \p{Lu}{2,})*(?![\p{L}])/u;

/**
 * Returns a cleaner for the Reina-Valera 1909 in today's spelling: "llamó Dios á la
 * luz" → "a la luz", fué → fue, destruído → destruido. Each chapter's first word (or
 * words) is in capitals in the printed edition ("EN el principio", "Y CONOCIÓ Adam",
 * "Y JEHOVÁ dijo"); those take the case the word has elsewhere in the text (conoció,
 * Jehová). Capitals for emphasis elsewhere (YO SOY) stay.
 */
export function rv1909Cleaner(zipPath, entry) {
  const lines = readZipEntry(readFileSync(zipPath), entry).toString('utf8').split(/\r?\n/);
  const capitalized = new Map(); // lower-case word → [lower count, capitalized count]
  for (const line of lines) {
    const words = line.replace(/^\S+ \d+:\d+ /, '').match(/\p{L}+/gu) ?? [];
    words.forEach((w, i) => {
      if (i === 0 || /^\p{Lu}{2,}$/u.test(w)) return; // sentence start or capitals
      const c = capitalized.get(w.toLowerCase()) ?? [0, 0];
      c[/^\p{Lu}/u.test(w) ? 1 : 0]++;
      capitalized.set(w.toLowerCase(), c);
    });
  }
  const upperFirst = (w) => w.replace(/^\p{L}/u, (c) => c.toUpperCase());
  return (text, verse) => {
    let t = text;
    if (verse === 1) {
      t = t.replace(CAPS_RUN, (run, at) => run.toLowerCase().split(' ').map((w, i) => {
        const [lower, upper] = capitalized.get(w) ?? [0, 0];
        const sentenceStart = i === 0 && /(^|[.:;!?])[\s¿¡“"‘'(]*$/.test(t.slice(0, at));
        return sentenceStart || upper > lower ? upperFirst(w) : w;
      }).join(' '));
    }
    return t.replace(RV1909_WORD, (w) => RV1909_SPELLING.get(w)).replace(/uíd/g, 'uid');
  };
}
