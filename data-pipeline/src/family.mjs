// The family of Adam and Eve for the app (the "Family" screens): who is in it, how they
// are related, where each person sits on the big tree, the verses that name them, and
// the dates, lines and notes in content/people/.
//
// People and links come from STEPBible's TIPNR (CC BY 4.0), changed only as
// content/people/decisions.json says. Names are shown as the reader's Bible spells them:
// English from the BSB, Telugu, Hindi and Tamil from the IRV, Spanish from the
// Reina-Valera 1909 (see names.mjs), with overrides in
// content/people/names-<lang>.json where the spelling cannot be found reliably.
import { readFileSync, existsSync } from 'node:fs';
import { join } from 'node:path';
import { ROOT } from './paths.mjs';
import { byStep, verseId } from './books.mjs';
import { parseRef } from './intro.mjs';
import { parseTipnr, familyOfAdam, loadDecisions, layoutTree, UNCERTAIN, DISTANT } from './people.mjs';
import { mineNames, soundKey, distance } from './names.mjs';

const PEOPLE_DIR = join(ROOT, 'content', 'people');
const load = (file) => JSON.parse(readFileSync(join(PEOPLE_DIR, file), 'utf8'));
export const loadFamilyTexts = (lang) => (existsSync(join(PEOPLE_DIR, `${lang}.json`)) ? load(`${lang}.json`) : null);

/** Languages with family texts and mined names; others show the English. */
export const FAMILY_LANGS = ['te', 'hi', 'ta', 'es', 'bn'];
/**
 * Whether a mined spelling can be trusted: a name found in many verses may score lower
 * (tribe and clan words like రూబేనీయులు pull the average down) than one found once in
 * a list of names, where a neighbour's name can win. In the languages added later the names
 * found in two verses were read through one by one (the mistakes are corrected in
 * names-<lang>.json), so there one good match in two is enough: the 1909 Spanish Bible
 * often spells a name differently in Chronicles, and Tamil adds endings.
 */
const PAIRS = { hi: 0.45, ta: 0.38, es: 0.38, kn: 0.4, or: 0.4, ml: 0.4 };
const trusted = (m, lang) => m && m.score >= (m.verses >= 5 ? 0.35 : m.verses >= 3 ? 0.45 : m.verses === 2 ? PAIRS[lang] ?? 0.6 : 0.6);
/** An English spelling from the BSB is used only when it is clearly the same name (Arphaxad for Arpachshad). */
const sameName = (a, b) => !/[-_ ]/.test(b) && /ites?$/.test(a) === /ites?$/.test(b) && distance(soundKey(a), soundKey(b)) / Math.max(3, soundKey(b).length) <= 0.34;

/** Noah's sons: the tree colours each branch after the son it comes from. */
const BRANCHES = { 'Shem@Gen.5.32-Luk': 1, 'Ham@Gen.5.32-1Ch': 2, 'Japheth@Gen.5.32-1Ch': 3 };
/** The tribes of Israel: Jacob's sons, and Joseph's sons in place of Joseph. */
const TRIBES = ['Reuben@Gen.29.32-Rev', 'Simeon@Gen.29.33-Rev', 'Levi@Gen.29.34-Rev', 'Judah@Gen.29.35-Rev',
  'Dan@Gen.30.6-1Ch', 'Naphtali@Gen.30.8-Rev', 'Gad@Gen.30.11-Rev', 'Asher@Gen.30.13-Rev', 'Issachar@Gen.30.18-Rev',
  'Zebulun@Gen.30.20-Rev', 'Benjamin@Gen.35.18-Rev', 'Ephraim@Gen.41.52-Zec', 'Manasseh@Gen.41.51-Rev'];
/** Line flags: on the line from Adam to Jesus (1); in Matthew's (2) or Luke's (4) list. */
const JESUS = 'Jesus@Isa.7.14-Rev';
/** The end of Luke's line, drawn beside the main line: Luke names Heli as Joseph's father. */
const HELI = 'Heli@Luk.3.23';

/**
 * Everything the databases need. [known] is the set of verse ids; [translit] gives a
 * Strong's number's transliteration (for matching names in verse texts); [english]
 * is the BSB text by verse id.
 */
