// Builds the app databases from downloaded sources:
//   out/bible-core.db   books, verses (+ BSB English), original-language words,
//                       lexicon, morphology codes, source attributions
//   out/pack-<lang>.db  language packs (verse text; Spanish NT word glosses)
//   out/text-<key>.db   more complete Bibles to switch to (KJV, WEB, LSV, Telugu OTCV)
import { createHash } from 'node:crypto';
import { mkdirSync, rmSync, existsSync, readFileSync } from 'node:fs';
import { join } from 'node:path';
import { DatabaseSync } from 'node:sqlite';
import { BOOKS, verseId } from './books.mjs';
import { SOURCES_DIR, OUT_DIR, ROOT } from './paths.mjs';
import { STEPBIBLE, BSB, PACKS, SPANISH_BIBLE, EXTRA_TEXTS, RELEASES, LANGUAGES, UBS_GREEK, UBS_HEBREW, UBS_SPANISH, SPANISH_BOOK_NAMES, NATURAL_EARTH, WORLD_SOURCES, OPENBIBLE_XREF } from './sources.mjs';
import { introFacts, introTexts, checkIntro, parseRef } from './intro.mjs';
import { crossReferences } from './xref.mjs';
import { mapShapes } from './map.mjs';
import { writeAtlas, writePackAtlas } from './atlas.mjs';
import { buildFamily, writeFamily, writePackFamily, loadFamilyTexts } from './family.mjs';
import { loadUbs, loadUbsEdition, assignSenses } from './senses.mjs';
import { loadTranslations, loadDomainTranslations } from './translations.mjs';
import { parseTahot, parseTagnt, parseLexicon, parseMorphCodes } from './parse-stepbible.mjs';
import { RENUMBER, renumber, fromHebrew, corrections } from './renumber.mjs';
import { parseBsb, parseVplZip, parseUsfmBookNames, shortTeluguBookName, stripCrossReferences, rv1909Cleaner, kjvCleaner, jpsCleaner } from './parse-texts.mjs';

// Bump when the schema changes; the app checks PRAGMA user_version.
const SCHEMA_VERSION = 3;
const DATA_VERSION = new Date().toISOString().slice(0, 10).replaceAll('-', '');

const src = (entry) => {
  const path = join(SOURCES_DIR, entry.file);
  if (!existsSync(path)) throw new Error(`missing ${entry.file} — run "npm run download" first`);
  return path;
};

function openFresh(name) {
  mkdirSync(OUT_DIR, { recursive: true });
  const path = join(OUT_DIR, name);
  rmSync(path, { force: true });
  const db = new DatabaseSync(path);
  db.exec(`PRAGMA journal_mode = OFF; PRAGMA synchronous = OFF; PRAGMA user_version = ${SCHEMA_VERSION};`);
  return db;
}

function inTransaction(db, fn) {
  db.exec('BEGIN');
  try { fn(); db.exec('COMMIT'); } catch (e) { db.exec('ROLLBACK'); throw e; }
}

function finish(db, label) {
  db.exec('ANALYZE; VACUUM;');
  db.close();
  console.log(`wrote ${label}`);
}

const META_SQL = 'CREATE TABLE meta (key TEXT PRIMARY KEY NOT NULL, value TEXT NOT NULL);';
const putMeta = (db, entries) => {
  const st = db.prepare('INSERT INTO meta (key, value) VALUES (?, ?)');
  for (const [k, v] of Object.entries(entries)) st.run(k, String(v));
};

// ---------------------------------------------------------------- core ----

