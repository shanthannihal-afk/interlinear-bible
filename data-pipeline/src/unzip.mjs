// Minimal zip reader using the central directory. Enough for eBible.org
// downloads; avoids a dependency.
import { inflateRawSync } from 'node:zlib';

function* entries(zip) {
  const eocd = zip.lastIndexOf(Buffer.from([0x50, 0x4b, 0x05, 0x06]));
  if (eocd < 0) throw new Error('not a zip file');
  const count = zip.readUInt16LE(eocd + 10);
  let p = zip.readUInt32LE(eocd + 16);
  for (let i = 0; i < count; i++) {
    const method = zip.readUInt16LE(p + 10);
    const compSize = zip.readUInt32LE(p + 20);
    const nameLen = zip.readUInt16LE(p + 28);
    const extraLen = zip.readUInt16LE(p + 30);
    const commentLen = zip.readUInt16LE(p + 32);
    const localOffset = zip.readUInt32LE(p + 42);
    const name = zip.toString('utf8', p + 46, p + 46 + nameLen);
    const read = () => {
      const lNameLen = zip.readUInt16LE(localOffset + 26);
      const lExtraLen = zip.readUInt16LE(localOffset + 28);
      const start = localOffset + 30 + lNameLen + lExtraLen;
      const data = zip.subarray(start, start + compSize);
      if (method === 0) return data;
      if (method === 8) return inflateRawSync(data);
      throw new Error(`unsupported zip compression method ${method}`);
    };
    yield { name, read };
    p += 46 + nameLen + extraLen + commentLen;
  }
}

/** Extracts one entry by name. */
export function readZipEntry(zip, name) {
  for (const e of entries(zip)) {
    if (e.name === name || e.name.endsWith(`/${name}`)) return e.read();
  }
  throw new Error(`zip entry not found: ${name}`);
}

/** Yields [name, Buffer] for every entry whose name matches [filter]. */
export function* readZipEntries(zip, filter = () => true) {
  for (const e of entries(zip)) if (filter(e.name)) yield [e.name, e.read()];
}
