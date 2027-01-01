// For mt/names_more.py: every meaning that is a name with the verses it stands in, and a Bible's verses by the same numbers.
//   node src/sense-verses.mjs bn benirv
import { readFileSync, writeFileSync } from 'node:fs';
import { DatabaseSync } from 'node:sqlite';
import { parseVplZip } from './parse-texts.mjs';

const root = new URL('../', import.meta.url);
const path = (p) => new URL(p, root);
const [lang, id] = process.argv.slice(2);
const db = new DatabaseSync(path('out/bible-core.db').pathname.slice(process.platform === 'win32' ? 1 : 0), { readOnly: true });
const en = readFileSync(path('translations/.work/senses.en.jsonl'), 'utf8').split('\n').filter(Boolean).map((l) => JSON.parse(l));
const key = new Map(en.map((s) => [`${s.definition ?? ''}|${s.glosses ?? ''}|${s.comment ?? ''}`, s.key]));
const translit = new Map(db.prepare('SELECT strongs, translit FROM lexicon').all().map((r) => [r.strongs, r.translit]));
const verses = new Map();
for (const r of db.prepare('SELECT DISTINCT sense s, verse_id v FROM word WHERE sense IS NOT NULL').all()) {
  if (!verses.has(r.s)) verses.set(r.s, []);
  verses.get(r.s).push(r.v);
}
const senses = {};
for (const s of db.prepare('SELECT id, strongs, domain, definition d, glosses g, comment c FROM sense').all()) {
  const k = key.get(`${s.d ?? ''}|${s.g ?? ''}|${s.c ?? ''}`);
  if (!k || !verses.has(s.id) || !/^(Names of|Persons$|Places$)/.test(s.domain ?? '')) continue;
  senses[k] = { v: verses.get(s.id).slice(0, 60), t: translit.get(s.strongs) ?? translit.get((s.strongs ?? '').slice(0, 5)) ?? null };
}
const texts = {};
for (const v of parseVplZip(path(`sources/ebible/${id}_vpl.zip`).pathname.slice(process.platform === 'win32' ? 1 : 0), `${id}_vpl.txt`)) texts[v.verseId] = lang === 'as' ? v.text.normalize('NFC').replaceAll('র', 'ৰ') : v.text; // that Bible has the Bengali r here and there
writeFileSync(path('translations/.work/name-verses.json'), JSON.stringify(senses));
writeFileSync(path(`translations/.work/verses-${lang}.json`), JSON.stringify(texts));
console.log(lang, Object.keys(senses).length, 'names,', Object.keys(texts).length, 'verses');