function buildCore() {
  console.log('parsing STEPBible Hebrew & Greek…');
  const words = [];
  for (const f of STEPBIBLE.hebrew) words.push(...parseTahot(src(f)));
  for (const f of STEPBIBLE.greek) words.push(...parseTagnt(src(f)));

  // Canonical order; file order is preserved within a verse.
  words.forEach((w, i) => { w.seq = i; });
  words.sort((a, b) => a.verseId - b.verseId || a.seq - b.seq);

  const lexicon = [
    ...parseLexicon(src(STEPBIBLE.lexHebrew), 'H'),
    ...parseLexicon(src(STEPBIBLE.lexGreek), 'G'),
  ];
  const lemmaOf = new Map(lexicon.map((e) => [e.strongs, e.lemma]));

  console.log('matching UBS contextual senses…');
  const greek = loadUbs(src(UBS_GREEK), 'G');
  const hebrew = loadUbs(src(UBS_HEBREW), 'H');
  const matched = assignSenses(words, greek, hebrew, (s) => lemmaOf.get(s));
  console.log(`  senses: ${greek.senses.length} Greek, ${hebrew.senses.length} Hebrew; words matched ${matched.exact} + ${matched.byNeighbours} by position`);

  const bsb = new Map([...parseBsb(src(BSB))].map((v) => [v.verseId, v.text]));

  // Verses = union of verses that have original-language words or English text.
  const verses = new Map();
  const touch = (id) => {
    if (!verses.has(id)) {
      verses.set(id, { id, book: Math.floor(id / 1e6), chapter: Math.floor(id / 1000) % 1000, verse: id % 1000, altRef: null });
    }
    return verses.get(id);
  };
  for (const w of words) {
    const v = touch(w.verseId);
    if (w.altRef && !v.altRef) v.altRef = w.altRef;
  }
  for (const id of bsb.keys()) touch(id);

  const db = openFresh('bible-core.db');
  db.exec(`
    ${META_SQL}
    CREATE TABLE source (
      id TEXT PRIMARY KEY NOT NULL, name TEXT NOT NULL, license TEXT NOT NULL,
      url TEXT NOT NULL, usage TEXT NOT NULL);
    CREATE TABLE book (
      id INTEGER PRIMARY KEY NOT NULL, osis TEXT NOT NULL, usfm TEXT NOT NULL,
      name TEXT NOT NULL, testament TEXT NOT NULL, chapters INTEGER NOT NULL);
    CREATE TABLE verse (
      id INTEGER PRIMARY KEY NOT NULL,          -- BBCCCVVV
      book_id INTEGER NOT NULL, chapter INTEGER NOT NULL, verse INTEGER NOT NULL,
      alt_ref TEXT,                             -- other versification: (Heb/NA) [KJV] {other}
      text_en TEXT);                            -- Berean Standard Bible
    CREATE TABLE word (
      id INTEGER PRIMARY KEY NOT NULL,
      verse_id INTEGER NOT NULL, pos INTEGER NOT NULL,
      lang TEXT NOT NULL,                       -- H Hebrew, A Aramaic, G Greek
      text TEXT NOT NULL,                       -- Hebrew keeps "/" morpheme and "\\" punctuation splits
      translit TEXT,
      pron TEXT,                                -- syllables "·", stressed in capitals: be·re·SHEET
      gloss TEXT NOT NULL,                      -- English; "/" mirrors Hebrew morphemes
      strongs TEXT,                             -- root, disambiguated (e.g. H7225G)
      morph TEXT NOT NULL,                      -- STEPBible/OpenScriptures codes
      editions INTEGER,                         -- Greek only: bitmask, see meta.editions
      type TEXT NOT NULL,                       -- source/variant marker (L, Q(K), NKO, K, …)
      note TEXT,                                -- meaning variants
      sense INTEGER,                            -- contextual meaning here (sense.id)
      sense2 INTEGER);                          -- alternative meaning, when the dictionary lists two
    CREATE TABLE sense (                        -- UBS semantic dictionaries
      id INTEGER PRIMARY KEY NOT NULL, lang TEXT NOT NULL,
      entry TEXT NOT NULL,                      -- groups the senses of one dictionary word
      lemma TEXT NOT NULL, strongs TEXT, code TEXT, domain TEXT,
      definition TEXT, glosses TEXT, comment TEXT, occurrences INTEGER NOT NULL);
    CREATE TABLE lexicon (
      strongs TEXT PRIMARY KEY NOT NULL, language TEXT NOT NULL,
      lemma TEXT NOT NULL, translit TEXT, morph TEXT, gloss TEXT NOT NULL,
      definition TEXT, relation TEXT);
    CREATE TABLE morph (
      code TEXT PRIMARY KEY NOT NULL, language TEXT NOT NULL,
      summary TEXT NOT NULL, detail TEXT NOT NULL, meaning TEXT);
  `);

  inTransaction(db, () => {
    putMeta(db, {
      schema_version: SCHEMA_VERSION,
      data_version: DATA_VERSION,
      editions: JSON.stringify({ NA28: 1, NA27: 2, Tyn: 4, SBL: 8, WH: 16, Treg: 32, TR: 64, Byz: 128 }),
    });

    const s = db.prepare('INSERT INTO source VALUES (?, ?, ?, ?, ?)');
    s.run('stepbible', STEPBIBLE.name, STEPBIBLE.license, STEPBIBLE.homepage,
      'Hebrew & Greek text, transliteration, English glosses, Strong\'s tags, morphology, lexicons. Reformatted; see DATA_LICENSE.md for changes.');
    s.run('bsb', BSB.name, BSB.license, BSB.homepage, 'English verse text');
    s.run('opengnt', 'Open Greek New Testament Project, Eliran Wong (inside STEPBible TAGNT)', 'CC BY-SA 4.0',
      'https://github.com/eliranwong/OpenGNT',
      'Spanish word glosses of the Greek NT. Spanish literal translation mapped and adjusted by E. Barrientos, GALEED Project 2017.');
    s.run('ubs-greek', UBS_GREEK.name, UBS_GREEK.license, UBS_GREEK.homepage,
      `Contextual meaning of each Greek word. ${UBS_GREEK.attribution} Markup converted to plain text.`);
    s.run('ubs-hebrew', UBS_HEBREW.name, UBS_HEBREW.license, UBS_HEBREW.homepage,
      `Contextual meaning of each Hebrew word. ${UBS_HEBREW.attribution} Markup converted to plain text.`);

    const chapterCount = new Map();
    for (const v of verses.values()) chapterCount.set(v.book, Math.max(chapterCount.get(v.book) ?? 0, v.chapter));
    const b = db.prepare('INSERT INTO book VALUES (?, ?, ?, ?, ?, ?)');
    for (const book of BOOKS) {
      if (chapterCount.get(book.id) !== book.chapters) {
        throw new Error(`${book.name}: expected ${book.chapters} chapters, data has ${chapterCount.get(book.id)}`);
      }
      b.run(book.id, book.osis, book.usfm, book.name, book.testament, book.chapters);
    }

    const v = db.prepare('INSERT INTO verse VALUES (?, ?, ?, ?, ?, ?)');
    for (const x of [...verses.values()].sort((a, b) => a.id - b.id)) {
      v.run(x.id, x.book, x.chapter, x.verse, x.altRef, bsb.get(x.id) ?? null);
    }

    const w = db.prepare('INSERT INTO word VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)');
    let id = 0, pos = 0, lastVerse = 0;
    for (const x of words) {
      pos = x.verseId === lastVerse ? pos + 1 : 1;
      lastVerse = x.verseId;
      x.id = ++id;
      w.run(x.id, x.verseId, pos, x.lang, x.text, x.translit, x.pron, x.gloss, x.strongs,
        x.morph, x.editions, x.type, x.note, x.sense ?? null, x.sense2 ?? null);
    }

    const l = db.prepare('INSERT OR IGNORE INTO lexicon VALUES (?, ?, ?, ?, ?, ?, ?, ?)');
    for (const e of lexicon) l.run(e.strongs, e.language, e.lemma, e.translit, e.morph, e.gloss, e.definition, e.relation);

    const sn = db.prepare('INSERT INTO sense VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)');
    for (const x of [...greek.senses, ...hebrew.senses]) {
      sn.run(x.id, x.lang, x.entry, x.lemma, x.strongs, x.code, x.domain, x.definition, x.glosses, x.comment, x.occurrences);
    }

    // A few words carry disambiguated tags the lexicon lacks (e.g. H0430J while
    // the lexicon has H0430G). Add an alias row pointing at the nearest entry
    // with the same base number so every word resolves to a definition.
    const missing = db.prepare(`SELECT DISTINCT strongs FROM word
      WHERE strongs IS NOT NULL AND strongs NOT IN (SELECT strongs FROM lexicon)`).all();
    const nearest = db.prepare('SELECT * FROM lexicon WHERE strongs LIKE ? ORDER BY strongs LIMIT 1');
    for (const { strongs } of missing) {
      const base = strongs.slice(0, 5); // H0430J -> H0430, G20447 -> G2044
      const e = nearest.get(`${base}%`);
      if (!e) { console.warn(`no lexicon entry for ${strongs}`); continue; }
      l.run(strongs, e.language, e.lemma, e.translit, e.morph, e.gloss, e.definition, `alias of ${e.strongs}`);
    }

    const m = db.prepare('INSERT OR IGNORE INTO morph VALUES (?, ?, ?, ?, ?)');
    for (const [file, lang] of [[STEPBIBLE.morphHebrew, 'H'], [STEPBIBLE.morphGreek, 'G']]) {
      for (const e of parseMorphCodes(src(file), lang)) m.run(e.code, e.language, e.summary, e.detail, e.meaning);
    }
  });

  writeIntro(db, new Set(verses.keys()));
  inTransaction(db, () => {
    const { eras, places, steps } = writeAtlas(db, verseExists(new Set(verses.keys())));
    console.log(`  maps: ${eras} eras, ${places} places, ${steps} stops on journeys`);
  });
  writeCrossReferences(db, new Set(verses.keys()));

  console.log('people and families (TIPNR)…');
  const translitOf = new Map(lexicon.map((e) => [e.strongs, e.translit]));
  const family = buildFamily(src(STEPBIBLE.people), new Set(verses.keys()),
    (s) => translitOf.get(s) ?? translitOf.get(s.slice(0, 5)), bsb);
  inTransaction(db, () => {
    writeFamily(db, family, loadFamilyTexts('en'), new Set(verses.keys()));
    db.prepare('INSERT INTO source VALUES (?, ?, ?, ?, ?)').run('tipnr', STEPBIBLE.people.name, STEPBIBLE.license,
      STEPBIBLE.homepage, 'People of the Bible and their families, for the family tree');
  });
  console.log(`  family: ${family.descendants} descendants of Adam, ${family.rows.length} people in all, ${family.kin.length} parent links`);

  db.exec(`
    -- The large word indexes (~13 MB) are not shipped: the app builds them on
    -- first launch (BibleDatabase.install), which keeps the APK small.
    CREATE INDEX verse_chapter ON verse (book_id, chapter);
    CREATE INDEX sense_entry ON sense (entry);
  `);
  finish(db, `bible-core.db (${verses.size} verses, ${words.length} words)`);
  return { words, senses: [...greek.senses, ...hebrew.senses], family };
}