export function buildFamily(tipnrPath, known, translit, english) {
  const decisions = loadDecisions();
  const facts = load('facts.json');
  const all = parseTipnr(readFileSync(tipnrPath, 'utf8'));
  const family = familyOfAdam(all, decisions);
  // The line to Jesus runs straight down the tree, and so do Luke's line and the priests'.
  const ends = [JESUS, ...facts.lines.filter((l) => l.kind === 'path').flatMap((l) => l.people)];
  const layout = layoutTree(family, { ends, parallel: [HELI], treeParent: decisions.treeParent });
  const byTag = new Map(all.map((p) => [p.tag, p]));
  const need = (tag, where) => {
    if (!byTag.has(tag)) throw new Error(`content/people/facts.json ${where}: no person ${tag} in TIPNR`);
    return tag;
  };
  // The family, then people the facts name who are not in it (kings with no recorded
  // parents, officials whose seals were found): they get a page but no place on the tree.
  const people = [...family.people];
  const inFamily = new Set(people.map((p) => p.tag));
  for (const tag of Object.keys(decisions.briefs)) if (!byTag.has(tag)) throw new Error(`content/people/decisions.json briefs: no person ${tag} in TIPNR`);
  const named = [...facts.extra, ...Object.keys(facts.found), ...Object.keys(facts.reigns), ...facts.lines.flatMap((l) => l.people)];
  for (const tag of named) if (!inFamily.has(need(tag, 'people'))) { inFamily.add(tag); people.push(byTag.get(tag)); }
  const id = new Map(people.map((p, i) => [p.tag, i + 1]));
  const has = (tag, where) => {
    if (!id.has(need(tag, where))) throw new Error(`content/people/facts.json ${where}: ${tag} is not in the family`);
    return id.get(tag);
  };

  // Verses that name each person (forms of the name kept separately for name matching).
  let unknownBooks = 0;
  const toVerse = (r) => {
    const [b, c, v] = r.split('.');
    const book = byStep.get(b);
    if (!book) { unknownBooks++; return null; }
    const vid = verseId(book.id, +c, +v);
    return known.has(vid) ? vid : null;
  };
  for (const p of people) {
    for (const n of p.names) n.verses = [...new Set(n.refs.map(toVerse).filter(Boolean))].sort((a, b) => a - b);
    p.verses = [...new Set(p.names.flatMap((n) => n.verses))].sort((a, b) => a - b);
  }
  if (unknownBooks) throw new Error(`TIPNR: ${unknownBooks} references to unknown books`);

  // Who is on the lines to Jesus, and which son of Noah each branch comes from.
  const parent = (tag) => layout.get(tag)?.parent ?? null;
  const line = new Map();
  for (let t = JESUS; t; t = parent(t)) line.set(t, 1);
  const branchOf = new Map();
  const branch = (tag) => {
    if (branchOf.has(tag)) return branchOf.get(tag);
    const b = BRANCHES[tag] ?? (parent(tag) ? branch(parent(tag)) : 0);
    branchOf.set(tag, b);
    return b;
  };
  const tribeOf = (tag) => {
    for (let t = tag; t; t = parent(t)) if (TRIBES.includes(t)) return t;
    return null;
  };

  // Years from Adam (Anno Mundi) along the line of Genesis 5 and 11.
  const ages = new Map(Object.entries(facts.ages).map(([tag, a]) => [need(tag, 'ages'), a]));
  const bornAm = new Map();
  let year = 0;
  for (const tag of facts.line) {
    bornAm.set(need(tag, 'line'), year);
    year += ages.get(tag)?.[0] ?? NaN;
  }
  const lived = new Map([...ages].map(([tag, a]) => [tag, a[1]]));
  for (const [tag, n] of Object.entries(facts.lived)) lived.set(need(tag, 'lived'), n);
  for (const tag of Object.keys(facts.reigns)) has(tag, 'reigns');
  for (const tag of Object.keys(facts.found)) has(tag, 'found');

  // Family lines: a path follows parent links through each given person in turn.
  const childrenOf = new Map();
  for (const k of family.kin) {
    if (!childrenOf.has(k.parent)) childrenOf.set(k.parent, []);
    childrenOf.get(k.parent).push(k.child);
  }
  const pathBetween = (from, to) => {
    // Up the tree from [to] (the line the tree draws), else the fewest generations.
    const up = [to];
    while (up[0] !== from && parent(up[0])) up.unshift(parent(up[0]));
    if (up[0] === from) return up;
    const back = new Map([[from, null]]);
    const queue = [from];
    for (let i = 0; i < queue.length && !back.has(to); i++) {
      for (const c of childrenOf.get(queue[i]) ?? []) if (!back.has(c)) { back.set(c, queue[i]); queue.push(c); }
    }
    if (!back.has(to)) throw new Error(`content/people/facts.json lines: no parent links from ${from} to ${to}`);
    const path = [];
    for (let t = to; t; t = back.get(t)) path.unshift(t);
    return path;
  };
  const lines = facts.lines.map((l) => {
    l.people.forEach((t) => has(t, `line ${l.key}`));
    let tags = l.people;
    if (l.kind === 'path') {
      tags = [l.people[0]];
      for (let i = 1; i < l.people.length; i++) tags.push(...pathBetween(l.people[i - 1], l.people[i]).slice(1));
    }
    return { key: l.key, kind: l.kind, people: tags.map((t) => id.get(t)), refs: l.refs };
  });
  for (const key of ['matthew', 'luke']) {
    for (const t of facts.lines.find((l) => l.key === key) ? lines.find((l) => l.key === key).people : []) {
      const tag = people[t - 1].tag;
      line.set(tag, (line.get(tag) ?? 0) | 1 | (key === 'matthew' ? 2 : 4));
    }
  }

  // English names as the BSB spells them; the TIPNR name where the BSB's cannot be found.
  const englishNames = names(people, english, 'en', translit);
  const rows = people.map((p) => {
    const at = layout.get(p.tag);
    const en = englishNames.get(p.tag);
    const reign = facts.reigns[p.tag];
    return {
      id: id.get(p.tag),
      tag: p.tag,
      name: en?.[0] ?? p.name,
      aka: en?.slice(1).join(', ') || null,
      sex: p.sex,
      unnamed: p.unnamed ? 1 : 0,
      role: p.role,
      era: eraOf(p, reign),
      tribe: id.get(tribeOf(p.tag)) ?? null,
      brief: decisions.briefs[p.tag] ?? p.brief,
      strongs: [...new Set(p.strongs)].join(',') || null,
      verses: p.verses,
      parent: at?.parent ? id.get(at.parent) : null,
      x: at?.col ?? null,
      y: at?.row ?? null,
      branch: at ? branch(p.tag) : null,
      line: line.get(p.tag) ?? 0,
      lived: lived.get(p.tag) ?? null,
      fatherAt: ages.get(p.tag)?.[0] ?? null,
      bornAm: bornAm.get(p.tag) ?? null,
      kingdom: reign?.[0] ?? null,
      reignFrom: reign?.[1] ?? null,
      reignTo: reign?.[2] ?? null,
      reignApprox: reign?.[3] ? 1 : 0,
      found: facts.found[p.tag] ?? null,
    };
  });
  const linkFlags = new Map(family.kin.map((k) => [`${k.parent}|${k.child}`, k.flags]));
  for (const r of rows) r.link = r.parent ? linkFlags.get(`${people[r.parent - 1].tag}|${r.tag}`) ?? 0 : null;
  const kin = family.kin.map((k) => ({ parent: id.get(k.parent), child: id.get(k.child), flags: k.flags }));
  const spouses = family.spouses.map((s) => ({ a: id.get(s.a), b: id.get(s.b), flags: s.flags }));
  return { people, rows, kin, spouses, lines, translit, descendants: family.descendants };
}

