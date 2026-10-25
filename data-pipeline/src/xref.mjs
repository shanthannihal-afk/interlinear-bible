// Cross-references from OpenBible.info (CC BY 4.0): "From Verse\tTo Verse\tVotes",
// OSIS references such as "Gen.1.1" and ranges such as "Rom.1.18-Rom.1.20".
// Votes say how many people found a link helpful; weak links are dropped.
import { readFileSync } from 'node:fs';
import { BOOKS } from './books.mjs';
import { readZipEntries } from './unzip.mjs';

const MIN_VOTES = 3;
const PER_VERSE = 30; // the most helpful links per verse

const bookByOsis = new Map(BOOKS.map((b) => [b.osis, b.id]));

function verseId(osis) {
  const m = /^([1-3]?[A-Za-z]+)\.(\d+)\.(\d+)$/.exec(osis);
  const book = m && bookByOsis.get(m[1]);
  return book ? book * 1_000_000 + +m[2] * 1000 + +m[3] : null;
}

/**
 * Rows { verseId, toStart, toEnd, votes } for verses that exist in [known],
 * strongest first within each verse, at most PER_VERSE per verse.
 */
export function crossReferences(zipPath, known) {
  const byVerse = new Map();
  let skipped = 0;
  for (const [, data] of readZipEntries(readFileSync(zipPath), (n) => n.endsWith('.txt'))) {
    for (const line of data.toString('utf8').split('\n').slice(1)) {
      const [from, to, v] = line.trim().split('\t');
      const votes = Number(v);
      if (!from || !to || !(votes >= MIN_VOTES)) continue;
      const [a, b = a] = to.split('-');
      const id = verseId(from), start = verseId(a), end = verseId(b);
      if (!id || !start || !end || end < start || !known.has(id) || !known.has(start) || !known.has(end)) { skipped++; continue; }
      if (!byVerse.has(id)) byVerse.set(id, []);
      byVerse.get(id).push({ verseId: id, toStart: start, toEnd: end, votes });
    }
  }
  const rows = [];
  for (const list of byVerse.values()) {
    list.sort((x, y) => y.votes - x.votes || x.toStart - y.toStart);
    const seen = new Set();
    for (const r of list) {
      if (seen.has(r.toStart) || seen.size >= PER_VERSE) continue;
      seen.add(r.toStart);
      rows.push(r);
    }
  }
  return { rows, skipped };
}
