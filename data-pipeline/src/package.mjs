// Compresses the databases for the app: out/*.db -> android-app/app/bible-data/*.db.br
// (and out/text-*.db -> text-*.txt.br, see textLines).
//
// The compressed files are committed, so the app builds from a plain checkout
// (F-Droid builds it that way) without downloading the sources again.
//
// Brotli at its highest setting makes the data about 40% smaller than the
// APK's own zip compression, which keeps the whole Bible, every language pack
// and the translated meanings inside one APK that works offline. The app
// decompresses each file once, on first launch.
import { mkdirSync, readdirSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import { join } from 'node:path';
import { DatabaseSync } from 'node:sqlite';
import { brotliCompressSync, constants } from 'node:zlib';
import { OUT_DIR as OUT, ROOT } from './paths.mjs';

const APP = join(ROOT, '..', 'android-app', 'app', 'bible-data');
rmSync(APP, { recursive: true, force: true });
mkdirSync(APP, { recursive: true });

const brotli = (data) => brotliCompressSync(data, {
  params: {
    [constants.BROTLI_PARAM_QUALITY]: constants.BROTLI_MAX_QUALITY,
    [constants.BROTLI_PARAM_LGWIN]: 24, // 16 MiB window, the most the standard decoder accepts
    [constants.BROTLI_PARAM_SIZE_HINT]: data.length,
  },
});

let raw = 0, packed = 0;
for (const name of readdirSync(OUT).filter((f) => f.endsWith('.db')).sort()) {
  const data = readFileSync(join(OUT, name));
  // The extra Bibles (text-<key>.db) ship as plain text, about 1 MB smaller in all
  // than SQLite files; the app builds the database from it on the phone.
  const [file, out] = name.startsWith('text-')
    ? [name.replace(/\.db$/, '.txt.br'), brotli(textLines(join(OUT, name)))]
    : [`${name}.br`, brotli(data)];
  writeFileSync(join(APP, file), out);
  raw += data.length;
  packed += out.length;
  console.log(`${file.padEnd(20)} ${mb(data.length)} -> ${mb(out.length)}`);
}

/**
 * text-<key>.txt: the first line is the meta table as JSON; then one verse per line in
 * verse order. A verse that doesn't follow the previous one (new chapter, skipped
 * verse) starts with its verse id and a tab. Verse text never contains a tab or newline.
 */
function textLines(path) {
  const db = new DatabaseSync(path, { readOnly: true });
  const meta = Object.fromEntries(db.prepare('SELECT key, value FROM meta').all().map((r) => [r.key, r.value]));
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

function mb(n) {
  return `${(n / 1e6).toFixed(1)} MB`;
}