/** Whether a reference "book.chapter[.verse[-end]]" is a real verse (or chapter) of the Bible. */
const verseExists = (known) => (norm) => {
  const [b, c, v] = norm.split('-')[0].split('.').map(Number);
  return known.has(verseId(b, c, v ?? 1)) || (v == null && known.has(verseId(b, c, 0)));
};

/**
 * Book introductions (English) and the map shapes, in the core database.
 * intro.facts is language-neutral JSON; intro.text holds the English texts.
 */
function writeIntro(db, known) {
  const facts = introFacts();
  const en = introTexts('en');
  const problems = checkIntro(facts, en, 'en');
  // Every reference must be a real verse (or chapter) of the Bible.
  const exists = verseExists(known);
  const refs = (list, bookId, where) => (list ?? []).map((r) => {
    const norm = parseRef(r, bookId);
    if (norm && !exists(norm)) problems.push(`${where}: no such verse ${r}`);
    return norm;
  });
  const books = {};
  for (let id = 1; id <= 66; id++) {
    const t = en.books[id];
    books[id] = { ...t, life: (t?.life ?? []).map((item, n) => ({ ...item, refs: refs(item.refs, id, `book ${id} life ${n}`) })) };
  }
  const guide = Object.fromEntries(Object.entries(en.guide).map(([key, g]) => [key, {
    ...g, sections: g.sections.map((sec, n) => ({ ...sec, refs: refs(sec.refs, 0, `guide ${key} section ${n}`) })),
  }]));
  if (problems.length) throw new Error(`book introductions:\n  ${problems.join('\n  ')}`);
  db.exec(`
    CREATE TABLE intro (book_id INTEGER PRIMARY KEY NOT NULL, facts TEXT NOT NULL, text TEXT NOT NULL);
    CREATE TABLE intro_place (key TEXT PRIMARY KEY NOT NULL, lat REAL NOT NULL, lon REAL NOT NULL, name TEXT NOT NULL);
    CREATE TABLE intro_find (key TEXT PRIMARY KEY NOT NULL, site TEXT NOT NULL,
      name TEXT NOT NULL, date TEXT NOT NULL, kept TEXT NOT NULL, note TEXT NOT NULL);
    CREATE TABLE intro_label (key TEXT PRIMARY KEY NOT NULL, value TEXT NOT NULL);
    -- Periods of Bible history, in order; start/end are years (BC negative), null before history.
    CREATE TABLE era (key TEXT PRIMARY KEY NOT NULL, ord INTEGER NOT NULL, start INTEGER, end INTEGER,
      name TEXT NOT NULL, dates TEXT NOT NULL, summary TEXT NOT NULL, powers TEXT NOT NULL);
    -- "Life in Bible times": one JSON article per row {title, summary, sections: [{title, text, refs}]}.
    CREATE TABLE guide (key TEXT PRIMARY KEY NOT NULL, ord INTEGER NOT NULL, text TEXT NOT NULL);
    -- The maps: land and hole (an inland sea), lake, river, border (today's, between countries).
    -- data: Int16 pairs of (longitude, latitude) × 100.
    CREATE TABLE map_shape (id INTEGER PRIMARY KEY NOT NULL, kind TEXT NOT NULL, name TEXT, data BLOB NOT NULL);
  `);
  inTransaction(db, () => {
    const b = db.prepare('INSERT INTO intro VALUES (?, ?, ?)');
    for (let id = 1; id <= 66; id++) b.run(id, JSON.stringify(facts.books[id]), JSON.stringify(books[id]));
    const e = db.prepare('INSERT INTO era VALUES (?, ?, ?, ?, ?, ?, ?, ?)');
    facts.eras.forEach(([key, start, end], ord) => {
      const t = en.eras[key];
      e.run(key, ord, start, end, t.name, t.dates, t.summary, t.powers);
    });
    const g = db.prepare('INSERT INTO guide VALUES (?, ?, ?)');
    facts.guide.forEach((key, ord) => g.run(key, ord, JSON.stringify(guide[key])));
    const p = db.prepare('INSERT INTO intro_place VALUES (?, ?, ?, ?)');
    for (const [key, [lat, lon]] of Object.entries(facts.places)) p.run(key, lat, lon, en.places[key]);
    const f = db.prepare('INSERT INTO intro_find VALUES (?, ?, ?, ?, ?, ?)');
    for (const [key, site] of Object.entries(facts.finds)) {
      const t = en.finds[key];
      f.run(key, site, t.name, t.date, t.kept, t.note);
    }
    const l = db.prepare('INSERT INTO intro_label VALUES (?, ?)');
    for (const [key, value] of Object.entries(en.genres)) l.run(`genre.${key}`, value);
    l.run('era.note', en.eraNote);
    const m = db.prepare('INSERT INTO map_shape (kind, name, data) VALUES (?, ?, ?)');
    for (const s of mapShapes()) m.run(s.kind, s.name, s.data);
    const s = db.prepare('INSERT INTO source VALUES (?, ?, ?, ?, ?)');
    s.run('naturalearth', NATURAL_EARTH.name, NATURAL_EARTH.license, NATURAL_EARTH.homepage, 'Coastlines, lakes, rivers and today\'s borders on the maps');
    for (const [key, name, license, url, usage] of WORLD_SOURCES) s.run(key, name, license, url, usage);
  });
}