/**
 * The timeline era (content/intro/eras.json) a person belongs to. TIPNR's periods are
 * broader: its New Testament is split at Acts, and kings of Judah after the fall of
 * Samaria (722 BC) belong to "Judah alone".
 */
function eraOf(p, reign) {
  if (p.era === 'nt') return (p.verses[0] ?? 0) >= 44_000_000 ? 'church' : 'jesus';
  if (p.era === 'divided' && reign?.[0] === 'j' && reign[1] >= -722) return 'judah';
  return p.era;
}

/**
 * How [lang]'s Bible spells each person's name: Map tag → [main name, other names...].
 * [texts] is the verse text by id.
 */
export function names(people, texts, lang, translit) {
  const input = people.filter((p) => !p.unnamed).flatMap((p) => p.names.map((n, i) => {
    // Old Testament people are matched by their Hebrew name; short Greek forms ("Nōe") would let cut-off words win.
    const hebrew = n.strongs.some((s) => s.startsWith('H'));
    const sounds = n.strongs.filter((s) => !hebrew || s.startsWith('H')).map(translit).filter(Boolean);
    return { key: `${p.tag}#${i}`, refs: [n.name, ...sounds], verses: n.verses, group: p.sex === 'g' };
  }));
  const mined = mineNames(input, texts, lang);
  const overrides = existsSync(join(PEOPLE_DIR, `names-${lang}.json`)) ? load(`names-${lang}.json`) : {};
  const out = new Map();
  for (const p of people) {
    if (p.unnamed) continue;
    const forms = [];
    p.names.forEach((n, i) => {
      const m = mined.get(`${p.tag}#${i}`);
      // Other names ("Abram") are shown only when found with confidence.
      const ok = trusted(m, lang) && (i === 0 || m.score >= (m.verses >= 5 ? 0.5 : 0.75)) && (lang !== 'en' || sameName(m.name, n.name));
      const name = overrides[`${p.tag}#${n.name}`] ?? (i === 0 ? overrides[p.tag] : undefined)
        ?? (ok ? m.name : lang === 'en' ? n.name : null);
      if (name && !forms.includes(name)) forms.push(name);
    });
    if (forms.length) out.set(p.tag, forms);
  }
  return out;
}

