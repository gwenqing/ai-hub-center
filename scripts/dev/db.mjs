#!/usr/bin/env node
// pnpm db:migrate / db:init / db:info / db:reset
// 通过 mvnw 调用 Flyway，直接操作本地数据库，无需启动 Spring Boot。

import { c, log, capture, loadEnv, ROOT, SERVER_DIR } from './lib.mjs';
import path from 'node:path';

loadEnv(path.join(ROOT, '.env'));

const command = process.argv[2] || 'info';

const url = process.env.SPRING_DATASOURCE_URL || 'jdbc:postgresql://localhost:5432/skillhub';
const user = process.env.SPRING_DATASOURCE_USERNAME || 'skillhub';
const pass = process.env.SPRING_DATASOURCE_PASSWORD || 'skillhub_dev';

const flywayGoal = {
  info:    'flyway:info',
  migrate: 'flyway:migrate',
  init:    'flyway:migrate',
  reset:   null,           // 特殊处理
}[command];

if (flywayGoal === undefined) {
  log.err(`未知命令：${command}。可用：info、migrate、init、reset`);
  process.exit(1);
}

// ── 重置（清库 + 重跑迁移） ────────────────────────────────────────────────
if (command === 'reset') {
  log.warn('即将清空数据库并重新执行所有迁移。这会删除所有数据！');
  log.warn('若要继续，请在 5 秒内按 Ctrl+C 取消，或等待自动执行…');
  await new Promise((r) => setTimeout(r, 5000));

  log.step('清空数据库 (flyway:clean)');
  const clean = capture('./mvnw', [
    '-N',
    'flyway:clean',
    `-Dflyway.url=${url}`,
    `-Dflyway.user=${user}`,
    `-Dflyway.password=${pass}`,
    '-Dflyway.cleanDisabled=false',
  ], { cwd: SERVER_DIR, stdio: 'inherit' });
  if (!clean.ok) { log.err('flyway:clean 失败'); process.exit(1); }

  log.step('重新迁移 (flyway:migrate)');
  const migrate = capture('./mvnw', [
    '-N',
    'flyway:migrate',
    `-Dflyway.url=${url}`,
    `-Dflyway.user=${user}`,
    `-Dflyway.password=${pass}`,
  ], { cwd: SERVER_DIR, stdio: 'inherit' });
  if (!migrate.ok) { log.err('flyway:migrate 失败'); process.exit(1); }
  log.ok('数据库重置完成');
  process.exit(0);
}

// ── 常规 Flyway 命令 ──────────────────────────────────────────────────────
log.step(`执行 ${flywayGoal}`);
log.info(c.gray(`DB: ${url}`));

// flyway-maven-plugin 声明在 server/pom.xml（parent），用 -N（非递归）在 parent
// 上执行，不进入子模块 reactor，不需要先编译后端。迁移文件路径在 plugin 配置中
// 已指向 skillhub-app/src/main/resources/db/migration。
const result = capture('./mvnw', [
  '-N',
  flywayGoal,
  `-Dflyway.url=${url}`,
  `-Dflyway.user=${user}`,
  `-Dflyway.password=${pass}`,
], { cwd: SERVER_DIR, stdio: 'inherit' });

if (!result.ok) {
  log.err(`${flywayGoal} 失败`);
  process.exit(1);
}