/** Related verses for each verse (OpenBible.info), the most helpful first. */
function writeCrossReferences(db, known) {
  const { rows, skipped } = crossReferences(src(OPENBIBLE_XREF), known);
  db.exec(`
    -- to_start..to_end is the linked verse or range; votes rank how helpful the link is.
    CREATE TABLE xref (verse_id INTEGER NOT NULL, to_start INTEGER NOT NULL, to_end INTEGER NOT NULL, votes INTEGER NOT NULL,
      PRIMARY KEY (verse_id, to_start)) WITHOUT ROWID;
  `);
  inTransaction(db, () => {
    const x = db.prepare('INSERT INTO xref VALUES (?, ?, ?, ?)');
    for (const r of rows) x.run(r.verseId, r.toStart, r.toEnd, r.votes);
    db.prepare('INSERT INTO source VALUES (?, ?, ?, ?, ?)')
      .run('openbible', OPENBIBLE_XREF.name, OPENBIBLE_XREF.license, OPENBIBLE_XREF.homepage, 'Cross-references between verses');
  });
  console.log(`  cross-references: ${rows.length} links (${skipped} outside the verse list skipped)`);
}

/** A pack's translated introductions, if content/intro/<lang>/ exists (missing parts fall back to English). */
function writePackIntro(db, lang) {
  const texts = introTexts(lang);
  if (!texts) return 0;
  const problems = checkIntro(introFacts(), texts, lang);
  if (problems.length) throw new Error(`${lang} book introductions:\n  ${problems.join('\n  ')}`);
  db.exec(`
    CREATE TABLE intro (book_id INTEGER PRIMARY KEY NOT NULL, text TEXT NOT NULL, source TEXT NOT NULL);
    CREATE TABLE intro_place (key TEXT PRIMARY KEY NOT NULL, name TEXT NOT NULL);
    CREATE TABLE intro_find (key TEXT PRIMARY KEY NOT NULL, name TEXT, date TEXT, kept TEXT, note TEXT);
    CREATE TABLE intro_label (key TEXT PRIMARY KEY NOT NULL, value TEXT NOT NULL);
    CREATE TABLE era (key TEXT PRIMARY KEY NOT NULL, name TEXT, dates TEXT, summary TEXT, powers TEXT);
    CREATE TABLE guide (key TEXT PRIMARY KEY NOT NULL, text TEXT NOT NULL);
  `);
  const source = texts.source ?? 'machine';
  const e = db.prepare('INSERT INTO era VALUES (?, ?, ?, ?, ?)');
  for (const [key, t] of Object.entries(texts.eras)) e.run(key, t.name ?? null, t.dates ?? null, t.summary ?? null, t.powers ?? null);
  const g = db.prepare('INSERT INTO guide VALUES (?, ?)');
  for (const [key, t] of Object.entries(texts.guide)) g.run(key, JSON.stringify(t));
  const b = db.prepare('INSERT INTO intro VALUES (?, ?, ?)');
  for (const [id, t] of Object.entries(texts.books)) b.run(+id, JSON.stringify(t), t.source ?? source);
  const p = db.prepare('INSERT INTO intro_place VALUES (?, ?)');
  for (const [key, name] of Object.entries(texts.places)) p.run(key, name);
  const f = db.prepare('INSERT INTO intro_find VALUES (?, ?, ?, ?, ?)');
  for (const [key, t] of Object.entries(texts.finds)) f.run(key, t.name ?? null, t.date ?? null, t.kept ?? null, t.note ?? null);
  const l = db.prepare('INSERT INTO intro_label VALUES (?, ?)');
  for (const [key, value] of Object.entries(texts.genres)) l.run(`genre.${key}`, value);
  if (texts.eraNote) l.run('era.note', texts.eraNote);
  return Object.keys(texts.books).length;
}

