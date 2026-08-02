// 本地开发脚本共用工具。
// 只依赖 Node 内置模块，不需要额外安装依赖。

import { spawn, spawnSync } from 'node:child_process';
import { existsSync, readFileSync } from 'node:fs';
import net from 'node:net';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

export const ROOT = path.resolve(fileURLToPath(import.meta.url), '../../..');

const useColor = process.stdout.isTTY && process.env.NO_COLOR === undefined;
const wrap = (code) => (s) => (useColor ? `[${code}m${s}[0m` : String(s));

export const c = {
  red: wrap('31'),
  green: wrap('32'),
  yellow: wrap('33'),
  blue: wrap('34'),
  magenta: wrap('35'),
  cyan: wrap('36'),
  gray: wrap('90'),
  bold: wrap('1'),
};

export const log = {
  info: (m) => console.log(`${c.blue('•')} ${m}`),
  ok: (m) => console.log(`${c.green('✓')} ${m}`),
  warn: (m) => console.log(`${c.yellow('!')} ${m}`),
  err: (m) => console.error(`${c.red('✗')} ${m}`),
  step: (m) => console.log(`\n${c.bold(c.cyan(`▸ ${m}`))}`),
};

/**
 * 读取 .env 文件到 process.env。已存在的环境变量不会被覆盖，
 * 便于用 `FOO=bar pnpm dev` 临时覆盖配置。
 */
export function loadEnv(file = path.join(ROOT, '.env')) {
  if (!existsSync(file)) return {};
  const loaded = {};
  for (const rawLine of readFileSync(file, 'utf8').split('\n')) {
    const line = rawLine.trim();
    if (!line || line.startsWith('#')) continue;
    const eq = line.indexOf('=');
    if (eq === -1) continue;
    const key = line.slice(0, eq).trim();
    let value = line.slice(eq + 1).trim();
    if (
      (value.startsWith('"') && value.endsWith('"')) ||
      (value.startsWith("'") && value.endsWith("'"))
    ) {
      value = value.slice(1, -1);
    }
    loaded[key] = value;
    if (process.env[key] === undefined) process.env[key] = value;
  }
  return loaded;
}

/** 探测 TCP 端口是否有服务在监听。 */
export function probeTcp(host, port, timeout = 1200) {
  return new Promise((resolve) => {
    const socket = new net.Socket();
    const done = (result) => {
      socket.destroy();
      resolve(result);
    };
    socket.setTimeout(timeout);
    socket.once('connect', () => done(true));
    socket.once('timeout', () => done(false));
    socket.once('error', () => done(false));
    socket.connect(port, host);
  });
}

/** 同步执行命令，返回 { code, stdout, stderr }，不抛异常。 */
export function capture(cmd, args, opts = {}) {
  const r = spawnSync(cmd, args, { encoding: 'utf8', cwd: ROOT, ...opts });
  return {
    code: r.status,
    stdout: (r.stdout || '').trim(),
    stderr: (r.stderr || '').trim(),
    ok: r.status === 0,
  };
}

/** 命令是否在 PATH 中。 */
export function hasCommand(cmd) {
  return capture('sh', ['-c', `command -v ${cmd}`]).ok;
}

/** 继承 stdio 执行命令，失败时以相同退出码退出进程。 */
export function run(cmd, args, opts = {}) {
  const label = [cmd, ...args].join(' ');
  log.info(c.gray(`$ ${label}`));
  const r = spawnSync(cmd, args, { stdio: 'inherit', cwd: ROOT, ...opts });
  if (r.error) {
    log.err(`执行失败：${label}\n  ${r.error.message}`);
    process.exit(1);
  }
  if (r.status !== 0) {
    log.err(`命令退出码 ${r.status}：${label}`);
    process.exit(r.status ?? 1);
  }
}

/**
 * 以带前缀的方式启动长驻子进程，返回 ChildProcess。
 * 每行输出前加上服务名，便于多个服务并行时区分来源。
 */
export function spawnPrefixed(name, color, cmd, args, opts = {}) {
  const child = spawn(cmd, args, {
    cwd: ROOT,
    stdio: ['ignore', 'pipe', 'pipe'],
    env: process.env,
    ...opts,
  });
  const prefix = color(`[${name}]`);
  const pipe = (stream, sink) => {
    let buffer = '';
    stream.setEncoding('utf8');
    stream.on('data', (chunk) => {
      buffer += chunk;
      const lines = buffer.split('\n');
      buffer = lines.pop() ?? '';
      for (const line of lines) sink.write(`${prefix} ${line}\n`);
    });
    stream.on('end', () => {
      if (buffer) sink.write(`${prefix} ${buffer}\n`);
    });
  };
  pipe(child.stdout, process.stdout);
  pipe(child.stderr, process.stderr);
  return child;
}

export const MVNW = path.join(ROOT, 'server', 'mvnw');
export const SERVER_DIR = path.join(ROOT, 'server');
export const WEB_DIR = path.join(ROOT, 'web');
export const CLI_DIR = path.join(ROOT, 'cli');
