// Machine-translates the UBS meanings and notes into the pack languages with
// Claude, saving results to translations/<lang>.jsonl marked source: "machine"
// (they are labelled as machine translations in the app until reviewed).
//
//   node src/translate.mjs pilot   <lang> [--count 100]   translate a sample now; prints the measured cost
//   node src/translate.mjs submit  <lang>                  send everything still untranslated as a batch (50% price)
//   node src/translate.mjs collect <lang>                  fetch finished batch results
//   node src/translate.mjs retry   <lang>                  translate any gaps directly (after a batch)
//   node src/translate.mjs cost                            total spend so far, per language
//   node src/translate.mjs plan    <lang>                  what a full run would send (offline)
//
// Needs an Anthropic API key in ANTHROPIC_API_KEY (never commit it).
import { appendFileSync, existsSync, mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import { join } from 'node:path';
import Anthropic from '@anthropic-ai/sdk';
import { SOURCES_DIR } from './paths.mjs';
import { UBS_GREEK, UBS_HEBREW } from './sources.mjs';
import { loadUbs } from './senses.mjs';
import { TRANSLATIONS_DIR, loadDomainTranslations, loadTranslations } from './translations.mjs';

const MODEL = 'claude-opus-5';
// Translation needs care but little deliberation; effort trades thinking tokens for cost.
const EFFORT = process.env.TRANSLATE_EFFORT ?? 'low';
// USD per million tokens (Claude Opus 5, standard API). Batches cost half.
const PRICE = { input: 5, output: 25, cacheWrite: 6.25, cacheRead: 0.5 };
const CHUNK_CHARS = 6000; // English characters per request

const LANGUAGES = {
  te: { name: 'Telugu', bible: 'the Telugu Indian Revised Version (IRV) Bible' },
  hi: { name: 'Hindi', bible: 'the Hindi Indian Revised Version (IRV) Bible' },
  ta: { name: 'Tamil', bible: 'the Tamil Indian Revised Version (IRV) Bible' },
};

const systemPrompt = (lang) => {
  const { name, bible } = LANGUAGES[lang];
  return `You translate entries of a Biblical Hebrew and New Testament Greek dictionary (the UBS semantic dictionaries) from English into ${name}, for Bible readers and students in India who read ${name}.

Each entry describes one meaning of a Hebrew or Greek word: a definition, short glosses separated by "; ", and sometimes a scholarly note.

Translate faithfully and naturally:
- Keep the precise meaning, including the distinctions the dictionary draws between near-synonyms. Do not add, drop or soften content.
- Use the Christian vocabulary and the spellings of biblical names found in ${bible} (God, the LORD, Jesus Christ, Holy Spirit, prophets, places).
- Glosses: give short ${name} equivalents, still separated by "; ", in the same order.
- Leave unchanged: Greek and Hebrew words, transliterations, Strong's numbers, other numbers, and Scripture references such as "John 21:15".
- If a technical term has no established ${name} equivalent, use the closest clear ${name} term and give the English term in parentheses once.
- Write in modern standard ${name} script.

Return every entry you are given, with the same id. Use an empty string for any field that is empty in the source.`;
};

const OUTPUT_SCHEMA = {
  type: 'object',
  properties: {
    translations: {
      type: 'array',
      items: {
        type: 'object',
        properties: {
          id: { type: 'string' },
          definition: { type: 'string' },
          glosses: { type: 'string' },
          comment: { type: 'string' },
        },
        required: ['id', 'definition', 'glosses', 'comment'],
        additionalProperties: false,
      },
    },
  },
  required: ['translations'],
  additionalProperties: false,
};

// ------------------------------------------------------------------ data ----

function englishSenses() {
  const all = [UBS_GREEK, UBS_HEBREW].flatMap((d, i) => loadUbs(join(SOURCES_DIR, d.file), i === 0 ? 'G' : 'H').senses);
  return all.filter((s) => s.definition || s.glosses || s.comment);
}

/** Groups entries into requests of about CHUNK_CHARS English characters. */
function chunk(senses) {
  const chunks = [];
  let cur = [], size = 0;
  for (const s of senses) {
    const n = (s.definition ?? '').length + (s.glosses ?? '').length + (s.comment ?? '').length + 40;
    if (cur.length && size + n > CHUNK_CHARS) { chunks.push(cur); cur = []; size = 0; }
    cur.push(s); size += n;
  }
  if (cur.length) chunks.push(cur);
  return chunks;
}

function requestParams(lang, senses) {
  const entries = senses.map((s) => ({
    id: s.key, word: s.lemma, definition: s.definition ?? '', glosses: s.glosses ?? '', comment: s.comment ?? '',
  }));
  return {
    model: MODEL,
    max_tokens: 32000,
    // The instructions are identical for every request of a language, so they cache.
    system: [{ type: 'text', text: systemPrompt(lang), cache_control: { type: 'ephemeral' } }],
    messages: [{ role: 'user', content: JSON.stringify({ entries }) }],
    output_config: { effort: EFFORT, format: { type: 'json_schema', schema: OUTPUT_SCHEMA } },
  };
}

function save(lang, senses, message) {
  const text = message.content.find((b) => b.type === 'text')?.text;
  if (message.stop_reason !== 'end_turn' || !text) {
    return { saved: 0, problem: `stop_reason ${message.stop_reason}` };
  }
  const wanted = new Map(senses.map((s) => [s.key, s]));
  const date = new Date().toISOString().slice(0, 10);
  let saved = 0;
  const lines = [];
  for (const t of JSON.parse(text).translations) {
    if (!wanted.has(t.id)) continue;
    const src = wanted.get(t.id);
    lines.push(JSON.stringify({
      key: t.id,
      definition: src.definition ? t.definition || null : null,
      glosses: src.glosses ? t.glosses || null : null,
      comment: src.comment ? t.comment || null : null,
      source: 'machine', model: MODEL, date,
    }));
    saved++;
  }
  if (lines.length) appendFileSync(join(TRANSLATIONS_DIR, `${lang}.jsonl`), `${lines.join('\n')}\n`);
  return { saved, problem: saved < senses.length ? `${senses.length - saved} entries missing` : null };
}

function logUsage(lang, mode, usage, batch) {
  const cost = costOf(usage) * (batch ? 0.5 : 1);
  appendFileSync(join(TRANSLATIONS_DIR, 'usage.jsonl'), `${JSON.stringify({
    date: new Date().toISOString(), lang, mode, model: MODEL, batch, ...usage, usd: +cost.toFixed(4),
  })}\n`);
  return cost;
}

const emptyUsage = () => ({ input_tokens: 0, output_tokens: 0, cache_creation_input_tokens: 0, cache_read_input_tokens: 0 });
function addUsage(total, u) {
  for (const k of Object.keys(total)) total[k] += u?.[k] ?? 0;
  return total;
}
const costOf = (u) => (u.input_tokens * PRICE.input + u.output_tokens * PRICE.output
  + u.cache_creation_input_tokens * PRICE.cacheWrite + u.cache_read_input_tokens * PRICE.cacheRead) / 1e6;

// ------------------------------------------------------------- commands ----

const client = () => new Anthropic();

/** Translates one request directly (not batched), with refusal fallback. Streamed: long outputs need it. */
async function translateNow(lang, senses) {
  const message = await client().beta.messages.stream({
    ...requestParams(lang, senses),
    betas: ['server-side-fallback-2026-07-01'],
    fallbacks: 'default',
  }).finalMessage();
  return { message, result: save(lang, senses, message) };
}

// Words worth checking by eye in a pilot: love (ἀγαπάω/φιλέω), word, spirit,
// loyal love (חֶסֶד), spirit/wind (רוּחַ), love (אהב).
const PILOT_STRONGS = ['G0025', 'G5368', 'G3056', 'G4151', 'H2617', 'H7307', 'H0157'];

async function pilot(lang, count) {
  const done = loadTranslations(lang);
  const senses = englishSenses().filter((s) => !done.has(s.key));
  const featured = senses.filter((s) => PILOT_STRONGS.includes(s.strongs));
  // A deterministic spread of the rest, so repeated pilots don't re-pick the same entries.
  const rest = senses.filter((s) => !PILOT_STRONGS.includes(s.strongs));
  const step = Math.max(1, Math.floor(rest.length / count));
  const sample = [...featured, ...rest.filter((_, i) => i % step === 0)].slice(0, count);

  const usage = emptyUsage();
  let saved = 0, chars = 0;
  for (const c of chunk(sample)) {
    const { message, result } = await translateNow(lang, c);
    addUsage(usage, message.usage);
    saved += result.saved;
    chars += c.reduce((n, s) => n + (s.definition ?? '').length + (s.glosses ?? '').length + (s.comment ?? '').length, 0);
    console.log(`  ${result.saved}/${c.length} saved${result.problem ? ` (${result.problem})` : ''}`);
  }
  const cost = logUsage(lang, 'pilot', usage, false);
  const allChars = englishSenses().reduce((n, s) => n + (s.definition ?? '').length + (s.glosses ?? '').length + (s.comment ?? '').length, 0);
  const estimate = (cost / chars) * allChars * 0.5; // full run goes through the batch API
  console.log(`\n${LANGUAGES[lang].name} pilot: ${saved} meanings, $${cost.toFixed(2)}`);
  console.log(`tokens: ${JSON.stringify(usage)}`);
  console.log(`estimated full ${LANGUAGES[lang].name} run (batch): about $${estimate.toFixed(0)}`);
  console.log(`samples: translations/${lang}.jsonl`);
}

const batchFile = (lang) => join(TRANSLATIONS_DIR, '.batches', `${lang}.json`);

async function submit(lang) {
  const done = loadTranslations(lang);
  const todo = englishSenses().filter((s) => !done.has(s.key));
  if (!todo.length) { console.log('nothing left to translate'); return; }
  const chunks = chunk(todo);
  const requests = chunks.map((c, i) => ({ custom_id: `${lang}-${i}`, params: requestParams(lang, c) }));
  const batch = await client().messages.batches.create({ requests });
  mkdirSync(join(TRANSLATIONS_DIR, '.batches'), { recursive: true });
  writeFileSync(batchFile(lang), JSON.stringify({ id: batch.id, chunks: chunks.map((c) => c.map((s) => s.key)) }));
  console.log(`submitted batch ${batch.id}: ${todo.length} meanings in ${requests.length} requests`);
  console.log(`check back with: node src/translate.mjs collect ${lang}  (batches finish within 24 hours, usually 1)`);
}

async function collect(lang) {
  if (!existsSync(batchFile(lang))) { console.log(`no batch submitted for ${lang}`); return; }
  const { id, chunks } = JSON.parse(readFileSync(batchFile(lang), 'utf8'));
  const status = await client().messages.batches.retrieve(id);
  if (status.processing_status !== 'ended') {
    console.log(`batch ${id}: ${status.processing_status}, ${JSON.stringify(status.request_counts)}`);
    return;
  }
  const byKey = new Map(englishSenses().map((s) => [s.key, s]));
  const usage = emptyUsage();
  let saved = 0, problems = 0;
  for await (const r of await client().messages.batches.results(id)) {
    const keys = chunks[Number(r.custom_id.split('-').pop())];
    if (r.result.type !== 'succeeded') { problems++; continue; }
    addUsage(usage, r.result.message.usage);
    const res = save(lang, keys.map((k) => byKey.get(k)), r.result.message);
    saved += res.saved;
    if (res.problem) problems++;
  }
  const cost = logUsage(lang, 'batch', usage, true);
  console.log(`${LANGUAGES[lang].name}: ${saved} meanings saved, $${cost.toFixed(2)}; ${problems} requests need a retry`);
  if (problems) console.log(`run: node src/translate.mjs retry ${lang}`);
}

async function retry(lang) {
  const done = loadTranslations(lang);
  const todo = englishSenses().filter((s) => !done.has(s.key));
  console.log(`${todo.length} meanings still untranslated`);
  const usage = emptyUsage();
  for (const c of chunk(todo)) {
    try {
      const { message, result } = await translateNow(lang, c);
      addUsage(usage, message.usage);
      if (result.problem) console.log(`  ${result.problem}`);
    } catch (e) {
      if (e instanceof Anthropic.BadRequestError) console.log(`  skipped a request: ${e.message}`);
      else throw e;
    }
  }
  console.log(`retry cost $${logUsage(lang, 'retry', usage, false).toFixed(2)}`);
}

async function translateDomains(lang) {
  const known = loadDomainTranslations(lang);
  const names = [...new Set(englishSenses().map((s) => s.domain).filter(Boolean))].filter((d) => !known.has(d));
  if (!names.length) return;
  const message = await client().beta.messages.stream({
    model: MODEL,
    max_tokens: 32000,
    betas: ['server-side-fallback-2026-07-01'],
    fallbacks: 'default',
    system: [{ type: 'text', text: systemPrompt(lang), cache_control: { type: 'ephemeral' } }],
    messages: [{
      role: 'user',
      content: `These are topic headings (semantic domains) of the dictionary. Translate each heading.\n${JSON.stringify(names)}`,
    }],
    output_config: {
      effort: EFFORT,
      format: {
        type: 'json_schema',
        schema: {
          type: 'object',
          properties: {
            headings: {
              type: 'array',
              items: {
                type: 'object',
                properties: { english: { type: 'string' }, translation: { type: 'string' } },
                required: ['english', 'translation'],
                additionalProperties: false,
              },
            },
          },
          required: ['headings'],
          additionalProperties: false,
        },
      },
    },
  }).finalMessage();
  const text = message.content.find((b) => b.type === 'text')?.text;
  if (message.stop_reason === 'end_turn' && text) {
    for (const h of JSON.parse(text).headings) known.set(h.english, h.translation);
    writeFileSync(join(TRANSLATIONS_DIR, `${lang}.domains.json`), JSON.stringify(Object.fromEntries(known), null, 1));
  }
  console.log(`topic headings: ${known.size} translated, $${logUsage(lang, 'domains', message.usage, false).toFixed(2)}`);
}

function cost() {
  const file = join(TRANSLATIONS_DIR, 'usage.jsonl');
  if (!existsSync(file)) { console.log('no API usage yet'); return; }
  const per = {};
  for (const line of readFileSync(file, 'utf8').split('\n').filter(Boolean)) {
    const u = JSON.parse(line);
    per[u.lang] = (per[u.lang] ?? 0) + u.usd;
  }
  for (const [lang, usd] of Object.entries(per)) console.log(`${lang}: $${usd.toFixed(2)}`);
}

// ---------------------------------------------------------------- main ----

const [command, lang] = process.argv.slice(2);
const countArg = process.argv.indexOf('--count');
mkdirSync(TRANSLATIONS_DIR, { recursive: true });

if (command === 'cost') {
  cost();
} else if (command === 'export') {
  // English meanings and topic headings for the offline translator (mt/indictrans.py).
  const work = join(TRANSLATIONS_DIR, '.work');
  mkdirSync(work, { recursive: true });
  const senses = englishSenses();
  writeFileSync(join(work, 'senses.en.jsonl'), senses.map((s) => JSON.stringify({
    key: s.key, definition: s.definition, glosses: s.glosses, comment: s.comment, domain: s.domain,
  })).join('\n'));
  writeFileSync(join(work, 'domains.en.json'), JSON.stringify([...new Set(senses.map((s) => s.domain).filter(Boolean))]));
  console.log(`exported ${senses.length} meanings to translations/.work/`);
} else if (command === 'plan' && LANGUAGES[lang]) {
  // Offline: what a full run would send. No API key needed.
  const done = loadTranslations(lang);
  const todo = englishSenses().filter((s) => !done.has(s.key));
  const chars = todo.reduce((n, s) => n + (s.definition ?? '').length + (s.glosses ?? '').length + (s.comment ?? '').length, 0);
  console.log(`${LANGUAGES[lang].name}: ${todo.length} meanings untranslated (${done.size} done), `
    + `${(chars / 1e6).toFixed(2)}M characters in ${chunk(todo).length} requests, model ${MODEL}, effort ${EFFORT}`);
} else if (!LANGUAGES[lang] || !['pilot', 'submit', 'collect', 'retry'].includes(command)) {
  console.log(`usage: node src/translate.mjs pilot|submit|collect|retry <lang> [--count N]
       node src/translate.mjs cost
languages: ${Object.keys(LANGUAGES).join(', ')}`);
  process.exit(1);
} else if (!process.env.ANTHROPIC_API_KEY) {
  console.log('Set ANTHROPIC_API_KEY first (in your own terminal; never paste it into chat or commit it).');
  process.exit(1);
} else {
  try {
    // Topic headings are translated with the full run (submit), keeping the pilot cheap.
    if (command === 'pilot') await pilot(lang, countArg > 0 ? Number(process.argv[countArg + 1]) : 100);
    if (command === 'submit') { await translateDomains(lang); await submit(lang); }
    if (command === 'collect') await collect(lang);
    if (command === 'retry') await retry(lang);
  } catch (e) {
    if (e instanceof Anthropic.AuthenticationError) console.error('The API key was rejected. Check ANTHROPIC_API_KEY.');
    else if (e instanceof Anthropic.RateLimitError) console.error('Rate limited; wait a minute and run the same command again.');
    else if (e instanceof Anthropic.APIError) console.error(`API error ${e.status}: ${e.message}`);
    else throw e;
    // Let open network handles close on their own; a hard exit here trips a libuv assertion on Windows.
    process.exitCode = 1;
  }
}