// --------------------------------------------------------------- packs ----

function createPack(lang, info) {
  const db = openFresh(`pack-${lang}.db`);
  db.exec(`
    ${META_SQL}
    CREATE TABLE verse_text (verse_id INTEGER PRIMARY KEY NOT NULL, text TEXT NOT NULL);
    CREATE TABLE word_gloss (word_id INTEGER PRIMARY KEY NOT NULL, gloss TEXT NOT NULL);
    CREATE TABLE book_name (book_id INTEGER PRIMARY KEY NOT NULL, name TEXT NOT NULL);
    -- Meanings and notes in this language, keyed by core sense.id.
    -- source: "ubs" (official UBS edition), "machine" (machine translation, not yet
    -- reviewed) or "reviewed" (checked by a native speaker); translator names the
    -- machine translation tool.
    CREATE TABLE sense_text (
      sense_id INTEGER PRIMARY KEY NOT NULL, definition TEXT, glosses TEXT, comment TEXT, domain TEXT,
      source TEXT NOT NULL, translator TEXT);
  `);
  // A download says which release it belongs to, not the day it was built, so that building it again gives the same file.
  putMeta(db, { schema_version: SCHEMA_VERSION, data_version: DATA_VERSION, lang, ...info });
  return db;
}

/**
 * Replaces English book names in Scripture references ("John 21:15") with the
 * pack language's names; references in notes are written with English names.
 */
