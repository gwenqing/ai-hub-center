#!/usr/bin/env bash
set -euo pipefail

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
VITE_CONFIG="$REPO_ROOT/web/vite.config.ts"
DEV_RUNNER="$REPO_ROOT/scripts/dev/run.mjs"
MIDDLEWARE_RUNNER="$REPO_ROOT/scripts/dev/middleware.mjs"

fail() {
  echo "FAIL: $*" >&2
  exit 1
}

grep -Fq "host: '127.0.0.1'" "$VITE_CONFIG" \
  || fail "Vite must bind the development server to 127.0.0.1 by default"

grep -Fq "'--filter', 'skillhub-web', 'run', 'dev'" "$DEV_RUNNER" \
  || fail "the pnpm dev runner must start the workspace web package"

grep -Fq "capture('docker', [...compose, ...file, 'up'" "$MIDDLEWARE_RUNNER" \
  || fail "the middleware runner must pass docker compose arguments as one argv array"

grep -Fq "if (!r.ok) { log.err('状态查询失败'); process.exit(1); }" "$MIDDLEWARE_RUNNER" \
  || fail "the middleware status command must propagate docker failures"

if grep -Eq "host:[[:space:]]*['\"]0\.0\.0\.0['\"]" "$VITE_CONFIG"; then
  fail "dev web startup must not bind Vite to 0.0.0.0 by default"
fi

echo "dev-web-host-test passed"
