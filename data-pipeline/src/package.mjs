// Compresses the databases for the app: out/*.db -> android-app/app/bible-data/*.db.br.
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
import { brotliCompressSync, constants } from 'node:zlib';
import { OUT_DIR as OUT, ROOT } from './paths.mjs';

const APP = join(ROOT, '..', 'android-app', 'app', 'bible-data');
rmSync(APP, { recursive: true, force: true });
mkdirSync(APP, { recursive: true });

let raw = 0, packed = 0;
for (const name of readdirSync(OUT).filter((f) => f.endsWith('.db')).sort()) {
  const data = readFileSync(join(OUT, name));
  const out = brotliCompressSync(data, {
    params: {
      [constants.BROTLI_PARAM_QUALITY]: constants.BROTLI_MAX_QUALITY,
      [constants.BROTLI_PARAM_LGWIN]: 24, // 16 MiB window, the most the standard decoder accepts
      [constants.BROTLI_PARAM_SIZE_HINT]: data.length,
    },
  });
  writeFileSync(join(APP, `${name}.br`), out);
  raw += data.length;
  packed += out.length;
  console.log(`${name.padEnd(16)} ${mb(data.length)} -> ${mb(out.length)}`);
}
console.log(`total ${mb(raw)} -> ${mb(packed)} in android-app/app/bible-data/`);

function mb(n) {
  return `${(n / 1e6).toFixed(1)} MB`;
}