function referenceLocalizer(localNames) {
  const byEnglish = new Map(BOOKS.map((b) => [b.name, localNames[b.id - 1]]));
  const names = [...byEnglish.keys()].sort((a, b) => b.length - a.length).map((n) => n.replace(/ /g, '\\s'));
  // "John 21:15", and chapter references like "Genesis 1".
  const pattern = new RegExp(`\\b(${names.join('|')})(?=\\s\\d)`, 'g');
  return (text) => text?.replace(pattern, (m) => byEnglish.get(m.replace(/\s/g, ' ')) ?? m) ?? null;
}

/** Credit shown in the app for a machine translation, from translations/*.jsonl "model". */
function translatorName(model) {
  if (!model) return null;
  if (model.startsWith('claude')) return 'Claude (Anthropic)';
  if (model.startsWith('indictrans2')) return 'IndicTrans2 (AI4Bharat)';
  if (model === 'sarvam-translate') return 'Sarvam-Translate (Sarvam AI)';
  throw new Error(`unknown translation model ${model}`);
}

/** Writes translated meanings; [lookup] maps a sense key to its translation. */
function writeSenseTexts(db, senses, lookup, domainOf, localize = (t) => t) {
  const st = db.prepare('INSERT INTO sense_text VALUES (?, ?, ?, ?, ?, ?, ?)');
  let n = 0;
  for (const s of senses) {
    const t = lookup(s.key);
    if (!t) continue;
    st.run(s.id, localize(t.definition ?? null), t.glosses ?? null, localize(t.comment ?? null),
      t.domain ?? (s.domain ? domainOf(s.domain) : null), t.source,
      t.source === 'machine' ? translatorName(t.model) : null);
    n++;
  }
  return n;
}

