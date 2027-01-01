// Compresses the databases for the app: out/*.db -> android-app/app/bible-data/*.db.br.
// The extra Bibles (out/text-*.db) become compact text, text-*.txt.br (see textLines):
// those in the APK go to bible-data/ too, Bibles of one language together in one file
// (see together); the downloads go to out/downloads/<release>/, to be
// uploaded as the assets of that GitHub release (RELEASES), and are listed with
// their size and SHA-256 in bible-data/bibles.json, which the app reads. So are the
// languages that are not in the APK (PACKS with download): out/downloads/languages-1/pack-<lang>.db.br,
// once that release is to be offered (LANGUAGES.listed).
//
// The compressed files are committed, so the app builds from a plain checkout
// (F-Droid builds it that way) without downloading the sources again.
//
// Brotli at its highest setting makes the data about 40% smaller than the
// APK's own zip compression, which keeps the whole Bible, every language pack
// and the translated meanings inside one APK that works offline. The app
// decompresses each file once, on first launch.
import { createHash } from 'node:crypto';
import { copyFileSync, existsSync, mkdirSync, readdirSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import { join } from 'node:path';
import { DatabaseSync } from 'node:sqlite';
import { promisify } from 'node:util';
import { brotliCompress, constants } from 'node:zlib';
import { OUT_DIR as OUT, ROOT } from './paths.mjs';
import { correct } from './renumber.mjs';
import { EXTRA_TEXTS, LANGUAGES, LANGUAGE_NAMES, PACKS, RELEASES } from './sources.mjs';

const APP = join(ROOT, '..', 'android-app', 'app', 'bible-data');
const DOWNLOAD_DIR = join(OUT, 'downloads');
const CATALOG = join(APP, 'bibles.json');
// The catalog the last package run wrote: a download whose bytes change while the
// release tag stays the same would no longer match the file already on GitHub.
const previous = existsSync(CATALOG) ? JSON.parse(readFileSync(CATALOG, 'utf8')) : null;
rmSync(APP, { recursive: true, force: true });
rmSync(DOWNLOAD_DIR, { recursive: true, force: true });
mkdirSync(APP, { recursive: true });
for (const tag of [...Object.keys(RELEASES), LANGUAGES.tag]) mkdirSync(join(DOWNLOAD_DIR, tag), { recursive: true });

const compress = promisify(brotliCompress);
/** Compressing takes minutes; what has been compressed before is kept in out/packed/, named by what it was made from. */
const PACKED = join(OUT, 'packed');
mkdirSync(PACKED, { recursive: true });
const brotli = async (data) => {
  const kept = join(PACKED, `${createHash('sha256').update(data).digest('hex')}.br`);
  if (existsSync(kept)) return readFileSync(kept);
  const out = await compress(data, {
    params: {
      [constants.BROTLI_PARAM_QUALITY]: constants.BROTLI_MAX_QUALITY,
      [constants.BROTLI_PARAM_LGWIN]: 24, // 16 MiB window, the most the standard decoder accepts
      [constants.BROTLI_PARAM_SIZE_HINT]: data.length,
    },
  });
  writeFileSync(kept, out);
  return out;
};

const texts = new Map(EXTRA_TEXTS.map((t) => [t.key, t]));
const catalog = [];
const languages = new Map(PACKS.filter((p) => p.download).map((p) => [`pack-${p.lang}.db`, p]));
const files = readdirSync(OUT).filter((f) => f.endsWith('.db')).sort().flatMap((name) => {
  const data = name === 'bible-core.db' ? slim(join(OUT, name)) : readFileSync(join(OUT, name));
  const key = /^text-(.+)\.db$/.exec(name)?.[1];
  const text = key && texts.get(key);
  if (key && !text) return []; // left over from a Bible no longer in the list
  return [{ name, key, text, data, file: text ? `text-${key}.txt.br` : `${name}.br` }];
});
// Node compresses four at a time; the largest start first, so none is left waiting at the end.
await Promise.all([...files].sort((a, b) => b.data.length - a.data.length).map(async (f) => {
  f.out = await brotli(f.text ? textLines(join(OUT, f.name)) : f.data);
}));

// The English Bibles in the APK share much of their wording: together they take a sixth less.
for (const lang of new Set(EXTRA_TEXTS.map((t) => t.lang))) {
  const same = EXTRA_TEXTS.filter((t) => t.bundled && t.lang === lang).map((t) => files.find((f) => f.key === t.key)).filter(Boolean);
  if (same.length < 2) continue;
  const data = Buffer.concat(same.map((f) => f.data));
  const out = await brotli(together(same.map((f) => textLines(join(OUT, f.name)).toString())));
  const file = `texts-${same.map((f) => f.key).join('_')}.txt.br`;
  files.splice(files.indexOf(same[0]), 1, { name: file, key: null, text: null, data, file, out });
  for (const f of same.slice(1)) files.splice(files.indexOf(f), 1);
}

let raw = 0, packed = 0, downloads = 0;
for (const { name, key, text, data, file, out } of files) {
  if (text && !text.bundled) {
    writeFileSync(join(DOWNLOAD_DIR, text.release, file), out);
    const db = new DatabaseSync(join(OUT, name), { readOnly: true });
    const sent = new Map(db.prepare('SELECT verse_id, text FROM verse_text').all().map((r) => [r.verse_id, r.text]));
    // Verse numbers that the released file has wrong, put right on the phone (renumber.mjs).
    const row = db.prepare('SELECT json FROM fix').get();
    const fix = row ? JSON.parse(row.json) : undefined;
    const verses = (fix ? correct(sent, fix) : sent).size;
    db.close();
    catalog.push({
      key, lang: text.lang, short: text.short, translation: text.translation, license: text.license,
      notice: text.notice, testament: text.testament, otBooks: text.otBooks, verses, size: out.length,
      sha256: createHash('sha256').update(out).digest('hex'), url: `${RELEASES[text.release].base}/${file}`, fix,
    });
    downloads += out.length;
  } else if (languages.has(name)) {
    const p = languages.get(name);
    writeFileSync(join(DOWNLOAD_DIR, LANGUAGES.tag, file), out);
    const db = new DatabaseSync(join(OUT, name), { readOnly: true });
    const verses = db.prepare('SELECT COUNT(*) n FROM verse_text').get().n;
    db.close();
    if (LANGUAGES.listed) catalog.push({
      key: p.lang, lang: p.lang, short: 'IRV', translation: p.translation, license: p.license, notice: p.copyright, testament: 'all',
      verses, size: out.length, sha256: createHash('sha256').update(out).digest('hex'), url: `${LANGUAGES.base}/${file}`,
    });
    downloads += out.length;
  } else {
    writeFileSync(join(APP, file), out);
    raw += data.length;
    packed += out.length;
  }
  console.log(`${file.padEnd(22)} ${mb(data.length)} -> ${mb(out.length)}${(text && !text.bundled) || languages.has(name) ? '  (download)' : ''}`);
}

// In the app's order: by language as the app lists them, then as in sources.mjs.
const LANGS = ['en', 'te', 'hi', 'ta', 'es', ...Object.keys(LANGUAGE_NAMES)];
const order = [...texts.keys()];
catalog.sort((a, b) => LANGS.indexOf(a.lang) - LANGS.indexOf(b.lang) || order.indexOf(a.key) - order.indexOf(b.key));
const unnamed = catalog.filter((c) => !LANGS.includes(c.lang)).map((c) => c.key);
if (unnamed.length) throw new Error(`no name for the language of ${unnamed.join(', ')} (LANGUAGE_NAMES)`);
writeFileSync(CATALOG, JSON.stringify({ tag: 'bibles-1', languages: LANGUAGE_NAMES, bibles: catalog }, null, 1) + '\n');

// The files of a release that is public must stay as they are.
const changed = (previous?.bibles ?? []).filter((p) => catalog.some((c) => p.url === c.url && p.sha256 !== c.sha256))
  .map((p) => p.key).filter((key) => RELEASES[texts.get(key)?.release]?.published);
if (changed.length) {
  console.error(`\nThese downloads changed but their release is public already: ${changed.join(', ')}.`
    + '\nGive them a new release in sources.mjs (RELEASES) and upload it (README: "Downloadable Bibles").');
  process.exitCode = 1;
}

/**
 * The main database without what the app can work out for itself on the first start (BibleDatabase.complete):
 * the indexes, and for each word its verse and place in it. Words are numbered from the first to the last, so
 * the number of words of each verse is enough. This makes the APK 1.8 MB smaller.
 */
function slim(path) {
  const copy = `${path}.slim`;
  copyFileSync(path, copy);
  const db = new DatabaseSync(copy);
  const next = { id: db.prepare('SELECT MIN(id) id FROM word').get().id, verse: 0, pos: 0 };
  const count = new Map();
  for (const w of db.prepare('SELECT id, verse_id, pos FROM word ORDER BY id').iterate()) {
    if (w.verse_id > next.verse) { next.verse = w.verse_id; next.pos = 1; }
    if (w.id !== next.id++ || w.verse_id !== next.verse || w.pos !== next.pos++) throw new Error(`word ${w.id} is out of order`);
    count.set(w.verse_id, w.pos);
  }
  db.exec('ALTER TABLE verse ADD COLUMN words INTEGER NOT NULL DEFAULT 0; BEGIN');
  const set = db.prepare('UPDATE verse SET words = ? WHERE id = ?');
  for (const [verse, n] of count) if (set.run(n, verse).changes !== 1) throw new Error(`words of verse ${verse}, which does not exist`);
  db.exec('COMMIT');
  for (const { name } of db.prepare("SELECT name FROM sqlite_master WHERE type = 'index' AND sql IS NOT NULL").all()) db.exec(`DROP INDEX "${name}"`);
  db.exec('DROP TABLE IF EXISTS sqlite_stat1; ALTER TABLE word DROP COLUMN pos; ALTER TABLE word DROP COLUMN verse_id; VACUUM');
  db.close();
  const data = readFileSync(copy);
  rmSync(copy);
  return data;
}

/**
 * text-<key>.txt: the first line is the meta table as JSON; then one verse per line in
 * verse order. A verse that doesn't follow the previous one (new chapter, skipped
 * verse) starts with its verse id and a tab. Verse text never contains a tab or newline.
 */
function textLines(path) {
  const db = new DatabaseSync(path, { readOnly: true });
  const meta = Object.fromEntries(db.prepare('SELECT key, value FROM meta ORDER BY key').all().map((r) => [r.key, r.value]));
  const lines = [JSON.stringify(meta)];
  let prev = 0;
  for (const { verse_id: id, text } of db.prepare('SELECT verse_id, text FROM verse_text ORDER BY verse_id').all()) {
    if (/[\t\r\n]/.test(text)) throw new Error(`${path}: tab or newline in verse ${id}`);
    lines.push(id === prev + 1 ? text : `${id}\t${text}`);
    prev = id;
  }
  db.close();
  return Buffer.from(lines.join('\n'));
}

/**
 * Several texts as one: the first line of each, then the second of each and so on, so that
 * the same verse stands side by side. A text that ends before the others has \u0004 for its lines.
 */
function together(texts) {
  const lines = texts.map((t) => t.split('\n'));
  const longest = Math.max(...lines.map((l) => l.length));
  return Buffer.from(Array.from({ length: longest }, (_, i) => lines.map((l) => l[i] ?? '\u0004').join('\n')).join('\n'));
}
console.log(`total ${mb(raw)} -> ${mb(packed)} in android-app/app/bible-data/`);
console.log(`${catalog.length} downloads, ${mb(downloads)} in out/downloads/, listed in bible-data/bibles.json`);

function mb(n) {
  return `${(n / 1e6).toFixed(1)} MB`;
}
