// Daily native-speaker review of the machine-translated meanings, one book a day.
//
//   node src/review.mjs prepare te [--date 2026-09-29] [--candidates 150]
//       Screens every not-yet-screened meaning used in the next book and writes
//       translations/review/days/<date>.candidates.json for Claude to triage,
//       plus <date>.glosses.tsv (the unflagged ones, gloss by gloss) to skim.
//   node src/review.mjs add te <date> <key>...        also review these meanings
//   node src/review.mjs publish te <date> <options.json>
//       Keeps the candidates Claude wrote options for and writes
//       <date>.json, the day's review sheet (the document the review page shows).
//   node src/review.mjs apply te <date> <decisions.json>
//       Appends the approved choices to translations/<lang>.jsonl as "reviewed"
//       (choices marked by: "claude" stay "machine", with checked: "claude").
//   node src/review.mjs status te
//   node src/review.mjs list te <date>          compact candidate list for triage
//   node src/review.mjs forms te <regex>        word forms in the machine translations, for bulk fixes
//
// The screening compares each translation with the English UBS text and with
// the words the Indian Revised Version (IRV) uses in the verses where the
// meaning occurs. It only finds candidates; Claude proposes corrections and the
// reviewer decides.
import { DatabaseSync } from 'node:sqlite';
import { appendFileSync, existsSync, mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import { join } from 'node:path';
import { BOOKS } from './books.mjs';
import { OUT_DIR, SOURCES_DIR } from './paths.mjs';
import { UBS_GREEK, UBS_HEBREW } from './sources.mjs';
import { loadUbs } from './senses.mjs';
import { TRANSLATIONS_DIR, loadTranslations } from './translations.mjs';

const REVIEW_DIR = join(TRANSLATIONS_DIR, 'review');
const DAYS_DIR = join(REVIEW_DIR, 'days');
// New Testament first (most read), then the Old, each in canonical order.
const ORDER = [...BOOKS.filter((b) => b.id >= 40), ...BOOKS.filter((b) => b.id < 40)].map((b) => b.id);
const DAILY_CAP = 60; // suggestions a reviewer sees per day
const SPOT_CHECKS = 3; // unflagged meanings shown anyway, to catch what screening misses

const [command, lang = 'te', ...args] = process.argv.slice(2);
const flag = (name, fallback) => {
  const i = args.indexOf(`--${name}`);
  return i >= 0 ? args[i + 1] : fallback;
};

const statePath = join(REVIEW_DIR, `${lang}.state.json`);
const loadState = () => (existsSync(statePath)
  ? JSON.parse(readFileSync(statePath, 'utf8'))
  : { lang, next: 0, backlog: [], screened: {}, reviewed: {}, days: {} });
const saveState = (s) => writeFileSync(statePath, `${JSON.stringify(s, null, 1)}\n`);
const today = () => new Date().toLocaleDateString('en-CA'); // YYYY-MM-DD, local time

// ---------------------------------------------------------------- data access

function englishSenses() {
  const byId = new Map();
  for (const [d, l] of [[UBS_GREEK, 'G'], [UBS_HEBREW, 'H']]) {
    for (const s of loadUbs(join(SOURCES_DIR, d.file), l).senses) byId.set(s.id, s);
  }
  return byId;
}

function openData() {
  const core = new DatabaseSync(join(OUT_DIR, 'bible-core.db'), { readOnly: true });
  const pack = new DatabaseSync(join(OUT_DIR, `pack-${lang}.db`), { readOnly: true });
  const names = new Map(pack.prepare('SELECT book_id, name FROM book_name').all().map((r) => [r.book_id, r.name]));
  const verseText = pack.prepare('SELECT text FROM verse_text WHERE verse_id = ?');
  const translit = core.prepare('SELECT translit FROM lexicon WHERE strongs = ?');
  return { core, pack, names, verseText, translit };
}

const ref = (names, verseId) => {
  const b = Math.floor(verseId / 1e6), c = Math.floor(verseId / 1e3) % 1000, v = verseId % 1000;
  return `${names.get(b)} ${c}:${v}`;
};

function links(strongs) {
  const m = /^([GH])0*(\d+)/.exec(strongs ?? '');
  if (!m) return [];
  const [, t, n] = m;
  const greek = t === 'G';
  return [
    { name: 'STEPBible', url: `https://www.stepbible.org/?q=strong=${t}${n.padStart(4, '0')}` },
    { name: 'BibleHub', url: `https://biblehub.com/${greek ? 'greek' : 'hebrew'}/${n}.htm` },
    { name: 'Blue Letter Bible', url: `https://www.blueletterbible.org/lexicon/${t.toLowerCase()}${n}/kjv/${greek ? 'tr' : 'wlc'}/0-1/` },
  ];
}

// ------------------------------------------------------------- Telugu checks

const TE = {
  క: 'k', ఖ: 'k', గ: 'g', ఘ: 'g', ఙ: 'n', చ: 'c', ఛ: 'c', జ: 'j', ఝ: 'j', ఞ: 'n', ట: 't', ఠ: 't', డ: 'd', ఢ: 'd',
  ణ: 'n', త: 't', థ: 't', ద: 'd', ధ: 'd', న: 'n', ప: 'p', ఫ: 'p', బ: 'b', భ: 'b', మ: 'm', య: 'y', ర: 'r', ఱ: 'r',
  ల: 'l', ళ: 'l', వ: 'v', శ: 's', ష: 's', స: 's', హ: 'h',
};
/** Consonant skeleton of Telugu text: "హాక్" -> "hk". */
const teSkeleton = (s) => [...s].map((c) => TE[c] ?? '').join('');
/** The same for English: "hawk" -> "hk", "oracle" -> "rkl". */
const enSkeleton = (s) => s.toLowerCase().replace(/ph/g, 'p').replace(/[cq]/g, 'k').replace(/x/g, 'ks')
  .replace(/f/g, 'p').replace(/w/g, 'v').replace(/(?<=[bcdfgjklmnpqrstvxz])h/g, '')
  .replace(/[^bcdfghjklmnpqrstvxyz]/g, '').replace(/[vy](?=$)/g, '').replace(/(.)\1+/g, '$1');

function editDistance(a, b) {
  const d = Array.from({ length: a.length + 1 }, (_, i) => [i, ...Array(b.length).fill(0)]);
  for (let j = 1; j <= b.length; j++) d[0][j] = j;
  for (let i = 1; i <= a.length; i++) {
    for (let j = 1; j <= b.length; j++) {
      d[i][j] = Math.min(d[i - 1][j] + 1, d[i][j - 1] + 1, d[i - 1][j - 1] + (a[i - 1] === b[j - 1] ? 0 : 1));
    }
  }
  return d[a.length][b.length];
}
const soundsAlike = (en, te) => {
  const a = enSkeleton(en), b = teSkeleton(te).replace(/(.)\1+/g, '$1');
  return a.length >= 2 && (a === b || (a.length >= 4 && b.length >= 4 && editDistance(a, b) <= 1));
};

/** Drops Telugu case and number endings: పరిసయ్యులు, పరిసయ్యుడు -> పరిసయ్యు. */
const teBase = (w) => {
  for (let i = 0; i < 2; i++) w = w.replace(/(యొక్క|లందరూ|లారా|లూ|లు|ల|డు|ని|కి|కు|తో|లో|ది|ను|ము|వు|గా)$/, '');
  return w;
};

// Grammar words: the IRV rarely has a word for them, so they are not compared.
const FUNCTION_WORDS = new Set(('the a an he she it they them him her his its their we us our you your i me my this that these '
  + 'those who whom which what and or but for because if then so also even not no nor in on at to from of by with into '
  + 'through upon as than be is are was were been being have has had do does did will would shall should may might can '
  + 'could must there here when where while until since before after about above below over under again very just only '
  + 'indeed truly now yet still behold oh o').split(' '));
const grammatical = (glosses) => glosses.length > 0
  && glosses.every((g) => g.toLowerCase().replace(/[()]/g, '').split(/\s+/).every((w) => FUNCTION_WORDS.has(w)));

/** "లోపల, లోపల, లోపల…": the model sometimes repeats itself. */
const repeats = (s) => /(\S+)(?:[,;]?\s+\1){2,}/u.test(s ?? '');

const items = (s) => (s ?? '').split(';').map((x) => x.trim()).filter(Boolean);
const isName = (gloss) => /^[A-Z][a-z]/.test(gloss) && !/^(God|Lord|Spirit)\b/.test(gloss);
/** First few letters of a Telugu word, to find it inside inflected IRV words. */
const stem = (w) => [...w].slice(0, Math.min(4, [...w].length)).join('');

function screen(en, te, verses) {
  const flags = [];
  const enG = items(en.glosses), teG = items(te.glosses);
  const names = enG.filter(isName);
  // 1. Sentences the model left in English.
  for (const f of ['definition', 'comment']) {
    if (/[A-Za-z]{2,}(?:\s+[A-Za-z,']{2,}){4,}/.test((te[f] ?? '').replace(/\b(?:[1-3] )?[A-Z][a-z]+(?: of [A-Z][a-z]+)? \d+(?::\d+)?/g, ''))) {
      flags.push({ code: 'english-left', detail: f });
    }
  }
  // 2. Words only sounded out in Telugu letters (హాక్ for "hawk"); names are expected to be.
  for (const t of teG) {
    const e = enG.filter((g) => !isName(g)).find((g) => g.split(' ').some((w) => w.length > 2 && soundsAlike(w, t)));
    if (e) flags.push({ code: 'sounded-out', detail: `${e} → ${t}` });
  }
  // 3. Command forms (నమ్మండి, "trust!") for verbs.
  if (enG.some((g) => g.startsWith('to ')) && teG.some((t) => /ండి$/.test(t))) {
    flags.push({ code: 'command-form', detail: teG.filter((t) => /ండి$/.test(t)).join('; ') });
  }
  for (const f of ['definition', 'glosses', 'comment']) {
    if (repeats(te[f])) flags.push({ code: 'repeated', detail: f });
  }
  // 4. Much shorter than the English: part of it was probably dropped.
  for (const f of ['definition', 'comment']) {
    const a = (en[f] ?? '').length, b = (te[f] ?? '').length;
    if (a > 80 && b < a * 0.45) flags.push({ code: 'too-short', detail: f });
  }
  // 5. Compare with the IRV wording where the meaning occurs.
  const irv = verses.map((v) => v.text).join(' ');
  if (irv && teG.length) {
    if (names.length) {
      const words = irv.split(/[\s,.;:!?‘’“”"()]+/).filter(Boolean);
      for (const t of teG.filter((x) => !x.includes(' '))) {
        if (irv.includes(t)) continue;
        const tb = teBase(t);
        const best = words.filter((w) => teBase(w) !== tb && w.startsWith([...t][0])
          && teSkeleton(teBase(w)).length >= 2 && editDistance(teSkeleton(teBase(w)), teSkeleton(tb)) <= 1);
        if (best.length) flags.push({ code: 'name-spelling', detail: `${t} ≠ IRV ${[...new Set(best)].slice(0, 3).join(', ')}` });
      }
    } else if (!grammatical(enG) && !teG.some((t) => t.split(' ').some((w) => w.length > 1 && irv.includes(stem(w))))) {
      flags.push({ code: 'not-in-irv', detail: 'none of the Telugu words appears in these IRV verses' });
    }
  }
  return flags;
}

// ---------------------------------------------------------------- commands

function prepare() {
  const date = flag('date', today());
  const limit = +flag('candidates', 150);
  const state = loadState();
  if (state.days[date]) {
    console.log(`${date} already prepared: ${JSON.stringify(state.days[date])}`);
    return;
  }
  const bookId = ORDER[state.next];
  const english = englishSenses();
  const translations = loadTranslations(lang);
  const { core, names, verseText, translit } = openData();

  const found = new Map(); // sense id -> {count, verses: [{id, form}]}
  if (bookId) {
    const rows = core.prepare(`SELECT verse_id, text, sense, sense2 FROM word
      WHERE verse_id BETWEEN ? AND ? AND (sense IS NOT NULL OR sense2 IS NOT NULL) ORDER BY id`).all(bookId * 1e6, bookId * 1e6 + 999999);
    for (const r of rows) {
      for (const id of [r.sense, r.sense2]) {
        if (id == null) continue;
        const f = found.get(id) ?? found.set(id, { count: 0, verses: [] }).get(id);
        f.count++;
        if (f.verses.length < 5 && !f.verses.some((v) => v.id === r.verse_id)) f.verses.push({ id: r.verse_id, form: r.text });
      }
    }
  }
  const candidates = [], clean = [];
  for (const [id, f] of [...found].sort((a, b) => b[1].count - a[1].count)) {
    const en = english.get(id);
    const te = en && translations.get(en.key);
    if (!te || state.screened[en.key] || state.reviewed[en.key] || te.source !== 'machine') continue;
    const verses = f.verses.map((v) => ({ ref: ref(names, v.id), form: v.form, text: verseText.get(v.id)?.text ?? '' }));
    const item = card(en, te, f.count, verses, translit);
    item.flags = screen(en, te, verses);
    (item.flags.length ? candidates : clean).push(item);
    state.screened[en.key] = bookId;
  }
  // Earlier flagged meanings that did not fit fill up days with small books.
  const fromBacklog = [];
  while (candidates.length + fromBacklog.length < limit && state.backlog.length) {
    const key = state.backlog.shift();
    const en = [...english.values()].find((s) => s.key === key);
    const te = translations.get(key);
    if (en && te && !state.reviewed[key]) fromBacklog.push({ ...card(en, te, 0, [], translit), flags: [{ code: 'backlog', detail: 'carried over' }] });
  }
  const today_ = candidates.slice(0, limit);
  state.backlog.push(...candidates.slice(limit).map((c) => c.key));
  const spot = shuffle(clean, date).slice(0, SPOT_CHECKS).map((c) => ({ ...c, flags: [{ code: 'spot-check', detail: 'random sample of meanings that passed the checks' }] }));

  mkdirSync(DAYS_DIR, { recursive: true });
  const book = BOOKS.find((b) => b.id === bookId);
  const out = {
    date, lang, book: book ? { id: book.id, name: book.name, local: names.get(book.id) } : null,
    screened: found.size, candidates: [...today_, ...fromBacklog, ...spot],
  };
  writeFileSync(join(DAYS_DIR, `${date}.candidates.json`), `${JSON.stringify(out, null, 1)}\n`);
  writeFileSync(join(DAYS_DIR, `${date}.glosses.tsv`),
    clean.map((c) => [c.key, c.lemma, c.english.glosses ?? '', c.telugu.glosses ?? ''].join('\t')).join('\n') + '\n');
  state.days[date] = { book: bookId ?? null, screened: found.size, candidates: out.candidates.length, published: 0, applied: 0 };
  if (bookId) state.next++;
  saveState(state);
  core.close();
  console.log(`${date}: ${book?.name ?? 'backlog only'} — ${found.size} meanings used, ${candidates.length} flagged `
    + `(${today_.length} for today, ${candidates.length - today_.length} to backlog), ${fromBacklog.length} from backlog, `
    + `${spot.length} spot checks, ${clean.length} passed → days/${date}.candidates.json`);
}

function card(en, te, count, verses, translit) {
  return {
    key: en.key, id: en.id, lang: en.key[0], lemma: en.lemma, strongs: en.strongs ?? null,
    translit: (en.strongs && translit.get(en.strongs)?.translit) || null,
    count, verses,
    english: { definition: en.definition ?? null, glosses: en.glosses ?? null, comment: en.comment ?? null, domain: en.domain ?? null },
    telugu: { definition: te.definition ?? null, glosses: te.glosses ?? null, comment: te.comment ?? null, model: te.model ?? null },
    links: links(en.strongs),
  };
}

function shuffle(list, seed) {
  let h = [...seed].reduce((a, c) => (a * 31 + c.charCodeAt(0)) >>> 0, 7);
  const rnd = () => ((h = (h * 1103515245 + 12345) >>> 0) / 2 ** 32);
  return list.map((x) => [rnd(), x]).sort((a, b) => a[0] - b[0]).map((x) => x[1]);
}

function add() {
  const [date, ...keys] = args;
  const file = join(DAYS_DIR, `${date}.candidates.json`);
  const day = JSON.parse(readFileSync(file, 'utf8'));
  const english = englishSenses();
  const byKey = new Map([...english.values()].map((s) => [s.key, s]));
  const translations = loadTranslations(lang);
  const { core, translit } = openData();
  for (const key of keys) {
    if (day.candidates.some((c) => c.key === key)) continue;
    const en = byKey.get(key), te = translations.get(key);
    if (!en || !te) { console.error(`unknown or untranslated: ${key}`); continue; }
    day.candidates.push({ ...card(en, te, 0, [], translit), flags: [{ code: 'claude', detail: 'spotted while skimming the glosses' }] });
  }
  core.close();
  writeFileSync(file, `${JSON.stringify(day, null, 1)}\n`);
  console.log(`${date}: ${day.candidates.length} candidates`);
}

/**
 * A bulk fix: one systematic error corrected in every machine-translated meaning.
 *   words        exact word forms to replace, { "జెరూసలేంలో": "యెరూషలేములో" }
 *   glossEndings gloss items ending in one form get the other: [["డానికి", "డం"]]
 *   fields       which fields (default all three); when: regex the English field must match
 */
function applyRule(rule, te, en) {
  const when = rule.when ? new RegExp(rule.when) : null;
  const out = {};
  for (const f of rule.fields ?? ['definition', 'glosses', 'comment']) {
    let text = te[f];
    if (!text || (when && !when.test(en?.[f] ?? ''))) continue;
    if (rule.words) {
      text = text.split(/([\s,.;:!?()‘’'"“”/–-]+)/).map((w) => rule.words[w] ?? w).join('');
    }
    if (rule.glossEndings && f === 'glosses') {
      text = text.split('; ').map((g) => {
        const e = rule.glossEndings.find(([from]) => g.endsWith(from));
        return e ? g.slice(0, -e[0].length) + e[1] : g;
      }).join('; ');
    }
    if (text !== te[f]) out[f] = text;
  }
  return Object.keys(out).length ? out : null;
}

const docKey = (key) => key.replace(/:/g, '_'); // review page document fields

/**
 * options.json: {
 *   items: { "<key>": { note, options: [{ label, definition?, glosses?, comment? }] } },
 *   rules: [{ id, title, note, words?, glossEndings?, fields?, when? }]
 * }
 */
function publish() {
  const [date, optionsFile] = args;
  const day = JSON.parse(readFileSync(join(DAYS_DIR, `${date}.candidates.json`), 'utf8'));
  const { items: options = {}, rules = [] } = JSON.parse(readFileSync(optionsFile, 'utf8'));
  const state = loadState();
  const kept = [];
  for (const c of day.candidates) {
    const o = options[c.key];
    const spot = c.flags.some((f) => f.code === 'spot-check');
    if (!o?.options?.length && !spot) continue; // Claude found nothing to change
    kept.push({ ...c, docKey: docKey(c.key), note: o?.note ?? '', options: (o?.options ?? []).map((x, i) => ({ id: `o${i + 1}`, ...x })) });
  }
  // How many meanings each bulk fix changes, with a few examples.
  const translations = loadTranslations(lang);
  const english = new Map([...englishSenses().values()].map((s) => [s.key, s]));
  const sheetRules = rules.map((r) => {
    let count = 0;
    const examples = [];
    for (const [key, te] of translations) {
      if (te.source !== 'machine') continue;
      const changed = applyRule(r, te, english.get(key));
      if (!changed) continue;
      count++;
      if (examples.length < 3) {
        const f = Object.keys(changed)[0];
        const a = te[f], b = changed[f];
        let i = 0;
        while (i < a.length && a[i] === b[i]) i++;
        const from = Math.max(0, a.lastIndexOf(' ', Math.max(0, i - 40)));
        const cut = (s) => (from > 0 ? '…' : '') + s.slice(from, from + 130).trim() + (s.length > from + 130 ? '…' : '');
        examples.push({ lemma: english.get(key)?.lemma ?? '', field: f, before: cut(a), after: cut(b) });
      }
    }
    return { ...r, docKey: `rule_${r.id}`, count, examples };
  }).filter((r) => r.count > 0);
  // The page stores a day in one document (at most 256 KiB): keep what the reviewer reads.
  const clip = (s, n) => (s && s.length > n ? `${s.slice(0, n).trimEnd()}…` : s);
  const slim = (c) => ({
    ...c, id: undefined, telugu: { ...c.telugu, model: undefined, comment: clip(c.telugu.comment, 900) },
    english: { ...c.english, comment: clip(c.english.comment, 700) },
    verses: c.verses.slice(0, 2).map((v) => ({ ...v, text: clip(v.text, 240) })),
  });
  const sheet = { date, lang, book: day.book, items: kept.slice(0, DAILY_CAP + SPOT_CHECKS).map(slim), rules: sheetRules };
  for (const c of kept.slice(DAILY_CAP + SPOT_CHECKS)) state.backlog.push(c.key);
  const json = JSON.stringify(sheet);
  const bytes = Buffer.byteLength(json);
  if (bytes > 250_000) throw new Error(`sheet is ${bytes} bytes; the review page takes at most 256 KiB per day`);
  writeFileSync(join(DAYS_DIR, `${date}.json`), `${JSON.stringify(sheet, null, 1)}\n`);
  state.days[date] = { ...state.days[date], published: sheet.items.length, rules: sheetRules.length };
  saveState(state);
  console.log(`${date}: ${sheet.items.length} suggestions and ${sheetRules.length} bulk fixes `
    + `(${sheetRules.map((r) => `${r.id} ${r.count}`).join(', ')}) on the review sheet (${bytes} bytes)`);
}

/**
 * decisions.json: the review page's document for the day, { choices: { "<docKey>": {
 *   choice: "keep" | "o1" | "custom" | "later" (meanings), "approve" | "reject" (bulk fixes),
 *   custom?: { definition, glosses, comment }, by?: "claude" } } }
 * A choice with by: "claude" was made by Claude when the owner asked it to decide: the
 * corrected text stays labelled machine-translated (checked: "claude"), later bulk fixes
 * still reach it, and the owner's own decision on the page replaces it.
 */
function apply() {
  const [date, decisionsFile] = args;
  const sheet = JSON.parse(readFileSync(join(DAYS_DIR, `${date}.json`), 'utf8'));
  const decisions = JSON.parse(readFileSync(decisionsFile, 'utf8')).choices ?? {};
  const state = loadState();
  state.rules ??= {};
  state.claude ??= {};
  const translations = loadTranslations(lang);
  const lines = [];
  let byClaude = 0;
  for (const item of sheet.items) {
    const d = decisions[item.docKey];
    const claude = d?.by === 'claude';
    const done = claude ? state.claude[item.key] : state.reviewed[item.key];
    // A decision changed after it was applied is applied again (later lines win).
    if (!d || !d.choice || d.choice === 'later' || done?.at === (d.at ?? date)) continue;
    if (claude && state.reviewed[item.key]) continue; // the owner has already decided
    const current = translations.get(item.key);
    let fields = { definition: current.definition ?? null, glosses: current.glosses ?? null, comment: current.comment ?? null };
    if (d.choice === 'custom') fields = { ...fields, ...pick(d.custom) };
    else if (d.choice !== 'keep') {
      const o = item.options.find((x) => x.id === d.choice);
      if (!o) { console.error(`${item.key}: unknown choice ${d.choice}`); continue; }
      fields = { ...fields, ...pick(o) };
    }
    if (claude) {
      const line = { key: item.key, ...fields, source: 'machine', model: current.model ?? null, checked: 'claude', date: today() };
      lines.push(JSON.stringify(line));
      translations.set(item.key, line); // bulk fixes below build on the chosen text
      state.claude[item.key] = { day: date, at: d.at ?? date };
      byClaude++;
    } else {
      lines.push(JSON.stringify({ key: item.key, ...fields, source: 'reviewed', date: today() }));
      state.reviewed[item.key] = { day: date, at: d.at ?? date };
    }
  }
  // Approved bulk fixes change every machine translation they match (reviewed ones are left alone).
  let fixed = 0;
  const english = new Map([...englishSenses().values()].map((s) => [s.key, s]));
  for (const rule of sheet.rules ?? []) {
    const d = decisions[rule.docKey];
    const ruleId = `${date}/${rule.id}`;
    if (d?.choice !== 'approve' || state.rules[ruleId]) continue;
    let n = 0;
    for (const [key, te] of translations) {
      if (te.source !== 'machine' || state.reviewed[key]) continue;
      const changed = applyRule(rule, te, english.get(key));
      if (!changed) continue;
      Object.assign(te, changed); // later rules see earlier fixes
      lines.push(JSON.stringify({ key, definition: te.definition ?? null, glosses: te.glosses ?? null,
        comment: te.comment ?? null, source: 'machine', model: te.model ?? null, ...(te.checked ? { checked: te.checked } : {}),
        fix: ruleId, date: today() }));
      n++;
    }
    state.rules[ruleId] = n;
    fixed += n;
  }
  if (lines.length) appendFileSync(join(TRANSLATIONS_DIR, `${lang}.jsonl`), `${lines.join('\n')}\n`);
  const reviewed = lines.length - fixed - byClaude;
  const day = state.days[date] ?? {};
  state.days[date] = { ...day, applied: (day.applied ?? 0) + reviewed, fixed: (day.fixed ?? 0) + fixed,
    ...(byClaude || day.claude ? { claude: (day.claude ?? 0) + byClaude } : {}) };
  saveState(state);
  console.log(`${date}: applied ${reviewed} reviewed meanings, ${byClaude} decided by Claude and ${fixed} bulk fixes to ${lang}.jsonl`);
}

const pick = (o = {}) => Object.fromEntries(['definition', 'glosses', 'comment']
  .filter((f) => typeof o[f] === 'string' && o[f].trim()).map((f) => [f, o[f].trim()]));

function status() {
  const s = loadState();
  const reviewed = Object.keys(s.reviewed).length, screened = Object.keys(s.screened).length;
  const next = BOOKS.find((b) => b.id === ORDER[s.next]);
  console.log(JSON.stringify({ nextBook: next?.name ?? null, booksDone: s.next, screened, reviewed, backlog: s.backlog.length, days: s.days }, null, 1));
}

/** Compact view of a day's candidates, for triage: index, key, flags, English → Telugu, IRV. */
function list() {
  const [date] = args;
  const day = JSON.parse(readFileSync(join(DAYS_DIR, `${date}.candidates.json`), 'utf8'));
  day.candidates.forEach((c, i) => {
    const flags = c.flags.map((f) => (f.code === 'not-in-irv' ? 'irv' : `${f.code}[${f.detail}]`)).join(',');
    console.log(`#${i} ${c.key} ${c.lemma} ×${c.count} ${flags}`);
    console.log(`   EN ${c.english.glosses ?? ''} | ${(c.english.definition ?? '').slice(0, 150)}`);
    console.log(`   TE ${c.telugu.glosses ?? ''} | ${(c.telugu.definition ?? '').slice(0, 170)}`);
    if (c.verses[0]) console.log(`   IRV ${c.verses[0].ref} (${c.verses[0].form}): ${c.verses[0].text.slice(0, 150)}`);
  });
}

/** Word forms matching a regex in the machine translations, with counts: for writing bulk fixes. */
function forms() {
  const [pattern] = args;
  const re = new RegExp(pattern, 'u');
  const counts = new Map();
  for (const t of loadTranslations(lang).values()) {
    if (t.source !== 'machine') continue;
    for (const f of ['definition', 'glosses', 'comment']) {
      for (const w of (t[f] ?? '').split(/[\s,.;:!?()‘’'"“”/–-]+/)) if (re.test(w)) counts.set(w, (counts.get(w) ?? 0) + 1);
    }
  }
  for (const [w, n] of [...counts].sort((a, b) => b[1] - a[1]).slice(0, 40)) console.log(`${n}\t${w}`);
}

const commands = { prepare, add, publish, apply, status, list, forms };
if (!commands[command]) {
  console.error('usage: node src/review.mjs prepare|add|publish|apply|status <lang> …');
  process.exit(1);
}
commands[command]();