function buildTranslationPack(pack, senses, family) {
  const db = createPack(pack.lang, {
    name: pack.name, translation: pack.translation, abbr: pack.abbr, short: 'IRV',
    license: pack.license, copyright: pack.copyright, url: pack.homepage, numbers,
    ...(pack.download ? { data_version: LANGUAGES.tag } : {}),
  });
  let n = 0, names = 0, meanings = 0;
  const translations = loadTranslations(pack.lang);
  const domains = loadDomainTranslations(pack.lang);
  const localNames = [];
  const texts = new Map();
  for (const b of parseUsfmBookNames(src(pack.usfm))) {
    localNames[b.bookId - 1] = pack.lang === 'te' ? shortTeluguBookName(b.name) : b.name;
    names++;
  }
  if (names !== 66) throw new Error(`pack-${pack.lang}: expected 66 book names, got ${names}`);
  inTransaction(db, () => {
    meanings = writeSenseTexts(db, senses, (key) => translations.get(key), (d) => domains.get(d) ?? null,
      referenceLocalizer(localNames));
    const st = db.prepare('INSERT OR REPLACE INTO verse_text VALUES (?, ?)');
    const clean = pack.lang === 'hi' ? stripCrossReferences : undefined;
    for (const v of parseVplZip(src(pack), pack.vplEntry, clean)) { st.run(v.verseId, v.text); texts.set(v.verseId, v.text); n++; }
    const bn = db.prepare('INSERT OR REPLACE INTO book_name VALUES (?, ?)');
    localNames.forEach((name, i) => bn.run(i + 1, name));
  });
  const intros = writePackIntro(db, pack.lang);
  const people = writePackFamily(db, pack.lang, family, texts);
  const mapPlaces = writePackAtlas(db, pack.lang);
  if (pack.download) writePages(db, pack.lang);
  finish(db, `pack-${pack.lang}.db (${n} verses, ${names} book names, ${meanings} translated meanings, ${intros} introductions, ${people} people's names, ${mapPlaces} map places)`);
}

/** The texts of the pages that are files of the app (assets/) in the languages of the APK. */
const PAGES = ['objects', 'finds', 'evidence', 'records', 'law', 'compare', 'tribes', 'land'];

function writePages(db, lang) {
  db.exec('CREATE TABLE page (name TEXT PRIMARY KEY NOT NULL, json TEXT NOT NULL)');
  const st = db.prepare('INSERT INTO page VALUES (?, ?)');
  const missing = [];
  for (const name of PAGES) {
    const file = join(ROOT, 'content', 'pages', lang, `${name}.json`);
    if (existsSync(file)) st.run(name, JSON.stringify(JSON.parse(readFileSync(file, 'utf8'))));
    else missing.push(name);
  }
  if (missing.length && !process.env.DRAFT) throw new Error(`content/pages/${lang}: no ${missing.join(', ')}`);
  if (missing.length) console.warn(`pages: ${lang} still misses ${missing.join(', ')}`);
}

/**
 * Says how the words, meanings and people are numbered. A pack refers to them by number, and a downloaded one may
 * be older or newer than the app: where this differs, the app leaves the meanings and names of the pack out.
 */
function numbering(words, senses, family) {
  const h = createHash('sha256').update(`${words.length}\n`);
  for (const s of senses) h.update(`${s.id} ${s.key}\n`);
  for (const r of family.rows) h.update(`${r.id} ${r.tag}\n`);
  return h.digest('hex').slice(0, 16);
}

// Spanish verse text is the Reina-Valera 1909; word glosses ship with TAGNT (from the
// OpenGNT project, CC BY-SA, credited in the core source table).
// Word ids tie the pack to the core build with the same data_version.
function buildSpanishPack(words, senses, family) {
  const db = createPack('es', {
    name: 'Español', translation: SPANISH_BIBLE.translation, abbr: SPANISH_BIBLE.abbr, short: SPANISH_BIBLE.abbr,
    license: SPANISH_BIBLE.license, copyright: SPANISH_BIBLE.copyright, url: SPANISH_BIBLE.homepage, numbers,
  });
  let n = 0, verses = 0, meanings = 0;
  // Official UBS Spanish editions share sense keys with the English ones.
  const spanish = new Map();
  const texts = new Map();
  for (const e of UBS_SPANISH) for (const [k, v] of loadUbsEdition(src(e), e.lang, 'es')) spanish.set(k, { ...v, source: 'ubs' });
  inTransaction(db, () => {
    meanings = writeSenseTexts(db, senses, (key) => spanish.get(key), () => null, referenceLocalizer(SPANISH_BOOK_NAMES));
    const st = db.prepare('INSERT INTO word_gloss VALUES (?, ?)');
    for (const w of words) if (w.glossEs) { st.run(w.id, w.glossEs); n++; }
    const vt = db.prepare('INSERT OR REPLACE INTO verse_text VALUES (?, ?)');
    const clean = rv1909Cleaner(src(SPANISH_BIBLE), SPANISH_BIBLE.vplEntry);
    const source = new Map();
    for (const v of parseVplZip(src(SPANISH_BIBLE), SPANISH_BIBLE.vplEntry, clean)) if (v.text) source.set(v.verseId, v.text);
    for (const [id, text] of renumber(source, RENUMBER.es)) { vt.run(id, text); texts.set(id, text); verses++; }
    const bn = db.prepare('INSERT INTO book_name VALUES (?, ?)');
    SPANISH_BOOK_NAMES.forEach((name, i) => bn.run(i + 1, name));
  });
  const intros = writePackIntro(db, 'es');
  const people = writePackFamily(db, 'es', family, texts);
  const mapPlaces = writePackAtlas(db, 'es');
  finish(db, `pack-es.db (${verses} verses, ${n} word glosses, ${meanings} meanings from the UBS Spanish editions, ${intros} introductions, ${people} people's names, ${mapPlaces} map places)`);
}

