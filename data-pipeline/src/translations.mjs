// Translated meanings and notes for the language packs, stored in
// data-pipeline/translations/<lang>.jsonl (committed, CC BY-SA 4.0).
//
// Each line: { key, definition, glosses, comment, source, model?, date }
//   key     UBS sense key ("G:000025001001000"), stable across rebuilds
//   source  "machine" (not yet reviewed) or "reviewed" (checked by a native speaker)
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
    out.set(t.key, t); // later lines (corrections) win
  }
  return out;
}

export function loadDomainTranslations(lang) {
  const file = join(TRANSLATIONS_DIR, `${lang}.domains.json`);
  return existsSync(file) ? new Map(Object.entries(JSON.parse(readFileSync(file, 'utf8')))) : new Map();
}
