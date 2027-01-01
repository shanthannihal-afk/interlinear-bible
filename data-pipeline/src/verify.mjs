// Sanity checks on the built databases. Exits non-zero on failure.
import { join } from 'node:path';
import { DatabaseSync } from 'node:sqlite';
import { OUT_DIR } from './paths.mjs';
import { PACKS, EXTRA_TEXTS } from './sources.mjs';
import { correct } from './renumber.mjs';

// Work on an in-memory copy with the indexes the app creates on first launch.
const core = new DatabaseSync(':memory:');
core.exec(`ATTACH DATABASE '${join(OUT_DIR, 'bible-core.db').replaceAll("'", "''")}' AS disk;`);
for (const { name, sql } of core.prepare("SELECT name, sql FROM disk.sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%'").all()) {
  core.exec(sql); core.exec(`INSERT INTO main.${name} SELECT * FROM disk.${name}`);
}
core.exec('DETACH DATABASE disk; CREATE INDEX word_verse ON word (verse_id, pos); CREATE INDEX word_strongs ON word (strongs);');
const one = (sql, ...p) => core.prepare(sql).get(...p);
const all = (sql, ...p) => core.prepare(sql).all(...p);
let failures = 0;

function check(label, ok, detail = '') {
  console.log(`${ok ? 'ok  ' : 'FAIL'}  ${label}${detail ? ` — ${detail}` : ''}`);
  if (!ok) failures++;
}

// Counts
const counts = Object.fromEntries(all('SELECT lang, COUNT(*) n FROM word GROUP BY lang').map((r) => [r.lang, r.n]));
check('Hebrew+Aramaic word count', counts.H + counts.A > 280_000, `H=${counts.H} A=${counts.A}`);
check('Greek word count', counts.G > 140_000, `G=${counts.G}`);
check('66 books', one('SELECT COUNT(*) n FROM book').n === 66);
const withEn = one('SELECT COUNT(*) n FROM verse WHERE text_en IS NOT NULL').n;
check('BSB English verses', withEn > 31_000, `${withEn}`);

// Known verses
const gen11 = all('SELECT text, gloss, strongs FROM word WHERE verse_id = 1001001 ORDER BY pos');
check('Gen 1:1 has 7 Hebrew words', gen11.length === 7, gen11.map((w) => w.text.replace(/[/\\]/g, '')).join(' '));
check('Gen 1:1 word 3 is Elohim (H0430G)', gen11[2]?.strongs === 'H0430G', gen11[2]?.gloss);
const jhn316 = all('SELECT text FROM word WHERE verse_id = 43003016 AND editions & 1 ORDER BY pos').map((w) => w.text).join(' ');
check('John 3:16 NA28 text', jhn316.startsWith('οὕτως γὰρ ἠγάπησεν'), jhn316.slice(0, 60));
check('John 3:16 BSB', /For God so loved the world/.test(one('SELECT text_en FROM verse WHERE id = 43003016').text_en));

// Edition filtering: the doxology of Mat 6:13 is in TR but not NA28
const doxTR = one('SELECT COUNT(*) n FROM word WHERE verse_id = 40006013 AND editions & 64 AND NOT editions & 1').n;
check('Mat 6:13 doxology only in TR', doxTR > 10, `${doxTR} TR-only words`);

// Pronunciation guides
const pron = (vid, pos) => one('SELECT pron FROM word WHERE verse_id = ? AND pos = ?', vid, pos)?.pron;
check('Hebrew guide: Gen 1:1 bereshit', pron(1001001, 1) === 'be·re·SHEET', pron(1001001, 1));
check('Hebrew guide: Gen 1:1 Elohim', pron(1001001, 3) === "'e·lo·HIM", pron(1001001, 3));
const jhn11 = all('SELECT translit, pron FROM word WHERE verse_id = 43001001 AND editions & 1 ORDER BY pos');
check('Greek guide: John 1:1 archē', jhn11[1]?.pron === 'ar·CHĒ' && jhn11[1]?.translit === 'archē', JSON.stringify(jhn11[1]));
const noPron = one("SELECT COUNT(*) n FROM word WHERE pron IS NULL AND text <> ''").n;
check('every word has a pronunciation guide', noPron === 0, `${noPron} missing`);