/**
 * For texts numbered like the Hebrew Bible: the Hebrew-numbered verse that each
 * English-numbered Old Testament verse of the interlinear corresponds to (the core
 * verse table's alt_ref, e.g. Malachi 4:1 = "(3.19)", Psalm 3:0 = "(3.1)").
 */
function hebrewNumbering() {
  const core = new DatabaseSync(join(OUT_DIR, 'bible-core.db'), { readOnly: true });
  const rows = core.prepare('SELECT id, alt_ref FROM verse WHERE id < 40000000').all();
  core.close();
  return rows.map(({ id, alt_ref: alt }) => {
    const m = alt && /^\((\d+)\.(\d+)\)$/.exec(alt);
    return [id, m ? Math.floor(id / 1e6) * 1e6 + Number(m[1]) * 1000 + Number(m[2]) : id];
  });
}

const CLEANERS = { kjv: kjvCleaner, jps: jpsCleaner };
// Fewest verses a text may have: whole Bibles about 31,100; one Testament 23,100 or 7,950.
const MIN_VERSES = { all: 29000, ot: 22000, nt: 7900 };

/**
 * One more complete Bible (or Testament) in its own database, verse text only.
 * Texts are stored as published, apart from the clean-ups their notice names and the
 * verse numbers (renumber.mjs). A download whose file went out with the old numbers
 * (oldNumbers in RELEASES) keeps them there; what is wrong in them goes into the table
 * fix, from there into the app's list of downloads, and is put right on the phone.
 */
function buildTextPack(t) {
  const db = openFresh(`text-${t.key}.db`);
  db.exec(`
    ${META_SQL}
    CREATE TABLE verse_text (verse_id INTEGER PRIMARY KEY NOT NULL, text TEXT NOT NULL);
  `);
  putMeta(db, {
    schema_version: SCHEMA_VERSION, data_version: t.bundled ? DATA_VERSION : t.release, key: t.key, lang: t.lang, short: t.short,
    translation: t.translation, license: t.license, copyright: t.notice, url: t.homepage, testament: t.testament,
  });
  const source = new Map();
  for (const v of parseVplZip(src(t), t.vplEntry, CLEANERS[t.clean] ?? t.clean)) if (v.text) source.set(v.verseId, v.text);
  let verses = source;
  if (t.hebrewNumbers) {
    verses = new Map([...source].filter(([id]) => id >= 40_000_000));
    for (const [english, hebrew] of hebrewNumbering()) if (source.has(hebrew)) verses.set(english, source.get(hebrew));
  }
  const right = renumber(source, RENUMBER[t.key], t.hebrewNumbers ? fromHebrew(hebrewNumbering()) : undefined);
  const sent = !t.bundled && RELEASES[t.release].oldNumbers;
  const fix = sent ? corrections(verses, right) : null;
  if (!sent) verses = right;
  inTransaction(db, () => {
    const st = db.prepare('INSERT INTO verse_text VALUES (?, ?)');
    for (const [id, text] of [...verses].sort((a, b) => a[0] - b[0])) st.run(id, text);
    db.exec('CREATE TABLE fix (json TEXT NOT NULL)');
    if (fix) db.prepare('INSERT INTO fix VALUES (?)').run(JSON.stringify(fix));
  });
  const n = right.size;
  if (n < (t.min ?? MIN_VERSES[t.testament.replace('+', '')])) throw new Error(`text-${t.key}: only ${n} verses`);
  finish(db, `text-${t.key}.db (${n} verses, ${t.license}${t.bundled ? ', in the APK' : ', download'})`);
}

const { words, senses, family } = buildCore();
const numbers = numbering(words, senses, family);
{
  const db = new DatabaseSync(join(OUT_DIR, 'bible-core.db'));
  putMeta(db, { numbers });
  db.close();
}
for (const pack of PACKS) buildTranslationPack(pack, senses, family);
for (const t of EXTRA_TEXTS) buildTextPack(t);
buildSpanishPack(words, senses, family);
