import { fileURLToPath } from 'node:url';
import { join } from 'node:path';

export const ROOT = fileURLToPath(new URL('..', import.meta.url));
export const SOURCES_DIR = join(ROOT, 'sources');
export const OUT_DIR = join(ROOT, 'out');
