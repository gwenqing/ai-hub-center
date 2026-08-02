#!/usr/bin/env node
// pnpm build:server — 构建后端 JAR（跳过测试）。

import { log, capture, ROOT, SERVER_DIR } from './lib.mjs';
import path from 'node:path';
import { loadEnv } from './lib.mjs';

loadEnv(path.join(ROOT, '.env'));

const target = process.argv[2];

if (!target || target === 'server') {
  log.step('构建后端 (mvnw package -DskipTests)');
  const r = capture('./mvnw', [
    '-pl', 'skillhub-app',
    '-am',
    'package',
    '-DskipTests',
  ], { cwd: SERVER_DIR, stdio: 'inherit' });
  if (!r.ok) { log.err('后端构建失败'); process.exit(1); }
  log.ok('后端构建完成');
}
