// node squeeze.js folder out-folder name ...  - compresses packed models for the app
const z = require('zlib'), f = require('fs'), [, , from, to, ...names] = process.argv, c = z.constants;
for (const n of names) {
  const b = f.readFileSync(`${from}/${n}.msh`);
  const s = z.brotliCompressSync(b, { params: { [c.BROTLI_PARAM_QUALITY]: 11, [c.BROTLI_PARAM_LGWIN]: 24, [c.BROTLI_PARAM_SIZE_HINT]: b.length } });
  f.writeFileSync(`${to}/${n}.msh.br`, s);
  console.log(n, b.length, s.length);
}
