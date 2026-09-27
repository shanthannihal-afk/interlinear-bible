// Parsers for STEPBible data files (TAHOT, TAGNT, TBESH/TBESG, TEHMC/TEGMC).
// Field layouts are documented in the header of each source file.
import { readFileSync } from 'node:fs';
import { byStep, verseId } from './books.mjs';
import { greekPron, hebrewPron } from './pronounce.mjs';

const lines = (path) => readFileSync(path, 'utf8').split(/\r?\n/);

// "Gen.31.55(32.1)#01=L" / "Act.2.11[2.10]#01=NKO" / "Rom.16.25{14.24}#03=K"
const REF = /^([1-3]?[A-Z][a-z]+)\.(\d+)\.(\d+)((?:[([{][\d.]+[)\]}])*)#(\d+)=(\S+)$/;

function parseRef(field) {
  const m = REF.exec(field);
  if (!m) return null;
  const book = byStep.get(m[1]);
  if (!book) throw new Error(`unknown book code ${m[1]} in ${field}`);
  const chapter = +m[2];
  const verse = +m[3];
  return {
    book: book.id,
    chapter,
    verse,
    verseId: verseId(book.id, chapter, verse),
    // Versification in other traditions: (Hebrew/NA) [KJV] {others}
    altRef: m[4] || null,
    wordNo: m[5],
    type: m[6],
  };
}

// dStrongs field, e.g. "H9009/{H0776G}\H9016" or "{H1008G}+\H9014".
// The root is in braces; "\" separates punctuation; "+" means the tag spans
// the next word too.
function parseHebrewStrongs(field) {
  const [lexical] = field.split('\\');
  const tags = lexical.split('/').map((t) => t.replace(/[{}+]/g, '')).filter(Boolean);
  const root = /\{([HG]\d+[A-Za-z]?)\}/.exec(field)?.[1] ?? tags[tags.length - 1] ?? null;
  return { strongs: root, strongsAll: tags.join(' ') };
}

// Hebrew transliteration "be./re.Shit" -> "bereshit"
const cleanTranslit = (s) => s.replace(/[/.]/g, '').toLowerCase().trim();

/** Yields one record per Hebrew/Aramaic word from a TAHOT file. */
export function* parseTahot(path) {
  for (const line of lines(path)) {
    if (!line || line.startsWith('#')) continue;
    const f = line.split('\t');
    const ref = parseRef(f[0]);
    if (!ref) continue;
    const { strongs, strongsAll } = parseHebrewStrongs(f[4]);
    const morph = f[5].trim();
    yield {
      ...ref,
      lang: morph.startsWith('A') ? 'A' : 'H', // Aramaic in Daniel, Ezra, etc.
      text: f[1].trim(), // keeps "/" (morpheme) and "\" (punctuation) separators
      translit: cleanTranslit(f[2]),
      pron: f[2].trim() ? hebrewPron(f[2]) : null,
      gloss: f[3].trim(), // "/" mirrors the Hebrew morpheme boundaries
      strongs,
      strongsAll,
      morph,
      editions: null,
      glossEs: null,
      note: f[6]?.trim() || null, // meaning variants (Ketiv etc.)
    };
  }
}

// Greek editions → bitmask, so the app can show NA28, TR or Byzantine text.
export const EDITIONS = { NA28: 1, NA27: 2, Tyn: 4, SBL: 8, WH: 16, Treg: 32, TR: 64, Byz: 128 };

function editionMask(field) {
  let mask = 0;
  for (const e of field.split('+')) mask |= EDITIONS[e.trim()] ?? 0;
  return mask;
}

/** Yields one record per Greek word from a TAGNT file. */
export function* parseTagnt(path) {
  for (const line of lines(path)) {
    if (!line || line.startsWith('#')) continue;
    const f = line.split('\t');
    const ref = parseRef(f[0]);
    if (!ref) continue;
    // "Βίβλος (Biblos)". Greek is NFC-normalised (oxia → tonos) so search and
    // fonts behave consistently; Hebrew is left untouched because NFC reorders
    // its vowel points.
    const tm = /^(.*?)\s*\(([^()]*)\)\s*$/.exec(f[1].trim().normalize('NFC'));
    // "G0976=N-NSF" or compound "G2443=CONJ + G5101=I-NSN"
    const parts = f[3].split(' + ').map((p) => p.trim().split('='));
    const text = tm ? tm[1] : f[1].trim().normalize('NFC');
    // Our own transliteration: syllabified, stress-marked, and consistent for
    // iota subscripts (STEPBible's has e.g. ἀρχῇ = "archēa").
    const guide = greekPron(text);
    yield {
      ...ref,
      lang: 'G',
      text,
      translit: guide?.translit ?? (tm ? tm[2] : null),
      pron: guide?.pron ?? null,
      gloss: f[2].trim(),
      strongs: parts[0][0],
      strongsAll: parts.map((p) => p[0]).join(' '),
      morph: parts.map((p) => p[1]).join(' + '),
      editions: editionMask(f[5] ?? ''),
      glossEs: f[8]?.trim() || null,
      note: f[6]?.trim() || null,
    };
  }
}

/** TBESH / TBESG: one entry per disambiguated Strong's number. */
export function* parseLexicon(path, language) {
  // eStrong  dStrong(= relation)  uStrong  lemma  translit  morph  gloss  meaning
  const ROW = /^[HG]\d{4}[A-Za-z]?\t([HG]\d{4}[A-Za-z]?)\s*=([^\t]*)\t[^\t]*\t([^\t]*)\t([^\t]*)\t([^\t]*)\t([^\t]*)\t(.*)$/;
  for (const line of lines(path)) {
    const m = ROW.exec(line);
    if (!m) continue;
    yield {
      strongs: m[1],
      language,
      relation: m[2].trim() || null,
      lemma: language === 'G' ? m[3].trim().normalize('NFC') : m[3].trim(),
      translit: m[4].trim(),
      morph: m[5].trim(),
      gloss: m[6].trim(),
      definition: m[7].trim(),
    };
  }
}

/** TEHMC / TEGMC full morphology codes. */
export function* parseMorphCodes(path, language) {
  const all = lines(path);
  for (let i = 0; i < all.length; i++) {
    const m = /^(\S+)\tFunction=(.+)$/.exec(all[i]);
    if (!m) continue;
    const summary = (all[i + 1] ?? '').trim().replace(/^"|"$/g, '').trim();
    const meaning = (all[i + 2] ?? '').trim();
    yield {
      code: m[1],
      language,
      summary,
      detail: `Function=${m[2]}`.replace(/\s*;\s*/g, '; ').trim(),
      meaning: meaning.startsWith('$') ? null : meaning || null,
    };
  }
}