// Contextual senses (UBS)
const senseAt = (vid, strongs) => one(`SELECT s.code, s.definition, s.glosses FROM word w JOIN sense s ON s.id = w.sense
  WHERE w.verse_id = ? AND w.strongs LIKE ? || '%' AND (w.editions IS NULL OR w.editions & 1) LIMIT 1`, vid, strongs);
const agapao = senseAt(43021015, 'G0025'), phileo = senseAt(43021015, 'G5368');
check('John 21:15 ἀγαπάω = love from high regard (25.43)', agapao?.code === '25.43', agapao?.definition);
check('John 21:15 φιλέω = love from association (25.33)', phileo?.code === '25.33', phileo?.definition);
const logos = senseAt(43001001, 'G3056');
check('John 1:1 λόγος = title for Jesus (33.100)', logos?.code === '33.100', logos?.glosses);
const hesed = senseAt(1024012, 'H2617');
check('Gen 24:12 חֶסֶד = loyalty/faithfulness', /loyalty|faithful/i.test(hesed?.glosses ?? ''), hesed?.glosses);
const covered = (lang) => one(`SELECT ROUND(100.0 * SUM(sense IS NOT NULL) / COUNT(*), 1) p FROM word
  WHERE lang ${lang === 'G' ? "= 'G' AND editions & 1" : "IN ('H','A')"} AND text <> ''`).p;
check('Greek words with a contextual sense ≥ 85%', covered('G') >= 85, `${covered('G')}%`);
check('Hebrew words with a contextual sense ≥ 75%', covered('H') >= 75, `${covered('H')}%`);
const markup = one(`SELECT COUNT(*) n FROM sense WHERE definition GLOB '*[{|]*' OR comment GLOB '*[{|]*' OR glosses GLOB '*[{|]*'`).n;
check('no UBS markup left in sense text', markup === 0, `${markup} senses`);

// Aramaic sections
check('Daniel 2:4b onwards is Aramaic', one('SELECT lang FROM word WHERE verse_id = 27002010 LIMIT 1').lang === 'A');

// Lexicon coverage of root Strong's numbers
const missingLex = all(`SELECT strongs, COUNT(*) n FROM word
  WHERE strongs IS NOT NULL AND strongs NOT IN (SELECT strongs FROM lexicon)
  GROUP BY strongs ORDER BY n DESC`);
check('every tagged word has a lexicon entry', missingLex.length === 0,
  missingLex.slice(0, 5).map((r) => `${r.strongs}×${r.n}`).join(', '));

// Ketiv-without-Qere: written in the manuscript but not read, so no text
const unread = one("SELECT COUNT(*) n FROM word WHERE text = ''").n;
check('only Ketiv-without-Qere words have empty text', unread === one("SELECT COUNT(*) n FROM word WHERE text = '' AND type LIKE 'Q(K%'").n, `${unread}`);

// Morphology coverage: split compound codes the same way the app will
const morphCodes = new Set(all('SELECT code FROM morph').map((r) => r.code));
const segments = (lang, code) => {
  if (lang === 'G') return code.split(' + ');
  const [first, ...rest] = code.split('/');
  return [first, ...rest.filter(Boolean).map((s) => first[0] + s)];
};
let morphTotal = 0, morphMissing = 0;
const missingMorph = new Map();
for (const { lang, morph, n } of all("SELECT lang, morph, COUNT(*) n FROM word WHERE morph <> '' GROUP BY lang, morph")) {
  for (const seg of segments(lang, morph)) {
    morphTotal += n;
    if (!morphCodes.has(seg)) { morphMissing += n; missingMorph.set(seg, (missingMorph.get(seg) ?? 0) + n); }
  }
}
const topMorph = [...missingMorph].sort((a, b) => b[1] - a[1]).slice(0, 5).map(([c, n]) => `${c}×${n}`).join(', ');
check('morph table covers ≥99% of segments', morphMissing / morphTotal < 0.01, `${morphMissing}/${morphTotal} missing; top: ${topMorph}`);

