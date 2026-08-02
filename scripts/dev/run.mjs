#!/usr/bin/env node
// pnpm dev — 启动本地开发服务（后端 + 前端，可选加 scanner）。
// 用法：
//   pnpm dev                   # 后端 + 前端
//   pnpm dev server            # 仅后端
//   pnpm dev web               # 仅前端
//   pnpm dev scanner           # 仅 scanner
//   pnpm dev server web        # 后端 + 前端（同 pnpm dev）

import { c, log, probeTcp, spawnPrefixed, loadEnv, ROOT, SERVER_DIR, WEB_DIR } from './lib.mjs';
import path from 'node:path';
import { execSync } from 'node:child_process';

loadEnv(path.join(ROOT, '.env'));

const targets = new Set(process.argv.slice(2).filter((a) => !a.startsWith('-')));
const all = targets.size === 0;
const want = (name) => all || targets.has(name);

// ── 前置检查 ─────────────────────────────────────────────────────────────────
log.step('检查中间件');

const pgPort = parseInt(process.env.SPRING_DATASOURCE_URL?.match(/:(\d+)\//)?.[1] || '5432');
if (!(await probeTcp('localhost', pgPort))) {
  log.err(`PostgreSQL 不可达（localhost:${pgPort}）。请先运行 pnpm mw:up`);
  process.exit(1);
}
log.ok(`PostgreSQL localhost:${pgPort}`);

const redisPort = parseInt(process.env.SPRING_DATA_REDIS_PORT || process.env.REDIS_PORT || '6379');
if (!(await probeTcp('localhost', redisPort))) {
  log.err(`Redis 不可达（localhost:${redisPort}）。请先运行 pnpm mw:up`);
  process.exit(1);
}
log.ok(`Redis localhost:${redisPort}`);

// ── 启动服务 ─────────────────────────────────────────────────────────────────
const children = [];

if (want('server')) {
  log.step('启动后端（Spring Boot）');

  // spring-boot:run with -am tries to run the goal on the parent pom first (no main class).
  // 用上游 run-dev-app.sh 的做法：先 package -DskipTests 编译打包，再 java -jar 直接运行。
  log.info('编译后端（首次或代码变更后需要）…');
  const { spawnSync } = await import('node:child_process');
  const pkg = spawnSync('./mvnw', [
    '-pl', 'skillhub-app', '-am',
    'package', '-DskipTests', '-q',
  ], { cwd: SERVER_DIR, stdio: 'inherit', env: process.env });
  if (pkg.status !== 0) {
    log.err('后端编译失败，中止启动');
    process.exit(1);
  }

  // 找打包产物 JAR
  const { readdirSync } = await import('node:fs');
  const targetDir = path.join(SERVER_DIR, 'skillhub-app', 'target');
  const jar = readdirSync(targetDir)
    .filter((f) => f.endsWith('.jar') && !f.endsWith('.original'))
    .map((f) => path.join(targetDir, f))[0];
  if (!jar) {
    log.err('找不到打包后的 JAR，请检查编译输出');
    process.exit(1);
  }

  const profiles = process.env.SPRING_PROFILES_ACTIVE || 'local,enterprise';
  const serverChild = spawnPrefixed('server', c.cyan, 'java', [
    '-XX:+TieredCompilation',
    '-XX:TieredStopAtLevel=1',
    '-Dfile.encoding=UTF-8',
    `-Dspring.profiles.active=${profiles}`,
    '-jar', jar,
  ]);
  children.push(serverChild);
  log.info(`后端将在 http://localhost:${process.env.SERVER_PORT || 8080} 上启动`);
}

if (want('web')) {
  // 确保前端依赖已安装
  try { execSync('pnpm --filter skillhub-web install', { cwd: ROOT, stdio: 'ignore' }); } catch (_) {}
  log.step('启动前端（Vite）');
  const webChild = spawnPrefixed('web', c.magenta, 'pnpm', ['--filter', 'skillhub-web', 'run', 'dev'], { cwd: ROOT });
  children.push(webChild);
  log.info('前端将在 http://localhost:5173 上启动');
}

if (want('scanner')) {
  const scannerPort = 8000;
  const scannerOk = await probeTcp('localhost', scannerPort);
  if (scannerOk) {
    log.ok(`Scanner 已在 localhost:${scannerPort} 运行`);
  } else {
    log.step('启动 Scanner（Docker）');
    const scannerChild = spawnPrefixed('scanner', c.yellow, 'docker', [
      'run', '--rm',
      '-p', `${scannerPort}:8000`,
      '--env-file', path.join(ROOT, 'scanner', '.env.example'),
      '--name', 'skillhub-scanner-dev',
      'skillhub-scanner-dev',
    ]);
    children.push(scannerChild);
  }
}

if (children.length === 0) {
  log.warn(`未知服务目标：${[...targets].join(', ')}。可用：server、web、scanner`);
  process.exit(1);
}

// ── 清理 ─────────────────────────────────────────────────────────────────────
const onExit = (signal) => {
  log.info(`\n收到 ${signal}，正在停止所有服务…`);
  for (const child of children) {
    try { child.kill('SIGTERM'); } catch (_) {}
  }
  process.exit(0);
};

process.on('SIGINT', () => onExit('SIGINT'));
process.on('SIGTERM', () => onExit('SIGTERM'));

// 任意子进程意外退出时报告
for (const child of children) {
  child.on('exit', (code, signal) => {
    if (code !== 0 && code !== null) {
      log.err(`子进程意外退出，code=${code} signal=${signal}`);
    }
  });
}
