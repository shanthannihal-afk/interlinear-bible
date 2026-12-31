// Translated meanings and notes for the language packs, stored in
// data-pipeline/translations/<lang>.jsonl (committed, CC BY-SA 4.0).
//
// Each line: { key, definition, glosses, comment, source, model?, date }
//   key     UBS sense key ("G:000025001001000"), stable across rebuilds
//   source  "machine" (not yet reviewed) or "reviewed" (checked by a native speaker)
//   checked "claude" when Claude chose a correction for the owner (still "machine")
// Domain (topic) names are in <lang>.domains.json: { "<English>": "<translation>" }.
import { existsSync, readFileSync } from 'node:fs';
import { join } from 'node:path';
import { ROOT } from './paths.mjs';

export const TRANSLATIONS_DIR = join(ROOT, 'translations');

/** Map(sense key -> translation) for [lang]; empty if nothing is translated yet. */
export function loadTranslations(lang) {
  const file = join(TRANSLATIONS_DIR, `${lang}.jsonl`);
  const out = new Map();
  if (!existsSync(file)) return out;
  for (const line of readFileSync(file, 'utf8').split('\n')) {
    if (!line.trim()) continue;
    const t = JSON.parse(line);
    out.set(t.key, t.source === 'machine' ? tidyMachine(t, lang) : { ...t, definition: colons(t.definition, lang), comment: colons(t.comment, lang) }); // later lines (corrections) win
  }
  return out;
}

/**
 * Machine translation often renders English synonyms with the same word
 * ("beloved; dear; loved one" -> ప్రియమైనవాడు three times) and now and then
 * repeats itself ("లోపల, లోపల, లోపల, …"). Repeated gloss items are merged and
 * a word said three or more times in a row is said once.
 */
export function tidyMachine(t, lang) {
  const once = (s) => colons(s, lang)?.replace(/(\S+)(?:[,;]?\s+\1(?=[\s,;.]|$)){2,}/gu, '$1') ?? null;
  const glosses = t.glosses == null ? null : [...new Set(t.glosses.split(';').map((g) => {
    const parts = g.split(',').map((p) => p.trim()).filter(Boolean);
    return parts.filter((p, i) => p !== parts[i - 1]).join(', ');
  }).filter((g) => g && !/^\[.*\]$/.test(g)))].join('; '); // translated "[Glosses - en]" placeholders
  return { ...t, glosses: once(glosses), definition: once(t.definition), comment: once(t.comment) };
}

// Hindi words that do end in a visarga (संभवतः "probably", पुनः "again", क्रमशः "in turn").
const VISARGA = /(?:संभवत|सम्भवत|अंतत|अन्तत|सामान्यत|पूर्णत|मूलत|अधिमानत|मुख्यत|शब्दत|स्पष्टत|विशेषत|अधिकांशत|स्वत|क्रमश|प्राय|पुन|^अत|^नि)$/u;

/** IndicTrans2 writes the colon of "hence:" as a visarga (అందువల్లః, सेः) or, in Tamil, as an aytham (எனவேஃ). */
export function colons(s, lang) {
  if (s == null) return s;
  const end = '(?=[\\s=]|$)';
  if (lang === 'te') return s.replace(new RegExp(`అర్థః${end}`, 'gu'), 'అర్థం:').replace(new RegExp(`ః${end}`, 'gu'), ':');
  if (lang === 'ta') return s.replace(new RegExp(`ஃ${end}`, 'gu'), ':');
  if (lang === 'hi') return s.replace(new RegExp(`([\\u0900-\\u0902\\u0904-\\u097f]*)(ः+)${end}`, 'gu'), (m, word, signs) => (VISARGA.test(word) ? `${word}ः${signs.length > 1 ? ':' : ''}` : `${word}:`));
  return s;
}

export function loadDomainTranslations(lang) {
  const file = join(TRANSLATIONS_DIR, `${lang}.domains.json`);
  return existsSync(file) ? new Map(Object.entries(JSON.parse(readFileSync(file, 'utf8')))) : new Map();
}
