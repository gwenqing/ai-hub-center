#!/usr/bin/env node
// pnpm mw:up/down/status — 通过 docker-compose 管理本地中间件（PostgreSQL + Redis）。

import { c, log, capture, loadEnv, ROOT } from './lib.mjs';
import path from 'node:path';

loadEnv(path.join(ROOT, '.env'));

const command = process.argv[2] || 'status';
const compose = ['compose'];
const file = ['-f', path.join(ROOT, 'docker-compose.yml')];

switch (command) {
  case 'up': {
    log.step('启动中间件（PostgreSQL + Redis）');
    const r = capture('docker', [...compose, ...file, 'up', '-d', 'postgres', 'redis'], { cwd: ROOT, stdio: 'inherit' });
    if (!r.ok) { log.err('启动失败'); process.exit(1); }
    log.ok('中间件已启动');
    break;
  }
  case 'down': {
    log.step('停止中间件');
    const r = capture('docker', [...compose, ...file, 'down'], { cwd: ROOT, stdio: 'inherit' });
    if (!r.ok) { log.err('停止失败'); process.exit(1); }
    log.ok('中间件已停止');
    break;
  }
  case 'status': {
    log.step('中间件状态');
    const r = capture('docker', [...compose, ...file, 'ps'], { cwd: ROOT, stdio: 'inherit' });
    if (!r.ok) { log.err('状态查询失败'); process.exit(1); }
    break;
  }
  default:
    log.err(`未知命令：${command}。可用：up、down、status`);
    process.exit(1);
}