// Maps, then and now: every era has one, on a map of the whole world with today's borders.
{
  const n = (sql) => one(sql).n;
  const kinds = Object.fromEntries(all('SELECT kind, COUNT(*) n FROM map_shape GROUP BY kind').map((r) => [r.kind, r.n]));
  check('map of the world and its borders', kinds.land > 150 && kinds.hole >= 1 && kinds.lake > 10 && kinds.river > 10 && kinds.border > 250, JSON.stringify(kinds));
  check('every era has a map', n('SELECT COUNT(*) n FROM era WHERE key NOT IN (SELECT key FROM atlas_era)') === 0, `${n('SELECT COUNT(*) n FROM atlas_era')} maps`);
  check('every place on the book maps is on the big map', n('SELECT COUNT(*) n FROM intro_place WHERE key NOT IN (SELECT key FROM atlas_place)') === 0, `${n('SELECT COUNT(*) n FROM atlas_place')} places`);
  check('today\'s countries', n('SELECT COUNT(*) n FROM country') > 200 && n('SELECT COUNT(*) n FROM atlas_place WHERE country IS NOT NULL AND country NOT IN (SELECT code FROM country)') === 0);
  const routes = all('SELECT data FROM atlas_era').flatMap((r) => JSON.parse(r.data).routes);
  const told = JSON.parse(one("SELECT text FROM atlas_text WHERE key = 'steps'").text);
  const lost = routes.filter((r) => r.steps.length < 2 || r.steps.length !== told[r.key]?.length || r.steps[0][0] !== 0
    || r.steps.at(-1)[0] !== r.line.length - 1 || r.steps.some((s, i) => i && s[0] <= r.steps[i - 1][0])
    || r.sea.some(([a, z]) => a >= z || z >= r.line.length));
  check('journeys stop by stop', routes.length >= 20 && lost.length === 0,
    `${routes.length} journeys, ${routes.reduce((k, r) => k + r.steps.length, 0)} stops${lost.length ? `, broken: ${lost.map((r) => r.key).join(', ')}` : ''}`);
  // Jerusalem's status is disputed: the map names no country for it.
  check('no country named for Jerusalem', one("SELECT country FROM atlas_place WHERE key = 'jerusalem'").country === null);
}

