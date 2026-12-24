// Compresses the databases for the app: out/*.db -> android-app/app/bible-data/*.db.br.
// The extra Bibles (out/text-*.db) become compact text, text-*.txt.br (see textLines):
// those in the APK go to bible-data/ too; the downloads go to out/downloads/, to be
// uploaded as the assets of the GitHub release DOWNLOADS.tag, and are listed with
// their size and SHA-256 in bible-data/bibles.json, which the app reads.
//
// The compressed files are committed, so the app builds from a plain checkout
// (F-Droid builds it that way) without downloading the sources again.
//
// Brotli at its highest setting makes the data about 40% smaller than the
// APK's own zip compression, which keeps the whole Bible, every language pack
// and the translated meanings inside one APK that works offline. The app
// decompresses each file once, on first launch.
import { createHash } from 'node:crypto';
import { existsSync, mkdirSync, readdirSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import { join } from 'node:path';
import { DatabaseSync } from 'node:sqlite';
import { promisify } from 'node:util';
import { brotliCompress, constants } from 'node:zlib';
import { OUT_DIR as OUT, ROOT } from './paths.mjs';
import { DOWNLOADS, EXTRA_TEXTS } from './sources.mjs';

const APP = join(ROOT, '..', 'android-app', 'app', 'bible-data');
const DOWNLOAD_DIR = join(OUT, 'downloads');
const CATALOG = join(APP, 'bibles.json');
// The catalog the last package run wrote: a download whose bytes change while the
// release tag stays the same would no longer match the file already on GitHub.
const previous = existsSync(CATALOG) ? JSON.parse(readFileSync(CATALOG, 'utf8')) : null;
rmSync(APP, { recursive: true, force: true });
rmSync(DOWNLOAD_DIR, { recursive: true, force: true });
mkdirSync(APP, { recursive: true });
mkdirSync(DOWNLOAD_DIR, { recursive: true });

const compress = promisify(brotliCompress);
const brotli = (data) => compress(data, {
  params: {
    [constants.BROTLI_PARAM_QUALITY]: constants.BROTLI_MAX_QUALITY,
    [constants.BROTLI_PARAM_LGWIN]: 24, // 16 MiB window, the most the standard decoder accepts
    [constants.BROTLI_PARAM_SIZE_HINT]: data.length,
  },
});

const texts = new Map(EXTRA_TEXTS.map((t) => [t.key, t]));
const catalog = [];
const files = readdirSync(OUT).filter((f) => f.endsWith('.db')).sort().flatMap((name) => {
  const data = readFileSync(join(OUT, name));
  const key = /^text-(.+)\.db$/.exec(name)?.[1];
  const text = key && texts.get(key);
  if (key && !text) return []; // left over from a Bible no longer in the list
  return [{ name, key, text, data, file: text ? `text-${key}.txt.br` : `${name}.br` }];
});
// Node compresses four at a time; the largest start first, so none is left waiting at the end.
await Promise.all([...files].sort((a, b) => b.data.length - a.data.length).map(async (f) => {
  f.out = await brotli(f.text ? textLines(join(OUT, f.name)) : f.data);
}));

let raw = 0, packed = 0, downloads = 0;
for (const { name, key, text, data, file, out } of files) {
  if (text && !text.bundled) {
    writeFileSync(join(DOWNLOAD_DIR, file), out);
    const verses = new DatabaseSync(join(OUT, name), { readOnly: true }).prepare('SELECT COUNT(*) n FROM verse_text').get().n;
    catalog.push({
      key, lang: text.lang, short: text.short, translation: text.translation, license: text.license,
      notice: text.notice, testament: text.testament, verses, size: out.length,
      sha256: createHash('sha256').update(out).digest('hex'), url: `${DOWNLOADS.base}/${file}`,
    });
    downloads += out.length;
  } else {
    writeFileSync(join(APP, file), out);
    raw += data.length;
    packed += out.length;
  }
  console.log(`${file.padEnd(22)} ${mb(data.length)} -> ${mb(out.length)}${text && !text.bundled ? '  (download)' : ''}`);
}

// In the app's order: by language as the app lists them, then as in sources.mjs.
const LANGS = ['en', 'te', 'hi', 'ta', 'es'];
const order = [...texts.keys()];
catalog.sort((a, b) => LANGS.indexOf(a.lang) - LANGS.indexOf(b.lang) || order.indexOf(a.key) - order.indexOf(b.key));
writeFileSync(CATALOG, JSON.stringify({ tag: DOWNLOADS.tag, bibles: catalog }, null, 1) + '\n');

const changed = previous?.tag === DOWNLOADS.tag
  ? catalog.filter((c) => previous.bibles.some((p) => p.key === c.key && p.sha256 !== c.sha256)).map((c) => c.key)
  : [];
if (changed.length) {
  console.error(`\nThese downloads changed but the release tag is still ${DOWNLOADS.tag}: ${changed.join(', ')}.`
    + '\nBump DOWNLOADS.tag in sources.mjs and upload a new release (README: "Downloadable Bibles").');
  process.exitCode = 1;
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
console.log(`total ${mb(raw)} -> ${mb(packed)} in android-app/app/bible-data/`);
console.log(`${catalog.length} downloads, ${mb(downloads)} in out/downloads/ (release ${DOWNLOADS.tag}), listed in bible-data/bibles.json`);

function mb(n) {
  return `${(n / 1e6).toFixed(1)} MB`;
}
