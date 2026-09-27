// Downloads all upstream sources into sources/. Skips files already present
// unless --force is given.
import { mkdir, writeFile, access } from 'node:fs/promises';
import { dirname, join } from 'node:path';
import { allDownloads } from './sources.mjs';
import { SOURCES_DIR } from './paths.mjs';

const force = process.argv.includes('--force');

for (const { url, file } of allDownloads()) {
  const dest = join(SOURCES_DIR, file);
  if (!force && await access(dest).then(() => true, () => false)) {
    console.log(`skip  ${file}`);
    continue;
  }
  const res = await fetch(url);
  if (!res.ok) throw new Error(`${res.status} ${res.statusText}: ${url}`);
  await mkdir(dirname(dest), { recursive: true });
  await writeFile(dest, Buffer.from(await res.arrayBuffer()));
  console.log(`fetch ${file}`);
}