// Packs
for (const p of [...PACKS.map((x) => x.lang), 'es']) {
  const db = new DatabaseSync(join(OUT_DIR, `pack-${p}.db`), { readOnly: true });
  const v = db.prepare('SELECT COUNT(*) n FROM verse_text').get().n;
  const g = db.prepare('SELECT COUNT(*) n FROM word_gloss').get().n;
  const sample = db.prepare('SELECT text FROM verse_text WHERE verse_id = 43003016').get()?.text ?? '';
  check(`pack-${p}`, v > 30_000 && (p !== 'es' || g > 130_000), `${v} verses, ${g} glosses ${sample.slice(0, 40)}`);
  // The family tree and the maps are complete in every language.
  const named = new Set(db.prepare("SELECT id FROM person_name WHERE name <> ''").all().map((r) => r.id));
  const nameless = all('SELECT id, name FROM person WHERE unnamed = 0').filter((r) => !named.has(r.id));
  const described = new Map(db.prepare('SELECT id, brief FROM person_brief').all().map((r) => [r.id, r.brief]));
  const undescribed = all('SELECT id, name, brief FROM person WHERE brief IS NOT NULL').filter((r) => !described.get(r.id));
  const untranslated = [...described.values()].filter((t) => /[{}]/.test(t) || (p !== 'es' && /[a-z]/i.test(t)));
  check(`pack-${p} descriptions of people`, undescribed.length === 0 && untranslated.length === 0,
    `${described.size}${undescribed.length ? `, none for ${undescribed.slice(0, 8).map((r) => r.name).join(', ')}` : ''}${untranslated.length ? `, not translated: ${untranslated.slice(0, 3).join(' / ')}` : ''}`);
  const keys = (table, d = db) => d.prepare(`SELECT key FROM ${table} ORDER BY key`).all().map((r) => r.key).join();
  const stops = (d) => Object.values(JSON.parse(d.prepare("SELECT text FROM atlas_text WHERE key = 'steps'").get().text)).map((l) => l.filter((s) => s.text).length).join();
  check(`pack-${p} journeys`, stops(db) === stops(core));
  const same = ['family_text', 'atlas_text', 'guide'].filter((t) => keys(t) !== keys(t, core));
  check(`pack-${p} family tree and maps`, nameless.length === 0 && same.length === 0,
    `${named.size} names${nameless.length ? `, none for ${nameless.slice(0, 8).map((r) => r.name).join(', ')}` : ''}${same.length ? `, incomplete: ${same.join(', ')}` : ''}`);
  // A downloaded language brings the texts of all pages with it, and nothing in it is English.
  if (PACKS.find((x) => x.lang === p)?.download) {
    const pages = db.prepare('SELECT name, json FROM page').all();
    const latin = pages.flatMap((r) => (r.json.replace(/"[^"]*"\s*:/g, '').match(/[a-z]{4,}(?: [a-z]{2,}){2,}/g) ?? []).map((t) => `${r.name}: ${t}`));
    check(`pack-${p} pages`, pages.length === 8 && latin.length === 0, `${pages.map((r) => r.name).join(', ')}${latin.length ? `; English: ${latin.slice(0, 5).join(' / ')}` : ''}`);
  }
  const meta = (d) => d.prepare("SELECT value FROM meta WHERE key = 'numbers'").get()?.value;
  check(`pack-${p} numbered like the app`, meta(db) && meta(db) === meta(core), meta(db));
  db.close();
}

// More complete Bibles (text-<key>.db): enough verses for their Testaments, a sample
// verse present, no KJV ¶ or JPS "(32-1)" marks, licence notice in meta, and texts
// numbered like the Hebrew Bible moved onto English numbers (Malachi 4:1 = 3:19).
const MIN = { all: 29_000, ot: 22_000, nt: 7_900 };
for (const t of EXTRA_TEXTS) {
  const db = new DatabaseSync(join(OUT_DIR, `text-${t.key}.db`), { readOnly: true });
  const one = (id) => db.prepare('SELECT text FROM verse_text WHERE verse_id = ?').get(id)?.text ?? '';
  const v = db.prepare('SELECT COUNT(*) n FROM verse_text').get().n;
  const sample = one(t.testament === 'ot' ? 1001001 : 43003016);
  const marks = db.prepare("SELECT COUNT(*) n FROM verse_text WHERE text LIKE '%¶%' OR text GLOB '*([0-9]*-[0-9]*)*'").get().n;
  const meta = Object.fromEntries(db.prepare('SELECT key, value FROM meta').all().map((r) => [r.key, r.value]));
  const numbered = t.testament.startsWith('nt') || (one(39004001) !== '' && one(39003019) === '');
  // Signs that only a damaged file has, and how many books there are.
  const bad = db.prepare("SELECT text FROM verse_text").all().filter((r) => /[\x00-\x1f\x7f-\x9f<>{}\\|]|Testing/.test(r.text)).length;
  const books = db.prepare('SELECT COUNT(DISTINCT verse_id / 1000000) n FROM verse_text WHERE verse_id < 40000000').get().n;
  const old = { all: 39, ot: 39, nt: 0, 'nt+': t.otBooks }[t.testament];
  if (t.release !== 'bibles-1') check(`file of text-${t.key}`, bad === 0 && books === old, `${bad} damaged, ${books} books of the Old Testament`);
  check(`text-${t.key}`, v > (t.min ?? MIN[t.testament.replace('+', '')]) && sample.length > 30 && marks === 0 && numbered && meta.copyright && meta.license,
    `${v} verses, ${marks} marks, Mal 4:1 ${numbered ? 'ok' : 'MISSING'}, ${sample.slice(0, 40)}`);
  db.close();
}

// Verse numbers (renumber.mjs): in every Bible, as the phone has it in the end, no verse
// lies outside the core list, and the edges of the renumbered chapters say what they should.
{
  const core = new DatabaseSync(join(OUT_DIR, 'bible-core.db'), { readOnly: true });
  const list = new Set(core.prepare('SELECT id FROM verse').all().map((r) => r.id));
  core.close();
  const verses = (file) => {
    const db = new DatabaseSync(join(OUT_DIR, file), { readOnly: true });
    let all = new Map(db.prepare('SELECT verse_id, text FROM verse_text').all().map((r) => [r.verse_id, r.text]));
    const fix = file.startsWith('text-') && db.prepare('SELECT json FROM fix').get();
    if (fix) all = correct(all, JSON.parse(fix.json));
    db.close();
    return all;
  };
  const files = [...[...PACKS.map((x) => x.lang), 'es'].map((l) => `pack-${l}.db`), ...EXTRA_TEXTS.map((t) => `text-${t.key}.db`)];
  const bibles = new Map(files.map((f) => [f, verses(f)]));
  const outside = files.flatMap((f) => [...bibles.get(f).keys()].filter((i) => !list.has(i)).map((i) => `${f} ${i}`));
  check('no verse outside the list', outside.length === 0, `${files.length} Bibles, outside: ${outside.slice(0, 8).join(', ') || 'none'}`);
  const EDGES = {
    'pack-es.db': [[4013033, 'También vimos'], [4029040, 'Y Moisés dijo'], [9023029, 'Entonces David subió'], [14033011, 'por lo cual Jehová'],
      [18038041, '¿Quién preparó al cuervo'], [18040005, 'Una vez hablé'], [28011012, 'Cercóme Ephraim'], [32001017, 'Mas Jehová había prevenido'],
      [32002010, 'Y mandó Jehová al pez'], [44019041, 'Y habiendo dicho'], [47013014, 'La gracia del Señor']],
    'text-en-web.db': [[45016025, 'Now to him who is able'], [45016027, 'to the only wise God']],
    'text-es-bll.db': [[45016025, 'Ahora bien']],
    'text-en-gnv.db': [[4013033, 'For there we saw'], [18041034, 'He beholdeth'], [21005001, 'Take heede to thy foote'], [27004001, 'Nebuchad-nezzar King'], [37001015, 'In the foure and twentieth']],
    'text-en-tnt.db': [[43008012, 'Then spake Iesus agayne'], [43008017, 'It is also written'], [43018006, 'But assone as']],
    'text-en-ojb.db': [[2020014, 'Thou shalt not commit'], [2020026, 'Neither shalt thou go up'], [5005021, '[[YOD]]'], [6021045, 'There naphal'], [18003001, 'After this opened'], [24031001, 'At the same time']],
    'text-ml-svp.db': [[5012032, 'ഞാൻ നിങ്ങളോടു'], [5029029, 'മറഞ്ഞിരിക്കുന്ന'], [22006013, 'മടങ്ങിവരിക'], [44015035, 'എന്നാൽ പൗലൊസും'], [44028030, 'അവൻ കൂലിക്കു'], [45016027, 'ഏകജ്ഞാനിയായ']],
    'text-ml-irv.db': [[45016025, 'വളരെ കാലങ്ങളായി']],
    'text-vgr-nt.db': [[44023008, 'సద్దూకయ్యుల్'], [44023035, 'తారఫర్']],
    'text-en-met.db': [[9020042, 'And Jonathan said'], [11018033, 'Next, he arranged'], [11022022, 'And he replied']],
  };
  const wrong = Object.entries(EDGES).flatMap(([f, edges]) => edges.filter(([i, start]) => !(bibles.get(f).get(i) ?? '').startsWith(start))
    .map(([i]) => `${f} ${i} ${(bibles.get(f).get(i) ?? 'nothing').slice(0, 40)}`));
  check('renumbered chapters', wrong.length === 0, wrong.join(' | ') || `${Object.values(EDGES).flat().length} edges`);
}

// Verse-text cleanups (parse-texts.mjs)
{
  const text = (p, id) => new DatabaseSync(join(OUT_DIR, `pack-${p}.db`), { readOnly: true })
    .prepare('SELECT text FROM verse_text WHERE verse_id = ?').get(id)?.text ?? '';
  check('Hindi cross-references removed', !text('hi', 1001001).includes('('), text('hi', 1001001));
  check('Reina-Valera spelling', text('es', 1001005).includes('llamó Dios a la luz') && text('es', 1004001).startsWith('Y conoció Adam'),
    `${text('es', 1001005).slice(0, 40)} / ${text('es', 1004001).slice(0, 25)}`);
}

core.close();
if (failures) { console.error(`\n${failures} check(s) failed`); process.exit(1); }
console.log('\nall checks passed');