/** The family tables of the core database (English). */
export function writeFamily(db, family, texts, known) {
  db.exec(`
    -- Adam and Eve's family, from STEPBible TIPNR. x, y: place on the family tree (columns,
    -- generations) for descendants; parent/link: the tree's line to them and its flags
    -- (1 = one reading among several, 2 = several generations not recorded). branch: the
    -- son of Noah the line comes from (1 Shem, 2 Ham, 3 Japheth). line: 1 = on the line from
    -- Adam to Jesus, 2 = in Matthew's genealogy, 4 = in Luke's. tribe: person id of the
    -- tribe's founder. born_am: years from Adam (Hebrew text of Genesis); lived, father_at:
    -- years. kingdom: u (united), i (Israel), j (Judah), h (Herod's family); reign years BC
    -- negative. found: key of a family_text "found.<key>" note on evidence outside the Bible.
    -- strongs: the person's Strong's numbers (comma-separated), to link a name in the text to them.
    CREATE TABLE person (id INTEGER PRIMARY KEY NOT NULL, name TEXT NOT NULL, aka TEXT, sex TEXT NOT NULL,
      unnamed INTEGER NOT NULL, role TEXT, era TEXT, tribe INTEGER, brief TEXT, strongs TEXT, verses INTEGER NOT NULL,
      first_verse INTEGER, parent INTEGER, link INTEGER, x REAL, y REAL, branch INTEGER, line INTEGER NOT NULL,
      lived INTEGER, father_at INTEGER, born_am INTEGER, kingdom TEXT, reign_from INTEGER, reign_to INTEGER,
      reign_approx INTEGER NOT NULL, found TEXT);
    -- Every recorded parent → child link; flags as person.link.
    CREATE TABLE person_kin (parent INTEGER NOT NULL, child INTEGER NOT NULL, flags INTEGER NOT NULL,
      PRIMARY KEY (parent, child)) WITHOUT ROWID;
    CREATE TABLE person_spouse (a INTEGER NOT NULL, b INTEGER NOT NULL, flags INTEGER NOT NULL,
      PRIMARY KEY (a, b)) WITHOUT ROWID;
    -- The verses that name each person.
    CREATE TABLE person_verse (verse_id INTEGER NOT NULL, person INTEGER NOT NULL,
      PRIMARY KEY (verse_id, person)) WITHOUT ROWID;
    -- Family lines (Adam to Noah, the kings of Judah…): person ids in order; refs as intro refs.
    CREATE TABLE family_line (key TEXT PRIMARY KEY NOT NULL, ord INTEGER NOT NULL, kind TEXT NOT NULL,
      people TEXT NOT NULL, refs TEXT NOT NULL);
    -- Texts for the family screens: line.<key>.title / .note, found.<key>.
    CREATE TABLE family_text (key TEXT PRIMARY KEY NOT NULL, text TEXT NOT NULL);
  `);
  const p = db.prepare('INSERT INTO person VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)');
  for (const r of family.rows) {
    p.run(r.id, r.name, r.aka, r.sex, r.unnamed, r.role, r.era, r.tribe, r.brief, r.strongs, r.verses.length, r.verses[0] ?? null,
      r.parent, r.link, r.x, r.y, r.branch, r.line, r.lived, r.fatherAt, r.bornAm, r.kingdom, r.reignFrom, r.reignTo,
      r.reignApprox, r.found);
  }
  const k = db.prepare('INSERT INTO person_kin VALUES (?, ?, ?)');
  for (const x of family.kin) k.run(x.parent, x.child, x.flags);
  const s = db.prepare('INSERT INTO person_spouse VALUES (?, ?, ?)');
  for (const x of family.spouses) s.run(x.a, x.b, x.flags);
  const v = db.prepare('INSERT INTO person_verse VALUES (?, ?)');
  for (const r of family.rows) for (const verse of r.verses) v.run(verse, r.id);
  const problems = [];
  const refs = (list, where) => list.map((r) => {
    const norm = parseRef(r, 0);
    const [b, c, vv] = (norm ?? '').split('-')[0].split('.').map(Number);
    if (!norm || !known.has(verseId(b, c, vv ?? 1))) problems.push(`${where}: no such verse ${r}`);
    return norm;
  });
  const l = db.prepare('INSERT INTO family_line VALUES (?, ?, ?, ?, ?)');
  family.lines.forEach((x, ord) => l.run(x.key, ord, x.kind, x.people.join(','), JSON.stringify(refs(x.refs, `line ${x.key}`))));
  problems.push(...checkTexts(texts, 'en', true));
  if (problems.length) throw new Error(`family:\n  ${problems.join('\n  ')}`);
  writeTexts(db, texts);
  // The family articles go with the "Life in Bible times" ones, after them, keys "family-…".
  const g = db.prepare('INSERT INTO guide VALUES (?, ?, ?)');
  Object.entries(texts.articles).forEach(([key, a], n) => g.run(`family-${key}`, 1000 + n, JSON.stringify({
    ...a, sections: a.sections.map((sec, i) => ({ ...sec, refs: refs(sec.refs ?? [], `article ${key} section ${i}`) })),
  })));
  if (problems.length) throw new Error(`family:\n  ${problems.join('\n  ')}`);
}

