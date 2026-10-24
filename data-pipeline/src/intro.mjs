// Book introductions: history, purpose, summary, manuscripts and archaeology,
// with map places. Written for this app (CC BY-SA 4.0 with the rest of the data).
//
//   content/intro/books.json   language-neutral facts per book (genre, verses, places, finds)
//   content/intro/places.json  coordinates of every place
//   content/intro/finds.json   the site of every find
//   content/intro/<lang>/*.json  texts: books*.json, finds*.json, places.json (place and genre names)
import { existsSync, readdirSync, readFileSync } from 'node:fs';
import { join } from 'node:path';
import { ROOT } from './paths.mjs';

const DIR = join(ROOT, 'content', 'intro');
const read = (...p) => JSON.parse(readFileSync(join(DIR, ...p), 'utf8'));
const strip = (o) => Object.fromEntries(Object.entries(o).filter(([k]) => !k.startsWith('_')));

/** The language-neutral facts. */
export function introFacts() {
  return { books: strip(read('books.json')), places: strip(read('places.json')), finds: strip(read('finds.json')) };
}

/** Texts for [lang]: { books, finds, places, genres }, or null if not translated. */
export function introTexts(lang) {
  const dir = join(DIR, lang);
  if (!existsSync(dir)) return null;
  const out = { books: {}, finds: {}, places: {}, genres: {} };
  for (const f of readdirSync(dir).filter((x) => x.endsWith('.json')).sort()) {
    const data = JSON.parse(readFileSync(join(dir, f), 'utf8'));
    if (f.startsWith('books')) Object.assign(out.books, data);
    else if (f.startsWith('finds')) Object.assign(out.finds, data);
    else if (f === 'places.json') { Object.assign(out.places, data.places); Object.assign(out.genres, data.genres); }
  }
  return out;
}

const TEXT_FIELDS = ['meaning', 'author', 'date', 'written', 'audience', 'summary', 'purpose', 'history'];

/** Problems with the content, as strings (English must be complete; others may be partial). */
export function checkIntro(facts, texts, lang) {
  const problems = [];
  const complete = lang === 'en';
  for (let id = 1; id <= 66; id++) {
    const f = facts.books[id];
    if (!f) { problems.push(`book ${id}: no facts`); continue; }
    for (const v of f.verses) if (!/^\d+:\d+(-\d+)?$/.test(v)) problems.push(`book ${id}: bad verse ${v}`);
    for (const [key, role] of f.places) {
      if (!facts.places[key]) problems.push(`book ${id}: unknown place ${key}`);
      if (!['written', 'setting'].includes(role)) problems.push(`book ${id}: bad role ${role}`);
    }
    for (const key of f.finds) if (!facts.finds[key]) problems.push(`book ${id}: unknown find ${key}`);
    const t = texts.books[id];
    if (!t) { if (complete) problems.push(`${lang} book ${id}: no text`); continue; }
    for (const field of TEXT_FIELDS) if (!t[field]) problems.push(`${lang} book ${id}: missing ${field}`);
    if (!Array.isArray(t.themes) || !t.themes.length) problems.push(`${lang} book ${id}: missing themes`);
  }
  for (const [key, site] of Object.entries(facts.finds)) {
    if (!facts.places[site]) problems.push(`find ${key}: unknown site ${site}`);
    const t = texts.finds[key];
    if (complete && !(t?.name && t?.date && t?.kept && t?.note)) problems.push(`${lang} find ${key}: incomplete`);
  }
  if (complete) {
    for (const key of Object.keys(facts.places)) if (!texts.places[key]) problems.push(`${lang} place ${key}: no name`);
  }
  return problems;
}
