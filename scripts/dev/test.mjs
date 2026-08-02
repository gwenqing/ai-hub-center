#!/usr/bin/env node
// pnpm test:server — 运行后端单元测试。

import { log, capture, loadEnv, ROOT, SERVER_DIR } from './lib.mjs';
import path from 'node:path';

loadEnv(path.join(ROOT, '.env'));

log.step('运行后端测试 (mvnw test)');

const result = capture('./mvnw', [
  '-pl', 'skillhub-app',
  '-am',
  'test',
], { cwd: SERVER_DIR, stdio: 'inherit' });

if (!result.ok) {
  log.err('后端测试失败');
  process.exit(1);
}
log.ok('后端测试通过');