function writeTexts(db, texts) {
  const t = db.prepare('INSERT INTO family_text VALUES (?, ?)');
  for (const [key, x] of Object.entries(texts.lines)) {
    t.run(`line.${key}.title`, x.title);
    if (x.note) t.run(`line.${key}.note`, x.note);
  }
  for (const [key, text] of Object.entries(texts.found)) t.run(`found.${key}`, text);
}

/** Every line, note and article the app asks for, with the same sections as English. */
function checkTexts(texts, lang, complete) {
  const facts = load('facts.json');
  const en = load('en.json');
  const problems = [];
  for (const l of facts.lines) if (complete && !texts.lines[l.key]?.title) problems.push(`${lang}.json: no title for line ${l.key}`);
  for (const key of new Set(Object.values(facts.found))) if (complete && !texts.found[key]) problems.push(`${lang}.json: no found.${key}`);
  for (const [key, a] of Object.entries(texts.articles ?? {})) {
    if (!en.articles[key]) problems.push(`${lang}.json: article ${key} is not in en.json`);
    else if (a.sections.length !== en.articles[key].sections.length) problems.push(`${lang}.json: article ${key} has ${a.sections.length} sections, English ${en.articles[key].sections.length}`);
  }
  return problems;
}

/** A language pack's family tables: names as its Bible spells them, one-line descriptions, and translated texts. */
export function writePackFamily(db, lang, family, verseTexts) {
  const texts = loadFamilyTexts(lang);
  if (!FAMILY_LANGS.includes(lang) || !texts) return 0;
  const problems = checkTexts(texts, lang, true);
  const { _comment, ...briefs } = load(`briefs-${lang}.json`);
  const tags = new Set(family.rows.map((r) => r.tag));
  for (const tag of Object.keys(briefs)) if (!tags.has(tag)) problems.push(`briefs-${lang}.json: no person ${tag}`);
  if (problems.length) throw new Error(`family (${lang}):\n  ${problems.join('\n  ')}`);
  const local = names(family.people, verseTexts, lang, family.translit);
  db.exec(`
    CREATE TABLE person_name (id INTEGER PRIMARY KEY NOT NULL, name TEXT NOT NULL, aka TEXT);
    CREATE TABLE person_brief (id INTEGER PRIMARY KEY NOT NULL, brief TEXT NOT NULL);
    CREATE TABLE family_text (key TEXT PRIMARY KEY NOT NULL, text TEXT NOT NULL);
  `);
  const st = db.prepare('INSERT INTO person_name VALUES (?, ?, ?)');
  for (const r of family.rows) {
    const n = local.get(r.tag);
    if (n) st.run(r.id, n[0], n.slice(1).join(', ') || null);
  }
  const b = db.prepare('INSERT INTO person_brief VALUES (?, ?)');
  for (const r of family.rows) if (briefs[r.tag]) b.run(r.id, briefs[r.tag]);
  writeTexts(db, texts);
  const g = db.prepare('INSERT INTO guide VALUES (?, ?)');
  for (const [key, a] of Object.entries(texts.articles)) g.run(`family-${key}`, JSON.stringify(a));
  return local.size;
}
