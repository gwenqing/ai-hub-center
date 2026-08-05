#!/usr/bin/env node

import { capture, log, ROOT } from './lib.mjs';

const action = process.argv[2] ?? 'up';
const composeArgs = ['-f', 'docker-compose.yml', '-f', 'docker-compose.staging.yml'];

function run(command, args, options = {}) {
  const result = capture(command, args, { cwd: ROOT, stdio: 'inherit', ...options });
  if (!result.ok) process.exit(1);
}

if (action === 'down') {
  log.step('停止 staging 环境');
  run('docker', ['compose', ...composeArgs, 'down']);
  process.exit(0);
}

if (action === 'logs') {
  const service = process.env.SERVICE;
  run('docker', ['compose', ...composeArgs, 'logs', '-f', ...(service ? [service] : [])]);
  process.exit(0);
}

if (action !== 'up') {
  log.err(`未知 staging 动作：${action}。可用：up、down、logs`);
  process.exit(1);
}

log.step('构建前端静态资源');
run('pnpm', ['build:web']);

log.step('构建 staging 后端镜像');
run('docker', ['build', '-f', 'server/Dockerfile.dev', '-t', 'skillhub-server:staging', 'server']);

log.step('启动 staging 环境');
run('docker', [
  'compose', ...composeArgs, 'up', '-d',
  'postgres', 'redis', 'minio', 'skill-scanner', 'server', 'web'
]);

log.ok('staging 已启动；Web: http://localhost，API: http://localhost:8080');
