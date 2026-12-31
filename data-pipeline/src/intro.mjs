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
import { BOOKS } from './books.mjs';

const DIR = join(ROOT, 'content', 'intro');
const read = (...p) => JSON.parse(readFileSync(join(DIR, ...p), 'utf8'));
const strip = (o) => Object.fromEntries(Object.entries(o).filter(([k]) => !k.startsWith('_')));

/**
 * The language-neutral facts. eras.json orders the periods of Bible history
 * ([key, from, to], years BC negative); guide.json orders the "Life in Bible times" articles.
 */
export function introFacts() {
  return {
    books: strip(read('books.json')), places: strip(read('places.json')), finds: strip(read('finds.json')),
    eras: read('eras.json').eras, guide: read('guide.json').order,
  };
}

/** Texts for [lang]: { books, finds, places, genres }, or null if not translated. */
export function introTexts(lang) {
  const dir = join(DIR, lang);
  if (!existsSync(dir)) return null;
  const out = { books: {}, finds: {}, places: {}, genres: {}, eras: {}, eraNote: null, guide: {} };
  for (const f of readdirSync(dir).filter((x) => x.endsWith('.json')).sort()) {
    const data = JSON.parse(readFileSync(join(dir, f), 'utf8'));
    if (f.startsWith('books')) {
      for (const [id, t] of Object.entries(data)) out.books[id] = { ...out.books[id], ...t };
    }
    // context*.json: "The world at the time" and "Daily life" for each book.
    else if (f.startsWith('context')) {
      for (const [id, t] of Object.entries(data)) out.books[id] = { ...out.books[id], ...t };
    }
    else if (f.startsWith('guide')) Object.assign(out.guide, data);
    else if (f === 'eras.json') { Object.assign(out.eras, data.eras); out.eraNote = data.note; }
    else if (f.startsWith('finds')) Object.assign(out.finds, data);
    else if (f === 'places.json') { Object.assign(out.places, data.places); Object.assign(out.genres, data.genres); }
  }
  return out;
}

const TEXT_FIELDS = ['meaning', 'author', 'date', 'written', 'audience', 'summary', 'purpose', 'history'];
/** These may be empty: the Bible does not say, so the app says nothing. */
const OPEN_FIELDS = ['date', 'written', 'audience'];

const bookByOsis = new Map(BOOKS.map((b) => [b.osis, b]));

/**
 * A verse reference as written in the content, normalised to "book.chapter[.verse[-end]]":
 * "2:2-3" is in [bookId] itself, "Lev 19:9-10" or "Lev 25" use the OSIS book code.
 * Returns null if it cannot be read or points outside the book.
 */
export function parseRef(ref, bookId) {
  const m = /^(?:([1-3]?[A-Z][A-Za-z]+) )?(\d+)(?::(\d+)(?:-(\d+))?)?$/.exec(ref);
  if (!m) return null;
  const book = m[1] ? bookByOsis.get(m[1]) : BOOKS[bookId - 1];
  if (!book) return null;
  const [chapter, verse, end] = [m[2], m[3], m[4]].map((x) => (x ? +x : null));
  if (chapter < 1 || chapter > book.chapters || (end && end <= verse)) return null;
  if (!m[1] && !verse) return null;  // a bare number is ambiguous
  return `${book.id}.${chapter}` + (verse ? `.${verse}` : '') + (end ? `-${end}` : '');
}

/** Problems with the eras, the book timelines and the guide. */
function checkContext(facts, texts, lang, complete, problems) {
  const eraKeys = facts.eras.map((e) => e[0]);
  for (const key of eraKeys) {
    const e = texts.eras[key];
    if (complete && !(e?.name && e?.dates && e?.summary && e?.powers !== undefined)) problems.push(`${lang} era ${key}: incomplete`);
  }
  if (complete && !texts.eraNote) problems.push(`${lang} eras: no note`);
  for (let id = 1; id <= 66; id++) {
    const when = facts.books[id]?.when;
    if (lang === 'en') {
      const span = (r, name, optional) => {
        if (r == null) { if (!optional) problems.push(`book ${id}: no ${name}`); return; }
        if (!Array.isArray(r) || r.length !== 2 || r.some((k) => !eraKeys.includes(k)) || eraKeys.indexOf(r[0]) > eraKeys.indexOf(r[1])) {
          problems.push(`book ${id}: bad ${name} ${JSON.stringify(r)}`);
        }
      };
      if (!when) problems.push(`book ${id}: no when`);
      else {
        span(when.events, 'events', true); span(when.written, 'written', true);
        for (const k of when.overview ?? []) if (!eraKeys.includes(k)) problems.push(`book ${id}: bad overview era ${k}`);
      }
    }
    const t = texts.books[id];
    if (!t) continue;
    const en = lang === 'en' ? t : null;
    if (en) {
      if (!t.world) problems.push(`book ${id}: no world`);
      if (!Array.isArray(t.life) || t.life.length < 2 || t.life.length > 4) problems.push(`book ${id}: needs 2-4 daily-life topics`);
      for (const [n, item] of (t.life ?? []).entries()) {
        if (!item.title || !item.text) problems.push(`book ${id} life ${n}: no title or text`);
        for (const r of item.refs ?? []) if (!parseRef(r, id)) problems.push(`book ${id} life ${n}: bad ref ${r}`);
        if (item.guide && !facts.guide.includes(item.guide)) problems.push(`book ${id} life ${n}: unknown guide ${item.guide}`);
      }
    } else if (t.life) {
      for (const [n, item] of t.life.entries()) if (!item.title || !item.text) problems.push(`${lang} book ${id} life ${n}: no title or text`);
    }
  }
  for (const key of facts.guide) {
    const g = texts.guide[key];
    if (!g) { if (complete) problems.push(`${lang} guide ${key}: missing`); continue; }
    if (!g.title || !g.summary || !g.sections?.length) problems.push(`${lang} guide ${key}: incomplete`);
    for (const [n, sec] of (g.sections ?? []).entries()) {
      if (!sec.title || !sec.text) problems.push(`${lang} guide ${key} section ${n}: no title or text`);
      for (const r of sec.refs ?? []) if (!parseRef(r, 0) || !/^[1-3]?[A-Z]/.test(r)) problems.push(`guide ${key} section ${n}: bad ref ${r}`);
    }
  }
  for (const key of Object.keys(texts.guide)) if (!facts.guide.includes(key)) problems.push(`${lang} guide ${key}: not in guide.json`);
}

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
    for (const field of TEXT_FIELDS) if (!t[field] && !(OPEN_FIELDS.includes(field) && t[field] === '')) problems.push(`${lang} book ${id}: missing ${field}`);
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
  checkContext(facts, texts, lang, complete, problems);
  return problems;
}
