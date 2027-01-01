// sense_names.mjs LANG EBIBLE OUT: how a language's Bible spells the name in every meaning that is a name
import { writeFileSync, readFileSync } from 'node:fs';
import { pathToFileURL } from 'node:url';
import { DatabaseSync } from 'node:sqlite';
const D = 'D:/work/interlinear-bible/data-pipeline/';
const at = (f) => import(pathToFileURL(`${D}src/${f}`).href);
const { mineNames } = await at('names.mjs');
const { parseVplZip } = await at('parse-texts.mjs');
const [lang, id, out] = process.argv.slice(2);
const texts = new Map(); for (const v of parseVplZip(`${D}sources/ebible/${id}_vpl.zip`, `${id}_vpl.txt`)) texts.set(v.verseId, v.text);
const db = new DatabaseSync(`${D}out/bible-core.db`, { readOnly: true });
const tr = new Map(db.prepare('SELECT strongs, translit FROM lexicon').all().map((r) => [r.strongs, r.translit]));
const en = readFileSync(`${D}translations/.work/senses.en.jsonl`, 'utf8').split('\n').filter(Boolean).map((l) => JSON.parse(l));
const key = new Map(en.map((s) => [`${s.definition ?? ''}|${s.glosses ?? ''}|${s.comment ?? ''}`, s.key]));
const NAME = /^(Names of|Persons$|Places$)/;
const senses = db.prepare('SELECT id, lang, strongs, domain, definition d, glosses g, comment c FROM sense').all().filter((s) => NAME.test(s.domain ?? '') || (/^[A-Z][a-z]+(?:-[A-Z][a-z]+)*$/.test(s.g ?? '') ));
const occ = new Map(); for (const r of db.prepare('SELECT DISTINCT sense s, verse_id v FROM word WHERE sense IS NOT NULL').all()) { if (!occ.has(r.s)) occ.set(r.s, []); occ.get(r.s).push(r.v); }
const people = [], info = new Map();
for (const s of senses) {
  const g = (s.g ?? '').split(';')[0].trim();
  if (!/^[A-Z]/.test(g)) continue;
  const verses = occ.get(s.id) ?? [];
  if (!verses.length) continue;
  const first = g.replace(/\(.*?\)/g, '').trim();
  people.push({ key: s.id, refs: [first, tr.get(s.strongs) ?? tr.get((s.strongs ?? '').slice(0, 5))].filter(Boolean), verses, group: /Groups/.test(s.domain ?? '') });
  info.set(s.id, { key: key.get(`${s.d ?? ''}|${s.g ?? ''}|${s.c ?? ''}`), sense: s.id, domain: s.domain, en: s.g, n: verses.length });
}
const mined = mineNames(people, texts, lang);
writeFileSync(out, JSON.stringify([...info].map(([k, i]) => ({ ...i, name: mined.get(k)?.name ?? null, score: mined.get(k)?.score ?? 0, verses: mined.get(k)?.verses ?? 0 }))));
console.log(lang, people.length, 'name meanings;', mined.size, 'found;', [...mined.values()].filter((m) => m.score >= 0.7).length, 'surely');
