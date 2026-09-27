// Parsers for full-verse translations.
import { readFileSync } from 'node:fs';
import { byBsb, byVpl, verseId } from './books.mjs';
import { readZipEntry } from './unzip.mjs';

/** bsb.txt: "Genesis 1:1<TAB>In the beginning..." */
export function* parseBsb(path) {
  for (const line of readFileSync(path, 'utf8').split(/\r?\n/)) {
    const m = /^(.+) (\d+):(\d+)\t(.*)$/.exec(line);
    if (!m) continue;
    const book = byBsb.get(m[1]);
    if (!book) throw new Error(`unknown BSB book ${m[1]}`);
    yield { verseId: verseId(book.id, +m[2], +m[3]), text: m[4].trim() };
  }
}

/** eBible.org VPL (inside the _vpl.zip): "GEN 1:1 text" */
export function* parseVplZip(zipPath, entry) {
  const text = readZipEntry(readFileSync(zipPath), entry).toString('utf8');
  for (const line of text.split(/\r?\n/)) {
    const m = /^(\S+) (\d+):(\d+) (.*)$/.exec(line);
    if (!m) continue;
    const book = byVpl.get(m[1]);
    if (!book) continue; // deuterocanon or other books not in the 66
    yield { verseId: verseId(book.id, +m[2], +m[3]), text: m[4].trim() };
  }
}
