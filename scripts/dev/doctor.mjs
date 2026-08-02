#!/usr/bin/env node
// pnpm doctor — 检查本地开发环境依赖是否齐备。

import { c, log, probeTcp, capture, hasCommand, loadEnv, ROOT } from './lib.mjs';
import path from 'node:path';

loadEnv(path.join(ROOT, '.env'));

let passed = 0;
let failed = 0;
let warned = 0;

function check(label, ok, msg, level = 'required') {
  if (ok) {
    log.ok(`${c.bold(label)}: ${msg}`);
    passed++;
  } else if (level === 'warn') {
    log.warn(`${c.bold(label)}: ${msg}`);
    warned++;
  } else {
    log.err(`${c.bold(label)}: ${msg}`);
    failed++;
  }
}

// ── 运行时工具链 ────────────────────────────────────────────────────────────
log.step('运行时工具链');

const nodeVer = process.version;
const nodeMajor = parseInt(nodeVer.slice(1));
check('Node.js', nodeMajor >= 20, `${nodeVer}${nodeMajor < 20 ? ' — 需要 >= 20' : ''}`);

const pnpmR = capture('pnpm', ['--version']);
check('pnpm', pnpmR.ok, pnpmR.ok ? `v${pnpmR.stdout}` : '未安装，运行：npm install -g pnpm');

const javaR = capture('java', ['-version'], { env: { ...process.env } });
const javaOut = javaR.stderr || javaR.stdout;
const javaMajor = parseInt((javaOut.match(/version "(\d+)/) || [])[1] || '0');
check('Java', javaMajor >= 17, `${javaOut.split('\n')[0]}${javaMajor < 17 ? ' — 需要 >= 17' : ''}`);

check('Maven wrapper', true, 'server/mvnw（内置于仓库）');

const bunR = capture('bun', ['--version']);
check('Bun', bunR.ok, bunR.ok ? `v${bunR.stdout}` : 'CLI 开发需要 bun（https://bun.sh），Skill 市场本体无需此工具', 'warn');

const uvR = capture('uv', ['--version']);
check('uv', uvR.ok, uvR.ok ? uvR.stdout : '可选，scanner 本地运行需要', 'warn');

// ── 中间件 ──────────────────────────────────────────────────────────────────
log.step('中间件连通性');

const pgHost = process.env.SPRING_DATASOURCE_URL?.match(/postgresql:\/\/([^:\/]+):?(\d*)\//)?.[1] || 'localhost';
const pgPort = parseInt(process.env.SPRING_DATASOURCE_URL?.match(/:(\d+)\//)?.[1] || '5432');
const pgOk = await probeTcp(pgHost, pgPort);
check('PostgreSQL', pgOk, pgOk ? `${pgHost}:${pgPort} 可连接` : `${pgHost}:${pgPort} 无响应 — 请运行 pnpm mw:up`);

const redisHost = process.env.SPRING_DATA_REDIS_HOST || process.env.REDIS_HOST || 'localhost';
const redisPort = parseInt(process.env.SPRING_DATA_REDIS_PORT || process.env.REDIS_PORT || '6379');
const redisOk = await probeTcp(redisHost, redisPort);
check('Redis', redisOk, redisOk ? `${redisHost}:${redisPort} 可连接` : `${redisHost}:${redisPort} 无响应 — 请运行 pnpm mw:up`);

const minioPort = parseInt(process.env.MINIO_PORT || '9000');
const minioOk = await probeTcp('localhost', minioPort);
check('MinIO', minioOk, minioOk ? `localhost:${minioPort} 可连接（本地存储模式下可选）` : '未运行（local 模式不需要，S3 模式需要）', 'warn');

const scannerPort = parseInt(process.env.SKILLHUB_SECURITY_SCANNER_URL?.match(/:(\d+)/)?.[1] || '8000');
const scannerOk = await probeTcp('localhost', scannerPort);
check('Scanner', scannerOk, scannerOk ? `localhost:${scannerPort} 可连接` : '未运行（可用 pnpm dev:scanner 启动）', 'warn');

// ── 数据库连接 ──────────────────────────────────────────────────────────────
log.step('数据库');

if (pgOk && hasCommand('psql')) {
  const url = process.env.SPRING_DATASOURCE_URL || 'jdbc:postgresql://localhost:5432/skillhub';
  const dbName = url.match(/\/(\w+)(\?|$)/)?.[1] || 'skillhub';
  const user = process.env.SPRING_DATASOURCE_USERNAME || 'skillhub';
  const pass = process.env.SPRING_DATASOURCE_PASSWORD || 'skillhub_dev';
  const r = capture('psql', ['-h', pgHost, '-p', String(pgPort), '-U', user, '-d', dbName, '-c', '\\dt skill'], {
    env: { ...process.env, PGPASSWORD: pass },
  });
  check('数据库连接', r.ok, r.ok ? `${dbName} 数据库可访问` : `连接失败：${r.stderr}`);
  if (r.ok) {
    const hasFlyway = r.stdout.includes('skill');
    check('迁移状态', hasFlyway, hasFlyway ? '基础表已存在' : '表不存在 — 运行 pnpm db:migrate');
  }
} else if (!pgOk) {
  log.warn('跳过数据库检查（PostgreSQL 不可达）');
} else {
  log.warn('psql 未安装，跳过数据库连接检查');
}

// ── 总结 ────────────────────────────────────────────────────────────────────
console.log('');
if (failed === 0) {
  log.ok(c.bold(`所有必要依赖就绪。${warned > 0 ? `（${warned} 个可选项未满足）` : '可以运行 pnpm dev 启动。'}`));
} else {
  log.err(c.bold(`${failed} 个必要依赖缺失，请按提示修复后重试。`));
  process.exit(1);
}
